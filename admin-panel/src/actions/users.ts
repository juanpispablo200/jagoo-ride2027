'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin, logAdminAudit } from '@/lib/supabase/require-admin'
import { revalidatePath } from 'next/cache'
import type { Profile, WalletTransaction } from '@/types/database.types'

export interface AdminUserRow extends Profile {
  email: string | null
  total_trips: number
}

export interface ListUsersParams {
  role?: string
  isActive?: string
  page?: number
  pageSize?: number
  sortBy?: 'created_at' | 'full_name'
  sortDir?: 'asc' | 'desc'
}

export interface ListUsersResult {
  success: boolean
  users: AdminUserRow[]
  totalCount: number
  totalPages: number
  error?: string
}

export async function listAdminUsers(params: ListUsersParams = {}): Promise<ListUsersResult> {
  try {
    await requireAdmin()
    const admin = createAdminClient()

    const page = Math.max(1, params.page ?? 1)
    const pageSize = Math.min(50, Math.max(5, params.pageSize ?? 15))
    const from = (page - 1) * pageSize
    const to = from + pageSize - 1
    const sortBy = params.sortBy === 'full_name' ? 'full_name' : 'created_at'
    const ascending = params.sortDir === 'asc'

    let query = admin
      .from('profiles')
      .select('*', { count: 'exact' })
      .order(sortBy, { ascending })
      .range(from, to)

    if (params.role && params.role !== 'todos') {
      query = query.eq('role', params.role)
    }

    if (params.isActive === 'activo') {
      query = query.eq('is_active', true)
    } else if (params.isActive === 'inactivo') {
      query = query.eq('is_active', false)
    }

    const { data: profilesData, error: profilesError, count } = await query
    if (profilesError) throw profilesError

    const profiles = (profilesData as Profile[]) ?? []
    const profileIds = profiles.map((p) => p.id)

    // Obtener emails desde auth.users paginando todas las páginas (solo servidor con service_role)
    const emailMap = new Map<string, string | null>()
    const neededIds = new Set(profileIds)
    let authPage = 1
    const authPerPage = 1000
    while (neededIds.size > 0) {
      const { data: authUsersData, error: authUsersErr } = await admin.auth.admin.listUsers({
        page: authPage,
        perPage: authPerPage,
      })
      if (authUsersErr) break
      const batch = authUsersData?.users ?? []
      for (const u of batch) {
        if (neededIds.has(u.id)) {
          emailMap.set(u.id, u.email ?? null)
          neededIds.delete(u.id)
        }
      }
      if (batch.length < authPerPage) break
      authPage += 1
    }

    // Contar viajes por usuario (como pasajero y como conductor)
    const tripsCountMap = new Map<string, number>()
    if (profileIds.length > 0) {
      const [{ data: passengerTrips }, { data: driverRows }] = await Promise.all([
        admin.from('trips').select('passenger_id').in('passenger_id', profileIds),
        admin.from('drivers').select('id, profile_id, total_trips').in('profile_id', profileIds),
      ])

      for (const row of passengerTrips ?? []) {
        const pid = row.passenger_id as string
        tripsCountMap.set(pid, (tripsCountMap.get(pid) ?? 0) + 1)
      }
      for (const d of driverRows ?? []) {
        const pid = d.profile_id as string
        const driverTrips = Number(d.total_trips ?? 0)
        tripsCountMap.set(pid, (tripsCountMap.get(pid) ?? 0) + driverTrips)
      }
    }

    const users: AdminUserRow[] = profiles.map((p) => ({
      ...p,
      email: emailMap.get(p.id) ?? null,
      total_trips: tripsCountMap.get(p.id) ?? 0,
    }))

    const totalCount = count ?? users.length
    const totalPages = Math.max(1, Math.ceil(totalCount / pageSize))

    return { success: true, users, totalCount, totalPages }
  } catch (err: unknown) {
    return {
      success: false,
      users: [],
      totalCount: 0,
      totalPages: 1,
      error: err instanceof Error ? err.message : 'Error al cargar usuarios',
    }
  }
}

export async function deactivateUser(userId: string): Promise<{ success: boolean; error?: string }> {
  try {
    const adminId = await requireAdmin()
    const supabase = createAdminClient()
    const { error } = await supabase
      .from('profiles')
      .update({ is_active: false })
      .eq('id', userId)

    if (error) throw error
    await logAdminAudit(adminId, 'deactivate_user', 'profiles', userId, { is_active: false })
    revalidatePath('/dashboard/users')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al desactivar usuario' }
  }
}

export async function activateUser(userId: string): Promise<{ success: boolean; error?: string }> {
  try {
    const adminId = await requireAdmin()
    const supabase = createAdminClient()
    const { error } = await supabase
      .from('profiles')
      .update({ is_active: true })
      .eq('id', userId)

    if (error) throw error
    await logAdminAudit(adminId, 'activate_user', 'profiles', userId, { is_active: true })
    revalidatePath('/dashboard/users')
    return { success: true }
  } catch (err: unknown) {
    return { success: false, error: err instanceof Error ? err.message : 'Error al activar usuario' }
  }
}

export async function getUserWalletDetail(userId: string): Promise<{
  success: boolean
  balance: number
  lifetimeEarned: number
  transactions: WalletTransaction[]
  error?: string
}> {
  try {
    await requireAdmin()
    const admin = createAdminClient()

    const { data: wallet, error: walletErr } = await admin
      .from('wallets')
      .select('id, balance, lifetime_earned')
      .eq('profile_id', userId)
      .maybeSingle()

    if (walletErr) throw walletErr
    if (!wallet) {
      return { success: true, balance: 0, lifetimeEarned: 0, transactions: [] }
    }

    const { data: txData, error: txErr } = await admin
      .from('wallet_transactions')
      .select('*')
      .eq('wallet_id', wallet.id)
      .order('created_at', { ascending: false })
      .limit(50)

    if (txErr) throw txErr

    return {
      success: true,
      balance: Number(wallet.balance ?? 0),
      lifetimeEarned: Number(wallet.lifetime_earned ?? 0),
      transactions: (txData as WalletTransaction[]) ?? [],
    }
  } catch (err: unknown) {
    return {
      success: false,
      balance: 0,
      lifetimeEarned: 0,
      transactions: [],
      error: err instanceof Error ? err.message : 'Error al cargar billetera del usuario',
    }
  }
}
