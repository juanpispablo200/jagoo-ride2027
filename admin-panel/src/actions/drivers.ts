'use server'
import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { createClient as createServerClient } from '@/lib/supabase/server'

async function requireAdmin(): Promise<string> {
  const supabase = await createServerClient()
  const { data: { user } } = await supabase.auth.getUser()
  if (!user) throw new Error('No autenticado')
  const { data: profile } = await supabase
    .from('profiles')
    .select('role')
    .eq('id', user.id)
    .single()
  if (profile?.role !== 'admin') throw new Error('Sin permisos de administrador')
  return user.id
}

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
        reviewed_by: adminId,
        reviewed_at: new Date().toISOString(),
        rejection_reason: note ?? null,
      })
      .eq('id', driverId)
    if (error) return { error: error.message }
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
    const admin = createAdminClient()
    const { data, error } = await admin.storage
      .from('documents')
      .createSignedUrl(storagePath, 3600)
    if (error) return { error: error.message }
    return { url: data.signedUrl }
  } catch (e) {
    return { error: (e as Error).message }
  }
}
