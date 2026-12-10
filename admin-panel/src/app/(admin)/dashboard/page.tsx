import Link from 'next/link'
import {
  Calendar,
  DollarSign,
  CarFront,
  CreditCard,
  BarChart2,
  UserCheck,
} from 'lucide-react'
import { createClient } from '@/lib/supabase/server'
import StatsCard from '@/components/dashboard/StatsCard'
import ActiveTripsWidget from '@/components/dashboard/ActiveTripsWidget'
import LiveMapWidget from '@/components/dashboard/LiveMapWidget'

function formatSpanishDate(date: Date): string {
  const formatted = new Intl.DateTimeFormat('es-EC', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  }).format(date)
  return formatted.charAt(0).toUpperCase() + formatted.slice(1)
}

export default async function DashboardPage() {
  const supabase = await createClient()

  // Drivers by status + online breakdown
  const { data: driverRows } = await supabase
    .from('drivers')
    .select('status, is_online, vehicle_type')

  const driverCounts = { pending: 0, approved: 0, blocked: 0 }
  let onlineDrivers = 0
  let taxisOnline = 0
  let motosOnline = 0

  for (const row of driverRows ?? []) {
    if (row.status === 'pending') driverCounts.pending++
    else if (row.status === 'approved') {
      driverCounts.approved++
      if (row.is_online) {
        onlineDrivers++
        if (row.vehicle_type === 'taxi') taxisOnline++
        else if (row.vehicle_type === 'moto') motosOnline++
      }
    } else if (row.status === 'blocked') driverCounts.blocked++
  }

  // Trips today (total + taxi/moto breakdown)
  const todayStart = new Date()
  todayStart.setHours(0, 0, 0, 0)

  const { data: todayTripsRows } = await supabase
    .from('trips')
    .select('vehicle_type')
    .gte('requested_at', todayStart.toISOString())

  const tripsToday = todayTripsRows?.length ?? 0
  const taxiTripsToday = (todayTripsRows ?? []).filter((t) => t.vehicle_type === 'taxi').length
  const motoTripsToday = (todayTripsRows ?? []).filter((t) => t.vehicle_type === 'moto').length

  // Revenue today (sum of final_fare where completed)
  const { data: revenueRows } = await supabase
    .from('trips')
    .select('final_fare')
    .eq('status', 'completed')
    .gte('completed_at', todayStart.toISOString())

  const revenueToday = (revenueRows ?? []).reduce((sum, r) => sum + (r.final_fare ?? 0), 0)

  const totalDrivers = driverCounts.pending + driverCounts.approved + driverCounts.blocked
  const approvedPct = totalDrivers > 0 ? Math.round((driverCounts.approved / totalDrivers) * 100) : 0

  return (
    <div className="mx-auto max-w-[1400px] space-y-6">
      {/* Top heading + primary CTA */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold tracking-tight text-[#111C18]">
            Panel de control
          </h2>
          <p className="mt-0.5 text-sm text-[#6B7280]">
            {formatSpanishDate(new Date())} · Esto es lo que pasa hoy en RideApp.
          </p>
        </div>

        <Link
          href="/dashboard/drivers"
          className="inline-flex items-center justify-center rounded-xl bg-[#0D6E4F] px-5 py-2.5 text-sm font-semibold text-white shadow-sm transition-colors hover:bg-[#0A5A40]"
        >
          Revisar conductores pendientes
          {driverCounts.pending > 0 && (
            <span className="ml-2 rounded-full bg-white/20 px-2 py-0.5 text-xs">
              {driverCounts.pending}
            </span>
          )}
        </Link>
      </div>

      {/* Row 1: 4 KPI cards */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <ActiveTripsWidget />

        <StatsCard
          title="Viajes de hoy"
          value={tripsToday}
          icon={<Calendar className="h-[18px] w-[18px]" />}
          iconBgClassName="bg-[#EAF1FE] text-[#2563EB]"
          description={`Taxi: ${taxiTripsToday} · Moto: ${motoTripsToday}`}
        />

        <StatsCard
          title="Ingresos de hoy"
          value={`$${revenueToday.toFixed(2)}`}
          icon={<DollarSign className="h-[18px] w-[18px]" />}
          iconBgClassName="bg-[#FEF6DC] text-[#B45309]"
          description="Suma de viajes completados"
        />

        <StatsCard
          title="Conductores en línea"
          value={onlineDrivers}
          icon={<CarFront className="h-[18px] w-[18px]" />}
          iconBgClassName="bg-[#EDF2EF] text-[#374151]"
          description="Disponibles para recibir viajes"
        />
      </div>

      {/* Row 2: Live Map (2 cols) + Drivers status card (1 col) */}
      <div className="grid gap-5 lg:grid-cols-3">
        <LiveMapWidget
          initialTaxisOnline={taxisOnline}
          initialMotosOnline={motosOnline}
        />

        <div className="flex flex-col justify-between rounded-2xl border border-[#E6EBE8] bg-white p-5">
          <div>
            <h3 className="text-base font-bold text-[#111C18]">Conductores</h3>

            {/* Subtle status progress bar */}
            <div className="mt-3 h-2 w-full overflow-hidden rounded-full bg-[#E6EBE8]">
              <div
                className="h-full rounded-full bg-[#0D6E4F] transition-all"
                style={{ width: `${approvedPct}%` }}
              />
            </div>

            {/* 3 tinted status cards */}
            <div className="mt-4 space-y-3">
              <Link
                href="/dashboard/drivers"
                className="flex items-center justify-between rounded-xl bg-[#FEF6DC] px-4 py-3.5 transition-opacity hover:opacity-90"
              >
                <div className="flex items-center gap-3">
                  <span className="h-2.5 w-2.5 rounded-full bg-[#D97706]" />
                  <div>
                    <p className="text-sm font-semibold text-[#92400E]">Pendientes</p>
                    <p className="text-xs text-[#92400E]/80">Esperando tu revisión</p>
                  </div>
                </div>
                <span className="text-lg font-bold text-[#92400E]">
                  {driverCounts.pending}
                </span>
              </Link>

              <Link
                href="/dashboard/drivers"
                className="flex items-center justify-between rounded-xl bg-[#E6F4EE] px-4 py-3.5 transition-opacity hover:opacity-90"
              >
                <div className="flex items-center gap-3">
                  <span className="h-2.5 w-2.5 rounded-full bg-[#0D6E4F]" />
                  <div>
                    <p className="text-sm font-semibold text-[#0D6E4F]">Aprobados</p>
                    <p className="text-xs text-[#0D6E4F]/80">Habilitados para operar</p>
                  </div>
                </div>
                <span className="text-lg font-bold text-[#0D6E4F]">
                  {driverCounts.approved}
                </span>
              </Link>

              <Link
                href="/dashboard/drivers"
                className="flex items-center justify-between rounded-xl bg-[#FDECEC] px-4 py-3.5 transition-opacity hover:opacity-90"
              >
                <div className="flex items-center gap-3">
                  <span className="h-2.5 w-2.5 rounded-full bg-[#DC2626]" />
                  <div>
                    <p className="text-sm font-semibold text-[#991B1B]">Bloqueados</p>
                    <p className="text-xs text-[#991B1B]/80">Acceso suspendido</p>
                  </div>
                </div>
                <span className="text-lg font-bold text-[#991B1B]">
                  {driverCounts.blocked}
                </span>
              </Link>
            </div>
          </div>

          <Link
            href="/dashboard/drivers"
            className="mt-5 inline-flex w-full items-center justify-center rounded-xl border border-[#0D6E4F]/30 bg-white px-4 py-2.5 text-sm font-semibold text-[#0D6E4F] transition-colors hover:bg-[#E6F4EE]"
          >
            Ver todos los conductores
          </Link>
        </div>
      </div>

      {/* Row 3: Accesos rápidos */}
      <div>
        <h3 className="mb-3 text-base font-bold text-[#111C18]">Accesos rápidos</h3>
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Link
            href="/dashboard/drivers"
            className="flex items-center gap-3.5 rounded-2xl border border-[#E6EBE8] bg-white p-4 transition-all hover:border-[#0D6E4F]/40 hover:shadow-sm"
          >
            <div className="flex h-10 w-10 flex-shrink-0 items-center justify-center rounded-xl bg-[#E6F4EE] text-[#0D6E4F]">
              <UserCheck className="h-5 w-5" />
            </div>
            <div>
              <p className="text-sm font-semibold text-[#111C18]">Aprobar conductores</p>
              <p className="text-xs text-[#6B7280]">Revisa documentos y vehículo</p>
            </div>
          </Link>

          <Link
            href="/dashboard/fare-config"
            className="flex items-center gap-3.5 rounded-2xl border border-[#E6EBE8] bg-white p-4 transition-all hover:border-[#0D6E4F]/40 hover:shadow-sm"
          >
            <div className="flex h-10 w-10 flex-shrink-0 items-center justify-center rounded-xl bg-[#E6F4EE] text-[#0D6E4F]">
              <DollarSign className="h-5 w-5" />
            </div>
            <div>
              <p className="text-sm font-semibold text-[#111C18]">Ajustar tarifas</p>
              <p className="text-xs text-[#6B7280]">Precios de taxi y moto</p>
            </div>
          </Link>

          <Link
            href="/dashboard/top-ups"
            className="flex items-center gap-3.5 rounded-2xl border border-[#E6EBE8] bg-white p-4 transition-all hover:border-[#0D6E4F]/40 hover:shadow-sm"
          >
            <div className="flex h-10 w-10 flex-shrink-0 items-center justify-center rounded-xl bg-[#E6F4EE] text-[#0D6E4F]">
              <CreditCard className="h-5 w-5" />
            </div>
            <div>
              <p className="text-sm font-semibold text-[#111C18]">Registrar recarga</p>
              <p className="text-xs text-[#6B7280]">Saldo de conductores</p>
            </div>
          </Link>

          <Link
            href="/dashboard/reports"
            className="flex items-center gap-3.5 rounded-2xl border border-[#E6EBE8] bg-white p-4 transition-all hover:border-[#0D6E4F]/40 hover:shadow-sm"
          >
            <div className="flex h-10 w-10 flex-shrink-0 items-center justify-center rounded-xl bg-[#E6F4EE] text-[#0D6E4F]">
              <BarChart2 className="h-5 w-5" />
            </div>
            <div>
              <p className="text-sm font-semibold text-[#111C18]">Ver reportes</p>
              <p className="text-xs text-[#6B7280]">Viajes e ingresos por día</p>
            </div>
          </Link>
        </div>
      </div>
    </div>
  )
}
