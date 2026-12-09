import { serve } from 'https://deno.land/std@0.168.0/http/server.ts'
import { createClient } from 'https://esm.sh/@supabase/supabase-js@2'

const SUPABASE_URL = Deno.env.get('SUPABASE_URL')!
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!

serve(async (req) => {
  if (req.method !== 'POST') {
    return new Response(JSON.stringify({ success: false, error: 'Método no permitido' }), { status: 405 })
  }

  const { trip_id } = await req.json()
  if (!trip_id) {
    return new Response(JSON.stringify({ success: false, error: 'trip_id requerido' }), { status: 400 })
  }

  const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY)

  // Obtener datos del viaje
  const { data: trip, error: tripError } = await supabase
    .from('trips')
    .select('payment_method, final_fare, calculated_fare, passenger_id, driver_id')
    .eq('id', trip_id)
    .single()

  if (tripError || !trip) {
    return new Response(JSON.stringify({ success: false, error: 'Viaje no encontrado' }), { status: 404 })
  }

  const fare = trip.final_fare ?? trip.calculated_fare ?? 0

  // Llamar a la función SQL de pago
  const { error: paymentError } = await supabase.rpc('process_trip_payment', {
    p_trip_id: trip_id,
    p_payment_method: trip.payment_method,
    p_amount: fare,
  })

  if (paymentError) {
    console.error('Error procesando pago:', paymentError)
    return new Response(JSON.stringify({ success: false, error: paymentError.message }), { status: 500 })
  }

  // Actualizar estado y timestamp del viaje
  const { error: updateError } = await supabase
    .from('trips')
    .update({ status: 'completed', completed_at: new Date().toISOString() })
    .eq('id', trip_id)

  if (updateError) {
    return new Response(JSON.stringify({ success: false, error: updateError.message }), { status: 500 })
  }

  return new Response(JSON.stringify({ success: true }), { status: 200 })
})
