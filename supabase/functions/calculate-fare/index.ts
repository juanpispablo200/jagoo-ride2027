import { serve } from 'https://deno.land/std@0.168.0/http/server.ts'

serve(async (req: Request) => {
  // TODO Fase B: Llamar a la función SQL calculate_fare() con vehicle_type,
  // distance_km y duration_min del body del request
  return new Response(JSON.stringify({ ok: true }), {
    headers: { 'Content-Type': 'application/json' },
  })
})
