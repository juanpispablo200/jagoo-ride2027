'use client'

import { useState } from 'react'
import { TopUpRequest } from '@/types/database.types'
import { approveTopUp, rejectTopUp } from '@/actions/top-ups'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'

interface TopUpsTableProps {
  topUps: TopUpRequest[]
  onRefresh: () => void
}

const STATUS_CONFIG: Record<string, { label: string; color: string }> = {
  pending: { label: 'Pendiente', color: 'bg-yellow-100 text-yellow-800' },
  approved: { label: 'Aprobada', color: 'bg-green-100 text-green-800' },
  rejected: { label: 'Rechazada', color: 'bg-red-100 text-red-700' },
}

interface RejectModalProps {
  request: TopUpRequest
  onClose: () => void
  onRejected: () => void
}

function RejectModal({ request, onClose, onRejected }: RejectModalProps) {
  const [notes, setNotes] = useState('')
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const user = (request as unknown as { profiles?: { full_name: string } }).profiles

  const handleReject = async () => {
    setIsLoading(true)
    setError(null)
    try {
      const result = await rejectTopUp(request.id, notes)
      if (result.success) {
        onRejected()
      } else {
        setError(result.error ?? 'Error al rechazar')
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al rechazar')
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40">
      <div className="w-full max-w-md rounded-xl bg-white p-6 shadow-xl">
        <h3 className="mb-2 text-lg font-bold">Rechazar solicitud</h3>
        <p className="mb-4 text-sm text-gray-600">
          Usuario: <strong>{user?.full_name ?? '—'}</strong> — Monto: <strong>${request.amount.toFixed(2)}</strong>
        </p>
        <div className="mb-4">
          <label className="mb-1 block text-sm font-medium">Motivo de rechazo (opcional)</label>
          <textarea
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            rows={3}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-red-500"
            placeholder="Escribe el motivo..."
          />
        </div>
        {error && <p className="mb-3 text-sm text-red-600">{error}</p>}
        <div className="flex justify-end gap-2">
          <button onClick={onClose} className="rounded-md px-4 py-2 text-sm text-gray-600 hover:bg-gray-100">
            Cancelar
          </button>
          <button
            onClick={handleReject}
            disabled={isLoading}
            className="rounded-md bg-red-600 px-4 py-2 text-sm text-white hover:bg-red-700 disabled:opacity-50"
          >
            {isLoading ? 'Procesando...' : 'Rechazar'}
          </button>
        </div>
      </div>
    </div>
  )
}

export default function TopUpsTable({ topUps, onRefresh }: TopUpsTableProps) {
  const [approvingId, setApprovingId] = useState<string | null>(null)
  const [rejectingRequest, setRejectingRequest] = useState<TopUpRequest | null>(null)
  const [approveError, setApproveError] = useState<string | null>(null)

  const handleApprove = async (request: TopUpRequest) => {
    setApprovingId(request.id)
    setApproveError(null)
    try {
      const result = await approveTopUp(request.id)
      if (result.success) {
        onRefresh()
      } else {
        setApproveError(result.error ?? 'Error al aprobar la recarga')
      }
    } catch (err) {
      setApproveError(err instanceof Error ? err.message : 'Error al aprobar la recarga')
    } finally {
      setApprovingId(null)
    }
  }

  if (topUps.length === 0) {
    return (
      <div className="rounded-md border bg-white p-8 text-center text-muted-foreground">
        No hay solicitudes de recarga con los filtros seleccionados.
      </div>
    )
  }

  return (
    <>
      {rejectingRequest && (
        <RejectModal
          request={rejectingRequest}
          onClose={() => setRejectingRequest(null)}
          onRejected={() => { setRejectingRequest(null); onRefresh() }}
        />
      )}

      <div className="rounded-md border bg-white">
        {approveError && (
          <p className="px-4 py-2 text-sm text-red-600">{approveError}</p>
        )}
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Usuario</TableHead>
              <TableHead>Monto</TableHead>
              <TableHead>Método</TableHead>
              <TableHead>Fecha</TableHead>
              <TableHead>Estado</TableHead>
              <TableHead>Acciones</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {topUps.map((request) => {
              const statusConfig = STATUS_CONFIG[request.status] ?? { label: request.status, color: 'bg-gray-100' }
              const user = (request as unknown as { profiles?: { full_name: string } }).profiles
              const isApproving = approvingId === request.id

              const dateFormatted = new Date(request.created_at).toLocaleDateString('es-EC', {
                day: '2-digit',
                month: 'short',
                year: 'numeric',
                hour: '2-digit',
                minute: '2-digit',
              })

              return (
                <TableRow key={request.id}>
                  <TableCell className="font-medium">{user?.full_name ?? '—'}</TableCell>
                  <TableCell className="font-semibold text-green-700">
                    ${request.amount.toFixed(2)}
                  </TableCell>
                  <TableCell>{request.method}</TableCell>
                  <TableCell className="text-sm text-muted-foreground">{dateFormatted}</TableCell>
                  <TableCell>
                    <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${statusConfig.color}`}>
                      {statusConfig.label}
                    </span>
                  </TableCell>
                  <TableCell>
                    {request.status === 'pending' && (
                      <div className="flex gap-2">
                        <button
                          onClick={() => handleApprove(request)}
                          disabled={isApproving}
                          className="rounded px-2 py-1 text-xs font-medium bg-green-50 text-green-700 hover:bg-green-100 disabled:opacity-50"
                        >
                          {isApproving ? '...' : 'Aprobar'}
                        </button>
                        <button
                          onClick={() => setRejectingRequest(request)}
                          className="rounded px-2 py-1 text-xs font-medium bg-red-50 text-red-700 hover:bg-red-100"
                        >
                          Rechazar
                        </button>
                      </div>
                    )}
                  </TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
      </div>
    </>
  )
}
