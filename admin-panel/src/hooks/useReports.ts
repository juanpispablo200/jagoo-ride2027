'use client'

import { useEffect, useState, useCallback } from 'react'
import { createClient } from '@/lib/supabase/client'
import { Report } from '@/types/database.types'

interface UseReportsFilters {
  status?: string
}

export function useReports(filters: UseReportsFilters = {}) {
  const [reports, setReports] = useState<Report[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchReports = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    try {
      const supabase = createClient()
      let query = supabase
        .from('reports')
        .select('*, profiles!reports_reporter_id_fkey(id, full_name)')
        .order('created_at', { ascending: false })

      if (filters.status && filters.status !== 'todos') {
        query = query.eq('status', filters.status)
      }

      const { data, error: err } = await query
      if (err) throw err
      setReports((data as Report[]) ?? [])
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Error al cargar reportes')
    } finally {
      setIsLoading(false)
    }
  }, [filters.status])

  useEffect(() => {
    fetchReports()
  }, [fetchReports])

  return { reports, isLoading, error, refetch: fetchReports }
}
