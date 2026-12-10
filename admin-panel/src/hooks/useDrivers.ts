'use client'

import { useCallback, useEffect, useState } from 'react'
import { createClient } from '@/lib/supabase/client'
import type { Driver } from '@/types/database.types'

export type DriverFilter = 'all' | 'pending' | 'approved' | 'blocked'

const PAGE_SIZE = 10

export function useDrivers(filter: DriverFilter = 'all') {
  const [drivers, setDrivers] = useState<Driver[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [page, setPage] = useState(1)
  const [totalPages, setTotalPages] = useState(1)

  const fetchDrivers = useCallback(async (currentPage: number, currentFilter: DriverFilter) => {
    setLoading(true)
    setError(null)

    const supabase = createClient()
    const from = (currentPage - 1) * PAGE_SIZE
    const to = from + PAGE_SIZE - 1

    let query = supabase
      .from('drivers')
      .select('*, profiles!drivers_profile_id_fkey!inner(*)', { count: 'exact' })
      .order('created_at', { ascending: false })
      .range(from, to)

    if (currentFilter !== 'all') {
      query = query.eq('status', currentFilter)
    }

    const { data, error: fetchError, count } = await query

    if (fetchError) {
      setError(fetchError.message)
    } else {
      setDrivers((data as Driver[]) ?? [])
      setTotalPages(Math.max(1, Math.ceil((count ?? 0) / PAGE_SIZE)))
    }

    setLoading(false)
  }, [])

  useEffect(() => {
    setPage(1)
  }, [filter])

  useEffect(() => {
    fetchDrivers(page, filter)
  }, [page, filter, fetchDrivers])

  const refetch = useCallback(() => {
    fetchDrivers(page, filter)
  }, [page, filter, fetchDrivers])

  return { drivers, loading, error, page, setPage, totalPages, refetch }
}
