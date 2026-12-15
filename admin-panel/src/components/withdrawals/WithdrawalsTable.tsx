'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { Check, Copy, Eye, Upload, X } from 'lucide-react'
import { WithdrawalRequest } from '@/types/database.types'
import { markWithdrawalPaid, rejectWithdrawal } from '@/actions/withdrawals'
import ReceiptZoomModal from '@/components/shared/ReceiptZoomModal'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'

interface WithdrawalsTableProps {
  withdrawals: WithdrawalRequest[]
  onRefresh: () => void
}

const STATUS_CONFIG: Record<string, { label: string; color: string }> = {
  pending: { label: 'Pendiente', color: 'bg-[#FFF8D6] text-[#141C18]' },
  paid: { label: 'Pagado', color: 'bg-[#EDF6F1] text-[#0B5D2E]' },
  rejected: { label: 'Rechazado', color: 'bg-[#FDECEC] text-[#B91C1C]' },
}

export default function WithdrawalsTable({ withdrawals, onRefresh }: WithdrawalsTableProps) {
  const router = useRouter()
  const [payingRequest, setPayingRequest] = useState<WithdrawalRequest | null>(null)
  const [receiptFile, setReceiptFile] = useState<File | null>(null)
  const [rejectingRequest, setRejectingRequest] = useState<WithdrawalRequest | null>(null)
  const [rejectReason, setRejectReason] = useState('')
  const [previewReceipt, setPreviewReceipt] = useState<{ url: string; subtitle: string } | null>(null)
  const [copiedId, setCopiedId] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [actionError, setActionError] = useState<string | null>(null)
  const [feedback, setFeedback] = useState<string | null>(null)

  const handleCopyBank = async (w: WithdrawalRequest) => {
    const text = `${w.bank} | ${w.account_type} | ${w.account_number} | CI: ${w.holder_id_number}`
    await navigator.clipboard.writeText(text)
    setCopiedId(w.id)
    setTimeout(() => setCopiedId(null), 2000)
  }

  const handleMarkPaid = async () => {
    if (!payingRequest) return
    if (!receiptFile) {
      setActionError('Debes adjuntar el comprobante de transferencia bancaria.')
      return
    }
    setIsSubmitting(true)
    setActionError(null)
    setFeedback(null)
    try {
      const fd = new FormData()
      fd.append('requestId', payingRequest.id)
      fd.append('receipt', receiptFile)
      const result = await markWithdrawalPaid(fd)
      if (!result.success) {
        setActionError(result.error ?? 'Error al marcar retiro como pagado')
      } else {
        setFeedback(`Retiro de $${payingRequest.amount.toFixed(2)} marcado como pagado.`)
        setPayingRequest(null)
        setReceiptFile(null)
        onRefresh()
        router.refresh()
      }
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Error al procesar pago')
    } finally {
      setIsSubmitting(false)
    }
  }

  const handleReject = async () => {
    if (!rejectingRequest) return
    if (!rejectReason.trim()) {
      setActionError('Debes escribir el motivo del rechazo.')
      return
    }
    setIsSubmitting(true)
    setActionError(null)
    setFeedback(null)
    try {
      const result = await rejectWithdrawal(rejectingRequest.id, rejectReason.trim())
      if (!result.success) {
        setActionError(result.error ?? 'Error al rechazar retiro')
      } else {
        setFeedback(`Retiro rechazado y saldo devuelto al conductor ($${rejectingRequest.amount.toFixed(2)}).`)
        setRejectingRequest(null)
        setRejectReason('')
        onRefresh()
        router.refresh()
      }
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Error al rechazar retiro')
    } finally {
      setIsSubmitting(false)
    }
  }

  if (withdrawals.length === 0) {
    return (
      <div className="rounded-2xl border border-[#E4EAE6] bg-white p-10 text-center">
        <p className="text-sm font-semibold text-[#111C18]">
          No hay solicitudes de retiro con este filtro
        </p>
        <p className="mt-1 text-xs text-[#64746C]">
          Cuando un conductor solicite un retiro aparecerá aquí para su transferencia.
        </p>
      </div>
    )
  }

  return (
    <>
      {previewReceipt && (
        <ReceiptZoomModal
          title="Comprobante de transferencia"
          subtitle={previewReceipt.subtitle}
          imageUrl={previewReceipt.url}
          onClose={() => setPreviewReceipt(null)}
        />
      )}

      {/* Modal Marcar como pagado */}
      {payingRequest && (
        <div role="dialog" aria-modal="true" className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4">
          <div className="w-full max-w-md rounded-2xl border border-[#E4EAE6] bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-[#111C18]">Marcar retiro como pagado</h3>
            <p className="mt-1 text-sm text-[#64746C]">
              Conductor: <strong className="text-[#111C18]">{payingRequest.profiles?.full_name ?? '—'}</strong> · Monto:{' '}
              <strong className="text-[#0B5D2E]">${payingRequest.amount.toFixed(2)}</strong>
            </p>
            <div className="mt-3 rounded-xl bg-[#F8FAF9] p-3 text-xs text-[#4B5A53]">
              {payingRequest.bank} · Cuenta {payingRequest.account_type} ·{' '}
              <span className="font-mono font-semibold text-[#111C18]">{payingRequest.account_number}</span> · CI{' '}
              {payingRequest.holder_id_number}
            </div>

            <div className="mt-4">
              <label className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-[#4B5A53]">
                Comprobante de transferencia (obligatorio)
              </label>
              <label className="flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed border-[#D6DDD9] bg-[#F8FAF9] p-5 text-center hover:border-[#0B5D2E]">
                <Upload className="mb-2 h-6 w-6 text-[#0B5D2E]" />
                <span className="text-xs font-semibold text-[#111C18]">
                  {receiptFile ? receiptFile.name : 'Haz clic para subir imagen del comprobante'}
                </span>
                <input
                  type="file"
                  accept="image/*"
                  className="hidden"
                  onChange={(e) => {
                    setReceiptFile(e.target.files?.[0] ?? null)
                    setActionError(null)
                  }}
                />
              </label>
            </div>

            {actionError && <p className="mt-3 text-xs font-medium text-[#B91C1C]">{actionError}</p>}

            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => { setPayingRequest(null); setReceiptFile(null); setActionError(null) }}
                className="h-10 rounded-lg border border-[#E4EAE6] px-4 text-sm font-medium text-[#111C18] hover:bg-[#F4F7F5]"
              >
                Cancelar
              </button>
              <button
                type="button"
                disabled={isSubmitting || !receiptFile}
                onClick={handleMarkPaid}
                className="h-10 rounded-lg bg-[#0B5D2E] px-4 text-sm font-semibold text-white hover:bg-[#084924] disabled:opacity-50"
              >
                {isSubmitting ? 'Registrando pago...' : 'Confirmar pago'}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Modal Rechazar retiro */}
      {rejectingRequest && (
        <div role="dialog" aria-modal="true" className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4">
          <div className="w-full max-w-md rounded-2xl border border-[#E4EAE6] bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-[#111C18]">Rechazar retiro</h3>
            <p className="mt-1 text-sm text-[#64746C]">
              Al rechazar este retiro de <strong className="text-[#111C18]">${rejectingRequest.amount.toFixed(2)}</strong>,
              el saldo se devolverá automáticamente a la billetera del conductor.
            </p>
            <div className="mt-4">
              <label className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-[#4B5A53]">
                Motivo del rechazo (obligatorio)
              </label>
              <textarea
                value={rejectReason}
                onChange={(e) => { setRejectReason(e.target.value); setActionError(null) }}
                rows={3}
                placeholder="Ej. Número de cuenta incorrecto o cédula no coincide con el titular"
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
                onClick={handleReject}
                className="h-10 rounded-lg bg-[#DC2626] px-4 text-sm font-semibold text-white hover:bg-[#B91C1C] disabled:opacity-50"
              >
                {isSubmitting ? 'Rechazando...' : 'Rechazar y devolver saldo'}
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
        {actionError && !payingRequest && !rejectingRequest && (
          <div className="border-b border-red-200 bg-red-50 px-4 py-2.5 text-sm text-[#B91C1C]">
            {actionError}
          </div>
        )}

        <div className="overflow-x-auto">
          <Table>
            <TableHeader>
              <TableRow className="bg-[#F8FAF9]">
                <TableHead>Conductor</TableHead>
                <TableHead>Monto</TableHead>
                <TableHead>Datos bancarios</TableHead>
                <TableHead>Fecha</TableHead>
                <TableHead>Estado</TableHead>
                <TableHead>Acciones</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {withdrawals.map((w) => {
                const statusConfig = STATUS_CONFIG[w.status] ?? { label: w.status, color: 'bg-gray-100 text-gray-700' }
                const dateFormatted = new Date(w.created_at).toLocaleDateString('es-EC', {
                  day: '2-digit',
                  month: 'short',
                  year: 'numeric',
                  hour: '2-digit',
                  minute: '2-digit',
                })

                return (
                  <TableRow key={w.id}>
                    <TableCell>
                      <p className="font-semibold text-[#111C18]">{w.profiles?.full_name ?? '—'}</p>
                      {w.profiles?.phone && (
                        <p className="text-xs text-[#64746C]">{w.profiles.phone}</p>
                      )}
                    </TableCell>
                    <TableCell className="font-bold tabular-nums text-[#0B5D2E]">
                      ${Number(w.amount).toFixed(2)}
                    </TableCell>
                    <TableCell>
                      <div className="flex items-start justify-between gap-2">
                        <div className="text-xs leading-relaxed">
                          <p className="font-semibold text-[#111C18]">
                            {w.bank} · <span className="capitalize">{w.account_type}</span>
                          </p>
                          <p className="font-mono text-[#4B5A53]">
                            Cta: {w.account_number} · CI: {w.holder_id_number}
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={() => handleCopyBank(w)}
                          title="Copiar datos bancarios"
                          className="inline-flex h-7 flex-shrink-0 items-center gap-1 rounded-md border border-[#E4EAE6] bg-[#F8FAF9] px-2 text-[11px] font-semibold text-[#4B5A53] hover:bg-[#EDF6F1] hover:text-[#0B5D2E]"
                        >
                          <Copy className="h-3 w-3" />
                          {copiedId === w.id ? 'Copiado' : 'Copiar'}
                        </button>
                      </div>
                    </TableCell>
                    <TableCell className="text-xs text-[#64746C]">{dateFormatted}</TableCell>
                    <TableCell>
                      <span className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${statusConfig.color}`}>
                        {statusConfig.label}
                      </span>
                      {w.status === 'rejected' && w.reject_reason && (
                        <p className="mt-1 max-w-[180px] truncate text-[11px] text-[#B91C1C]" title={w.reject_reason}>
                          {w.reject_reason}
                        </p>
                      )}
                    </TableCell>
                    <TableCell>
                      {w.status === 'pending' ? (
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => { setActionError(null); setReceiptFile(null); setPayingRequest(w) }}
                            className="inline-flex h-8 items-center gap-1 rounded-lg bg-[#0B5D2E] px-2.5 text-xs font-semibold text-white hover:bg-[#084924]"
                          >
                            <Check className="h-3.5 w-3.5" />
                            Marcar pagado
                          </button>
                          <button
                            type="button"
                            onClick={() => { setActionError(null); setRejectReason(''); setRejectingRequest(w) }}
                            className="inline-flex h-8 items-center gap-1 rounded-lg border border-red-200 bg-[#FDECEC] px-2.5 text-xs font-semibold text-[#B91C1C] hover:bg-red-100"
                          >
                            <X className="h-3.5 w-3.5" />
                            Rechazar
                          </button>
                        </div>
                      ) : w.status === 'paid' && w.receipt_signed_url ? (
                        <button
                          type="button"
                          onClick={() =>
                            setPreviewReceipt({
                              url: w.receipt_signed_url!,
                              subtitle: `${w.profiles?.full_name ?? 'Conductor'} · $${Number(w.amount).toFixed(2)} · ${w.bank}`,
                            })
                          }
                          className="inline-flex items-center gap-1.5 rounded-lg border border-[#E4EAE6] bg-[#F8FAF9] px-2.5 py-1.5 text-xs font-semibold text-[#0B5D2E] hover:bg-[#EDF6F1]"
                        >
                          <Eye className="h-3.5 w-3.5" />
                          Ver comprobante
                        </button>
                      ) : (
                        <span className="text-xs text-[#83948B]">Procesado</span>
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
