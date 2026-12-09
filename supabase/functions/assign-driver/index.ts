import { serve } from 'https://deno.land/std@0.168.0/http/server.ts'

serve(async (req: Request) => {
  // TODO Fase C: Encontrar conductor más cercano usando find_nearby_drivers(),
  // enviar notificación FCM y manejar fallback secuencial
  return new Response(JSON.stringify({ ok: true }), {
    headers: { 'Content-Type': 'application/json' },
  })
})
