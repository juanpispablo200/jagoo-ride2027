import { serve } from 'https://deno.land/std@0.168.0/http/server.ts'
import { createClient } from 'https://esm.sh/@supabase/supabase-js@2'

const SUPABASE_URL = Deno.env.get('SUPABASE_URL')!
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!

const MAX_DISPATCH_MS = 65_000
const DRIVER_WAIT_MS = 40_000
const POLL_INTERVAL_MS = 2_000

const corsHeaders = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
  'Access-Control-Allow-Methods': 'POST, OPTIONS',
}

function jsonResponse(body: Record<string, unknown>, status: number) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, 'Content-Type': 'application/json' },
  })
}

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
  const pemBody = pem.replace(pemHeader, '').replace(pemFooter, '').replace(/\r?\n/g, '')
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
    const fareLabel = estimatedFare > 0 ? ` · $${estimatedFare.toFixed(2)}` : ''
    const notifTitle = `Nueva solicitud de Taxi${fareLabel}`
    const notifBody = destinationAddress
      ? `${originAddress || 'Recogida cercana'} → ${destinationAddress}`
      : (originAddress || 'Un pasajero solicita un taxi cercano')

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
            notification: {
              title: notifTitle,
              body: notifBody,
            },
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
              notification: {
                channel_id: 'driver_trip_requests',
                sound: 'default',
                notification_priority: 'PRIORITY_MAX',
                visibility: 'PUBLIC',
                default_vibrate_timings: true,
              },
            },
          },
        }),
      }
    )
    if (!response.ok) {
      const errText = await response.text()
      console.error('FCM send error:', response.status, errText)
    } else {
      console.log('FCM trip_request enviado correctamente para viaje:', tripId)
    }
    return response.ok
  } catch (err) {
    console.error('Error enviando FCM:', err)
    return false
  }
}

