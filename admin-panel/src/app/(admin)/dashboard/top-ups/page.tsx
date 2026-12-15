'use client'

import { useState } from 'react'
import { RefreshCw } from 'lucide-react'
import TopUpsTable from '@/components/top-ups/TopUpsTable'
import { useTopUps } from '@/hooks/useTopUps'

const FILTER_OPTIONS = [
  { value: 'pending', label: 'Pendientes' },
  { value: 'approved', label: 'Aprobadas' },
  { value: 'rejected', label: 'Rechazadas' },
  { value: 'todos', label: 'Todas' },
]

export default function TopUpsPage() {
  const [statusFilter, setStatusFilter] = useState('pending')
  const { topUps, pendingCount, isLoading, error, refetch } = useTopUps({
    status: statusFilter,
  })

  return (
    <div className="mx-auto max-w-[1360px] space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-[#E4EAE6] pb-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[#111C18]">
            Recargas de Saldo
          </h1>
          <p className="mt-1 text-sm text-[#64746C]">
            Revisa comprobantes de transferencia o depósito y acredita el saldo de los pasajeros.
          </p>
        </div>

        <button
          type="button"
          onClick={refetch}
          disabled={isLoading}
          className="inline-flex h-9 items-center gap-2 rounded-lg border border-[#E4EAE6] bg-white px-3.5 text-xs font-semibold text-[#111C18] hover:bg-[#F4F7F5] disabled:opacity-50"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${isLoading ? 'animate-spin' : ''}`} />
          Actualizar
        </button>
      </div>

      {/* Filtros en píldoras */}
      <div className="flex flex-wrap gap-2">
        {FILTER_OPTIONS.map((opt) => {
          const active = statusFilter === opt.value
          return (
            <button
              key={opt.value}
              type="button"
              onClick={() => setStatusFilter(opt.value)}
              className={`inline-flex h-9 items-center gap-2 rounded-lg border px-3.5 text-xs font-semibold transition-colors ${
                active
                  ? 'border-[#0B5D2E] bg-[#0B5D2E] text-white'
                  : 'border-[#E4EAE6] bg-white text-[#4B5A53] hover:bg-[#F4F7F5]'
              }`}
            >
              {opt.label}
              {opt.value === 'pending' && pendingCount > 0 && (
                <span className="rounded-full bg-[#FFD600] px-1.5 py-0.5 text-[10px] font-bold text-[#141C18]">
                  {pendingCount}
                </span>
              )}
            </button>
          )
        })}
      </div>

      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-[#B91C1C]">
          {error}
        </div>
      )}

      {isLoading ? (
        <div className="rounded-2xl border border-[#E4EAE6] bg-white p-10 text-center text-sm text-[#64746C]">
          Cargando solicitudes de recarga...
        </div>
      ) : (
        <TopUpsTable topUps={topUps} onRefresh={refetch} />
      )}
    </div>
  )
}
