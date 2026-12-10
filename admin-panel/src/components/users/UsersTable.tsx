'use client'

import { useState } from 'react'
import { deactivateUser, activateUser, type AdminUserRow } from '@/actions/users'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'

interface UsersTableProps {
  users: AdminUserRow[]
  onRefresh: () => void
}

const ROLE_LABEL: Record<string, string> = {
  passenger: 'Pasajero',
  driver: 'Conductor',
  admin: 'Admin',
}

const ROLE_COLOR: Record<string, string> = {
  passenger: 'bg-[#EAF1FE] text-[#2B59C3]',
  driver: 'bg-[#E3F2EB] text-[#0D6E4F]',
  admin: 'bg-[#F3E8FF] text-[#6B21A8]',
}

export default function UsersTable({ users, onRefresh }: UsersTableProps) {
  const [loadingId, setLoadingId] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)
  const [feedback, setFeedback] = useState<string | null>(null)
  const [pendingConfirm, setPendingConfirm] = useState<AdminUserRow | null>(null)

  const executeToggleActive = async (user: AdminUserRow) => {
    setLoadingId(user.id)
    setActionError(null)
    setFeedback(null)
    try {
      const result = user.is_active
        ? await deactivateUser(user.id)
        : await activateUser(user.id)
      if (result.success) {
        setFeedback(user.is_active ? 'Usuario desactivado' : 'Usuario activado')
        onRefresh()
      } else {
        setActionError(result.error ?? 'Error al actualizar el usuario')
      }
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Error al actualizar el usuario')
    } finally {
      setLoadingId(null)
      setPendingConfirm(null)
    }
  }

  if (users.length === 0) {
    return (
      <div className="rounded-2xl border border-[#E4E7E1] bg-white p-10 text-center">
        <p className="text-sm font-semibold text-[#16211C]">
          No hay usuarios con los filtros seleccionados
        </p>
        <p className="mt-1 text-xs text-[#5B6760]">
          Cambia los filtros de rol o estado para ver otros registros.
        </p>
      </div>
    )
  }

  return (
    <div className="overflow-hidden rounded-2xl border border-[#E4E7E1] bg-white">
      {actionError && (
        <div className="border-b border-red-200 bg-red-50 px-4 py-2.5 text-sm text-[#B3261E]">
          {actionError}
        </div>
      )}
      {feedback && (
        <div className="border-b border-[#0D6E4F]/20 bg-[#E3F2EB] px-4 py-2.5 text-sm font-medium text-[#0D6E4F]">
          {feedback}
        </div>
      )}

      <div className="overflow-x-auto">
        <Table>
          <TableHeader>
            <TableRow className="bg-[#F5F6F3]/70">
              <TableHead>Nombre</TableHead>
              <TableHead>Correo</TableHead>
              <TableHead>Teléfono</TableHead>
              <TableHead>Rol</TableHead>
              <TableHead>Viajes totales</TableHead>
              <TableHead>Estado</TableHead>
              <TableHead>Registro</TableHead>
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
                  <TableCell className="font-medium text-[#16211C]">
                    {user.full_name || 'Sin nombre'}
                  </TableCell>
                  <TableCell className="text-sm text-[#5B6760]">
                    {user.email ?? '—'}
                  </TableCell>
                  <TableCell className="text-sm text-[#5B6760]">
                    {user.phone ?? '—'}
                  </TableCell>
                  <TableCell>
                    <span
                      className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        ROLE_COLOR[user.role] ?? 'bg-gray-100 text-gray-700'
                      }`}
                    >
                      {ROLE_LABEL[user.role] ?? user.role}
                    </span>
                  </TableCell>
                  <TableCell className="font-medium text-[#16211C]">
                    {user.total_trips}
                  </TableCell>
                  <TableCell>
                    <span
                      className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        user.is_active
                          ? 'bg-[#E3F2EB] text-[#0D6E4F]'
                          : 'bg-[#FDECEC] text-[#B3261E]'
                      }`}
                    >
                      <span
                        className={`h-1.5 w-1.5 rounded-full ${
                          user.is_active ? 'bg-[#0D6E4F]' : 'bg-[#B3261E]'
                        }`}
                      />
                      {user.is_active ? 'Activo' : 'Inactivo'}
                    </span>
                  </TableCell>
                  <TableCell className="text-sm text-[#5B6760]">
                    {dateFormatted}
                  </TableCell>
                  <TableCell>
                    {user.role !== 'admin' && (
                      <button
                        type="button"
                        onClick={() =>
                          user.is_active
                            ? setPendingConfirm(user)
                            : executeToggleActive(user)
                        }
                        disabled={isLoading}
                        className={`min-h-[36px] rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors ${
                          user.is_active
                            ? 'bg-[#FDECEC] text-[#B3261E] hover:bg-red-100'
                            : 'bg-[#E3F2EB] text-[#0D6E4F] hover:bg-[#d3ebe0]'
                        } disabled:opacity-50`}
                      >
                        {isLoading
                          ? 'Procesando...'
                          : user.is_active
                          ? 'Desactivar'
                          : 'Activar'}
                      </button>
                    )}
                  </TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
      </div>

      {/* Confirmación antes de desactivar cuenta */}
      {pendingConfirm && (
        <div
          role="dialog"
          aria-modal="true"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
        >
          <div className="w-full max-w-md rounded-2xl border border-[#E4E7E1] bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-[#16211C]">Desactivar usuario</h3>
            <p className="mt-2 text-sm text-[#5B6760]">
              ¿Seguro que quieres desactivar la cuenta de{' '}
              <span className="font-semibold text-[#16211C]">
                {pendingConfirm.full_name || pendingConfirm.email}
              </span>
              ? No podrá usar RideApp hasta que la reactives.
            </p>
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setPendingConfirm(null)}
                className="min-h-[44px] rounded-xl border border-[#E4E7E1] bg-white px-4 text-sm font-medium text-[#16211C] hover:bg-[#F5F6F3]"
              >
                Cancelar
              </button>
              <button
                type="button"
                disabled={loadingId === pendingConfirm.id}
                onClick={() => executeToggleActive(pendingConfirm)}
                className="min-h-[44px] rounded-xl bg-[#B3261E] px-4 text-sm font-semibold text-white hover:bg-red-700 disabled:opacity-50"
              >
                {loadingId === pendingConfirm.id ? 'Desactivando...' : 'Desactivar'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
