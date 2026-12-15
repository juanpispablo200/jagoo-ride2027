'use client'

import { useEffect, useState, useCallback } from 'react'
import { listAdminTopUps } from '@/actions/top-ups'
import type { TopUpRequest } from '@/types/database.types'

interface UseTopUpsFilters {
  status?: string
}

export function useTopUps(filters: UseTopUpsFilters = {}) {
  const [topUps, setTopUps] = useState<TopUpRequest[]>([])
  const [pendingCount, setPendingCount] = useState(0)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchTopUps = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    try {
      const res = await listAdminTopUps(filters.status)
      if (!res.success) throw new Error(res.error || 'Error al cargar recargas')
      setTopUps(res.topUps)
      setPendingCount(res.pendingCount)
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Error al cargar recargas')
    } finally {
      setIsLoading(false)
    }
  }, [filters.status])

  useEffect(() => {
    fetchTopUps()
  }, [fetchTopUps])

  return { topUps, pendingCount, isLoading, error, refetch: fetchTopUps }
}
