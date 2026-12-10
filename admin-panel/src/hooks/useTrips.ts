'use client'

import { useEffect, useState, useCallback } from 'react'
import { createClient } from '@/lib/supabase/client'
import { Trip } from '@/types/database.types'

interface UseTripsFilters {
  status?: string
  vehicleType?: string
  date?: string
}

export function useTrips(filters: UseTripsFilters = {}) {
  const [trips, setTrips] = useState<Trip[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchTrips = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    try {
      const supabase = createClient()
      let query = supabase
        .from('trips')
        .select('*, profiles!trips_passenger_id_fkey(id, full_name, phone), drivers(id, license_plate, vehicle_model, profiles!drivers_profile_id_fkey(full_name))')
        .order('requested_at', { ascending: false })

      if (filters.status && filters.status !== 'todos') {
        if (filters.status === 'activos') {
          query = query.in('status', ['requested', 'accepted', 'driver_arrived', 'in_progress'])
        } else {
          query = query.eq('status', filters.status)
        }
      }

      if (filters.vehicleType && filters.vehicleType !== 'todos') {
        query = query.eq('vehicle_type', filters.vehicleType)
      }

      if (filters.date) {
        query = query.gte('requested_at', `${filters.date}T00:00:00`)
          .lte('requested_at', `${filters.date}T23:59:59`)
      }

      const { data, error: err } = await query.limit(100)
      if (err) throw err
      setTrips((data as Trip[]) ?? [])
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Error al cargar viajes')
    } finally {
      setIsLoading(false)
    }
  }, [filters.status, filters.vehicleType, filters.date])

  // Realtime subscription for active trips
  useEffect(() => {
    fetchTrips()

    const supabase = createClient()
    const subscription = supabase
      .channel('admin-trips-realtime')
      .on(
        'postgres_changes',
        { event: '*', schema: 'public', table: 'trips' },
        () => { fetchTrips() }
      )
      .subscribe()

    return () => { supabase.removeChannel(subscription) }
  }, [fetchTrips])

  return { trips, isLoading, error, refetch: fetchTrips }
}
