'use server'
import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin, logAdminAudit } from '@/lib/supabase/require-admin'
import type { VehicleCategory } from '@/types/database.types'

export async function approveDriver(
  driverId: string,
  note?: string
): Promise<{ error?: string }> {
  try {
    const adminId = await requireAdmin()
    const admin = createAdminClient()
    const { error } = await admin
      .from('drivers')
      .update({
        status: 'approved',
        reviewed_by: adminId,
        reviewed_at: new Date().toISOString(),
        rejection_reason: note ?? null,
      })
      .eq('id', driverId)
    if (error) return { error: error.message }
    await logAdminAudit(adminId, 'approve_driver', 'drivers', driverId, { note: note ?? null })
    return {}
  } catch (e) {
    return { error: (e as Error).message }
  }
}

export async function blockDriver(
  driverId: string,
  note?: string
): Promise<{ error?: string }> {
  try {
    const adminId = await requireAdmin()
    const admin = createAdminClient()
    const { error } = await admin
      .from('drivers')
      .update({
        status: 'blocked',
        is_online: false,
        reviewed_by: adminId,
        reviewed_at: new Date().toISOString(),
        rejection_reason: note ?? 'Bloqueado desde el panel administrativo',
      })
      .eq('id', driverId)
    if (error) return { error: error.message }
    await logAdminAudit(adminId, 'block_driver', 'drivers', driverId, { reason: note ?? null })
    return {}
  } catch (e) {
    return { error: (e as Error).message }
  }
}

export async function updateDriverCategory(
  driverId: string,
  category: VehicleCategory
): Promise<{ error?: string }> {
  try {
    const adminId = await requireAdmin()
    const admin = createAdminClient()
    const { error } = await admin
      .from('drivers')
      .update({ vehicle_category: category })
      .eq('id', driverId)
    if (error) return { error: error.message }
    await logAdminAudit(adminId, 'update_driver_category', 'drivers', driverId, {
      vehicle_category: category,
    })
    return {}
  } catch (e) {
    return { error: (e as Error).message }
  }
}

export async function getSignedDocumentUrl(
  storagePath: string
): Promise<{ url?: string; error?: string }> {
  try {
    await requireAdmin()
    if (!storagePath) return { error: 'Ruta de documento vacía' }
    if (storagePath.startsWith('http://') || storagePath.startsWith('https://')) {
      return { url: storagePath }
    }
    const admin = createAdminClient()
    const { data, error } = await admin.storage
      .from('driver-documents')
      .createSignedUrl(storagePath, 3600)
    if (error) return { error: error.message }
    return { url: data.signedUrl }
  } catch (e) {
    return { error: (e as Error).message }
  }
}
