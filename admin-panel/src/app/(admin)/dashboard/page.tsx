import { Clock, CheckCircle, Ban } from 'lucide-react'
import { createClient } from '@/lib/supabase/server'
import StatsCard from '@/components/dashboard/StatsCard'

export default async function DashboardPage() {
  const supabase = await createClient()

  const { data: rows } = await supabase
    .from('drivers')
    .select('status')

  const counts = { pending: 0, approved: 0, blocked: 0 }
  for (const row of rows ?? []) {
    if (row.status === 'pending') counts.pending++
    else if (row.status === 'approved') counts.approved++
    else if (row.status === 'blocked') counts.blocked++
  }

  return (
    <div>
      <h2 className="mb-6 text-2xl font-bold">Panel de Control</h2>

      <div className="grid gap-4 sm:grid-cols-3">
        <StatsCard
          title="Conductores Pendientes"
          value={counts.pending}
          icon={<Clock className="h-5 w-5 text-yellow-500" />}
          description="Esperando revisión"
        />
        <StatsCard
          title="Conductores Aprobados"
          value={counts.approved}
          icon={<CheckCircle className="h-5 w-5 text-green-500" />}
          description="Habilitados para operar"
        />
        <StatsCard
          title="Conductores Bloqueados"
          value={counts.blocked}
          icon={<Ban className="h-5 w-5 text-red-500" />}
          description="Acceso suspendido"
        />
      </div>
    </div>
  )
}
