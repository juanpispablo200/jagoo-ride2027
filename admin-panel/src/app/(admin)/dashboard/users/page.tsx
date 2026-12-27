'use client'

import { useState } from 'react'
import { RefreshCw } from 'lucide-react'
import UsersTable from '@/components/users/UsersTable'
import PageHero from '@/components/layout/PageHero'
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
    <div className="space-y-6">
      <PageHero
        badge="Directorio de Cuentas"
        title="Gestión de Usuarios"
        description={`Administra pasajeros, conductores y administradores activos en Tena Se Mueve (${totalCount} registrados).`}
        actions={
          <button
            type="button"
            onClick={refetch}
            disabled={isLoading}
            className="inline-flex items-center gap-1.5 rounded-xl bg-white/10 px-4 py-2 text-xs font-semibold text-white ring-1 ring-white/20 transition-colors hover:bg-white/20 disabled:opacity-50"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${isLoading ? 'animate-spin' : ''}`} />
            Actualizar
          </button>
        }
      />

      {/* Filtros y orden */}
      <div className="flex flex-wrap items-center gap-3 rounded-2xl border border-[#E2EAE5] bg-white p-4 shadow-[0_1px_3px_rgba(11,93,46,0.04)]">
        <select
          aria-label="Filtrar por rol"
          value={roleFilter}
          onChange={(e) => {
            setRoleFilter(e.target.value)
            setPage(1)
          }}
          className="h-10 rounded-xl border border-[#DCE5DF] bg-[#F8FAF9] px-3.5 text-sm font-medium text-[#101C15] focus:border-[#0B5D2E] focus:bg-white focus:outline-none"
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
          className="h-10 rounded-xl border border-[#DCE5DF] bg-[#F8FAF9] px-3.5 text-sm font-medium text-[#101C15] focus:border-[#0B5D2E] focus:bg-white focus:outline-none"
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
          className="h-10 rounded-xl border border-[#DCE5DF] bg-[#F8FAF9] px-3.5 text-sm font-medium text-[#101C15] focus:border-[#0B5D2E] focus:bg-white focus:outline-none"
        >
          <option value="created_at:desc">Más recientes primero</option>
          <option value="created_at:asc">Más antiguos primero</option>
          <option value="full_name:asc">Nombre (A → Z)</option>
          <option value="full_name:desc">Nombre (Z → A)</option>
        </select>
      </div>

      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-[#B3261E]">
          {error}
        </div>
      )}

      {isLoading ? (
        <div className="space-y-3 rounded-2xl border border-[#E2EAE5] bg-white p-6">
          <div className="h-5 w-1/3 animate-pulse rounded bg-[#E4ECE7]" />
          <div className="h-11 w-full animate-pulse rounded-xl bg-[#F4F7F5]" />
          <div className="h-11 w-full animate-pulse rounded-xl bg-[#F4F7F5]" />
          <div className="h-11 w-full animate-pulse rounded-xl bg-[#F4F7F5]" />
        </div>
      ) : (
        <>
          <UsersTable users={users} onRefresh={refetch} />
          {totalPages > 1 && (
            <div className="flex items-center justify-between rounded-2xl border border-[#E2EAE5] bg-white px-5 py-3 text-sm text-[#5A6B60]">
              <span>
                Página <strong className="text-[#101C15]">{page}</strong> de{' '}
                <strong className="text-[#101C15]">{totalPages}</strong>
              </span>
              <div className="flex gap-2">
                <button
                  type="button"
                  disabled={page <= 1}
                  onClick={() => setPage((p) => Math.max(1, p - 1))}
                  className="rounded-xl border border-[#DCE5DF] bg-white px-4 py-2 text-xs font-semibold text-[#101C15] hover:bg-[#F4F7F5] disabled:opacity-40"
                >
                  Anterior
                </button>
                <button
                  type="button"
                  disabled={page >= totalPages}
                  onClick={() => setPage((p) => Math.min(totalPages, p + 1))}
                  className="rounded-xl border border-[#DCE5DF] bg-white px-4 py-2 text-xs font-semibold text-[#101C15] hover:bg-[#F4F7F5] disabled:opacity-40"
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
