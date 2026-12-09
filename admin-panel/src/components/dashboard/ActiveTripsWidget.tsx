'use client'

import { useEffect, useState } from 'react'
import { createClient } from '@/lib/supabase/client'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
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
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
        <CardTitle className="text-sm font-medium text-muted-foreground">
          Viajes activos ahora
        </CardTitle>
        <Activity className="h-5 w-5 text-green-500 animate-pulse" />
      </CardHeader>
      <CardContent>
        <div className="text-3xl font-bold">
          {activeCount === null ? '—' : activeCount}
        </div>
        <p className="mt-1 text-xs text-muted-foreground">Actualización en tiempo real</p>
      </CardContent>
    </Card>
  )
}