async function findAndAssignDriver(
  supabase: ReturnType<typeof createClient>,
  tripId: string,
  radiusKm: number,
  notifiedDriverIds: Set<string>,
  deadlineMs: number
): Promise<'accepted' | 'cancelled' | 'none'> {
  if (Date.now() >= deadlineMs) return 'none'

  // Obtener datos del viaje
  const { data: trip, error: tripError } = await supabase
    .from('trips')
    .select('origin_lat, origin_lng, vehicle_type, calculated_fare, origin_address, destination_address')
    .eq('id', tripId)
    .single()
  if (tripError || !trip) return 'none'

  // Buscar conductores cercanos excluyendo ya notificados para este viaje
  const { data: drivers, error: driversError } = await supabase.rpc('find_nearby_drivers', {
    lat: trip.origin_lat,
    lng: trip.origin_lng,
    vehicle_type_param: trip.vehicle_type,
    radius_km: radiusKm,
    result_limit: 3,
    p_trip_id: tripId,
  })
  if (driversError || !drivers || drivers.length === 0) return 'none'

  let serviceAccountJson: string | undefined
  const { data: vaultSecret } = await supabase.rpc('get_firebase_service_account')
  if (typeof vaultSecret === 'string' && vaultSecret.trim().startsWith('{')) {
    serviceAccountJson = vaultSecret
  } else {
    serviceAccountJson = Deno.env.get('FIREBASE_SERVICE_ACCOUNT_JSON')
  }
  let serviceAccount: Record<string, string> | null = null
  if (serviceAccountJson) {
    try {
      serviceAccount = JSON.parse(serviceAccountJson)
    } catch (err) {
      console.error('FIREBASE_SERVICE_ACCOUNT_JSON inválido:', err)
    }
  } else {
    console.warn('FIREBASE_SERVICE_ACCOUNT_JSON no está configurada; no se envían notificaciones FCM')
  }

  for (const driver of drivers) {
    if (Date.now() >= deadlineMs) break
    if (notifiedDriverIds.has(driver.id)) continue
    notifiedDriverIds.add(driver.id)

    // Verificar que el viaje siga en estado requested
    const { data: currentTrip } = await supabase
      .from('trips')
      .select('status')
      .eq('id', tripId)
      .single()
    if (currentTrip?.status === 'cancelled') return 'cancelled'
    if (currentTrip?.status !== 'requested') return 'accepted'

    // Registrar asignación siempre (habilita Realtime aunque no tenga fcm_token)
    await supabase.from('trip_assignments').insert({
      trip_id: tripId,
      driver_id: driver.id,
      notified_at: new Date().toISOString(),
    })

    // Enviar FCM si hay service account y fcm_token del conductor
    if (serviceAccount && driver.fcm_token) {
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

    // Esperar hasta DRIVER_WAIT_MS consultando cada 2s (reacciona rápido a aceptación, rechazo o cancelación)
    const driverDeadline = Math.min(deadlineMs, Date.now() + DRIVER_WAIT_MS)
    while (Date.now() < driverDeadline) {
      await new Promise(resolve => setTimeout(resolve, Math.min(POLL_INTERVAL_MS, driverDeadline - Date.now())))

      const { data: updatedTrip } = await supabase
        .from('trips')
        .select('status, passenger_id')
        .eq('id', tripId)
        .single()

      if (updatedTrip?.status === 'cancelled') {
        return 'cancelled'
      }
      if (
        updatedTrip?.status === 'accepted' ||
        updatedTrip?.status === 'driver_arrived' ||
        updatedTrip?.status === 'in_progress'
      ) {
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
        return 'accepted'
      }

      // Si el conductor rechazó explícitamente, pasar al siguiente de inmediato
      const { data: assignmentRow } = await supabase
        .from('trip_assignments')
        .select('response')
        .eq('trip_id', tripId)
        .eq('driver_id', driver.id)
        .order('notified_at', { ascending: false })
        .limit(1)
        .maybeSingle()

      if (assignmentRow?.response === 'rejected') {
        break
      }
    }

    // Marcar como timeout si no respondió
    await supabase.from('trip_assignments').update({
      response: 'timeout',
      responded_at: new Date().toISOString(),
    }).eq('trip_id', tripId).eq('driver_id', driver.id).is('response', null)
  }

  return 'none'
}

serve(async (req) => {
  if (req.method === 'OPTIONS') {
    return new Response('ok', { headers: corsHeaders })
  }

  if (req.method !== 'POST') {
    return jsonResponse({ success: false, reason: 'Método no permitido' }, 405)
  }

  const authHeader = req.headers.get('Authorization') ?? ''
  const token = authHeader.replace(/^Bearer\s+/i, '').trim()
  if (!token) {
    return jsonResponse({ success: false, reason: 'No autorizado' }, 401)
  }

  let trip_id: string | undefined
  try {
    const body = await req.json()
    trip_id = body?.trip_id
  } catch {
    return jsonResponse({ success: false, reason: 'JSON inválido' }, 400)
  }

  if (!trip_id) {
    return jsonResponse({ success: false, reason: 'trip_id requerido' }, 400)
  }

  const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY)
  if (token !== SUPABASE_SERVICE_ROLE_KEY) {
    const { data: { user }, error: authErr } = await supabase.auth.getUser(token)
    if (authErr || !user) {
      return jsonResponse({ success: false, reason: 'Sesión inválida' }, 401)
    }
    const { data: tripOwner } = await supabase.from('trips').select('passenger_id').eq('id', trip_id).single()
    if (!tripOwner || tripOwner.passenger_id !== user.id) {
      return jsonResponse({ success: false, reason: 'No autorizado para despachar este viaje' }, 403)
    }
  }

  const deadlineMs = Date.now() + MAX_DISPATCH_MS
  const notifiedDriverIds = new Set<string>()
  const retryUntilMs = Math.min(deadlineMs, Date.now() + 20_000)

  // Reintentar búsqueda hasta 20s para tolerar latencia de GPS o reconexión del conductor
  while (Date.now() < deadlineMs) {
    // Intentar con radio de 5 km
    const res5km = await findAndAssignDriver(supabase, trip_id, 5.0, notifiedDriverIds, deadlineMs)
    if (res5km === 'accepted') {
      return jsonResponse({ success: true }, 200)
    }
    if (res5km === 'cancelled') {
      return jsonResponse({ success: false, reason: 'Viaje cancelado por el pasajero' }, 200)
    }

    // Reintentar con radio de 10 km (excluyendo los ya notificados en 5 km)
    const res10km = await findAndAssignDriver(supabase, trip_id, 10.0, notifiedDriverIds, deadlineMs)
    if (res10km === 'accepted') {
      return jsonResponse({ success: true }, 200)
    }
    if (res10km === 'cancelled') {
      return jsonResponse({ success: false, reason: 'Viaje cancelado por el pasajero' }, 200)
    }

    // Si aún estamos dentro de la ventana de espera de 20s y no hemos encontrado ningún conductor, esperar 3s y reintentar
    if (Date.now() < retryUntilMs) {
      await new Promise(resolve => setTimeout(resolve, 3_000))
      const { data: checkTrip } = await supabase.from('trips').select('status').eq('id', trip_id).single()
      if (checkTrip?.status === 'cancelled') {
        return jsonResponse({ success: false, reason: 'Viaje cancelado por el pasajero' }, 200)
      }
      if (checkTrip?.status && checkTrip.status !== 'requested') {
        return jsonResponse({ success: true }, 200)
      }
      continue
    }
    break
  }

  // Ningún conductor disponible (solo si sigue en estado requested)
  await supabase.from('trips').update({ status: 'no_driver_found' }).eq('id', trip_id).eq('status', 'requested')
  return jsonResponse({ success: false, reason: 'No se encontró conductor disponible' }, 200)
})
