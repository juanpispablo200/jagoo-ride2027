import Link from 'next/link'
import {
  Calendar,
  DollarSign,
  CarFront,
  ArrowUpRight,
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
  const { data: { user } } = await supabase.auth.getUser()
  const { data: profile } = user
    ? await supabase.from('profiles').select('admin_role').eq('id', user.id).single()
    : { data: null }
  const adminRole = (profile?.admin_role as string | null) ?? 'super_admin'
  const canSeeFareConfig = adminRole === 'super_admin'
  const canSeeRevenue = adminRole === 'super_admin' || adminRole === 'auditor'

  const { data: driverRows } = await supabase
    .from('drivers')
    .select('status, is_online, vehicle_type')

  const driverCounts = { pending: 0, approved: 0, blocked: 0 }
  let onlineDrivers = 0
  let taxisOnline = 0

  for (const row of driverRows ?? []) {
    if (row.status === 'pending') driverCounts.pending++
    else if (row.status === 'approved') {
      driverCounts.approved++
      if (row.is_online) {
        onlineDrivers++
        if (row.vehicle_type === 'taxi' || row.vehicle_type === 'taxi_plus') taxisOnline++
      }
    } else if (row.status === 'blocked') driverCounts.blocked++
  }

  const todayStart = new Date()
  todayStart.setHours(0, 0, 0, 0)

  const { data: todayTripsRows } = await supabase
    .from('trips')
    .select('vehicle_type')
    .gte('requested_at', todayStart.toISOString())

  const tripsToday = todayTripsRows?.length ?? 0
  const taxiTripsToday = (todayTripsRows ?? []).filter(
    (t) => t.vehicle_type === 'taxi' || t.vehicle_type === 'taxi_plus'
  ).length

  let revenueToday = 0
  if (canSeeRevenue) {
    const { data: revenueRows } = await supabase
      .from('trips')
      .select('final_fare')
      .eq('status', 'completed')
      .gte('completed_at', todayStart.toISOString())
    revenueToday = (revenueRows ?? []).reduce((sum, r) => sum + (r.final_fare ?? 0), 0)
  }

  const totalDrivers = driverCounts.pending + driverCounts.approved + driverCounts.blocked
  const approvedPct = totalDrivers > 0 ? Math.round((driverCounts.approved / totalDrivers) * 100) : 0

  return (
    <div className="mx-auto max-w-[1360px] space-y-6">
      {/* Executive Header */}
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-[#E4EAE6] pb-5">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wider text-[#0B5D2E]">
            {formatSpanishDate(new Date())}
          </p>
          <h1 className="mt-1 text-2xl font-bold tracking-tight text-[#111C18]">
            Operaciones · Jagoo Ride Tena
          </h1>
        </div>

        <div className="flex items-center gap-2.5">
          {canSeeFareConfig && (
            <Link
              href="/dashboard/fare-config"
              className="inline-flex h-10 items-center justify-center rounded-lg border border-[#E4EAE6] bg-white px-4 text-sm font-semibold text-[#111C18] transition-colors hover:bg-[#F4F7F5]"
            >
              Tarifas
            </Link>
          )}
          <Link
            href="/dashboard/drivers"
            className="inline-flex h-10 items-center justify-center rounded-lg bg-[#0B5D2E] px-4 text-sm font-semibold text-white transition-colors hover:bg-[#084924]"
          >
            Conductores
            {driverCounts.pending > 0 && (
              <span className="ml-2 rounded-md bg-[#FFD600] px-1.5 py-0.5 text-xs font-bold text-[#141C18]">
                {driverCounts.pending}
              </span>
            )}
          </Link>
        </div>
      </div>

      {/* Row 1: KPI cards with disciplined Jagoo palette */}
      <div className={`grid gap-4 sm:grid-cols-2 ${canSeeRevenue ? 'lg:grid-cols-4' : 'lg:grid-cols-3'}`}>
        <ActiveTripsWidget />

        <StatsCard
          title="Viajes hoy"
          value={tripsToday}
          icon={<Calendar className="h-[18px] w-[18px]" />}
          iconBgClassName="bg-[#EDF6F1] text-[#0B5D2E]"
          description={`${taxiTripsToday} carreras de taxi oficial`}
        />

        {canSeeRevenue && (
          <StatsCard
            title="Ingresos hoy"
            value={`$${revenueToday.toFixed(2)}`}
            icon={<DollarSign className="h-[18px] w-[18px]" />}
            iconBgClassName="bg-[#FFF8D6] text-[#141C18]"
            description="Viajes completados"
          />
        )}

        <StatsCard
          title="Flota en línea"
          value={onlineDrivers}
          icon={<CarFront className="h-[18px] w-[18px]" />}
          iconBgClassName="bg-[#F2F5F3] text-[#111C18]"
          description={`${taxisOnline} taxis activos en servicio`}
        />
      </div>

      {/* Row 2: Live Map (2 cols) + Clean Fleet Status panel (1 col) */}
      <div className="grid gap-5 lg:grid-cols-3">
        <LiveMapWidget
          initialTaxisOnline={taxisOnline}
          initialMotosOnline={0}
        />

        <div className="flex flex-col justify-between rounded-2xl border border-[#E4EAE6] bg-white p-6">
          <div>
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-[#111C18]">Estado de flota</h2>
              <span className="text-xs font-semibold text-[#0B5D2E]">
                {approvedPct}% aprobada
              </span>
            </div>

            <div className="mt-3 h-1.5 w-full overflow-hidden rounded-full bg-[#EEF2EF]">
              <div
                className="h-full rounded-full bg-[#0B5D2E] transition-all"
                style={{ width: `${approvedPct}%` }}
              />
            </div>

            <div className="mt-5 divide-y divide-[#EEF2EF]">
              <Link
                href="/dashboard/drivers"
                className="flex items-center justify-between py-3.5 transition-colors hover:text-[#0B5D2E]"
              >
                <div className="flex items-center gap-3">
                  <span className="h-2.5 w-2.5 rounded-full bg-[#FFD600] ring-2 ring-[#FFF8D6]" />
                  <div>
                    <p className="text-sm font-semibold text-[#111C18]">Pendientes de revisión</p>
                    <p className="text-xs text-[#64746C]">Solicitudes nuevas por aprobar</p>
                  </div>
                </div>
                <span className="text-lg font-bold tabular-nums text-[#111C18]">
                  {driverCounts.pending}
                </span>
              </Link>

              <Link
                href="/dashboard/drivers"
                className="flex items-center justify-between py-3.5 transition-colors hover:text-[#0B5D2E]"
              >
                <div className="flex items-center gap-3">
                  <span className="h-2.5 w-2.5 rounded-full bg-[#0B5D2E]" />
                  <div>
                    <p className="text-sm font-semibold text-[#111C18]">Conductores aprobados</p>
                    <p className="text-xs text-[#64746C]">Habilitados para operar</p>
                  </div>
                </div>
                <span className="text-lg font-bold tabular-nums text-[#0B5D2E]">
                  {driverCounts.approved}
                </span>
              </Link>

              <Link
                href="/dashboard/drivers"
                className="flex items-center justify-between py-3.5 transition-colors hover:text-[#0B5D2E]"
              >
                <div className="flex items-center gap-3">
                  <span className="h-2.5 w-2.5 rounded-full bg-[#DC2626]" />
                  <div>
                    <p className="text-sm font-semibold text-[#111C18]">Bloqueados</p>
                    <p className="text-xs text-[#64746C]">Cuentas suspendidas</p>
                  </div>
                </div>
                <span className="text-lg font-bold tabular-nums text-[#991B1B]">
                  {driverCounts.blocked}
                </span>
              </Link>
            </div>
          </div>

          <Link
            href="/dashboard/drivers"
            className="mt-5 inline-flex h-10 w-full items-center justify-center gap-1.5 rounded-lg border border-[#E4EAE6] bg-[#F8FAF9] px-4 text-sm font-semibold text-[#111C18] transition-colors hover:border-[#0B5D2E]/40 hover:bg-[#EDF6F1] hover:text-[#0B5D2E]"
          >
            Gestionar conductores
            <ArrowUpRight className="h-4 w-4" />
          </Link>
        </div>
      </div>
    </div>
  )
}
