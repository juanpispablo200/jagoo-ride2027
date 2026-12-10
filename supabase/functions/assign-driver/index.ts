import { serve } from 'https://deno.land/std@0.168.0/http/server.ts'
import { createClient } from 'https://esm.sh/@supabase/supabase-js@2'

const SUPABASE_URL = Deno.env.get('SUPABASE_URL')!
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!

// Obtener un access token de FCM usando Firebase Admin (Deno-compatible)
async function getFcmAccessToken(serviceAccount: Record<string, string>): Promise<string> {
  const now = Math.floor(Date.now() / 1000)
  const payload = {
    iss: serviceAccount.client_email,
    sub: serviceAccount.client_email,
    aud: 'https://oauth2.googleapis.com/token',
    iat: now,
    exp: now + 3600,
    scope: 'https://www.googleapis.com/auth/firebase.messaging',
  }
  // Importar clave privada RSA usando Web Crypto API
  const pemHeader = '-----BEGIN PRIVATE KEY-----'
  const pemFooter = '-----END PRIVATE KEY-----'
  const pem = serviceAccount.private_key
  const pemBody = pem.replace(pemHeader, '').replace(pemFooter, '').replace(/\n/g, '')
  const binaryKey = Uint8Array.from(atob(pemBody), c => c.charCodeAt(0))
  const cryptoKey = await crypto.subtle.importKey(
    'pkcs8',
    binaryKey,
    { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' },
    false,
    ['sign']
  )
  // Base64URL: RFC 7519 exige + → -, / → _, sin padding =
  const toBase64Url = (str: string): string =>
    btoa(str).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')

  // Crear JWT
  const header = toBase64Url(JSON.stringify({ alg: 'RS256', typ: 'JWT' }))
  const body = toBase64Url(JSON.stringify(payload))
  const signingInput = `${header}.${body}`
  const encoder = new TextEncoder()
  const signature = await crypto.subtle.sign('RSASSA-PKCS1-v1_5', cryptoKey, encoder.encode(signingInput))
  const jwt = `${signingInput}.${toBase64Url(String.fromCharCode(...new Uint8Array(signature)))}`
  // Intercambiar JWT por access token
  const tokenResponse = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: `grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=${jwt}`,
  })
  const tokenData = await tokenResponse.json()
  return tokenData.access_token
}

async function sendFcmNotification(
  fcmToken: string,
  tripId: string,
  originAddress: string,
  destinationAddress: string,
  estimatedFare: number,
  vehicleType: string,
  serviceAccount: Record<string, string>
): Promise<boolean> {
  try {
    const accessToken = await getFcmAccessToken(serviceAccount)
    const projectId = serviceAccount.project_id
    const response = await fetch(
      `https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`,
      {
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${accessToken}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          message: {
            token: fcmToken,
            data: {
              type: 'trip_request',
              trip_id: tripId,
              origin_address: originAddress,
              destination_address: destinationAddress,
              estimated_fare: String(estimatedFare),
              vehicle_type: vehicleType,
            },
            android: {
              priority: 'high',
            },
          },
        }),
      }
    )
    return response.ok
  } catch (err) {
    console.error('Error enviando FCM:', err)
    return false
  }
}

