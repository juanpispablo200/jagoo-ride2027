'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin } from '@/lib/supabase/require-admin'

export interface WalletReportSummary {
  totalRecharged: number
  rechargesCount: number
  totalWithdrawn: number
  withdrawalsCount: number
  totalWalletBalance: number
  walletsCount: number
}

export async function getWalletReportSummary(params: {
  from?: string
  to?: string
}): Promise<{ success: boolean; summary?: WalletReportSummary; error?: string }> {
  try {
    await requireAdmin()
    const admin = createAdminClient()

    let rechargesQuery = admin
      .from('top_up_requests')
      .select('amount')
      .eq('status', 'approved')

    let withdrawalsQuery = admin
      .from('withdrawal_requests')
      .select('amount')
      .eq('status', 'paid')

    if (params.from) {
      rechargesQuery = rechargesQuery.gte('reviewed_at', params.from)
      withdrawalsQuery = withdrawalsQuery.gte('reviewed_at', params.from)
    }
    if (params.to) {
      rechargesQuery = rechargesQuery.lte('reviewed_at', params.to)
      withdrawalsQuery = withdrawalsQuery.lte('reviewed_at', params.to)
    }

    const [{ data: recRows, error: recErr }, { data: withRows, error: withErr }, { data: walletRows, error: walErr }] =
      await Promise.all([
        rechargesQuery,
        withdrawalsQuery,
        admin.from('wallets').select('balance'),
      ])

    if (recErr) throw recErr
    if (withErr) throw withErr
    if (walErr) throw walErr

    const totalRecharged = (recRows ?? []).reduce((acc, r) => acc + Number(r.amount ?? 0), 0)
    const totalWithdrawn = (withRows ?? []).reduce((acc, r) => acc + Number(r.amount ?? 0), 0)
    const totalWalletBalance = (walletRows ?? []).reduce((acc, r) => acc + Number(r.balance ?? 0), 0)

    return {
      success: true,
      summary: {
        totalRecharged,
        rechargesCount: recRows?.length ?? 0,
        totalWithdrawn,
        withdrawalsCount: withRows?.length ?? 0,
        totalWalletBalance,
        walletsCount: walletRows?.length ?? 0,
      },
    }
  } catch (err: unknown) {
    return {
      success: false,
      error: err instanceof Error ? err.message : 'Error al calcular métricas de billetera',
    }
  }
}
