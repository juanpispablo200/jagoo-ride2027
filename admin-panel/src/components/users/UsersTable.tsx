'use client'

import { useState } from 'react'
import { Profile } from '@/types/database.types'
import { deactivateUser, activateUser } from '@/actions/users'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'

interface UsersTableProps {
  users: Profile[]
  onRefresh: () => void
}

const ROLE_LABEL: Record<string, string> = {
  passenger: 'Pasajero',
  driver: 'Conductor',
  admin: 'Admin',
}

const ROLE_COLOR: Record<string, string> = {
  passenger: 'bg-blue-100 text-blue-800',
  driver: 'bg-green-100 text-green-800',
  admin: 'bg-purple-100 text-purple-800',
}

export default function UsersTable({ users, onRefresh }: UsersTableProps) {
  const [loadingId, setLoadingId] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  const handleToggleActive = async (user: Profile) => {
    setLoadingId(user.id)
    setActionError(null)
    try {
      let result: { success: boolean; error?: string }
      if (user.is_active) {
        result = await deactivateUser(user.id)
      } else {
        result = await activateUser(user.id)
      }
      if (result.success) {
        onRefresh()
      } else {
        setActionError(result.error ?? 'Error al actualizar el usuario')
      }
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Error al actualizar el usuario')
    } finally {
      setLoadingId(null)
    }
  }

  if (users.length === 0) {
    return (
      <div className="rounded-md border bg-white p-8 text-center text-muted-foreground">
        No hay usuarios con los filtros seleccionados.
      </div>
    )
  }

  return (
    <div className="rounded-md border bg-white">
      {actionError && (
        <p className="px-4 py-2 text-sm text-red-600">{actionError}</p>
      )}
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Nombre</TableHead>
            <TableHead>Teléfono</TableHead>
            <TableHead>Rol</TableHead>
            <TableHead>Viajes totales</TableHead>
            <TableHead>Estado</TableHead>
            <TableHead>Fecha de registro</TableHead>
            <TableHead>Acciones</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {users.map((user) => {
            const dateFormatted = new Date(user.created_at).toLocaleDateString('es-EC', {
              day: '2-digit',
              month: 'short',
              year: 'numeric',
            })
            const isLoading = loadingId === user.id

            return (
              <TableRow key={user.id}>
                <TableCell className="font-medium">{user.full_name}</TableCell>
                <TableCell>{user.phone ?? '—'}</TableCell>
                <TableCell>
                  <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${ROLE_COLOR[user.role] ?? 'bg-gray-100 text-gray-700'}`}>
                    {ROLE_LABEL[user.role] ?? user.role}
                  </span>
                </TableCell>
                <TableCell>—</TableCell>
                <TableCell>
                  <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${
                    user.is_active ? 'bg-green-100 text-green-800' : 'bg-red-100 text-red-800'
                  }`}>
                    {user.is_active ? 'Activo' : 'Inactivo'}
                  </span>
                </TableCell>
                <TableCell className="text-sm text-muted-foreground">{dateFormatted}</TableCell>
                <TableCell>
                  {user.role !== 'admin' && (
                    <button
                      onClick={() => handleToggleActive(user)}
                      disabled={isLoading}
                      className={`rounded px-2 py-1 text-xs font-medium transition-colors ${
                        user.is_active
                          ? 'bg-red-50 text-red-700 hover:bg-red-100'
                          : 'bg-green-50 text-green-700 hover:bg-green-100'
                      } disabled:opacity-50`}
                    >
                      {isLoading ? 'Procesando...' : user.is_active ? 'Desactivar' : 'Activar'}
                    </button>
                  )}
                </TableCell>
              </TableRow>
            )
          })}
        </TableBody>
      </Table>
    </div>
  )
}
