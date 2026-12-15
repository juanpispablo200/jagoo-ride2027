'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { Check, Eye, X } from 'lucide-react'
import { TopUpRequest } from '@/types/database.types'
import { approveTopUp, rejectTopUp } from '@/actions/top-ups'
import ReceiptZoomModal from '@/components/shared/ReceiptZoomModal'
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
  pending: { label: 'Pendiente', color: 'bg-[#FFF8D6] text-[#141C18]' },
  approved: { label: 'Aprobada', color: 'bg-[#EDF6F1] text-[#0B5D2E]' },
  rejected: { label: 'Rechazada', color: 'bg-[#FDECEC] text-[#B91C1C]' },
}

export default function TopUpsTable({ topUps, onRefresh }: TopUpsTableProps) {
  const router = useRouter()
  const [confirmApprove, setConfirmApprove] = useState<TopUpRequest | null>(null)
  const [rejectingRequest, setRejectingRequest] = useState<TopUpRequest | null>(null)
  const [rejectReason, setRejectReason] = useState('')
  const [previewReceipt, setPreviewReceipt] = useState<{ url: string; subtitle: string } | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)
  const [feedback, setFeedback] = useState<string | null>(null)

  const handleConfirmApprove = async () => {
    if (!confirmApprove) return
    setIsSubmitting(true)
    setActionError(null)
    setFeedback(null)
    try {
      const result = await approveTopUp(confirmApprove.id)
      if (!result.success) {
        setActionError(result.error ?? 'Error al aprobar la recarga')
      } else {
        setFeedback(`Recarga de $${confirmApprove.amount.toFixed(2)} aprobada y acreditada.`)
        setConfirmApprove(null)
        onRefresh()
        router.refresh()
      }
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Error al aprobar la recarga')
    } finally {
      setIsSubmitting(false)
    }
  }

  const handleConfirmReject = async () => {
    if (!rejectingRequest) return
    if (!rejectReason.trim()) {
      setActionError('Debes escribir el motivo del rechazo.')
      return
    }
    setIsSubmitting(true)
    setActionError(null)
    setFeedback(null)
    try {
      const result = await rejectTopUp(rejectingRequest.id, rejectReason.trim())
      if (!result.success) {
        setActionError(result.error ?? 'Error al rechazar la recarga')
      } else {
        setFeedback('Solicitud rechazada y notificada al usuario.')
        setRejectingRequest(null)
        setRejectReason('')
        onRefresh()
        router.refresh()
      }
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Error al rechazar la recarga')
    } finally {
      setIsSubmitting(false)
    }
  }

  if (topUps.length === 0) {
    return (
      <div className="rounded-2xl border border-[#E4EAE6] bg-white p-10 text-center">
        <p className="text-sm font-semibold text-[#111C18]">
          No hay solicitudes de recarga con este filtro
        </p>
        <p className="mt-1 text-xs text-[#64746C]">
          Cambia el filtro superior para revisar recargas aprobadas o rechazadas.
        </p>
      </div>
    )
  }

  return (
    <>
      {previewReceipt && (
        <ReceiptZoomModal
          title="Comprobante de recarga"
          subtitle={previewReceipt.subtitle}
          imageUrl={previewReceipt.url}
          onClose={() => setPreviewReceipt(null)}
        />
      )}

      {/* Modal confirmación Aprobar */}
      {confirmApprove && (
        <div role="dialog" aria-modal="true" className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4">
          <div className="w-full max-w-md rounded-2xl border border-[#E4EAE6] bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-[#111C18]">Confirmar aprobación</h3>
            <p className="mt-2 text-sm text-[#4B5A53]">
              ¿Confirmas que recibiste{' '}
              <strong className="text-[#0B5D2E]">${confirmApprove.amount.toFixed(2)}</strong> de{' '}
              <strong className="text-[#111C18]">{confirmApprove.profiles?.full_name ?? 'Usuario'}</strong>{' '}
              (Ref: <span className="font-mono">{confirmApprove.reference || '—'}</span>)? Se acreditará de inmediato en su billetera.
            </p>
            {actionError && <p className="mt-3 text-xs font-medium text-[#B91C1C]">{actionError}</p>}
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => { setConfirmApprove(null); setActionError(null) }}
                className="h-10 rounded-lg border border-[#E4EAE6] px-4 text-sm font-medium text-[#111C18] hover:bg-[#F4F7F5]"
              >
                Cancelar
              </button>
              <button
                type="button"
                disabled={isSubmitting}
                onClick={handleConfirmApprove}
                className="h-10 rounded-lg bg-[#0B5D2E] px-4 text-sm font-semibold text-white hover:bg-[#084924] disabled:opacity-50"
              >
                {isSubmitting ? 'Aprobando...' : 'Sí, aprobar recarga'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Modal Rechazar con motivo obligatorio */}
      {rejectingRequest && (
        <div role="dialog" aria-modal="true" className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4">
          <div className="w-full max-w-md rounded-2xl border border-[#E4EAE6] bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-[#111C18]">Rechazar recarga</h3>
            <p className="mt-1 text-sm text-[#64746C]">
              Usuario: <strong className="text-[#111C18]">{rejectingRequest.profiles?.full_name ?? '—'}</strong> · Monto:{' '}
              <strong className="text-[#111C18]">${rejectingRequest.amount.toFixed(2)}</strong>
            </p>
            <div className="mt-4">
              <label className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-[#4B5A53]">
                Motivo del rechazo (obligatorio)
              </label>
              <textarea
                value={rejectReason}
                onChange={(e) => { setRejectReason(e.target.value); setActionError(null) }}
                rows={3}
                placeholder="Ej. Comprobante ilegible o referencia no coincide con el estado de cuenta"
                className="w-full rounded-xl border border-[#E4EAE6] px-3 py-2 text-sm text-[#111C18] focus:border-[#0B5D2E] focus:outline-none"
              />
            </div>
            {actionError && <p className="mt-2 text-xs font-medium text-[#B91C1C]">{actionError}</p>}
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => { setRejectingRequest(null); setRejectReason(''); setActionError(null) }}
                className="h-10 rounded-lg border border-[#E4EAE6] px-4 text-sm font-medium text-[#111C18] hover:bg-[#F4F7F5]"
              >
                Cancelar
              </button>
              <button
                type="button"
                disabled={isSubmitting || !rejectReason.trim()}
                onClick={handleConfirmReject}
                className="h-10 rounded-lg bg-[#DC2626] px-4 text-sm font-semibold text-white hover:bg-[#B91C1C] disabled:opacity-50"
              >
                {isSubmitting ? 'Rechazando...' : 'Confirmar rechazo'}
              </button>
            </div>
          </div>
        </div>
      )}

      <div className="overflow-hidden rounded-2xl border border-[#E4EAE6] bg-white">
        {feedback && (
          <div className="border-b border-[#0B5D2E]/20 bg-[#EDF6F1] px-4 py-2.5 text-sm font-medium text-[#0B5D2E]">
            {feedback}
          </div>
        )}
        {actionError && !confirmApprove && !rejectingRequest && (
          <div className="border-b border-red-200 bg-red-50 px-4 py-2.5 text-sm text-[#B91C1C]">
            {actionError}
          </div>
        )}

        <div className="overflow-x-auto">
          <Table>
            <TableHeader>
              <TableRow className="bg-[#F8FAF9]">
                <TableHead>Usuario</TableHead>
                <TableHead>Monto</TableHead>
                <TableHead>Método</TableHead>
                <TableHead>Referencia</TableHead>
                <TableHead>Comprobante</TableHead>
                <TableHead>Fecha</TableHead>
                <TableHead>Estado</TableHead>
                <TableHead>Acciones</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {topUps.map((request) => {
                const statusConfig = STATUS_CONFIG[request.status] ?? {
                  label: request.status,
                  color: 'bg-gray-100 text-gray-700',
                }
                const dateFormatted = new Date(request.created_at).toLocaleDateString('es-EC', {
                  day: '2-digit',
                  month: 'short',
                  year: 'numeric',
                  hour: '2-digit',
                  minute: '2-digit',
                })

                return (
                  <TableRow key={request.id}>
                    <TableCell>
                      <p className="font-semibold text-[#111C18]">
                        {request.profiles?.full_name ?? '—'}
                      </p>
                      {request.profiles?.phone && (
                        <p className="text-xs text-[#64746C]">{request.profiles.phone}</p>
                      )}
                    </TableCell>
                    <TableCell className="font-bold tabular-nums text-[#0B5D2E]">
                      ${Number(request.amount).toFixed(2)}
                    </TableCell>
                    <TableCell className="text-sm text-[#111C18]">{request.method}</TableCell>
                    <TableCell className="font-mono text-xs text-[#4B5A53]">
                      {request.reference || '—'}
                    </TableCell>
                    <TableCell>
                      {request.receipt_signed_url ? (
                        <button
                          type="button"
                          onClick={() =>
                            setPreviewReceipt({
                              url: request.receipt_signed_url!,
                              subtitle: `${request.profiles?.full_name ?? 'Usuario'} · $${Number(request.amount).toFixed(2)} · Ref: ${request.reference || 'N/A'}`,
                            })
                          }
                          className="inline-flex items-center gap-1.5 rounded-lg border border-[#E4EAE6] bg-[#F8FAF9] px-2.5 py-1.5 text-xs font-semibold text-[#0B5D2E] hover:bg-[#EDF6F1]"
                        >
                          <Eye className="h-3.5 w-3.5" />
                          Ver foto
                        </button>
                      ) : (
                        <span className="text-xs text-[#83948B]">Sin foto</span>
                      )}
                    </TableCell>
                    <TableCell className="text-xs text-[#64746C]">{dateFormatted}</TableCell>
                    <TableCell>
                      <span className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${statusConfig.color}`}>
                        {statusConfig.label}
                      </span>
                      {request.status === 'rejected' && (request.reject_reason || request.admin_notes) && (
                        <p className="mt-1 max-w-[180px] truncate text-[11px] text-[#B91C1C]" title={request.reject_reason || request.admin_notes || ''}>
                          {request.reject_reason || request.admin_notes}
                        </p>
                      )}
                    </TableCell>
                    <TableCell>
                      {request.status === 'pending' ? (
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => { setActionError(null); setConfirmApprove(request) }}
                            className="inline-flex h-8 items-center gap-1 rounded-lg bg-[#0B5D2E] px-2.5 text-xs font-semibold text-white hover:bg-[#084924]"
                          >
                            <Check className="h-3.5 w-3.5" />
                            Aprobar
                          </button>
                          <button
                            type="button"
                            onClick={() => { setActionError(null); setRejectReason(''); setRejectingRequest(request) }}
                            className="inline-flex h-8 items-center gap-1 rounded-lg border border-red-200 bg-[#FDECEC] px-2.5 text-xs font-semibold text-[#B91C1C] hover:bg-red-100"
                          >
                            <X className="h-3.5 w-3.5" />
                            Rechazar
                          </button>
                        </div>
                      ) : (
                        <span className="text-xs text-[#83948B]">Procesada</span>
                      )}
                    </TableCell>
                  </TableRow>
                )
              })}
            </TableBody>
          </Table>
        </div>
      </div>
    </>
  )
}
