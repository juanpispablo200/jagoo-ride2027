'use server'
import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { createClient as createServerClient } from '@/lib/supabase/server'

export async function updateFareConfig(
  vehicleType: 'taxi' | 'moto',
  config: { base_fare: number; per_km: number; per_minute: number; minimum_fare: number }
): Promise<{ error?: string }> {
  try {
    const supabase = await createServerClient()
    const { data: { user } } = await supabase.auth.getUser()
    if (!user) return { error: 'No autenticado' }
    const { data: profile } = await supabase
      .from('profiles')
      .select('role')
      .eq('id', user.id)
      .single()
    if (profile?.role !== 'admin') return { error: 'Sin permisos de administrador' }

    const admin = createAdminClient()
    const { error } = await admin
      .from('fare_config')
      .update({ ...config, updated_at: new Date().toISOString() })
      .eq('vehicle_type', vehicleType)
    if (error) return { error: error.message }
    return {}
  } catch (e) {
    return { error: (e as Error).message }
  }
}
