import { serve } from 'https://deno.land/std@0.168.0/http/server.ts'

serve(async (req: Request) => {
  // TODO Fase D: Llamar a process_trip_payment() SQL con service_role key
  // para debitar pasajero y acreditar conductor
  return new Response(JSON.stringify({ ok: true }), {
    headers: { 'Content-Type': 'application/json' },
  })
})
