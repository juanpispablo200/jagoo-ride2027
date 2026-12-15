'use client'

import { useState, useEffect, useCallback } from 'react'
import ReportsTable from '@/components/reports/ReportsTable'
import { useReports } from '@/hooks/useReports'
import {
  getWalletReportSummary,
  type WalletReportSummary,
} from '@/actions/wallet-reports'
import { ArrowDownCircle, ArrowUpCircle, Wallet } from 'lucide-react'

type PeriodKey = 'today' | '7d' | '30d' | 'all'

function computeDateRange(period: PeriodKey): { from?: string; to?: string } {
  if (period === 'all') return {}
  const now = new Date()
  const start = new Date(now)
  if (period === 'today') {
    start.setHours(0, 0, 0, 0)
  } else if (period === '7d') {
    start.setDate(start.getDate() - 7)
  } else if (period === '30d') {
    start.setDate(start.getDate() - 30)
  }
  return { from: start.toISOString(), to: now.toISOString() }
}

export default function ReportsPage() {
  const [statusFilter, setStatusFilter] = useState('todos')
  const [period, setPeriod] = useState<PeriodKey>('30d')
  const [walletSummary, setWalletSummary] = useState<WalletReportSummary | null>(null)
  const [summaryLoading, setSummaryLoading] = useState(true)
  const [summaryError, setSummaryError] = useState<string | null>(null)

  const { reports, isLoading, error, refetch } = useReports({
    status: statusFilter,
  })

  const fetchWalletSummary = useCallback(async (selectedPeriod: PeriodKey) => {
    setSummaryLoading(true)
    setSummaryError(null)
    try {
      const range = computeDateRange(selectedPeriod)
      const res = await getWalletReportSummary(range)
      if (!res.success || !res.summary) {
        setSummaryError(res.error ?? 'Error al cargar resumen financiero')
        return
      }
      setWalletSummary(res.summary)
    } catch (err) {
      setSummaryError(err instanceof Error ? err.message : 'Error al cargar resumen financiero')
    } finally {
      setSummaryLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchWalletSummary(period)
  }, [period, fetchWalletSummary])

  return (
    <div className="space-y-6">
      {/* Resumen financiero de billeteras */}
      <div className="rounded-2xl border border-[#E4EAE6] bg-white p-5 shadow-sm">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-xl font-bold text-[#141E17]">
              Resumen de Billeteras y Flujo de Dinero
            </h2>
            <p className="text-xs text-[#5A6B60]">
              Totales de recargas aprobadas, retiros pagados y saldo acumulado en billeteras.
            </p>
          </div>

          <div className="flex flex-wrap gap-1.5 rounded-xl bg-[#F2F5F3] p-1">
            {(
              [
                { key: 'today', label: 'Hoy' },
                { key: '7d', label: 'Últimos 7 días' },
                { key: '30d', label: 'Últimos 30 días' },
                { key: 'all', label: 'Todo' },
              ] as const
            ).map((opt) => (
              <button
                key={opt.key}
                type="button"
                onClick={() => setPeriod(opt.key)}
                className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors ${
                  period === opt.key
                    ? 'bg-[#0B5D2E] text-white shadow-sm'
                    : 'text-[#5A6B60] hover:text-[#141E17]'
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
        </div>

        {summaryError && (
          <div className="mb-4 rounded-xl border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
            {summaryError}
          </div>
        )}

        <div className="grid gap-4 sm:grid-cols-3">
          <div className="rounded-xl border border-[#E4EAE6] bg-[#F8FAF9] p-4">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold uppercase tracking-wide text-[#5A6B60]">
                Total Recargado
              </span>
              <ArrowDownCircle className="h-5 w-5 text-[#0B5D2E]" />
            </div>
            <p className="mt-2 text-2xl font-extrabold text-[#0B5D2E]">
              {summaryLoading
                ? '...'
                : `$${Number(walletSummary?.totalRecharged ?? 0).toFixed(2)}`}
            </p>
            <p className="mt-1 text-xs text-[#5A6B60]">
              {summaryLoading
                ? 'Calculando...'
                : `${walletSummary?.rechargesCount ?? 0} recargas aprobadas`}
            </p>
          </div>

          <div className="rounded-xl border border-[#E4EAE6] bg-[#F8FAF9] p-4">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold uppercase tracking-wide text-[#5A6B60]">
                Total Retirado
              </span>
              <ArrowUpCircle className="h-5 w-5 text-[#B45309]" />
            </div>
            <p className="mt-2 text-2xl font-extrabold text-[#141E17]">
              {summaryLoading
                ? '...'
                : `$${Number(walletSummary?.totalWithdrawn ?? 0).toFixed(2)}`}
            </p>
            <p className="mt-1 text-xs text-[#5A6B60]">
              {summaryLoading
                ? 'Calculando...'
                : `${walletSummary?.withdrawalsCount ?? 0} retiros pagados`}
            </p>
          </div>

          <div className="rounded-xl border border-[#FFD600]/60 bg-[#FFFDF2] p-4">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold uppercase tracking-wide text-[#5A6B60]">
                Saldo en Billeteras
              </span>
              <Wallet className="h-5 w-5 text-[#0B5D2E]" />
            </div>
            <p className="mt-2 text-2xl font-extrabold text-[#141E17]">
              {summaryLoading
                ? '...'
                : `$${Number(walletSummary?.totalWalletBalance ?? 0).toFixed(2)}`}
            </p>
            <p className="mt-1 text-xs text-[#5A6B60]">
              {summaryLoading
                ? 'Calculando...'
                : `${walletSummary?.walletsCount ?? 0} billeteras activas`}
            </p>
          </div>
        </div>
      </div>

      <div>
        <h2 className="mb-2 text-2xl font-bold">Gestión de Reportes</h2>
        <p className="mb-4 text-sm text-muted-foreground">
          Revisa y actualiza el estado de los reportes de los usuarios.
        </p>

        {/* Filtros */}
        <div className="mb-4 flex flex-wrap gap-3">
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]"
          >
            <option value="todos">Todos los estados</option>
            <option value="open">Abiertos</option>
            <option value="in_review">En revisión</option>
            <option value="resolved">Resueltos</option>
            <option value="dismissed">Descartados</option>
          </select>
        </div>

        {error && (
          <div className="mb-4 rounded-md bg-red-50 p-3 text-sm text-red-700">{error}</div>
        )}

        {isLoading ? (
          <div className="rounded-md border bg-white p-8 text-center text-muted-foreground">
            Cargando reportes...
          </div>
        ) : (
          <ReportsTable reports={reports} onRefresh={refetch} />
        )}
      </div>
    </div>
  )
}
