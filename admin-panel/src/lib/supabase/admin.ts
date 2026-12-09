import { createClient as createSupabaseClient } from '@supabase/supabase-js'

/**
 * Cliente con service_role key — SOLO para Server Actions y rutas de API.
 * NUNCA importar desde componentes cliente.
 */
export function createClient() {
  return createSupabaseClient(
    process.env.NEXT_PUBLIC_SUPABASE_URL!,
    process.env.SUPABASE_SERVICE_ROLE_KEY!,
    {
      auth: {
        autoRefreshToken: false,
        persistSession: false,
      },
    }
  )
}
