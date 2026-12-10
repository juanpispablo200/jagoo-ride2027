'use client'

import { useState } from 'react'
import UsersTable from '@/components/users/UsersTable'
import { useUsers } from '@/hooks/useUsers'

export default function UsersPage() {
  const [roleFilter, setRoleFilter] = useState('todos')
  const [activeFilter, setActiveFilter] = useState('todos')
  const [sortBy, setSortBy] = useState<'created_at' | 'full_name'>('created_at')
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('desc')
  const [page, setPage] = useState(1)

  const { users, totalCount, totalPages, isLoading, error, refetch } = useUsers({
    role: roleFilter,
    isActive: activeFilter,
    page,
    sortBy,
    sortDir,
  })

  return (
    <div className="mx-auto max-w-[1400px] space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-2xl font-bold tracking-tight text-[#16211C]">
            Gestión de Usuarios
          </h2>
          <p className="mt-0.5 text-sm text-[#5B6760]">
            Administra pasajeros, conductores y administradores ({totalCount} registrados).
          </p>
        </div>
        <button
          type="button"
          onClick={refetch}
          className="min-h-[44px] rounded-xl border border-[#E4E7E1] bg-white px-4 text-sm font-medium text-[#16211C] hover:bg-[#F5F6F3]"
        >
          Actualizar
        </button>
      </div>

      {/* Filtros y orden */}
      <div className="flex flex-wrap gap-3">
        <select
          aria-label="Filtrar por rol"
          value={roleFilter}
          onChange={(e) => {
            setRoleFilter(e.target.value)
            setPage(1)
          }}
          className="min-h-[44px] rounded-xl border border-[#E4E7E1] bg-white px-3.5 text-sm text-[#16211C] focus:border-[#0D6E4F] focus:outline-none"
        >
          <option value="todos">Todos los roles</option>
          <option value="passenger">Pasajero</option>
          <option value="driver">Conductor</option>
          <option value="admin">Administrador</option>
        </select>

        <select
          aria-label="Filtrar por estado"
          value={activeFilter}
          onChange={(e) => {
            setActiveFilter(e.target.value)
            setPage(1)
          }}
          className="min-h-[44px] rounded-xl border border-[#E4E7E1] bg-white px-3.5 text-sm text-[#16211C] focus:border-[#0D6E4F] focus:outline-none"
        >
          <option value="todos">Todos los estados</option>
          <option value="activo">Activos</option>
          <option value="inactivo">Inactivos</option>
        </select>

        <select
          aria-label="Ordenar por"
          value={`${sortBy}:${sortDir}`}
          onChange={(e) => {
            const [field, dir] = e.target.value.split(':') as ['created_at' | 'full_name', 'asc' | 'desc']
            setSortBy(field)
            setSortDir(dir)
            setPage(1)
          }}
          className="min-h-[44px] rounded-xl border border-[#E4E7E1] bg-white px-3.5 text-sm text-[#16211C] focus:border-[#0D6E4F] focus:outline-none"
        >
          <option value="created_at:desc">Más recientes primero</option>
          <option value="created_at:asc">Más antiguos primero</option>
          <option value="full_name:asc">Nombre (A → Z)</option>
          <option value="full_name:desc">Nombre (Z → A)</option>
        </select>
      </div>

      {error && (
        <div className="rounded-xl border border-red-200 bg-[#FDECEC] p-4 text-sm text-[#B3261E]">
          {error}
        </div>
      )}

      {isLoading ? (
        <div className="space-y-3 rounded-2xl border border-[#E4E7E1] bg-white p-6">
          <div className="h-5 w-1/3 animate-pulse rounded bg-[#E4E7E1]" />
          <div className="h-10 w-full animate-pulse rounded bg-[#F5F6F3]" />
          <div className="h-10 w-full animate-pulse rounded bg-[#F5F6F3]" />
          <div className="h-10 w-full animate-pulse rounded bg-[#F5F6F3]" />
        </div>
      ) : (
        <>
          <UsersTable users={users} onRefresh={refetch} />
          {totalPages > 1 && (
            <div className="flex items-center justify-between pt-2 text-sm text-[#5B6760]">
              <span>
                Página {page} de {totalPages}
              </span>
              <div className="flex gap-2">
                <button
                  type="button"
                  disabled={page <= 1}
                  onClick={() => setPage((p) => Math.max(1, p - 1))}
                  className="min-h-[44px] rounded-xl border border-[#E4E7E1] bg-white px-4 font-medium text-[#16211C] disabled:opacity-40"
                >
                  Anterior
                </button>
                <button
                  type="button"
                  disabled={page >= totalPages}
                  onClick={() => setPage((p) => Math.min(totalPages, p + 1))}
                  className="min-h-[44px] rounded-xl border border-[#E4E7E1] bg-white px-4 font-medium text-[#16211C] disabled:opacity-40"
                >
                  Siguiente
                </button>
              </div>
            </div>
          )}
        </>
      )}
    </div>
  )
}
