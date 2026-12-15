'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import { adminCancelTrip } from '@/actions/trips'

export default function CancelTripButton({
  tripId,
  status,
}: {
  tripId: string
  status: string
}) {
  const router = useRouter()
  const [open, setOpen] = useState(false)
  const [reason, setReason] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const canCancel = ['requested', 'accepted', 'driver_arrived', 'in_progress'].includes(status)
  if (!canCancel) return null

  const handleConfirm = async () => {
    if (!reason.trim()) {
      setError('El motivo de cancelación es obligatorio.')
      return
    }
    setLoading(true)
    setError(null)
    const res = await adminCancelTrip(tripId, reason)
    setLoading(false)
    if (!res.success) {
      setError(res.error ?? 'Error al cancelar el viaje')
      return
    }
    setOpen(false)
    setReason('')
    router.refresh()
  }

  return (
    <>
      <button
        type="button"
        onClick={() => setOpen(true)}
        className="rounded-xl border border-red-200 bg-red-50 px-4 py-2 text-xs font-bold text-[#B3261E] transition-colors hover:bg-red-100"
      >
        Cancelar viaje
      </button>

      {open && (
        <div
          role="dialog"
          aria-modal="true"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4"
        >
          <div className="w-full max-w-md rounded-2xl border border-[#E4EAE6] bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-[#111C18]">
              Cancelar viaje administrativamente
            </h3>
            <p className="mt-1 text-xs text-[#5A6B60]">
              Esta acción cerrará el viaje de inmediato y quedará registrada en auditoría.
            </p>
            <textarea
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              rows={3}
              placeholder="Ej. Conductor sin respuesta / incidente reportado"
              className="mt-4 w-full rounded-xl border border-[#E4EAE6] bg-[#F8FAF9] p-3 text-sm text-[#111C18] focus:border-[#0B5D2E] focus:bg-white focus:outline-none"
            />
            {error && <p className="mt-2 text-xs text-[#B3261E]">{error}</p>}
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => {
                  setOpen(false)
                  setError(null)
                }}
                className="rounded-xl border border-[#E4EAE6] bg-white px-4 py-2 text-xs font-semibold text-[#111C18] hover:bg-[#F8FAF9]"
              >
                Volver
              </button>
              <button
                type="button"
                disabled={loading}
                onClick={handleConfirm}
                className="rounded-xl bg-[#B3261E] px-4 py-2 text-xs font-bold text-white hover:bg-red-700 disabled:opacity-50"
              >
                {loading ? 'Cancelando...' : 'Confirmar cancelación'}
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  )
}
