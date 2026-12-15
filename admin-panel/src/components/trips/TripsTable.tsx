'use client'

import Link from 'next/link'
import { Trip, TripStatus } from '@/types/database.types'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'

const STATUS_CONFIG: Record<TripStatus, { label: string; color: string }> = {
  requested: { label: 'Solicitado', color: 'bg-gray-100 text-gray-700' },
  accepted: { label: 'Aceptado', color: 'bg-[#EDF6F1] text-[#0B5D2E]' },
  driver_arrived: { label: 'Conductor llegó', color: 'bg-orange-100 text-orange-700' },
  in_progress: { label: 'En curso', color: 'bg-green-100 text-green-700' },
  completed: { label: 'Completado', color: 'bg-emerald-100 text-emerald-800' },
  cancelled: { label: 'Cancelado', color: 'bg-red-100 text-red-700' },
}

interface TripsTableProps {
  trips: Trip[]
}

export default function TripsTable({ trips }: TripsTableProps) {
  if (trips.length === 0) {
    return (
      <div className="rounded-md border bg-white p-8 text-center text-muted-foreground">
        No hay viajes que mostrar con los filtros seleccionados.
      </div>
    )
  }

  return (
    <div className="rounded-md border bg-white">
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Pasajero</TableHead>
            <TableHead>Conductor</TableHead>
            <TableHead>Tipo</TableHead>
            <TableHead>Estado</TableHead>
            <TableHead>Tarifa</TableHead>
            <TableHead>Método de pago</TableHead>
            <TableHead>Fecha</TableHead>
            <TableHead></TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {trips.map((trip) => {
            const statusConfig = STATUS_CONFIG[trip.status] ?? { label: trip.status, color: 'bg-gray-100 text-gray-700' }
            const passenger = (trip as unknown as { profiles?: { full_name: string } }).profiles
            const driver = (trip as unknown as { drivers?: { profiles?: { full_name: string } } }).drivers

            const dateFormatted = new Date(trip.requested_at).toLocaleDateString('es-EC', {
              day: '2-digit',
              month: 'short',
              year: 'numeric',
              hour: '2-digit',
              minute: '2-digit',
            })

            return (
              <TableRow key={trip.id}>
                <TableCell className="font-medium">
                  {passenger?.full_name ?? 'Desconocido'}
                </TableCell>
                <TableCell>
                  {driver?.profiles?.full_name ?? '—'}
                </TableCell>
                <TableCell>
                  <span
                    className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium ${
                      trip.vehicle_type === 'taxi'
                        ? 'bg-yellow-100 text-yellow-800'
                        : 'bg-purple-100 text-purple-800'
                    }`}
                  >
                    {trip.vehicle_type === 'taxi' ? 'Taxi' : 'Moto'}
                  </span>
                </TableCell>
                <TableCell>
                  <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium ${statusConfig.color}`}>
                    {statusConfig.label}
                  </span>
                </TableCell>
                <TableCell>
                  {trip.final_fare != null
                    ? `$${trip.final_fare.toFixed(2)}`
                    : trip.calculated_fare != null
                    ? `$${trip.calculated_fare.toFixed(2)}`
                    : '—'}
                </TableCell>
                <TableCell>
                  {trip.payment_method === 'cash' ? 'Efectivo' : 'Saldo'}
                </TableCell>
                <TableCell className="text-sm text-muted-foreground">{dateFormatted}</TableCell>
                <TableCell>
                  <Link
                    href={`/dashboard/trips/${trip.id}`}
                    className="text-sm font-medium text-[#0B5D2E] hover:underline"
                  >
                    Ver detalle
                  </Link>
                </TableCell>
              </TableRow>
            )
          })}
        </TableBody>
      </Table>
    </div>
  )
}
