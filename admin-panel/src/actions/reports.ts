'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { createClient as createServerClient } from '@/lib/supabase/server'
import { revalidatePath } from 'next/cache'

// Valores permitidos del enum report_status en Postgres
const REPORT_STATUSES = ['open', 'in_review', 'resolved', 'dismissed'] as const
type ReportStatus = (typeof REPORT_STATUSES)[number]

function isReportStatus(value: string): value is ReportStatus {
  return (REPORT_STATUSES as readonly string[]).includes(value)
}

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

export async function updateReportStatus(
  reportId: string,
  status: string,
  adminNotes: string
): Promise<{ success: boolean; error?: string }> {
  try {
    await requireAdmin()
    if (!isReportStatus(status)) {
      return { success: false, error: `Estado de reporte inválido: ${status}` }
    }
    const supabase = createAdminClient()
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
