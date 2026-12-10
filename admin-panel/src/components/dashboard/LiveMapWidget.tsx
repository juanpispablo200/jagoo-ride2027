'use client'

import { useEffect, useState } from 'react'
import Link from 'next/link'
import { createClient } from '@/lib/supabase/client'
import { ArrowRight, MapPin } from 'lucide-react'

interface LiveMapWidgetProps {
  initialTaxisOnline: number
  initialMotosOnline: number
}

interface ActiveTripSummary {
  id: string
  status: string
  vehicle_type: string
  origin_address: string | null
  destination_address: string | null
}

export default function LiveMapWidget({
  initialTaxisOnline,
  initialMotosOnline,
}: LiveMapWidgetProps) {
  const [taxisOnline, setTaxisOnline] = useState(initialTaxisOnline)
  const [motosOnline, setMotosOnline] = useState(initialMotosOnline)
  const [activeTrips, setActiveTrips] = useState<ActiveTripSummary[]>([])

  const fetchLive = async () => {
    const supabase = createClient()
    const [{ data: tripsData }, { data: driversData }] = await Promise.all([
      supabase
        .from('trips')
        .select('id, status, vehicle_type, origin_address, destination_address')
        .in('status', ['requested', 'accepted', 'driver_arrived', 'in_progress'])
        .order('requested_at', { ascending: false })
        .limit(6),
      supabase
        .from('drivers')
        .select('vehicle_type')
        .eq('is_online', true)
        .eq('status', 'approved'),
    ])

    setActiveTrips((tripsData as ActiveTripSummary[]) ?? [])
    const drivers = driversData ?? []
    setTaxisOnline(drivers.filter((d) => d.vehicle_type === 'taxi').length)
    setMotosOnline(drivers.filter((d) => d.vehicle_type === 'moto').length)
  }

  useEffect(() => {
    fetchLive()
    const supabase = createClient()
    const channel = supabase
      .channel('dashboard-live-map')
      .on('postgres_changes', { event: '*', schema: 'public', table: 'trips' }, fetchLive)
      .on('postgres_changes', { event: '*', schema: 'public', table: 'drivers' }, fetchLive)
      .subscribe()

    return () => {
      supabase.removeChannel(channel)
    }
  }, [])

  return (
    <div className="flex flex-col rounded-2xl border border-[#E6EBE8] bg-white p-5 lg:col-span-2">
      {/* Header */}
      <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
        <h3 className="text-base font-bold text-[#111C18]">Mapa en vivo</h3>
        <div className="flex items-center gap-4 text-xs font-medium text-[#4B5563]">
          <span className="flex items-center gap-1.5">
            <span className="h-2.5 w-2.5 rounded-full bg-[#F59E0B]" />
            Taxis en línea: {taxisOnline}
          </span>
          <span className="flex items-center gap-1.5">
            <span className="h-2.5 w-2.5 rounded-full bg-[#2563EB]" />
            Motos en línea: {motosOnline}
          </span>
        </div>
      </div>

      {/* Stylized city map canvas */}
      <div className="relative flex min-h-[270px] flex-1 items-center justify-center overflow-hidden rounded-xl bg-[#EAF0EC]">
        {/* Clean SVG street-grid map background */}
        <svg
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 h-full w-full"
          viewBox="0 0 800 360"
          preserveAspectRatio="xMidYMid slice"
        >
          {/* Parks / green blocks */}
          <rect x="18" y="130" width="90" height="82" rx="14" fill="#D5E4DA" />
          <rect x="465" y="128" width="92" height="92" rx="14" fill="#D5E4DA" />
          {/* Horizontal avenues */}
          <rect x="0" y="96" width="800" height="14" fill="#FFFFFF" />
          <rect x="0" y="232" width="800" height="14" fill="#FFFFFF" />
          {/* Vertical streets */}
          <rect x="132" y="0" width="12" height="360" fill="#FFFFFF" />
          <rect x="292" y="0" width="12" height="360" fill="#FFFFFF" />
          <rect x="448" y="0" width="12" height="360" fill="#FFFFFF" />
          <rect x="612" y="0" width="12" height="360" fill="#FFFFFF" />
          {/* Diagonal main road */}
          <line
            x1="280"
            y1="360"
            x2="540"
            y2="0"
            stroke="#FFFFFF"
            strokeWidth="14"
          />
        </svg>

        {activeTrips.length === 0 ? (
          <div className="relative z-10 mx-4 max-w-md rounded-2xl border border-[#E6EBE8] bg-white/95 px-7 py-6 text-center shadow-sm backdrop-blur-sm">
            <p className="text-base font-bold text-[#111C18]">
              No hay viajes en curso
            </p>
            <p className="mt-1.5 text-xs leading-relaxed text-[#6B7280]">
              Cuando un pasajero pida un taxi o una moto, el recorrido aparecerá
              aquí en tiempo real.
            </p>
          </div>
        ) : (
          <div className="relative z-10 grid w-full max-w-xl gap-2.5 p-4">
            {activeTrips.map((trip) => (
              <Link
                key={trip.id}
                href={`/dashboard/trips/${trip.id}`}
                className="flex items-center justify-between gap-3 rounded-xl border border-[#E6EBE8] bg-white/95 px-4 py-3 shadow-sm transition-colors hover:border-[#0D6E4F]"
              >
                <div className="flex items-center gap-3 min-w-0">
                  <div className="flex h-8 w-8 flex-shrink-0 items-center justify-center rounded-lg bg-[#E6F4EE] text-[#0D6E4F]">
                    <MapPin className="h-4 w-4" />
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-[#111C18]">
                      {trip.origin_address || 'Origen'} → {trip.destination_address || 'Destino'}
                    </p>
                    <p className="text-xs text-[#6B7280]">
                      {trip.vehicle_type === 'taxi' ? 'Taxi' : 'Moto'} · {trip.status}
                    </p>
                  </div>
                </div>
                <ArrowRight className="h-4 w-4 flex-shrink-0 text-[#0D6E4F]" />
              </Link>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
