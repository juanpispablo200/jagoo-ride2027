'use client'

import { useEffect, useState, useCallback, useMemo } from 'react'
import { createClient } from '@/lib/supabase/client'
import { Trip } from '@/types/database.types'

interface UseTripsFilters {
  status?: string
  catalog?: 'todos' | 'auto' | 'camioneta'
  date?: string
  search?: string
}

export function useTrips(filters: UseTripsFilters = {}) {
  const [rawTrips, setRawTrips] = useState<Trip[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchTrips = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    try {
      const supabase = createClient()
      let query = supabase
        .from('trips')
        .select(
          '*, profiles!trips_passenger_id_fkey(id, full_name, phone), drivers(id, license_plate, vehicle_brand, vehicle_model, vehicle_category, current_lat, current_lng, profiles!drivers_profile_id_fkey(full_name, phone))'
        )
        .order('requested_at', { ascending: false })

      if (filters.status && filters.status !== 'todos') {
        if (filters.status === 'activos') {
          query = query.in('status', ['requested', 'accepted', 'driver_arrived', 'in_progress'])
        } else {
          query = query.eq('status', filters.status)
        }
      }

      if (filters.date) {
        query = query
          .gte('requested_at', `${filters.date}T00:00:00`)
          .lte('requested_at', `${filters.date}T23:59:59`)
      }

      const { data, error: err } = await query.limit(150)
      if (err) throw err
      setRawTrips((data as Trip[]) ?? [])
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Error al cargar viajes')
    } finally {
      setIsLoading(false)
    }
  }, [filters.status, filters.date])

  useEffect(() => {
    fetchTrips()

    const supabase = createClient()
    const subscription = supabase
      .channel('admin-trips-realtime')
      .on(
        'postgres_changes',
        { event: '*', schema: 'public', table: 'trips' },
        () => {
          fetchTrips()
        }
      )
      .subscribe()

    return () => {
      supabase.removeChannel(subscription)
    }
  }, [fetchTrips])

  const trips = useMemo(() => {
    let list = rawTrips

    if (filters.catalog && filters.catalog !== 'todos') {
      list = list.filter((t) => {
        const cat = t.drivers?.vehicle_category ?? 'auto'
        return cat === filters.catalog
      })
    }

    const q = (filters.search ?? '').trim().toLowerCase()
    if (q) {
      list = list.filter((t) => {
        const passengerName = t.profiles?.full_name?.toLowerCase() ?? ''
        const passengerPhone = t.profiles?.phone?.toLowerCase() ?? ''
        const driverName = t.drivers?.profiles?.full_name?.toLowerCase() ?? ''
        const plate = t.drivers?.license_plate?.toLowerCase() ?? ''
        const origin = t.origin_address?.toLowerCase() ?? ''
        const dest = t.destination_address?.toLowerCase() ?? ''
        return (
          passengerName.includes(q) ||
          passengerPhone.includes(q) ||
          driverName.includes(q) ||
          plate.includes(q) ||
          origin.includes(q) ||
          dest.includes(q) ||
          t.id.toLowerCase().includes(q)
        )
      })
    }

    return list
  }, [rawTrips, filters.catalog, filters.search])

  return { trips, isLoading, error, refetch: fetchTrips }
}
