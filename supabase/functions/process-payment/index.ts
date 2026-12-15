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
    .select('status, pin_verified, payment_method, final_fare, calculated_fare, passenger_id, driver_id')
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
  const { error: updateError } = await supabase
    .from('trips')
    .update({
      status: 'completed',
      final_fare: fare,
      completed_at: new Date().toISOString(),
    })
    .eq('id', trip_id)

  if (updateError) {
    console.error(`[process-payment] Error actualizando viaje trip=${trip_id}:`, updateError)
    return jsonResponse({ success: false, code: 'TRIP_UPDATE_ERROR', error: updateError.message }, 500)
  }

  console.log(`[process-payment] OK trip=${trip_id} method=${trip.payment_method} fare=${fare}`)
  return jsonResponse({ success: true, trip_id, fare, payment_method: trip.payment_method }, 200)
})
