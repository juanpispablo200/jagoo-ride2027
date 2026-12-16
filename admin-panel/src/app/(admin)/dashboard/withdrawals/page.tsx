'use client'

import { useState } from 'react'
import { RefreshCw } from 'lucide-react'
import WithdrawalsTable from '@/components/withdrawals/WithdrawalsTable'
import PageHero from '@/components/layout/PageHero'
import { useWithdrawals } from '@/hooks/useWithdrawals'

const FILTER_OPTIONS = [
  { value: 'pending', label: 'Pendientes' },
  { value: 'paid', label: 'Pagados' },
  { value: 'rejected', label: 'Rechazados' },
  { value: 'todos', label: 'Todos' },
]

export default function WithdrawalsPage() {
  const [statusFilter, setStatusFilter] = useState('pending')
  const { withdrawals, pendingCount, isLoading, error, refetch } = useWithdrawals({
    status: statusFilter,
  })

  return (
    <div className="space-y-6">
      <PageHero
        badge="Pagos a Socios"
        title="Finanzas de Conductores"
        description="Revisa solicitudes de retiro, realiza transferencias bancarias y adjunta el comprobante de pago."
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <div className="flex items-center gap-1 rounded-xl bg-black/20 p-1 backdrop-blur-sm">
              {FILTER_OPTIONS.map((opt) => {
                const active = statusFilter === opt.value
                return (
                  <button
                    key={opt.value}
                    type="button"
                    onClick={() => setStatusFilter(opt.value)}
                    className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition-all ${
                      active
                        ? 'bg-[#FFD026] text-[#07361B] shadow-sm'
                        : 'text-[#D6EAE0] hover:bg-white/10 hover:text-white'
                    }`}
                  >
                    {opt.label}
                    {opt.value === 'pending' && pendingCount > 0 && (
                      <span
                        className={`rounded-full px-1.5 py-0.5 text-[10px] font-bold ${
                          active ? 'bg-[#07361B] text-white' : 'bg-[#FFD026] text-[#07361B]'
                        }`}
                      >
                        {pendingCount}
                      </span>
                    )}
                  </button>
                )
              })}
            </div>

            <button
              type="button"
              onClick={refetch}
              disabled={isLoading}
              className="inline-flex items-center gap-1.5 rounded-xl bg-white/10 px-3.5 py-2 text-xs font-semibold text-white ring-1 ring-white/20 transition-colors hover:bg-white/20 disabled:opacity-50"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${isLoading ? 'animate-spin' : ''}`} />
              Actualizar
            </button>
          </div>
        }
      />

      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-[#B91C1C]">
          {error}
        </div>
      )}

      {isLoading ? (
        <div className="space-y-3 rounded-2xl border border-[#E2EAE5] bg-white p-6">
          {[1, 2, 3].map((i) => (
            <div key={i} className="h-12 w-full animate-pulse rounded-xl bg-[#F4F7F5]" />
          ))}
        </div>
      ) : (
        <WithdrawalsTable withdrawals={withdrawals} onRefresh={refetch} />
      )}
    </div>
  )
}
