'use server'

import { createClient } from '@/lib/supabase/admin'
import { revalidatePath } from 'next/cache'

export async function deactivateUser(userId: string): Promise<{ success: boolean; error?: string }> {
  try {
    const supabase = createClient()
    const { error } = await supabase
      .from('profiles')
      .update({ is_active: false })
      .eq('id', userId)

    if (error) throw error
    revalidatePath('/dashboard/users')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al desactivar usuario' }
  }
}

export async function activateUser(userId: string): Promise<{ success: boolean; error?: string }> {
  try {
    const supabase = createClient()
    const { error } = await supabase
      .from('profiles')
      .update({ is_active: true })
      .eq('id', userId)

    if (error) throw error
    revalidatePath('/dashboard/users')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al activar usuario' }
  }
}
