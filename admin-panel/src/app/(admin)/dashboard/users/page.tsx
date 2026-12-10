'use client'

import { useState } from 'react'
import UsersTable from '@/components/users/UsersTable'
import { useUsers } from '@/hooks/useUsers'

export default function UsersPage() {
  const [roleFilter, setRoleFilter] = useState('todos')
  const [activeFilter, setActiveFilter] = useState('todos')

  const { users, isLoading, error, refetch } = useUsers({
    role: roleFilter,
    isActive: activeFilter,
  })

  return (
    <div>
      <h2 className="mb-2 text-2xl font-bold">Gestión de Usuarios</h2>
      <p className="mb-4 text-sm text-muted-foreground">
        Administra pasajeros y conductores registrados en la plataforma.
      </p>

      {/* Filtros */}
      <div className="mb-4 flex flex-wrap gap-3">
        <select
          value={roleFilter}
          onChange={(e) => setRoleFilter(e.target.value)}
          className="rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
        >
          <option value="todos">Todos los roles</option>
          <option value="passenger">Pasajero</option>
          <option value="driver">Conductor</option>
        </select>

        <select
          value={activeFilter}
          onChange={(e) => setActiveFilter(e.target.value)}
          className="rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
        >
          <option value="todos">Todos los estados</option>
          <option value="activo">Activos</option>
          <option value="inactivo">Inactivos</option>
        </select>
      </div>

      {error && (
        <div className="mb-4 rounded-md bg-red-50 p-3 text-sm text-red-700">{error}</div>
      )}

      {isLoading ? (
        <div className="rounded-md border bg-white p-8 text-center text-muted-foreground">
          Cargando usuarios...
        </div>
      ) : (
        <UsersTable users={users} onRefresh={refetch} />
      )}
    </div>
  )
}
