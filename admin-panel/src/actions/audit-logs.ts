'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin } from '@/lib/supabase/require-admin'
import type { AuditLog } from '@/types/database.types'

export async function listAuditLogs(limit = 100): Promise<{
  success: boolean
  logs: AuditLog[]
  error?: string
}> {
  try {
    await requireAdmin()
    const admin = createAdminClient()
    const { data, error } = await admin
      .from('audit_logs')
      .select('*, profiles(full_name)')
      .order('created_at', { ascending: false })
      .limit(limit)

    if (error) {
      return { success: false, logs: [], error: error.message }
    }
    return { success: true, logs: (data ?? []) as AuditLog[] }
  } catch (err: unknown) {
    return {
      success: false,
      logs: [],
      error: err instanceof Error ? err.message : 'Error al cargar auditoría',
    }
  }
}
