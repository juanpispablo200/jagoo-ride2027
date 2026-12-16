import { serve } from 'https://deno.land/std@0.168.0/http/server.ts'
import { createClient } from 'https://esm.sh/@supabase/supabase-js@2'

const SUPABASE_URL = Deno.env.get('SUPABASE_URL')!
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!

const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

const corsHeaders = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
}

function jsonResponse(body: Record<string, unknown>, status: number) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, 'Content-Type': 'application/json' },
  })
}

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

async function sendTripReceiptEmail(params: {
  supabase: ReturnType<typeof createClient>
  tripId: string
  passengerId: string
  driverId: string
  vehicleType: string
  originAddress: string
  destinationAddress: string
  distanceKm: number | null
  durationMin: number | null
  paymentMethod: string
  fare: number
  completedAtIso: string
}): Promise<boolean> {
  const resendApiKey = Deno.env.get('RESEND_API_KEY')?.trim()
  if (!resendApiKey) {
    console.log('[process-payment] RESEND_API_KEY no configurada; se omite envío de recibo por correo')
    return false
  }

  try {
    const [{ data: authUser }, { data: passengerProfile }, { data: driverRow }] = await Promise.all([
      params.supabase.auth.admin.getUserById(params.passengerId),
      params.supabase.from('profiles').select('full_name').eq('id', params.passengerId).single(),
      params.supabase
        .from('drivers')
        .select('license_plate, vehicle_model, vehicle_color, profile_id')
        .eq('id', params.driverId)
        .single(),
    ])

    const recipientEmail = authUser?.user?.email
    if (!recipientEmail) return false

    let driverName = 'Conductor Jagoo Ride'
    if (driverRow?.profile_id) {
      const { data: driverProfile } = await params.supabase
        .from('profiles')
        .select('full_name')
        .eq('id', driverRow.profile_id)
        .single()
      if (driverProfile?.full_name) driverName = driverProfile.full_name
    }

    const passengerName = passengerProfile?.full_name || 'Pasajero'
    const receiptNo = `JG-${params.tripId.slice(0, 8).toUpperCase()}`
    const vehicleLabel = params.vehicleType === 'moto' ? 'Jagoo Moto' : 'Jagoo Taxi'
    const paymentLabel = params.paymentMethod === 'cash' ? 'Efectivo' : 'Saldo Jagoo Ride'
    const plate = driverRow?.license_plate || '—'
    const dateEc = new Date(params.completedAtIso).toLocaleString('es-EC', {
      timeZone: 'America/Guayaquil',
      day: '2-digit',
      month: 'long',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    })
    const distText = params.distanceKm != null ? `${Number(params.distanceKm).toFixed(1)} km` : '—'
    const durText = params.durationMin != null ? `${Math.max(1, Math.round(Number(params.durationMin)))} min` : '—'

    const html = `
<!DOCTYPE html>
<html lang="es">
<body style="margin:0;padding:24px;background:#F3F7F5;font-family:Arial,Helvetica,sans-serif;color:#141E17;">
  <table width="100%" cellpadding="0" cellspacing="0" style="max-width:560px;margin:0 auto;background:#FFFFFF;border-radius:16px;overflow:hidden;border:1px solid #E2EAE5;">
    <tr>
      <td style="background:#0B5D2E;padding:24px 28px;border-bottom:4px solid #FFD600;">
        <div style="font-size:20px;font-weight:800;color:#FFFFFF;letter-spacing:0.3px;">JAGOO RIDE</div>
        <div style="font-size:13px;color:#D8F3E3;margin-top:4px;">Comprobante de viaje · ${escapeHtml(receiptNo)}</div>
      </td>
    </tr>
    <tr>
      <td style="padding:24px 28px;">
        <p style="margin:0 0 6px;font-size:15px;">Hola <strong>${escapeHtml(passengerName)}</strong>,</p>
        <p style="margin:0 0 18px;font-size:13px;color:#5A6B60;">Gracias por viajar con Jagoo Ride. Aquí tienes el resumen de tu trayecto del ${escapeHtml(dateEc)}.</p>

        <div style="background:#EDF6F1;border-radius:12px;padding:16px 20px;margin-bottom:18px;text-align:center;">
          <div style="font-size:12px;color:#0B5D2E;font-weight:700;text-transform:uppercase;">Total pagado</div>
          <div style="font-size:30px;font-weight:800;color:#0B5D2E;margin-top:4px;">$${params.fare.toFixed(2)} USD</div>
          <div style="font-size:12px;color:#5A6B60;margin-top:4px;">Método: ${escapeHtml(paymentLabel)} · ${escapeHtml(vehicleLabel)}</div>
        </div>

        <table width="100%" cellpadding="6" cellspacing="0" style="font-size:13px;border-collapse:collapse;">
          <tr>
            <td style="color:#5A6B60;border-bottom:1px solid #EEF2EF;">Origen</td>
            <td style="text-align:right;font-weight:600;border-bottom:1px solid #EEF2EF;">${escapeHtml(params.originAddress || 'Punto de recogida')}</td>
          </tr>
          <tr>
            <td style="color:#5A6B60;border-bottom:1px solid #EEF2EF;">Destino</td>
            <td style="text-align:right;font-weight:600;border-bottom:1px solid #EEF2EF;">${escapeHtml(params.destinationAddress || 'Destino')}</td>
          </tr>
          <tr>
            <td style="color:#5A6B60;border-bottom:1px solid #EEF2EF;">Conductor</td>
            <td style="text-align:right;font-weight:600;border-bottom:1px solid #EEF2EF;">${escapeHtml(driverName)}</td>
          </tr>
          <tr>
            <td style="color:#5A6B60;border-bottom:1px solid #EEF2EF;">Placa</td>
            <td style="text-align:right;font-weight:600;border-bottom:1px solid #EEF2EF;">${escapeHtml(plate)}</td>
          </tr>
          <tr>
            <td style="color:#5A6B60;">Distancia / Duración</td>
            <td style="text-align:right;font-weight:600;">${escapeHtml(distText)} · ${escapeHtml(durText)}</td>
          </tr>
        </table>

        <p style="margin:20px 0 0;font-size:11px;color:#7B8C82;text-align:center;">
          Este comprobante informativo fue generado automáticamente por Jagoo Ride Ecuador.
        </p>
      </td>
    </tr>
  </table>
</body>
</html>`

    const fromEmail = Deno.env.get('RECEIPT_FROM_EMAIL')?.trim() || 'Jagoo Ride <onboarding@resend.dev>'
    const resp = await fetch('https://api.resend.com/emails', {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${resendApiKey}`,
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        from: fromEmail,
        to: [recipientEmail],
        subject: `Tu comprobante Jagoo Ride (${receiptNo}) · $${params.fare.toFixed(2)}`,
        html,
      }),
    })

    if (!resp.ok) {
      console.warn('[process-payment] Resend error:', resp.status, await resp.text())
      return false
    }
    return true
  } catch (err) {
    console.warn('[process-payment] Error enviando recibo:', err)
    return false
  }
}

serve(async (req) => {
  if (req.method === 'OPTIONS') {
    return new Response('ok', { headers: corsHeaders })
  }

  if (req.method !== 'POST') {
    return jsonResponse({ success: false, code: 'METHOD_NOT_ALLOWED', error: 'Método no permitido' }, 405)
  }

  const token = (req.headers.get('Authorization') ?? '').replace(/^Bearer\s+/i, '').trim()
  if (!token) {
    return jsonResponse({ success: false, code: 'UNAUTHORIZED', error: 'No autorizado' }, 401)
  }

  let trip_id: string | undefined
  try {
    const payload = await req.json()
    trip_id = payload?.trip_id
  } catch {
    return jsonResponse({ success: false, code: 'INVALID_JSON', error: 'Body JSON inválido' }, 400)
  }

  if (!trip_id || !UUID_REGEX.test(trip_id)) {
    return jsonResponse({ success: false, code: 'INVALID_TRIP_ID', error: 'trip_id UUID válido requerido' }, 400)
  }

  const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY)

  const { data: trip, error: tripError } = await supabase
    .from('trips')
    .select('status, pin_verified, payment_method, final_fare, calculated_fare, passenger_id, driver_id, vehicle_type, origin_address, destination_address, estimated_distance_km, estimated_duration_min')
    .eq('id', trip_id)
    .single()

  if (tripError || !trip) {
    return jsonResponse({ success: false, code: 'TRIP_NOT_FOUND', error: 'Viaje no encontrado' }, 404)
  }

  if (token !== SUPABASE_SERVICE_ROLE_KEY) {
    const { data: { user }, error: authErr } = await supabase.auth.getUser(token)
    if (authErr || !user) {
      return jsonResponse({ success: false, code: 'UNAUTHORIZED', error: 'Sesión inválida' }, 401)
    }
    const { data: driverRow } = await supabase
      .from('drivers')
      .select('id')
      .eq('profile_id', user.id)
      .single()
    const isAssignedDriver = Boolean(driverRow && driverRow.id === trip.driver_id)
    const isPassenger = trip.passenger_id === user.id
    if (!isAssignedDriver && !isPassenger) {
      return jsonResponse({ success: false, code: 'FORBIDDEN', error: 'Sin permisos para cobrar este viaje' }, 403)
    }
  }

  if (!trip.driver_id) {
    return jsonResponse({ success: false, code: 'NO_DRIVER', error: 'El viaje no tiene conductor asignado' }, 409)
  }

  // Idempotencia: si ya está completado o ya existe transacción de ganancia para este viaje, no cobrar dos veces
  const { data: existingTx } = await supabase
    .from('wallet_transactions')
    .select('id')
    .eq('trip_id', trip_id)
    .eq('type', 'trip_earning')
    .limit(1)

  if (trip.status === 'completed' || (existingTx && existingTx.length > 0)) {
    console.log(`[process-payment] trip=${trip_id} ya procesado (idempotente)`)
    return jsonResponse({ success: true, already_processed: true }, 200)
  }

  if (trip.status !== 'in_progress' || trip.pin_verified !== true) {
    return jsonResponse(
      {
        success: false,
        code: 'TRIP_NOT_IN_PROGRESS_OR_PIN_UNVERIFIED',
        error: 'El viaje debe estar en curso y con el PIN verificado para liquidar el pago',
      },
      409
    )
  }

  const fare = Number(trip.final_fare ?? trip.calculated_fare ?? 0)
  if (!Number.isFinite(fare) || fare <= 0) {
    return jsonResponse({ success: false, code: 'INVALID_FARE', error: 'La tarifa del viaje debe ser mayor a $0.00' }, 400)
  }

  // Llamar a la función SQL process_trip_payment (firma: p_trip_id, p_method, p_amount)
  const { data: paymentResult, error: paymentError } = await supabase.rpc('process_trip_payment', {
    p_trip_id: trip_id,
    p_method: trip.payment_method,
    p_amount: fare,
  })

  if (paymentError) {
    console.error(`[process-payment] RPC error trip=${trip_id}:`, paymentError)
    return jsonResponse({ success: false, code: 'PAYMENT_RPC_ERROR', error: paymentError.message }, 500)
  }

  if (paymentResult && paymentResult.success === false) {
    console.warn(`[process-payment] Pago rechazado trip=${trip_id}:`, paymentResult)
    return jsonResponse(
      { success: false, code: paymentResult.error ?? 'PAYMENT_REJECTED', error: 'No se pudo procesar el pago' },
      409
    )
  }

  // Actualizar estado, tarifa final y timestamp del viaje
  const completedAt = new Date().toISOString()
  const { error: updateError } = await supabase
    .from('trips')
    .update({
      status: 'completed',
      final_fare: fare,
      completed_at: completedAt,
    })
    .eq('id', trip_id)

  if (updateError) {
    console.error(`[process-payment] Error actualizando viaje trip=${trip_id}:`, updateError)
    return jsonResponse({ success: false, code: 'TRIP_UPDATE_ERROR', error: updateError.message }, 500)
  }

  // Enviar comprobante/recibo automático por correo vía Resend (no bloquea el cobro si falla o falta API key)
  const receiptSent = await sendTripReceiptEmail({
    supabase,
    tripId: trip_id,
    passengerId: trip.passenger_id,
    driverId: trip.driver_id,
    vehicleType: trip.vehicle_type ?? 'taxi',
    originAddress: trip.origin_address ?? '',
    destinationAddress: trip.destination_address ?? '',
    distanceKm: trip.estimated_distance_km ?? null,
    durationMin: trip.estimated_duration_min ?? null,
    paymentMethod: trip.payment_method,
    fare,
    completedAtIso: completedAt,
  })

  console.log(`[process-payment] OK trip=${trip_id} method=${trip.payment_method} fare=${fare} receipt_sent=${receiptSent}`)
  return jsonResponse({ success: true, trip_id, fare, payment_method: trip.payment_method, receipt_sent: receiptSent }, 200)
})
