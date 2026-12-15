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
    <div className="rounded-2xl border border-[#E6EBE8] bg-white p-5 transition-shadow hover:shadow-sm">
      <div className="flex items-start justify-between gap-3">
        <p className="text-sm font-medium text-[#4B5563]">Viajes activos</p>
        <div className="flex h-9 w-9 flex-shrink-0 items-center justify-center rounded-xl bg-[#E8F4ED] text-[#0B5D2E]">
          <Activity className="h-[18px] w-[18px]" />
        </div>
      </div>
      <div className="mt-2 text-3xl font-bold tracking-tight text-[#111C18]">
        {activeCount === null ? '—' : activeCount}
      </div>
      <p className="mt-1.5 text-xs text-[#6B7280]">Se actualiza en tiempo real</p>
    </div>
  )
}
