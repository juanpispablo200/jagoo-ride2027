'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin, logAdminAudit } from '@/lib/supabase/require-admin'
import { revalidatePath } from 'next/cache'
import type { JagooBankAccount, WalletSettings } from '@/types/database.types'

export async function getWalletSettings(): Promise<{
  success: boolean
  settings?: WalletSettings
  error?: string
}> {
  try {
    await requireAdmin()
    const admin = createAdminClient()
    const { data, error } = await admin
      .from('wallet_settings')
      .select('*')
      .eq('id', 1)
      .single()

    if (error) throw error
    return { success: true, settings: data as WalletSettings }
  } catch (err: unknown) {
    return {
      success: false,
      error: err instanceof Error ? err.message : 'Error al cargar ajustes de billetera',
    }
  }
}

export async function updateWalletSettings(input: {
  bank_accounts: JagooBankAccount[]
  min_withdrawal: number
  max_recharge: number
  commission_percent: number
}): Promise<{ success: boolean; error?: string }> {
  try {
    const adminId = await requireAdmin()

    if (input.bank_accounts.length === 0) {
      return { success: false, error: 'Agrega al menos una cuenta bancaria de Jagoo Ride' }
    }
    if (input.min_withdrawal < 1) {
      return { success: false, error: 'El mínimo de retiro debe ser al menos $1.00' }
    }
    if (input.max_recharge < 5) {
      return { success: false, error: 'El máximo de recarga debe ser al menos $5.00' }
    }
    if (input.commission_percent < 0 || input.commission_percent > 50) {
      return { success: false, error: 'La comisión debe estar entre 0% y 50%' }
    }

    const sanitizedAccounts = input.bank_accounts.map((acc) => ({
      bank: acc.bank.trim(),
      account_type: acc.account_type.trim() || 'Corriente',
      account_number: acc.account_number.trim(),
      holder_name: acc.holder_name.trim() || 'Jagoo Ride Ecuador',
      holder_id: acc.holder_id.trim(),
    }))

    if (sanitizedAccounts.some((a) => !a.bank || !a.account_number)) {
      return { success: false, error: 'Cada cuenta debe tener banco y número de cuenta' }
    }

    const admin = createAdminClient()
    const payload = {
      id: 1,
      bank_accounts: sanitizedAccounts,
      min_withdrawal: Number(input.min_withdrawal.toFixed(2)),
      max_recharge: Number(input.max_recharge.toFixed(2)),
      commission_percent: Number(input.commission_percent.toFixed(2)),
      updated_at: new Date().toISOString(),
      updated_by: adminId,
    }
    const { error } = await admin.from('wallet_settings').upsert(payload)
    if (error) {
      // Compatibilidad si aún no ejecutan migración 028 (sin commission_percent)
      if (error.message?.toLowerCase().includes('commission_percent')) {
        const { error: fallbackErr } = await admin.from('wallet_settings').upsert({
          id: 1,
          bank_accounts: sanitizedAccounts,
          min_withdrawal: Number(input.min_withdrawal.toFixed(2)),
          max_recharge: Number(input.max_recharge.toFixed(2)),
          updated_at: new Date().toISOString(),
          updated_by: adminId,
        })
        if (fallbackErr) throw fallbackErr
      } else {
        throw error
      }
    }

    await logAdminAudit(adminId, 'update_wallet_settings', 'wallet_settings', '1', {
      min_withdrawal: payload.min_withdrawal,
      max_recharge: payload.max_recharge,
      commission_percent: payload.commission_percent,
      accounts_count: sanitizedAccounts.length,
    })

    revalidatePath('/dashboard/settings')
    return { success: true }
  } catch (err: unknown) {
    return {
      success: false,
      error: err instanceof Error ? err.message : 'Error al guardar ajustes',
    }
  }
}
