import { Clock, CheckCircle, Ban, TrendingUp, Calendar, DollarSign } from 'lucide-react'
import { createClient } from '@/lib/supabase/server'
import StatsCard from '@/components/dashboard/StatsCard'
import ActiveTripsWidget from '@/components/dashboard/ActiveTripsWidget'

export default async function DashboardPage() {
  const supabase = await createClient()

  // Drivers by status
  const { data: driverRows } = await supabase.from('drivers').select('status')
  const driverCounts = { pending: 0, approved: 0, blocked: 0 }
  for (const row of driverRows ?? []) {
    if (row.status === 'pending') driverCounts.pending++
    else if (row.status === 'approved') driverCounts.approved++
    else if (row.status === 'blocked') driverCounts.blocked++
  }

  // Trips today (count)
  const todayStart = new Date()
  todayStart.setHours(0, 0, 0, 0)
  const { count: tripsToday } = await supabase
    .from('trips')
    .select('id', { count: 'exact', head: true })
    .gte('requested_at', todayStart.toISOString())

  // Revenue today (sum of final_fare where completed)
  const { data: revenueRows } = await supabase
    .from('trips')
    .select('final_fare')
    .eq('status', 'completed')
    .gte('completed_at', todayStart.toISOString())

  const revenueToday = (revenueRows ?? []).reduce((sum, r) => sum + (r.final_fare ?? 0), 0)

  return (
    <div>
      <h2 className="mb-6 text-2xl font-bold">Panel de Control</h2>

      {/* Viajes activos en tiempo real */}
      <div className="mb-4 grid gap-4 sm:grid-cols-3">
        <ActiveTripsWidget />

        <StatsCard
          title="Viajes hoy"
          value={tripsToday ?? 0}
          icon={<Calendar className="h-5 w-5 text-blue-500" />}
          description="Total de viajes del día"
        />

        <StatsCard
          title="Ingresos hoy"
          value={`$${revenueToday.toFixed(2)}`}
          icon={<DollarSign className="h-5 w-5 text-green-500" />}
          description="Suma de viajes completados"
        />
      </div>

      {/* Conductores */}
      <h3 className="mb-3 mt-6 text-lg font-semibold">Conductores</h3>
      <div className="grid gap-4 sm:grid-cols-3">
        <StatsCard
          title="Conductores Pendientes"
          value={driverCounts.pending}
          icon={<Clock className="h-5 w-5 text-yellow-500" />}
          description="Esperando revisión"
        />
        <StatsCard
          title="Conductores Aprobados"
          value={driverCounts.approved}
          icon={<CheckCircle className="h-5 w-5 text-green-500" />}
          description="Habilitados para operar"
        />
        <StatsCard
          title="Conductores Bloqueados"
          value={driverCounts.blocked}
          icon={<Ban className="h-5 w-5 text-red-500" />}
          description="Acceso suspendido"
        />
      </div>
    </div>
  )
}
