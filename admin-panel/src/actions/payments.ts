'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin } from '@/lib/supabase/require-admin'

export interface PassengerPaymentRow {
  id: string
  passenger_name: string
  driver_name: string
  vehicle_type: string
  payment_method: string
  fare: number
  status: string
  origin_address: string
  destination_address: string
  date: string
}

export interface PassengerPaymentsResult {
  success: boolean
  payments: PassengerPaymentRow[]
  totalCollected: number
  cashTotal: number
  walletTotal: number
  count: number
  error?: string
}

export async function listPassengerPayments(
  methodFilter: string = 'todos'
): Promise<PassengerPaymentsResult> {
  try {
    await requireAdmin()
    const admin = createAdminClient()

    let query = admin
      .from('trips')
      .select(
        'id, vehicle_type, payment_method, final_fare, calculated_fare, status, origin_address, destination_address, completed_at, requested_at, profiles!trips_passenger_id_fkey(full_name), drivers(profiles(full_name))'
      )
      .eq('status', 'completed')
      .order('completed_at', { ascending: false })
      .limit(150)

    if (methodFilter === 'cash' || methodFilter === 'balance') {
      query = query.eq('payment_method', methodFilter)
    }

    const { data, error } = await query
    if (error) throw error

    const rows = (data ?? []) as unknown as Array<{
      id: string
      vehicle_type: string
      payment_method: string
      final_fare: number | null
      calculated_fare: number | null
      status: string
      origin_address: string | null
      destination_address: string | null
      completed_at: string | null
      requested_at: string
      profiles: { full_name: string } | null
      drivers: { profiles: { full_name: string } | null } | null
    }>

    let totalCollected = 0
    let cashTotal = 0
    let walletTotal = 0

    const payments: PassengerPaymentRow[] = rows.map((row) => {
      const fare = Number(row.final_fare ?? row.calculated_fare ?? 0)
      totalCollected += fare
      if (row.payment_method === 'cash') {
        cashTotal += fare
      } else {
        walletTotal += fare
      }

      return {
        id: row.id,
        passenger_name: row.profiles?.full_name ?? 'Pasajero',
        driver_name: row.drivers?.profiles?.full_name ?? '—',
        vehicle_type: row.vehicle_type,
        payment_method: row.payment_method,
        fare,
        status: row.status,
        origin_address: row.origin_address ?? '—',
        destination_address: row.destination_address ?? '—',
        date: row.completed_at ?? row.requested_at,
      }
    })

    return {
      success: true,
      payments,
      totalCollected,
      cashTotal,
      walletTotal,
      count: payments.length,
    }
  } catch (err: unknown) {
    return {
      success: false,
      payments: [],
      totalCollected: 0,
      cashTotal: 0,
      walletTotal: 0,
      count: 0,
      error: err instanceof Error ? err.message : 'Error al cargar pagos de pasajeros',
    }
  }
}
