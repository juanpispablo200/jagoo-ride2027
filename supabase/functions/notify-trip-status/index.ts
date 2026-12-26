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

  const header = toBase64Url(JSON.stringify({ alg: 'RS256', typ: 'JWT' }))
  const body = toBase64Url(JSON.stringify(payload))
  const signingInput = `${header}.${body}`
  const encoder = new TextEncoder()
  const signature = await crypto.subtle.sign('RSASSA-PKCS1-v1_5', cryptoKey, encoder.encode(signingInput))
  const jwt = `${signingInput}.${toBase64Url(String.fromCharCode(...new Uint8Array(signature)))}`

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
  title: string,
  body: string,
  tripId: string,
  eventType: string,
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
            notification: { title, body },
            data: {
              type: eventType,
              trip_id: tripId,
            },
            android: { priority: 'high' },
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

serve(async (req) => {
  if (req.method !== 'POST') {
    return new Response(JSON.stringify({ success: false, reason: 'Método no permitido' }), { status: 405 })
  }

  const token = (req.headers.get('Authorization') ?? '').replace(/^Bearer\s+/i, '').trim()
  if (!token) {
    return new Response(JSON.stringify({ success: false, reason: 'No autorizado' }), { status: 401 })
  }

  const { trip_id, event_type } = await req.json()

  if (!trip_id || !event_type) {
    return new Response(JSON.stringify({ success: false, reason: 'trip_id y event_type son requeridos' }), { status: 400 })
  }

  if (event_type !== 'driver_arrived' && event_type !== 'trip_completed' && event_type !== 'trip_started' && event_type !== 'trip_cancelled') {
    return new Response(JSON.stringify({ success: false, reason: 'event_type inválido' }), { status: 400 })
  }

  const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY)

  // 1. Obtener el passenger_id y driver_id del viaje
  const { data: trip, error: tripError } = await supabase
    .from('trips')
    .select('passenger_id, driver_id')
    .eq('id', trip_id)
    .single()

  if (tripError || !trip) {
    return new Response(JSON.stringify({ success: false, reason: 'Viaje no encontrado' }), { status: 404 })
  }

  if (token !== SUPABASE_SERVICE_ROLE_KEY) {
    const { data: { user }, error: authErr } = await supabase.auth.getUser(token)
    if (authErr || !user) {
      return new Response(JSON.stringify({ success: false, reason: 'Sesión inválida' }), { status: 401 })
    }
    const { data: driverRow } = await supabase.from('drivers').select('id').eq('profile_id', user.id).single()
    if (trip.passenger_id !== user.id && (!driverRow || driverRow.id !== trip.driver_id)) {
      return new Response(JSON.stringify({ success: false, reason: 'No autorizado para este viaje' }), { status: 403 })
    }
  }

  // 2. Determinar título y cuerpo según event_type y guardar en notifications
  let title = ''
  let body = ''
  if (event_type === 'driver_arrived') {
    title = 'Tu conductor llegó'
    body = 'Tu conductor está esperándote en el punto de recogida.'
  } else if (event_type === 'trip_started') {
    title = 'Viaje iniciado'
    body = 'Tu viaje está en curso hacia el destino.'
  } else if (event_type === 'trip_cancelled') {
    title = 'Viaje cancelado'
    body = 'El viaje ha sido cancelado.'
  } else if (event_type === 'trip_completed') {
    title = 'Viaje completado'
    body = 'Tu viaje ha finalizado. ¡Califica tu experiencia!'
  }

  await supabase.from('notifications').insert({
    user_id: trip.passenger_id,
    title,
    body,
    type: event_type,
    data: { trip_id },
  })

  // 3. Obtener el fcm_token del pasajero
  const { data: profile, error: profileError } = await supabase
    .from('profiles')
    .select('fcm_token')
    .eq('id', trip.passenger_id)
    .single()

  if (profileError || !profile || !profile.fcm_token) {
    return new Response(JSON.stringify({ success: true, reason: 'Sin FCM token' }), { status: 200 })
  }

  // 4. Enviar notificación FCM
  // Sin la variable de entorno configurada, degradamos a "sin notificación"
  // en lugar de fallar con 500 (el resto del flujo no debe romperse).
  let serviceAccountJson: string | undefined
  const { data: vaultSecret } = await supabase.rpc('get_firebase_service_account')
  if (typeof vaultSecret === 'string' && vaultSecret.trim().startsWith('{')) {
    serviceAccountJson = vaultSecret
  } else {
    serviceAccountJson = Deno.env.get('FIREBASE_SERVICE_ACCOUNT_JSON')
  }
  if (!serviceAccountJson) {
    console.warn('FIREBASE_SERVICE_ACCOUNT_JSON no está configurada; no se envía notificación')
    return new Response(JSON.stringify({ success: true, reason: 'Sin configuración FCM' }), { status: 200 })
  }
  const serviceAccount = JSON.parse(serviceAccountJson)
  await sendFcmNotification(profile.fcm_token, title, body, trip_id, event_type, serviceAccount)

  return new Response(JSON.stringify({ success: true }), { status: 200 })
})
