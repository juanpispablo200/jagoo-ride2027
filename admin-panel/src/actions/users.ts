'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin, logAdminAudit } from '@/lib/supabase/require-admin'
import { revalidatePath } from 'next/cache'
import type { Profile, TripStatus, PaymentMethod, WalletTransaction } from '@/types/database.types'

export interface AdminUserRow extends Profile {
  email: string | null
  total_trips: number
}

export interface UserTripRouteRow {
  id: string
  status: TripStatus
  origin_address: string | null
  origin_lat: number | null
  origin_lng: number | null
  destination_address: string | null
  destination_lat: number | null
  destination_lng: number | null
  calculated_fare: number | null
  final_fare: number | null
  payment_method: PaymentMethod
  requested_at: string
  started_at: string | null
  completed_at: string | null
  role_in_trip: 'passenger' | 'driver'
  counterpart_name: string
  driver_plate: string | null
}

export interface ListUsersParams {
  role?: string
  isActive?: string
  search?: string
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
    const pageSize = Math.min(50, Math.max(5, params.pageSize ?? 20))
    const sortBy = params.sortBy === 'full_name' ? 'full_name' : 'created_at'
    const ascending = params.sortDir === 'asc'
    const search = (params.search ?? '').trim().toLowerCase()

    let query = admin
      .from('profiles')
      .select('*', { count: 'exact' })
      .order(sortBy, { ascending })

    if (params.role && params.role !== 'todos') {
      query = query.eq('role', params.role)
    }

    if (params.isActive === 'activo') {
      query = query.eq('is_active', true)
    } else if (params.isActive === 'inactivo') {
      query = query.eq('is_active', false)
    }

    if (!search) {
      const from = (page - 1) * pageSize
      const to = from + pageSize - 1
      query = query.range(from, to)
    } else {
      query = query.limit(300)
    }

    const { data: profilesData, error: profilesError, count } = await query
    if (profilesError) throw profilesError

    const profiles = (profilesData as Profile[]) ?? []
    const profileIds = profiles.map((p) => p.id)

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

    let users: AdminUserRow[] = profiles.map((p) => ({
      ...p,
      email: emailMap.get(p.id) ?? null,
      total_trips: tripsCountMap.get(p.id) ?? 0,
    }))

    let totalCount = count ?? users.length
    if (search) {
      users = users.filter((u) => {
        const name = (u.full_name ?? '').toLowerCase()
        const email = (u.email ?? '').toLowerCase()
        const phone = (u.phone ?? '').toLowerCase()
        return name.includes(search) || email.includes(search) || phone.includes(search)
      })
      totalCount = users.length
      const from = (page - 1) * pageSize
      users = users.slice(from, from + pageSize)
    }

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

export async function getUserTripsWithRoutes(userId: string): Promise<{
  success: boolean
  trips: UserTripRouteRow[]
  error?: string
}> {
  try {
    await requireAdmin()
    const admin = createAdminClient()

    const { data: driverRow } = await admin
      .from('drivers')
      .select('id')
      .eq('profile_id', userId)
      .maybeSingle()

    const driverId = driverRow?.id as string | undefined

    const selectFields =
      'id, status, origin_address, origin_lat, origin_lng, destination_address, destination_lat, destination_lng, calculated_fare, final_fare, payment_method, requested_at, started_at, completed_at, passenger_id, driver_id, profiles!trips_passenger_id_fkey(full_name), drivers(license_plate, profiles!drivers_profile_id_fkey(full_name))'

    const queries = [
      admin
        .from('trips')
        .select(selectFields)
        .eq('passenger_id', userId)
        .order('requested_at', { ascending: false })
        .limit(40),
    ]

    if (driverId) {
      queries.push(
        admin
          .from('trips')
          .select(selectFields)
          .eq('driver_id', driverId)
          .order('requested_at', { ascending: false })
          .limit(40)
      )
    }

    const results = await Promise.all(queries)
    const seen = new Map<string, UserTripRouteRow>()

    for (const res of results) {
      if (res.error) throw res.error
      for (const raw of res.data ?? []) {
        const row = raw as unknown as {
          id: string
          status: TripStatus
          origin_address: string | null
          origin_lat: number | null
          origin_lng: number | null
          destination_address: string | null
          destination_lat: number | null
          destination_lng: number | null
          calculated_fare: number | null
          final_fare: number | null
          payment_method: PaymentMethod
          requested_at: string
          started_at: string | null
          completed_at: string | null
          passenger_id: string
          driver_id: string | null
          profiles?: { full_name?: string | null } | null
          drivers?: { license_plate?: string | null; profiles?: { full_name?: string | null } | null } | null
        }

        if (seen.has(row.id)) continue
        const isDriverRole = Boolean(driverId && row.driver_id === driverId && row.passenger_id !== userId)
        seen.set(row.id, {
          id: row.id,
          status: row.status,
          origin_address: row.origin_address,
          origin_lat: row.origin_lat,
          origin_lng: row.origin_lng,
          destination_address: row.destination_address,
          destination_lat: row.destination_lat,
          destination_lng: row.destination_lng,
          calculated_fare: row.calculated_fare,
          final_fare: row.final_fare,
          payment_method: row.payment_method,
          requested_at: row.requested_at,
          started_at: row.started_at,
          completed_at: row.completed_at,
          role_in_trip: isDriverRole ? 'driver' : 'passenger',
          counterpart_name: isDriverRole
            ? row.profiles?.full_name || 'Pasajero'
            : row.drivers?.profiles?.full_name || 'Sin conductor asignado',
          driver_plate: row.drivers?.license_plate ?? null,
        })
      }
    }

    const trips = Array.from(seen.values()).sort(
      (a, b) => new Date(b.requested_at).getTime() - new Date(a.requested_at).getTime()
    )

    return { success: true, trips }
  } catch (err: unknown) {
    return {
      success: false,
      trips: [],
      error: err instanceof Error ? err.message : 'Error al cargar las carreras del usuario',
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
      error: err instanceof Error ? err.message : 'Error al cargar la billetera',
    }
  }
}
