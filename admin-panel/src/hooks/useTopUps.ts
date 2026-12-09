'use client'

import { useEffect, useState, useCallback } from 'react'
import { createClient } from '@/lib/supabase/client'
import { TopUpRequest } from '@/types/database.types'

interface UseTopUpsFilters {
  status?: string
}

export function useTopUps(filters: UseTopUpsFilters = {}) {
  const [topUps, setTopUps] = useState<TopUpRequest[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchTopUps = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    try {
      const supabase = createClient()
      let query = supabase
        .from('top_up_requests')
        .select('*, profiles!top_up_requests_user_id_fkey(id, full_name, phone)')
        .order('created_at', { ascending: false })

      if (filters.status && filters.status !== 'todos') {
        query = query.eq('status', filters.status)
      }

      const { data, error: err } = await query
      if (err) throw err
      setTopUps((data as TopUpRequest[]) ?? [])
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Error al cargar recargas')
    } finally {
      setIsLoading(false)
    }
  }, [filters.status])

  useEffect(() => {
    fetchTopUps()
  }, [fetchTopUps])

  return { topUps, isLoading, error, refetch: fetchTopUps }
}
