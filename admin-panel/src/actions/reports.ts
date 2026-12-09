'use server'

import { createClient } from '@/lib/supabase/admin'
import { revalidatePath } from 'next/cache'

export async function updateReportStatus(
  reportId: string,
  status: string,
  adminNotes: string
): Promise<{ success: boolean; error?: string }> {
  try {
    const supabase = createClient()
    const { error } = await supabase
      .from('reports')
      .update({ status, admin_notes: adminNotes, updated_at: new Date().toISOString() })
      .eq('id', reportId)

    if (error) throw error
    revalidatePath('/dashboard/reports')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al actualizar reporte' }
  }
}
