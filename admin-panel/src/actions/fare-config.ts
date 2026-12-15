'use server'
import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin, logAdminAudit } from '@/lib/supabase/require-admin'

export async function updateFareConfig(
  vehicleType: 'taxi' | 'moto',
  config: { base_fare: number; per_km: number; per_minute: number; minimum_fare: number }
): Promise<{ error?: string }> {
  try {
    const adminId = await requireAdmin()
    const admin = createAdminClient()
    const { error } = await admin
      .from('fare_config')
      .update({ ...config, updated_by: adminId, updated_at: new Date().toISOString() })
      .eq('vehicle_type', vehicleType)
    if (error) return { error: error.message }
    await logAdminAudit(adminId, 'update_fare_config', 'fare_config', vehicleType, config)
    return {}
  } catch (e) {
    return { error: (e as Error).message }
  }
}
