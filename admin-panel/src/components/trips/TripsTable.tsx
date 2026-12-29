'use client'

import { useState } from 'react'
import { Trip, TripStatus } from '@/types/database.types'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { Button } from '@/components/ui/button'
import {
  Car,
  ExternalLink,
  MapPin,
  Navigation,
  Phone,
  Truck,
  User,
  X,
} from 'lucide-react'

const STATUS_CONFIG: Record<TripStatus, { label: string; color: string }> = {
  requested: { label: 'Solicitado', color: 'bg-gray-100 text-gray-700' },
  accepted: { label: 'Aceptado', color: 'bg-[#E9F5EE] text-[#005A2B]' },
  driver_arrived: { label: 'Conductor llegó', color: 'bg-[#E9F5EE] text-[#005A2B]' },
  in_progress: { label: 'En curso', color: 'bg-[#00783A] text-white' },
  completed: { label: 'Completado', color: 'bg-emerald-100 text-emerald-800' },
  cancelled: { label: 'Cancelado', color: 'bg-red-100 text-red-700' },
}

interface TripsTableProps {
  trips: Trip[]
}

export default function TripsTable({ trips }: TripsTableProps) {
  const [selectedTrip, setSelectedTrip] = useState<Trip | null>(null)

  if (trips.length === 0) {
    return (
      <div className="rounded-2xl border border-[#E2EAE5] bg-white p-10 text-center text-sm text-[#5A6F63]">
        No se encontraron viajes con esa búsqueda o filtros.
      </div>
    )
  }

  return (
    <>
      <div className="overflow-hidden rounded-2xl border border-[#E2EAE5] bg-white shadow-[0_1px_3px_rgba(11,93,46,0.04)]">
        <Table>
          <TableHeader>
            <TableRow className="bg-[#F6F9F7]">
              <TableHead>Pasajero</TableHead>
              <TableHead>Conductor</TableHead>
              <TableHead>Ubicación del viaje (Origen → Destino)</TableHead>
              <TableHead>Catálogo</TableHead>
              <TableHead>Estado</TableHead>
              <TableHead>Tarifa</TableHead>
              <TableHead className="text-right">Detalle</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {trips.map((trip) => {
              const statusConfig = STATUS_CONFIG[trip.status] ?? {
                label: trip.status,
                color: 'bg-gray-100 text-gray-700',
              }
              const passenger = trip.profiles
              const driver = trip.drivers
              const isCamioneta = driver?.vehicle_category === 'camioneta'

              const dateFormatted = new Date(trip.requested_at).toLocaleDateString('es-EC', {
                day: '2-digit',
                month: 'short',
                hour: '2-digit',
                minute: '2-digit',
              })

              return (
                <TableRow
                  key={trip.id}
                  onClick={() => setSelectedTrip(trip)}
                  className="cursor-pointer transition-colors hover:bg-[#F5FAF7]"
                >
                  <TableCell>
                    <div className="font-semibold text-[#13261B]">
                      {passenger?.full_name ?? 'Pasajero'}
                    </div>
                    <div className="text-xs text-[#5A6F63]">{dateFormatted}</div>
                  </TableCell>
                  <TableCell>
                    <div className="font-medium text-[#13261B]">
                      {driver?.profiles?.full_name ?? 'Sin asignar'}
                    </div>
                    {driver?.license_plate && (
                      <div className="text-xs font-semibold text-[#005A2B]">
                        {driver.license_plate}
                      </div>
                    )}
                  </TableCell>
                  <TableCell className="max-w-[280px]">
                    <div className="flex items-start gap-1.5 text-xs font-semibold text-[#13261B]">
                      <span className="mt-1 h-2 w-2 shrink-0 rounded-full bg-[#00783A]" />
                      <span className="truncate">
                        {trip.origin_address || 'Ubicación GPS en Tena'}
                      </span>
                    </div>
                    <div className="mt-1 flex items-start gap-1.5 text-xs text-[#5A6F63]">
                      <span className="mt-1 h-2 w-2 shrink-0 rounded-[2px] bg-[#13261B]" />
                      <span className="truncate">
                        {trip.destination_address || 'Destino en Tena'}
                      </span>
                    </div>
                  </TableCell>
                  <TableCell>
                    <span className="inline-flex items-center gap-1 rounded-full bg-[#E9F5EE] px-2.5 py-1 text-xs font-semibold text-[#005A2B]">
                      {isCamioneta ? <Truck className="h-3.5 w-3.5" /> : <Car className="h-3.5 w-3.5" />}
                      {isCamioneta ? 'Camioneta' : 'Auto'}
                    </span>
                  </TableCell>
                  <TableCell>
                    <span
                      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ${statusConfig.color}`}
                    >
                      {statusConfig.label}
                    </span>
                  </TableCell>
                  <TableCell className="font-bold tabular-nums text-[#13261B]">
                    {trip.final_fare != null
                      ? `$${trip.final_fare.toFixed(2)}`
                      : trip.calculated_fare != null
                      ? `$${trip.calculated_fare.toFixed(2)}`
                      : '—'}
                    <div className="text-[11px] font-normal text-[#5A6F63]">
                      {trip.payment_method === 'cash' ? 'Efectivo' : 'Billetera'}
                    </div>
                  </TableCell>
                  <TableCell className="text-right" onClick={(e) => e.stopPropagation()}>
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => setSelectedTrip(trip)}
                      className="border-[#CFE0D6] text-[#005A2B] hover:bg-[#E9F5EE]"
                    >
                      <MapPin className="mr-1.5 h-3.5 w-3.5" />
                      Ver ubicación
                    </Button>
                  </TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
      </div>

      {/* Panel lateral de 1 clic con mapa y ubicación exacta del viaje */}
      {selectedTrip && (
        <div
          className="fixed inset-0 z-50 flex justify-end bg-black/35 backdrop-blur-[1px]"
          onClick={() => setSelectedTrip(null)}
        >
          <div
            className="flex h-full w-full max-w-lg flex-col overflow-y-auto bg-white shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between border-b border-[#E2EAE5] bg-[#00783A] px-6 py-4 text-white">
              <div>
                <p className="text-[11px] font-bold uppercase tracking-wider text-white/80">
                  Ubicación y Detalle del Viaje
                </p>
                <h3 className="text-lg font-extrabold">
                  {selectedTrip.profiles?.full_name ?? 'Pasajero'}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setSelectedTrip(null)}
                className="rounded-lg p-1.5 text-white/80 hover:bg-white/15 hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="flex-1 space-y-5 p-6">
              {/* Mapa embebido de ubicación del viaje */}
              {(() => {
                const mapLat =
                  selectedTrip.drivers?.current_lat ??
                  selectedTrip.origin_lat ??
                  -0.9938
                const mapLng =
                  selectedTrip.drivers?.current_lng ??
                  selectedTrip.origin_lng ??
                  -77.8129
                const delta = 0.008
                const bbox = `${mapLng - delta},${mapLat - delta},${mapLng + delta},${mapLat + delta}`
                const osmUrl = `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik&marker=${mapLat},${mapLng}`

                const gmapsUrl =
                  selectedTrip.origin_lat != null &&
                  selectedTrip.origin_lng != null &&
                  selectedTrip.destination_lat != null &&
                  selectedTrip.destination_lng != null
                    ? `https://www.google.com/maps/dir/?api=1&origin=${selectedTrip.origin_lat},${selectedTrip.origin_lng}&destination=${selectedTrip.destination_lat},${selectedTrip.destination_lng}&travelmode=driving`
                    : `https://www.google.com/maps/search/?api=1&query=${mapLat},${mapLng}`

                return (
                  <div className="space-y-2.5">
                    <div className="overflow-hidden rounded-2xl border border-[#DCE6E0] bg-[#F6F9F7]">
                      <iframe
                        title="Mapa de ubicación del viaje"
                        src={osmUrl}
                        className="h-56 w-full border-0"
                        loading="lazy"
                      />
                    </div>
                    <a
                      href={gmapsUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="flex w-full items-center justify-center gap-2 rounded-xl bg-[#00783A] px-4 py-2.5 text-sm font-bold text-white transition hover:bg-[#005A2B]"
                    >
                      <Navigation className="h-4 w-4" />
                      Abrir ruta exacta en Google Maps
                      <ExternalLink className="h-3.5 w-3.5" />
                    </a>
                  </div>
                )
              })()}

              {/* Origen y Destino claros */}
              <div className="space-y-3 rounded-2xl border border-[#E2EAE5] bg-[#F6F9F7] p-4">
                <div>
                  <div className="flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-[#00783A]">
                    <span className="h-2.5 w-2.5 rounded-full bg-[#00783A]" />
                    Origen (Punto de recogida)
                  </div>
                  <p className="mt-1 text-sm font-bold text-[#13261B]">
                    {selectedTrip.origin_address || 'Punto GPS en Tena'}
                  </p>
                  {selectedTrip.origin_lat != null && selectedTrip.origin_lng != null && (
                    <p className="text-xs text-[#5A6F63]">
                      GPS: {selectedTrip.origin_lat.toFixed(5)}, {selectedTrip.origin_lng.toFixed(5)}
                    </p>
                  )}
                </div>

                <div className="border-t border-[#DCE6E0] pt-3">
                  <div className="flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-[#13261B]">
                    <span className="h-2.5 w-2.5 rounded-[2px] bg-[#13261B]" />
                    Destino del viaje
                  </div>
                  <p className="mt-1 text-sm font-bold text-[#13261B]">
                    {selectedTrip.destination_address || 'Destino en Tena'}
                  </p>
                  {selectedTrip.destination_lat != null && selectedTrip.destination_lng != null && (
                    <p className="text-xs text-[#5A6F63]">
                      GPS: {selectedTrip.destination_lat.toFixed(5)},{' '}
                      {selectedTrip.destination_lng.toFixed(5)}
                    </p>
                  )}
                </div>
              </div>

              {/* Personas involucradas */}
              <div className="grid grid-cols-2 gap-3">
                <div className="rounded-xl border border-[#E2EAE5] p-3.5">
                  <div className="flex items-center gap-1.5 text-[11px] font-bold uppercase text-[#5A6F63]">
                    <User className="h-3.5 w-3.5 text-[#00783A]" />
                    Pasajero
                  </div>
                  <div className="mt-1 text-sm font-extrabold text-[#13261B]">
                    {selectedTrip.profiles?.full_name ?? 'Desconocido'}
                  </div>
                  {selectedTrip.profiles?.phone && (
                    <div className="mt-0.5 flex items-center gap-1 text-xs text-[#5A6F63]">
                      <Phone className="h-3 w-3" />
                      {selectedTrip.profiles.phone}
                    </div>
                  )}
                </div>

                <div className="rounded-xl border border-[#E2EAE5] p-3.5">
                  <div className="flex items-center gap-1.5 text-[11px] font-bold uppercase text-[#5A6F63]">
                    <Car className="h-3.5 w-3.5 text-[#00783A]" />
                    Conductor
                  </div>
                  <div className="mt-1 text-sm font-extrabold text-[#13261B]">
                    {selectedTrip.drivers?.profiles?.full_name ?? 'Sin asignar'}
                  </div>
                  <div className="mt-0.5 text-xs font-semibold text-[#005A2B]">
                    {selectedTrip.drivers?.license_plate ?? '—'}{' '}
                    {selectedTrip.drivers?.vehicle_category === 'camioneta'
                      ? '· Camioneta'
                      : selectedTrip.drivers
                      ? '· Auto'
                      : ''}
                  </div>
                </div>
              </div>

              {/* Resumen económico y estado */}
              <div className="grid grid-cols-3 gap-3 rounded-xl border border-[#E2EAE5] bg-[#FAFDFB] p-4 text-center">
                <div>
                  <div className="text-[11px] font-semibold text-[#5A6F63]">Estado</div>
                  <div className="mt-1 text-xs font-extrabold text-[#005A2B]">
                    {STATUS_CONFIG[selectedTrip.status]?.label ?? selectedTrip.status}
                  </div>
                </div>
                <div>
                  <div className="text-[11px] font-semibold text-[#5A6F63]">Tarifa</div>
                  <div className="mt-1 text-sm font-extrabold tabular-nums text-[#13261B]">
                    {selectedTrip.final_fare != null
                      ? `$${selectedTrip.final_fare.toFixed(2)}`
                      : selectedTrip.calculated_fare != null
                      ? `$${selectedTrip.calculated_fare.toFixed(2)}`
                      : '—'}
                  </div>
                </div>
                <div>
                  <div className="text-[11px] font-semibold text-[#5A6F63]">Pago</div>
                  <div className="mt-1 text-xs font-extrabold text-[#13261B]">
                    {selectedTrip.payment_method === 'cash' ? 'Efectivo' : 'Billetera'}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </>
  )
}
