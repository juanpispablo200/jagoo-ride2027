'use client'

import { useCallback, useEffect, useState } from 'react'
import { createClient } from '@/lib/supabase/client'
import type { Driver } from '@/types/database.types'

export function useDriverDetail(driverId: string) {
  const [driver, setDriver] = useState<Driver | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchDriver = useCallback(async () => {
    setLoading(true)
    setError(null)

    const supabase = createClient()
    const { data, error: fetchError } = await supabase
      .from('drivers')
      .select('*, profiles!drivers_profile_id_fkey!inner(*)')
      .eq('id', driverId)
      .single()

    if (fetchError) {
      setError(fetchError.message)
    } else {
      setDriver(data as Driver)
    }

    setLoading(false)
  }, [driverId])

  useEffect(() => {
    fetchDriver()
  }, [fetchDriver])

  return { driver, loading, error, refetch: fetchDriver }
}
