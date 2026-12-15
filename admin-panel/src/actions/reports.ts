'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin, logAdminAudit } from '@/lib/supabase/require-admin'
import { revalidatePath } from 'next/cache'

// Valores permitidos del enum report_status en Postgres
const REPORT_STATUSES = ['open', 'in_review', 'resolved', 'dismissed'] as const
type ReportStatus = (typeof REPORT_STATUSES)[number]

function isReportStatus(value: string): value is ReportStatus {
  return (REPORT_STATUSES as readonly string[]).includes(value)
}

export async function updateReportStatus(
  reportId: string,
  status: string,
  adminNotes: string
): Promise<{ success: boolean; error?: string }> {
  try {
    const adminId = await requireAdmin()
    if (!isReportStatus(status)) {
      return { success: false, error: `Estado de reporte inválido: ${status}` }
    }
    const supabase = createAdminClient()
    const { error } = await supabase
      .from('reports')
      .update({
        status,
        admin_notes: adminNotes,
        resolved_by: status === 'resolved' || status === 'dismissed' ? adminId : null,
        resolved_at: status === 'resolved' || status === 'dismissed' ? new Date().toISOString() : null,
        updated_at: new Date().toISOString(),
      })
      .eq('id', reportId)

    if (error) throw error
    await logAdminAudit(adminId, 'update_report_status', 'reports', reportId, { status, admin_notes: adminNotes })
    revalidatePath('/dashboard/reports')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al actualizar reporte' }
  }
}
