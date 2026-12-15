'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin, logAdminAudit } from '@/lib/supabase/require-admin'
import { revalidatePath } from 'next/cache'
import type { TopUpRequest } from '@/types/database.types'

async function signReceiptUrls(paths: (string | null)[]): Promise<Map<string, string>> {
  const map = new Map<string, string>()
  const cleanPaths = paths.filter((p): p is string => Boolean(p && !p.startsWith('http')))
  if (cleanPaths.length === 0) return map

  const admin = createAdminClient()
  const { data } = await admin.storage.from('receipts').createSignedUrls(cleanPaths, 3600)
  for (const item of data ?? []) {
    if (item.path && item.signedUrl) {
      map.set(item.path, item.signedUrl)
    }
  }
  return map
}

async function sendWalletPush(userId: string, title: string, body: string, type: string, data: Record<string, unknown>) {
  try {
    const admin = createAdminClient()
    await admin.functions.invoke('send-fcm-notification', {
      body: { user_id: userId, title, body, type, data },
    })
  } catch {
    // No bloquear la operación si FCM no está configurado
  }
}

export async function listAdminTopUps(statusFilter?: string): Promise<{
  success: boolean
  topUps: TopUpRequest[]
  pendingCount: number
  error?: string
}> {
  try {
    await requireAdmin()
    const admin = createAdminClient()

    let query = admin
      .from('top_up_requests')
      .select('*, profiles!top_up_requests_user_id_fkey(id, full_name, phone)')
      .order('created_at', { ascending: false })
      .limit(100)

    if (statusFilter && statusFilter !== 'todos') {
      query = query.eq('status', statusFilter)
    }

    const [{ data, error }, { count: pendingCount }] = await Promise.all([
      query,
      admin
        .from('top_up_requests')
        .select('id', { count: 'exact', head: true })
        .eq('status', 'pending'),
    ])

    if (error) throw error

    const rows = (data as TopUpRequest[]) ?? []
    const signedMap = await signReceiptUrls(rows.map((r) => r.receipt_url))

    const topUps = rows.map((r) => ({
      ...r,
      receipt_signed_url: r.receipt_url
        ? r.receipt_url.startsWith('http')
          ? r.receipt_url
          : signedMap.get(r.receipt_url) ?? null
        : null,
    }))

    return { success: true, topUps, pendingCount: pendingCount ?? 0 }
  } catch (err: unknown) {
    return {
      success: false,
      topUps: [],
      pendingCount: 0,
      error: err instanceof Error ? err.message : 'Error al cargar recargas',
    }
  }
}

export async function approveTopUp(
  requestId: string
): Promise<{ success: boolean; error?: string }> {
  try {
    const adminId = await requireAdmin()
    const admin = createAdminClient()

    const { data, error } = await admin.rpc('approve_recharge', {
      p_request_id: requestId,
      p_admin_id: adminId,
    })

    if (error) throw error

    const res = data as { user_id?: string; amount?: number; balance_after?: number } | null
    await logAdminAudit(adminId, 'approve_top_up', 'top_up_requests', requestId, {
      user_id: res?.user_id ?? null,
      amount: res?.amount ?? null,
    })

    if (res?.user_id) {
      await sendWalletPush(
        res.user_id,
        'Recarga aprobada',
        `Tu recarga de $${Number(res.amount ?? 0).toFixed(2)} fue acreditada a tu billetera.`,
        'recharge_approved',
        { request_id: requestId }
      )
    }

    revalidatePath('/dashboard/top-ups')
    revalidatePath('/dashboard/users')
    revalidatePath('/dashboard/reports')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al aprobar recarga' }
  }
}

export async function rejectTopUp(
  requestId: string,
  reason: string
): Promise<{ success: boolean; error?: string }> {
  try {
    const adminId = await requireAdmin()
    const cleanReason = reason.trim()
    if (!cleanReason) {
      return { success: false, error: 'Debes indicar un motivo de rechazo' }
    }

    const admin = createAdminClient()
    const { data, error } = await admin.rpc('reject_recharge', {
      p_request_id: requestId,
      p_reason: cleanReason,
      p_admin_id: adminId,
    })

    if (error) throw error

    const res = data as { user_id?: string; amount?: number } | null
    await logAdminAudit(adminId, 'reject_top_up', 'top_up_requests', requestId, {
      user_id: res?.user_id ?? null,
      amount: res?.amount ?? null,
      reason: cleanReason,
    })

    if (res?.user_id) {
      await sendWalletPush(
        res.user_id,
        'Recarga rechazada',
        `Tu recarga de $${Number(res.amount ?? 0).toFixed(2)} fue rechazada: ${cleanReason}`,
        'recharge_rejected',
        { request_id: requestId, reason: cleanReason }
      )
    }

    revalidatePath('/dashboard/top-ups')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al rechazar recarga' }
  }
}
