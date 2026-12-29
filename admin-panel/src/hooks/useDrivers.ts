'use client'

import { useCallback, useEffect, useState } from 'react'
import { createClient } from '@/lib/supabase/client'
import type { Driver } from '@/types/database.types'

export type DriverFilter = 'all' | 'pending' | 'approved' | 'blocked'
export type DriverCatalogFilter = 'todos' | 'auto' | 'camioneta'

const PAGE_SIZE = 20

export function useDrivers(
  filter: DriverFilter = 'all',
  catalog: DriverCatalogFilter = 'todos',
  search: string = ''
) {
  const [drivers, setDrivers] = useState<Driver[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [page, setPage] = useState(1)
  const [totalPages, setTotalPages] = useState(1)

  const fetchDrivers = useCallback(
    async (
      currentPage: number,
      currentFilter: DriverFilter,
      currentCatalog: DriverCatalogFilter,
      currentSearch: string
    ) => {
      setLoading(true)
      setError(null)

      const supabase = createClient()
      let query = supabase
        .from('drivers')
        .select('*, profiles!drivers_profile_id_fkey!inner(*)', { count: 'exact' })
        .order('created_at', { ascending: false })

      if (currentFilter !== 'all') {
        query = query.eq('status', currentFilter)
      }

      if (currentCatalog !== 'todos') {
        query = query.eq('vehicle_category', currentCatalog)
      }

      const { data, error: fetchError } = await query.limit(200)

      if (fetchError) {
        setError(fetchError.message)
      } else {
        let rows = (data as Driver[]) ?? []
        const q = currentSearch.trim().toLowerCase()
        if (q) {
          rows = rows.filter((d) => {
            const name = d.profiles?.full_name?.toLowerCase() ?? ''
            const phone = d.profiles?.phone?.toLowerCase() ?? ''
            const plate = d.license_plate?.toLowerCase() ?? ''
            const model = `${d.vehicle_brand ?? ''} ${d.vehicle_model ?? ''}`.toLowerCase()
            return (
              name.includes(q) ||
              phone.includes(q) ||
              plate.includes(q) ||
              model.includes(q)
            )
          })
        }

        const total = Math.max(1, Math.ceil(rows.length / PAGE_SIZE))
        const safePage = Math.min(currentPage, total)
        const start = (safePage - 1) * PAGE_SIZE
        setDrivers(rows.slice(start, start + PAGE_SIZE))
        setTotalPages(total)
      }

      setLoading(false)
    },
    []
  )

  useEffect(() => {
    setPage(1)
  }, [filter, catalog, search])

  useEffect(() => {
    fetchDrivers(page, filter, catalog, search)
  }, [page, filter, catalog, search, fetchDrivers])

  const refetch = useCallback(() => {
    fetchDrivers(page, filter, catalog, search)
  }, [page, filter, catalog, search, fetchDrivers])

  return { drivers, loading, error, page, setPage, totalPages, refetch }
}
