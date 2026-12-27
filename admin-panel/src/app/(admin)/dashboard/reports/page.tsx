'use client'

import { useState, useEffect, useCallback } from 'react'
import ReportsTable from '@/components/reports/ReportsTable'
import { useReports } from '@/hooks/useReports'
import {
  getWalletReportSummary,
  type WalletReportSummary,
} from '@/actions/wallet-reports'
import {
  ArrowDownCircle,
  ArrowUpCircle,
  Download,
  RefreshCw,
  ShieldAlert,
  TrendingUp,
  Wallet,
} from 'lucide-react'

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

const PERIOD_OPTIONS: { key: PeriodKey; label: string }[] = [
  { key: 'today', label: 'Hoy' },
  { key: '7d', label: '7 días' },
  { key: '30d', label: '30 días' },
  { key: 'all', label: 'Todo' },
]

const STATUS_FILTERS = [
  { key: 'todos', label: 'Todos' },
  { key: 'open', label: 'Abiertos' },
  { key: 'in_review', label: 'En revisión' },
  { key: 'resolved', label: 'Resueltos' },
  { key: 'dismissed', label: 'Descartados' },
]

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

  const totalRecharged = Number(walletSummary?.totalRecharged ?? 0)
  const totalWithdrawn = Number(walletSummary?.totalWithdrawn ?? 0)
  const totalWalletBalance = Number(walletSummary?.totalWalletBalance ?? 0)
  const netFlow = totalRecharged - totalWithdrawn

  const handleExportCsv = () => {
    const headers = ['ID', 'Tipo', 'Estado', 'Descripción', 'Fecha']
    const rows = reports.map((r) => [
      r.id,
      r.type,
      r.status,
      `"${(r.description ?? '').replace(/"/g, '""')}"`,
      new Date(r.created_at).toISOString(),
    ])
    const csv = [headers.join(','), ...rows.map((row) => row.join(','))].join('\n')
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `tena-se-mueve-reportes-${new Date().toISOString().slice(0, 10)}.csv`
    link.click()
    URL.revokeObjectURL(url)
  }

  return (
    <div className="space-y-6">
      {/* Banner Ejecutivo Superior */}
      <div className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-[#0A532A] via-[#0B5D2E] to-[#0E6E37] p-6 text-white shadow-[0_8px_28px_rgba(11,93,46,0.18)]">
        <div className="pointer-events-none absolute -right-12 -top-12 h-44 w-44 rounded-full bg-[#FFD026]/15 blur-2xl" />
        <div className="relative flex flex-col gap-5 lg:flex-row lg:items-center lg:justify-between">
          <div>
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#FFD026]/20 px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-[#FFD026] ring-1 ring-[#FFD026]/30">
              Centro Financiero y Soporte
            </span>
            <h2 className="mt-2.5 text-2xl font-bold tracking-tight text-white">
              Reportes y Flujo de Dinero
            </h2>
            <p className="mt-1 max-w-xl text-sm text-[#D6EAE0]">
              Monitorea en tiempo real las recargas aprobadas, retiros pagados, saldo custodiado y reportes de usuarios.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <div className="flex items-center gap-1 rounded-xl bg-black/20 p-1 backdrop-blur-sm">
              {PERIOD_OPTIONS.map((opt) => (
                <button
                  key={opt.key}
                  type="button"
                  onClick={() => setPeriod(opt.key)}
                  className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition-all ${
                    period === opt.key
                      ? 'bg-[#FFD026] text-[#07361B] shadow-sm'
                      : 'text-[#D6EAE0] hover:bg-white/10 hover:text-white'
                  }`}
                >
                  {opt.label}
                </button>
              ))}
            </div>

            <button
              type="button"
              onClick={() => {
                fetchWalletSummary(period)
                refetch()
              }}
              className="inline-flex items-center gap-1.5 rounded-xl bg-white/10 px-3.5 py-2 text-xs font-semibold text-white ring-1 ring-white/20 transition-colors hover:bg-white/20"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${summaryLoading || isLoading ? 'animate-spin' : ''}`} />
              Actualizar
            </button>

            <button
              type="button"
              onClick={handleExportCsv}
              className="inline-flex items-center gap-1.5 rounded-xl bg-white px-3.5 py-2 text-xs font-bold text-[#0B5D2E] shadow-sm transition-colors hover:bg-[#FFF9DC]"
            >
              <Download className="h-3.5 w-3.5" />
              Exportar CSV
            </button>
          </div>
        </div>
      </div>

      {summaryError && (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {summaryError}
        </div>
      )}

      {/* 4 Tarjetas KPI Ejecutivas */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <div className="group relative overflow-hidden rounded-2xl border border-[#E2EAE5] bg-white p-5 shadow-[0_1px_3px_rgba(11,93,46,0.04)] transition-all hover:-translate-y-0.5 hover:border-[#C7DDD0] hover:shadow-md">
          <div className="flex items-start justify-between">
            <span className="text-[11.5px] font-bold uppercase tracking-wider text-[#5A6B60]">
              Total Recargado
            </span>
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#E9F5EE] text-[#0B5D2E]">
              <ArrowDownCircle className="h-5 w-5" />
            </div>
          </div>
          <p className="mt-3 text-3xl font-extrabold tracking-tight text-[#0B5D2E] tabular-nums">
            {summaryLoading ? '—' : `$${totalRecharged.toFixed(2)}`}
          </p>
          <p className="mt-1.5 text-xs font-medium text-[#6B7C72]">
            {summaryLoading ? 'Calculando...' : `${walletSummary?.rechargesCount ?? 0} recargas aprobadas`}
          </p>
        </div>

        <div className="group relative overflow-hidden rounded-2xl border border-[#E2EAE5] bg-white p-5 shadow-[0_1px_3px_rgba(11,93,46,0.04)] transition-all hover:-translate-y-0.5 hover:border-[#C7DDD0] hover:shadow-md">
          <div className="flex items-start justify-between">
            <span className="text-[11.5px] font-bold uppercase tracking-wider text-[#5A6B60]">
              Total Retirado
            </span>
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#FEF3C7] text-[#B45309]">
              <ArrowUpCircle className="h-5 w-5" />
            </div>
          </div>
          <p className="mt-3 text-3xl font-extrabold tracking-tight text-[#101C15] tabular-nums">
            {summaryLoading ? '—' : `$${totalWithdrawn.toFixed(2)}`}
          </p>
          <p className="mt-1.5 text-xs font-medium text-[#6B7C72]">
            {summaryLoading ? 'Calculando...' : `${walletSummary?.withdrawalsCount ?? 0} retiros pagados`}
          </p>
        </div>

        <div className="group relative overflow-hidden rounded-2xl border border-[#FFD026]/70 bg-gradient-to-br from-[#FFFDF2] to-[#FFF8D6]/60 p-5 shadow-[0_1px_3px_rgba(11,93,46,0.04)] transition-all hover:-translate-y-0.5 hover:shadow-md">
          <div className="flex items-start justify-between">
            <span className="text-[11.5px] font-bold uppercase tracking-wider text-[#6B5400]">
              Saldo en Billeteras
            </span>
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#FFD026]/30 text-[#0B5D2E]">
              <Wallet className="h-5 w-5" />
            </div>
          </div>
          <p className="mt-3 text-3xl font-extrabold tracking-tight text-[#101C15] tabular-nums">
            {summaryLoading ? '—' : `$${totalWalletBalance.toFixed(2)}`}
          </p>
          <p className="mt-1.5 text-xs font-semibold text-[#6B5400]">
            {summaryLoading ? 'Calculando...' : `${walletSummary?.walletsCount ?? 0} billeteras activas`}
          </p>
        </div>

        <div className="group relative overflow-hidden rounded-2xl border border-[#E2EAE5] bg-white p-5 shadow-[0_1px_3px_rgba(11,93,46,0.04)] transition-all hover:-translate-y-0.5 hover:border-[#C7DDD0] hover:shadow-md">
          <div className="flex items-start justify-between">
            <span className="text-[11.5px] font-bold uppercase tracking-wider text-[#5A6B60]">
              Flujo Neto del Periodo
            </span>
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#EDF6F1] text-[#0B5D2E]">
              <TrendingUp className="h-5 w-5" />
            </div>
          </div>
          <p
            className={`mt-3 text-3xl font-extrabold tracking-tight tabular-nums ${
              netFlow >= 0 ? 'text-[#0B5D2E]' : 'text-[#B3261E]'
            }`}
          >
            {summaryLoading ? '—' : `${netFlow >= 0 ? '+' : '-'}$${Math.abs(netFlow).toFixed(2)}`}
          </p>
          <p className="mt-1.5 text-xs font-medium text-[#6B7C72]">
            Recargas menos retiros pagados
          </p>
        </div>
      </div>

      {/* Sección Gestión de Reportes */}
      <div className="rounded-2xl border border-[#E2EAE5] bg-white p-6 shadow-[0_1px_3px_rgba(11,93,46,0.04)]">
        <div className="mb-5 flex flex-col gap-4 border-b border-[#EDF2EF] pb-5 md:flex-row md:items-center md:justify-between">
          <div className="flex items-start gap-3">
            <div className="flex h-10 w-10 flex-shrink-0 items-center justify-center rounded-xl bg-[#EDF6F1] text-[#0B5D2E]">
              <ShieldAlert className="h-5 w-5" />
            </div>
            <div>
              <h3 className="text-lg font-bold text-[#101C15]">
                Gestión de Reportes e Incidentes
              </h3>
              <p className="text-xs text-[#5A6B60]">
                Revisa, clasifica y resuelve incidencias enviadas por pasajeros y conductores.
              </p>
            </div>
          </div>

          {/* Píldoras de estado modernas */}
          <div className="flex flex-wrap items-center gap-1.5 rounded-xl bg-[#F4F7F5] p-1">
            {STATUS_FILTERS.map((f) => {
              const active = statusFilter === f.key
              return (
                <button
                  key={f.key}
                  type="button"
                  onClick={() => setStatusFilter(f.key)}
                  className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition-all ${
                    active
                      ? 'bg-[#0B5D2E] text-white shadow-xs'
                      : 'text-[#5A6B60] hover:bg-white hover:text-[#101C15]'
                  }`}
                >
                  {f.label}
                </button>
              )
            })}
          </div>
        </div>

        {error && (
          <div className="mb-4 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
            {error}
          </div>
        )}

        {isLoading ? (
          <div className="space-y-3 py-6">
            {[1, 2, 3].map((i) => (
              <div
                key={i}
                className="h-12 w-full animate-pulse rounded-xl bg-[#F2F6F4]"
              />
            ))}
          </div>
        ) : (
          <ReportsTable reports={reports} onRefresh={refetch} />
        )}
      </div>
    </div>
  )
}
