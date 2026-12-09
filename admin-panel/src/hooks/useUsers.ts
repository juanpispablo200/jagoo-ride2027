'use client'

import { useEffect, useState, useCallback } from 'react'
import { createClient } from '@/lib/supabase/client'
import { Profile } from '@/types/database.types'

interface UseUsersFilters {
  role?: string
  isActive?: string
}

export function useUsers(filters: UseUsersFilters = {}) {
  const [users, setUsers] = useState<Profile[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchUsers = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    try {
      const supabase = createClient()
      let query = supabase
        .from('profiles')
        .select('*')
        .order('created_at', { ascending: false })

      if (filters.role && filters.role !== 'todos') {
        query = query.eq('role', filters.role)
      }

      if (filters.isActive === 'activo') {
        query = query.eq('is_active', true)
      } else if (filters.isActive === 'inactivo') {
        query = query.eq('is_active', false)
      }

      const { data, error: err } = await query
      if (err) throw err
      setUsers((data as Profile[]) ?? [])
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Error al cargar usuarios')
    } finally {
      setIsLoading(false)
    }
  }, [filters.role, filters.isActive])

  useEffect(() => {
    fetchUsers()
  }, [fetchUsers])

  return { users, isLoading, error, refetch: fetchUsers }
}
