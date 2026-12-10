'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { createClient as createServerClient } from '@/lib/supabase/server'
import { revalidatePath } from 'next/cache'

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

export async function approveTopUp(
  requestId: string
): Promise<{ success: boolean; error?: string }> {
  try {
    await requireAdmin()
    const supabase = createAdminClient()
    // RPC atómico: valida rol, estado pending, y deriva usuario/monto de la fila
    const { error } = await supabase.rpc('approve_top_up_request', {
      p_request_id: requestId,
    })

    if (error) throw error
    revalidatePath('/dashboard/top-ups')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al aprobar recarga' }
  }
}

export async function rejectTopUp(
  requestId: string,
  adminNotes: string
): Promise<{ success: boolean; error?: string }> {
  try {
    await requireAdmin()
    const supabase = createAdminClient()
    const { error } = await supabase
      .from('top_up_requests')
      .update({ status: 'rejected', admin_notes: adminNotes, updated_at: new Date().toISOString() })
      .eq('id', requestId)

    if (error) throw error
    revalidatePath('/dashboard/top-ups')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al rechazar recarga' }
  }
}