async function findAndAssignDriver(supabase: ReturnType<typeof createClient>, tripId: string, radiusKm: number): Promise<boolean> {
  // Obtener datos del viaje
  const { data: trip, error: tripError } = await supabase
    .from('trips')
    .select('origin_lat, origin_lng, vehicle_type, calculated_fare, origin_address, destination_address')
    .eq('id', tripId)
    .single()
  if (tripError || !trip) return false

  // Buscar conductores cercanos
  const { data: drivers, error: driversError } = await supabase.rpc('find_nearby_drivers', {
    lat: trip.origin_lat,
    lng: trip.origin_lng,
    vehicle_type_param: trip.vehicle_type,
    radius_km: radiusKm,
  })
  if (driversError || !drivers || drivers.length === 0) return false

  // Sin la variable de entorno no se pueden enviar notificaciones FCM:
  // se degrada a "sin notificación" (la asignación continúa sin FCM)
  // en vez de fallar con 500.
  const serviceAccountJson = Deno.env.get('FIREBASE_SERVICE_ACCOUNT_JSON')
  if (!serviceAccountJson) {
    console.warn('FIREBASE_SERVICE_ACCOUNT_JSON no está configurada; no se envían notificaciones FCM')
  }
  const serviceAccount = serviceAccountJson ? JSON.parse(serviceAccountJson) : null

  for (const driver of drivers) {
    // Verificar que el viaje no haya sido aceptado ya
    const { data: currentTrip } = await supabase
      .from('trips')
      .select('status')
      .eq('id', tripId)
      .single()
    if (currentTrip?.status !== 'requested') return true

    if (!driver.fcm_token) continue

    // Registrar asignación
    await supabase.from('trip_assignments').insert({
      trip_id: tripId,
      driver_id: driver.id,
      notified_at: new Date().toISOString(),
    })

    // Enviar FCM (solo si hay service account configurada)
    if (serviceAccount) {
      await sendFcmNotification(
        driver.fcm_token,
        tripId,
        trip.origin_address ?? '',
        trip.destination_address ?? '',
        trip.calculated_fare ?? 0,
        trip.vehicle_type,
        serviceAccount
      )
    }

    // Esperar 15 segundos
    await new Promise(resolve => setTimeout(resolve, 15000))

    // Verificar si fue aceptado
    const { data: updatedTrip } = await supabase
      .from('trips')
      .select('status, passenger_id')
      .eq('id', tripId)
      .single()
    if (updatedTrip?.status !== 'requested') {
      // Notificar al pasajero que el conductor está en camino
      if (updatedTrip?.passenger_id) {
        const { data: passengerProfile } = await supabase
          .from('profiles')
          .select('fcm_token, full_name')
          .eq('id', updatedTrip.passenger_id)
          .single()

        if (passengerProfile?.fcm_token && serviceAccount) {
          try {
            const accessToken = await getFcmAccessToken(serviceAccount)
            const projectId = serviceAccount.project_id
            await fetch(
              `https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`,
              {
                method: 'POST',
                headers: {
                  'Authorization': `Bearer ${accessToken}`,
                  'Content-Type': 'application/json',
                },
                body: JSON.stringify({
                  message: {
                    token: passengerProfile.fcm_token,
                    notification: {
                      title: 'Conductor en camino',
                      body: `Tu conductor ${driver.full_name ?? ''} está en camino.`,
                    },
                    data: {
                      type: 'trip_accepted',
                      trip_id: tripId,
                    },
                    android: { priority: 'high' },
                  },
                }),
              }
            )
          } catch (err) {
            console.error('Error notificando al pasajero:', err)
          }
        }
      }
      return true
    }

    // Marcar como timeout
    await supabase.from('trip_assignments').update({
      response: 'timeout',
      responded_at: new Date().toISOString(),
    }).eq('trip_id', tripId).eq('driver_id', driver.id).is('response', null)
  }

  return false
}

serve(async (req) => {
  if (req.method !== 'POST') {
    return new Response(JSON.stringify({ success: false, reason: 'Método no permitido' }), { status: 405 })
  }

  const { trip_id } = await req.json()
  if (!trip_id) {
    return new Response(JSON.stringify({ success: false, reason: 'trip_id requerido' }), { status: 400 })
  }

  const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY)

  // Intentar con radio de 5 km
  const accepted5km = await findAndAssignDriver(supabase, trip_id, 5.0)
  if (accepted5km) {
    return new Response(JSON.stringify({ success: true }), { status: 200 })
  }

  // Reintentar con radio de 10 km
  const accepted10km = await findAndAssignDriver(supabase, trip_id, 10.0)
  if (accepted10km) {
    return new Response(JSON.stringify({ success: true }), { status: 200 })
  }

  // Ningún conductor disponible
  await supabase.from('trips').update({ status: 'no_driver_found' }).eq('id', trip_id)
  return new Response(JSON.stringify({ success: false, reason: 'No se encontró conductor disponible' }), { status: 200 })
})
