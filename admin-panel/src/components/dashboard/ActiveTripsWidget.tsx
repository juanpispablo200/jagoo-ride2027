'use client'

import { useEffect, useState } from 'react'
import { createClient } from '@/lib/supabase/client'
import { Activity } from 'lucide-react'

export default function ActiveTripsWidget() {
  const [activeCount, setActiveCount] = useState<number | null>(null)

  const fetchCount = async () => {
    const supabase = createClient()
    const { count } = await supabase
      .from('trips')
      .select('id', { count: 'exact', head: true })
      .in('status', ['requested', 'accepted', 'driver_arrived', 'in_progress'])

    setActiveCount(count ?? 0)
  }

  useEffect(() => {
    fetchCount()

    const supabase = createClient()
    const subscription = supabase
      .channel('active-trips-count')
      .on(
        'postgres_changes',
        { event: '*', schema: 'public', table: 'trips' },
        () => { fetchCount() }
      )
      .subscribe()

    return () => { supabase.removeChannel(subscription) }
  }, [])

  return (
    <div className="rounded-2xl border border-slate-200/90 bg-white p-5 shadow-[0_1px_2px_rgba(15,23,42,0.03)] transition-all duration-150 hover:border-slate-300 hover:shadow-[0_6px_20px_rgba(15,23,42,0.05)]">
      <div className="flex items-start justify-between gap-3">
        <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
          Viajes activos
        </p>
        <div className="flex h-9 w-9 flex-shrink-0 items-center justify-center rounded-xl bg-emerald-50 text-[#0B5D2E]">
          <Activity className="h-[18px] w-[18px]" />
        </div>
      </div>
      <div className="mt-3 flex items-baseline gap-2.5">
        <span className="text-[28px] font-bold tracking-tight text-slate-900 tabular-nums">
          {activeCount === null ? '—' : activeCount}
        </span>
        <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2 py-0.5 text-[10.5px] font-semibold text-emerald-700">
          <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
          En vivo
        </span>
      </div>
      <p className="mt-1 text-xs font-medium text-slate-500">
        Actualización automática en tiempo real
      </p>
    </div>
  )
}
