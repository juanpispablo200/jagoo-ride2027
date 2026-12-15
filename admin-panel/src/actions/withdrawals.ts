'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin, logAdminAudit } from '@/lib/supabase/require-admin'
import { revalidatePath } from 'next/cache'
import type { WithdrawalRequest } from '@/types/database.types'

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
    // Degrada de forma segura si FCM no está configurado
  }
}

export async function listAdminWithdrawals(statusFilter?: string): Promise<{
  success: boolean
  withdrawals: WithdrawalRequest[]
  pendingCount: number
  error?: string
}> {
  try {
    await requireAdmin()
    const admin = createAdminClient()

    let query = admin
      .from('withdrawal_requests')
      .select('*, profiles!withdrawal_requests_driver_id_fkey(id, full_name, phone)')
      .order('created_at', { ascending: false })
      .limit(100)

    if (statusFilter && statusFilter !== 'todos') {
      query = query.eq('status', statusFilter)
    }

    const [{ data, error }, { count: pendingCount }] = await Promise.all([
      query,
      admin
        .from('withdrawal_requests')
        .select('id', { count: 'exact', head: true })
        .eq('status', 'pending'),
    ])

    if (error) throw error

    const rows = (data as WithdrawalRequest[]) ?? []
    const signedMap = await signReceiptUrls(rows.map((r) => r.receipt_url))

    const withdrawals = rows.map((r) => ({
      ...r,
      receipt_signed_url: r.receipt_url
        ? r.receipt_url.startsWith('http')
          ? r.receipt_url
          : signedMap.get(r.receipt_url) ?? null
        : null,
    }))

    return { success: true, withdrawals, pendingCount: pendingCount ?? 0 }
  } catch (err: unknown) {
    return {
      success: false,
      withdrawals: [],
      pendingCount: 0,
      error: err instanceof Error ? err.message : 'Error al cargar retiros',
    }
  }
}

export async function markWithdrawalPaid(
  formData: FormData
): Promise<{ success: boolean; error?: string }> {
  try {
    const adminId = await requireAdmin()
    const requestId = String(formData.get('requestId') ?? '').trim()
    const file = formData.get('receipt') as File | null

    if (!requestId) return { success: false, error: 'Solicitud inválida' }
    if (!file || file.size === 0) {
      return { success: false, error: 'Debes subir el comprobante de transferencia' }
    }

    const admin = createAdminClient()
    const ext = file.name.split('.').pop()?.toLowerCase() || 'jpg'
    const storagePath = `admin-payouts/${requestId}_${Date.now()}.${ext}`
    const buffer = Buffer.from(await file.arrayBuffer())

    const { error: uploadErr } = await admin.storage
      .from('receipts')
      .upload(storagePath, buffer, {
        contentType: file.type || 'image/jpeg',
        upsert: true,
      })

    if (uploadErr) throw uploadErr

    const { data, error } = await admin.rpc('mark_withdrawal_paid', {
      p_request_id: requestId,
      p_receipt_url: storagePath,
      p_admin_id: adminId,
    })

    if (error) throw error

    const res = data as { driver_id?: string; amount?: number } | null
    await logAdminAudit(adminId, 'mark_withdrawal_paid', 'withdrawal_requests', requestId, {
      driver_id: res?.driver_id ?? null,
      amount: res?.amount ?? null,
      receipt_url: storagePath,
    })

    if (res?.driver_id) {
      await sendWalletPush(
        res.driver_id,
        'Retiro pagado',
        `Tu retiro de $${Number(res.amount ?? 0).toFixed(2)} fue transferido a tu cuenta bancaria.`,
        'withdrawal_paid',
        { request_id: requestId }
      )
    }

    revalidatePath('/dashboard/withdrawals')
    revalidatePath('/dashboard/reports')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al marcar retiro como pagado' }
  }
}

export async function rejectWithdrawal(
  requestId: string,
  reason: string
): Promise<{ success: boolean; error?: string }> {
  try {
    const adminId = await requireAdmin()
    const cleanReason = reason.trim()
    if (!cleanReason) {
      return { success: false, error: 'Debes ingresar el motivo del rechazo' }
    }

    const admin = createAdminClient()
    const { data, error } = await admin.rpc('reject_withdrawal', {
      p_request_id: requestId,
      p_reason: cleanReason,
      p_admin_id: adminId,
    })

    if (error) throw error

    const res = data as { driver_id?: string; amount?: number } | null
    await logAdminAudit(adminId, 'reject_withdrawal', 'withdrawal_requests', requestId, {
      driver_id: res?.driver_id ?? null,
      amount: res?.amount ?? null,
      reason: cleanReason,
    })

    if (res?.driver_id) {
      await sendWalletPush(
        res.driver_id,
        'Retiro rechazado',
        `Tu retiro de $${Number(res.amount ?? 0).toFixed(2)} fue rechazado y devuelto a tu saldo. Motivo: ${cleanReason}`,
        'withdrawal_rejected',
        { request_id: requestId, reason: cleanReason }
      )
    }

    revalidatePath('/dashboard/withdrawals')
    revalidatePath('/dashboard/users')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al rechazar retiro' }
  }
}
