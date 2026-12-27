'use client'

import { useCallback, useEffect, useRef, useState } from 'react'
import Link from 'next/link'
import { createClient } from '@/lib/supabase/client'
import { ArrowRight, Crosshair, MapPin, RefreshCw } from 'lucide-react'
import type L from 'leaflet'

interface LiveMapWidgetProps {
  initialTaxisOnline: number
  initialMotosOnline?: number
}

interface ActiveTripSummary {
  id: string
  status: string
  vehicle_type: string
  origin_address: string | null
  destination_address: string | null
  origin_lat: number | null
  origin_lng: number | null
}

interface LiveDriverPoint {
  id: string
  vehicle_type: string
  license_plate: string
  vehicle_brand: string
  vehicle_model: string
  current_lat: number | null
  current_lng: number | null
}

type MapStyle = 'roadmap' | 'hybrid'

const TENA_CENTER: [number, number] = [-0.9938, -77.8129]

const GOOGLE_TILES: Record<MapStyle, string> = {
  roadmap: 'https://mt{s}.google.com/vt/lyrs=m&hl=es&x={x}&y={y}&z={z}',
  hybrid: 'https://mt{s}.google.com/vt/lyrs=y&hl=es&x={x}&y={y}&z={z}',
}

export default function LiveMapWidget({
  initialTaxisOnline,
}: LiveMapWidgetProps) {
  const [taxisOnline, setTaxisOnline] = useState(initialTaxisOnline)
  const [drivers, setDrivers] = useState<LiveDriverPoint[]>([])
  const [activeTrips, setActiveTrips] = useState<ActiveTripSummary[]>([])
  const [mapStyle, setMapStyle] = useState<MapStyle>('roadmap')
  const [refreshing, setRefreshing] = useState(false)

  const mapContainerRef = useRef<HTMLDivElement | null>(null)
  const mapRef = useRef<L.Map | null>(null)
  const tileLayerRef = useRef<L.TileLayer | null>(null)
  const layerGroupRef = useRef<L.LayerGroup | null>(null)
  const leafletRef = useRef<typeof L | null>(null)
  const hasAutoFittedRef = useRef(false)

  const fetchLive = useCallback(async () => {
    setRefreshing(true)
    try {
      const supabase = createClient()
      const [{ data: tripsData }, { data: driversData }] = await Promise.all([
        supabase
          .from('trips')
          .select('id, status, vehicle_type, origin_address, destination_address, origin_lat, origin_lng')
          .in('status', ['requested', 'accepted', 'driver_arrived', 'in_progress'])
          .order('requested_at', { ascending: false })
          .limit(8),
        supabase
          .from('drivers')
          .select('id, vehicle_type, license_plate, vehicle_brand, vehicle_model, current_lat, current_lng')
          .eq('is_online', true)
          .eq('status', 'approved'),
      ])

      const liveDrivers = ((driversData as LiveDriverPoint[]) ?? []).filter(
        (d) => d.vehicle_type !== 'moto'
      )
      setDrivers(liveDrivers)
      setActiveTrips((tripsData as ActiveTripSummary[]) ?? [])
      setTaxisOnline(liveDrivers.length)
    } finally {
      setRefreshing(false)
    }
  }, [])

  // Inicializar mapa real Leaflet en Tena, Napo
  useEffect(() => {
    let cancelled = false

    async function initMap() {
      if (!mapContainerRef.current || mapRef.current) return
      const leaflet = (await import('leaflet')).default
      if (cancelled || !mapContainerRef.current) return

      leafletRef.current = leaflet
      const map = leaflet.map(mapContainerRef.current, {
        center: TENA_CENTER,
        zoom: 14,
        zoomControl: true,
        attributionControl: false,
      })

      const tileLayer = leaflet
        .tileLayer(GOOGLE_TILES.roadmap, {
          maxZoom: 20,
          subdomains: ['0', '1', '2', '3'],
        })
        .addTo(map)

      tileLayerRef.current = tileLayer
      layerGroupRef.current = leaflet.layerGroup().addTo(map)
      mapRef.current = map
    }

    initMap()

    return () => {
      cancelled = true
      if (mapRef.current) {
        mapRef.current.remove()
        mapRef.current = null
        tileLayerRef.current = null
        layerGroupRef.current = null
      }
    }
  }, [])

  // Cambiar entre Google Mapa y Google Satélite al instante
  useEffect(() => {
    const tileLayer = tileLayerRef.current
    if (!tileLayer) return
    tileLayer.setUrl(GOOGLE_TILES[mapStyle])
  }, [mapStyle])

  // Suscripción en tiempo real a Supabase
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
  }, [fetchLive])

  // Renderizar marcadores de taxis y viajes activos en el mapa
  useEffect(() => {
    const leaflet = leafletRef.current
    const layer = layerGroupRef.current
    const map = mapRef.current
    if (!leaflet || !layer || !map) return

    layer.clearLayers()
    const coords: [number, number][] = []

    for (const d of drivers) {
      if (d.current_lat == null || d.current_lng == null) continue
      coords.push([d.current_lat, d.current_lng])
      const plate = d.license_plate || 'TAXI'
      const markerIcon = leaflet.divIcon({
        className: 'jagoo-driver-pin',
        html: `<div style="display:flex;flex-direction:column;align-items:center;">
          <div style="background:#141824;color:#FFFFFF;font-family:system-ui,sans-serif;font-size:10px;font-weight:700;padding:2px 6px;border-radius:6px;white-space:nowrap;box-shadow:0 2px 6px rgba(0,0,0,0.22);margin-bottom:2px;">${plate}</div>
          <div style="display:flex;align-items:center;justify-content:center;width:30px;height:30px;border-radius:9999px;background:#FFD000;color:#141824;border:2.5px solid #FFFFFF;box-shadow:0 2px 8px rgba(0,0,0,0.28);font-weight:800;font-size:12px;">T</div>
        </div>`,
        iconSize: [64, 52],
        iconAnchor: [32, 36],
      })

      leaflet
        .marker([d.current_lat, d.current_lng], { icon: markerIcon })
        .bindPopup(
          `<div style="font-family:system-ui,sans-serif;font-size:12px;">
            <strong>Taxi · ${plate}</strong><br/>
            <span>${d.vehicle_brand} ${d.vehicle_model}</span><br/>
            <span style="color:#0B5D2E;font-weight:600;">En línea</span>
          </div>`
        )
        .addTo(layer)
    }

    for (const trip of activeTrips) {
      if (trip.origin_lat == null || trip.origin_lng == null) continue
      coords.push([trip.origin_lat, trip.origin_lng])
      const tripIcon = leaflet.divIcon({
        className: 'jagoo-trip-pin',
        html: `<div style="width:14px;height:14px;border-radius:9999px;background:#DC2626;border:2.5px solid #FFFFFF;box-shadow:0 2px 6px rgba(0,0,0,0.3);"></div>`,
        iconSize: [14, 14],
        iconAnchor: [7, 7],
      })
      leaflet
        .marker([trip.origin_lat, trip.origin_lng], { icon: tripIcon })
        .bindPopup(
          `<div style="font-family:system-ui,sans-serif;font-size:12px;">
            <strong>Viaje activo (${trip.status})</strong><br/>
            <span>${trip.origin_address || 'Origen'} → ${trip.destination_address || 'Destino'}</span>
          </div>`
        )
        .addTo(layer)
    }

    if (!hasAutoFittedRef.current && coords.length > 0) {
      hasAutoFittedRef.current = true
      if (coords.length === 1) {
        map.setView(coords[0], 15, { animate: true })
      } else {
        map.fitBounds(coords, { padding: [48, 48], maxZoom: 16 })
      }
    }
  }, [drivers, activeTrips])

  function handleRecenter() {
    const map = mapRef.current
    if (!map) return
    const pts = drivers
      .filter((d) => d.current_lat != null && d.current_lng != null)
      .map((d) => [d.current_lat!, d.current_lng!] as [number, number])
    if (pts.length === 1) {
      map.setView(pts[0], 15, { animate: true })
    } else if (pts.length > 1) {
      map.fitBounds(pts, { padding: [48, 48], maxZoom: 16 })
    } else {
      map.setView(TENA_CENTER, 14, { animate: true })
    }
  }

  return (
    <div className="flex flex-col rounded-2xl border border-slate-200/90 bg-white p-5 shadow-[0_1px_2px_rgba(15,23,42,0.03)] lg:col-span-2">
      {/* Header con controles */}
      <div className="mb-3.5 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-base font-bold text-slate-900">Mapa operativo · Tena</h2>
          <p className="text-xs text-slate-500">
            Ubicación en tiempo real de taxis conectados y viajes activos
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="inline-flex items-center gap-1.5 rounded-lg border border-emerald-200/80 bg-emerald-50 px-3 py-1.5 text-xs font-bold text-[#0B5D2E]">
            <span className="h-2 w-2 rounded-full bg-emerald-600" />
            Taxis en línea: {taxisOnline}
          </span>

          {/* Selector Mapa / Satélite de Google */}
          <div className="flex rounded-lg border border-slate-200 bg-slate-50 p-0.5 text-xs font-semibold">
            <button
              type="button"
              onClick={() => setMapStyle('roadmap')}
              className={`rounded-md px-2.5 py-1 transition-colors ${
                mapStyle === 'roadmap'
                  ? 'bg-white text-slate-900 shadow-xs'
                  : 'text-slate-500 hover:text-slate-900'
              }`}
            >
              Google Mapa
            </button>
            <button
              type="button"
              onClick={() => setMapStyle('hybrid')}
              className={`rounded-md px-2.5 py-1 transition-colors ${
                mapStyle === 'hybrid'
                  ? 'bg-[#0B5D2E] text-white'
                  : 'text-slate-500 hover:text-slate-900'
              }`}
            >
              Satélite
            </button>
          </div>

          <button
            type="button"
            onClick={handleRecenter}
            title="Centrar en flota activa o Tena"
            className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 transition-colors hover:bg-slate-50 hover:text-[#0B5D2E]"
          >
            <Crosshair className="h-4 w-4" />
          </button>

          <button
            type="button"
            onClick={fetchLive}
            disabled={refreshing}
            title="Actualizar mapa"
            className="flex h-8 w-8 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 transition-colors hover:bg-slate-50 hover:text-[#0B5D2E] disabled:opacity-50"
          >
            <RefreshCw className={`h-4 w-4 ${refreshing ? 'animate-spin' : ''}`} />
          </button>
        </div>
      </div>

      {/* Mapa real interactivo */}
      <div className="relative h-[320px] w-full overflow-hidden rounded-xl border border-slate-200 bg-slate-100">
        <div ref={mapContainerRef} className="z-0 h-full w-full" />

        <div className="pointer-events-none absolute bottom-3 left-3 z-[400] rounded-lg border border-slate-200 bg-white/95 px-3 py-1.5 text-xs font-medium text-slate-800 shadow-xs backdrop-blur-xs">
          {activeTrips.length === 0
            ? 'Sin viajes en curso · Haz zoom o mueve el mapa libremente'
            : `${activeTrips.length} viaje(s) activo(s) en seguimiento`}
        </div>
      </div>

      {/* Lista compacta de viajes activos si existen */}
      {activeTrips.length > 0 && (
        <div className="mt-3 grid gap-2 sm:grid-cols-2">
          {activeTrips.slice(0, 4).map((trip) => (
            <Link
              key={trip.id}
              href={`/dashboard/trips/${trip.id}`}
              className="flex items-center justify-between gap-2.5 rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 transition-colors hover:border-[#0B5D2E] hover:bg-white"
            >
              <div className="flex min-w-0 items-center gap-2.5">
                <div className="flex h-7 w-7 flex-shrink-0 items-center justify-center rounded-lg bg-emerald-50 text-[#0B5D2E]">
                  <MapPin className="h-3.5 w-3.5" />
                </div>
                <div className="min-w-0">
                  <p className="truncate text-xs font-semibold text-slate-900">
                    {trip.origin_address || 'Origen'} → {trip.destination_address || 'Destino'}
                  </p>
                  <p className="text-[11px] text-slate-500">
                    Taxi · {trip.status}
                  </p>
                </div>
              </div>
              <ArrowRight className="h-3.5 w-3.5 flex-shrink-0 text-[#0B5D2E]" />
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
