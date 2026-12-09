'use server'

import { createClient } from '@/lib/supabase/admin'
import { revalidatePath } from 'next/cache'

export async function approveTopUp(
  requestId: string,
  userId: string,
  amount: number
): Promise<{ success: boolean; error?: string }> {
  try {
    const supabase = createClient()
    // Call the atomic RPC function that updates wallet + creates transaction + marks approved
    const { error } = await supabase.rpc('approve_top_up_request', {
      p_request_id: requestId,
      p_user_id: userId,
      p_amount: amount,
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
    const supabase = createClient()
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
