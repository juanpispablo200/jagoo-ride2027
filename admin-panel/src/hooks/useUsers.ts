'use client'

import { useEffect, useState, useCallback } from 'react'
import { listAdminUsers, type AdminUserRow } from '@/actions/users'

interface UseUsersFilters {
  role?: string
  isActive?: string
  search?: string
  page?: number
  sortBy?: 'created_at' | 'full_name'
  sortDir?: 'asc' | 'desc'
}

export function useUsers(filters: UseUsersFilters = {}) {
  const [users, setUsers] = useState<AdminUserRow[]>([])
  const [totalCount, setTotalCount] = useState(0)
  const [totalPages, setTotalPages] = useState(1)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const fetchUsers = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    try {
      const result = await listAdminUsers({
        role: filters.role,
        isActive: filters.isActive,
        search: filters.search,
        page: filters.page ?? 1,
        sortBy: filters.sortBy ?? 'created_at',
        sortDir: filters.sortDir ?? 'desc',
      })
      if (!result.success) {
        setError(result.error ?? 'Error al cargar usuarios')
        setUsers([])
      } else {
        setUsers(result.users)
        setTotalCount(result.totalCount)
        setTotalPages(result.totalPages)
      }
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Error al cargar usuarios')
    } finally {
      setIsLoading(false)
    }
  }, [filters.role, filters.isActive, filters.search, filters.page, filters.sortBy, filters.sortDir])

  useEffect(() => {
    fetchUsers()
  }, [fetchUsers])

  return { users, totalCount, totalPages, isLoading, error, refetch: fetchUsers }
}
