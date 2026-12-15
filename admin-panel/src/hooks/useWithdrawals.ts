'use client'

import { useEffect, useState, useCallback } from 'react'
import { listAdminWithdrawals } from '@/actions/withdrawals'
import type { WithdrawalRequest } from '@/types/database.types'

interface UseWithdrawalsFilters {
  status?: string
}

export function useWithdrawals(filters: UseWithdrawalsFilters = {}) {
  const [withdrawals, setWithdrawals] = useState<WithdrawalRequest[]>([])
  const [pendingCount, setPendingCount] = useState(0)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchWithdrawals = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    try {
      const res = await listAdminWithdrawals(filters.status)
      if (!res.success) throw new Error(res.error || 'Error al cargar retiros')
      setWithdrawals(res.withdrawals)
      setPendingCount(res.pendingCount)
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Error al cargar retiros')
    } finally {
      setIsLoading(false)
    }
  }, [filters.status])

  useEffect(() => {
    fetchWithdrawals()
  }, [fetchWithdrawals])

  return { withdrawals, pendingCount, isLoading, error, refetch: fetchWithdrawals }
}
