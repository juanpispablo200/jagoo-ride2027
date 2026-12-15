import { notFound } from 'next/navigation'
import Link from 'next/link'
import { createClient } from '@/lib/supabase/server'
import CancelTripButton from '@/components/trips/CancelTripButton'
import { Trip, TripStatus } from '@/types/database.types'
import { ArrowLeft } from 'lucide-react'

const STATUS_LABEL: Record<TripStatus, string> = {
  requested: 'Solicitado',
  accepted: 'Aceptado',
  driver_arrived: 'Conductor llegó',
  in_progress: 'En curso',
  completed: 'Completado',
  cancelled: 'Cancelado',
}

function formatDate(isoString: string | null) {
  if (!isoString) return '—'
  return new Date(isoString).toLocaleDateString('es-EC', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

interface PageProps {
  params: { id: string }
}

export default async function TripDetailPage({ params }: PageProps) {
  const { id } = params
  const supabase = await createClient()

  const { data: trip } = await supabase
    .from('trips')
    .select('*, profiles!trips_passenger_id_fkey(full_name, phone), drivers(license_plate, vehicle_model, vehicle_color, profiles!drivers_profile_id_fkey(full_name, phone))')
    .eq('id', id)
    .single()

  if (!trip) return notFound()

  const t = trip as Trip & {
    profiles?: { full_name: string; phone: string }
    drivers?: { license_plate: string; vehicle_model: string; vehicle_color: string; profiles?: { full_name: string; phone: string } }
  }

  return (
    <div>
      <Link href="/dashboard/trips" className="mb-4 flex items-center gap-1 text-sm font-medium text-[#0B5D2E] hover:underline">
        <ArrowLeft className="h-4 w-4" /> Volver a viajes
      </Link>

      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-2xl font-bold">Detalle del viaje</h2>
        <CancelTripButton tripId={t.id} status={t.status} />
      </div>

      <div className="grid gap-6 md:grid-cols-2">
        <div className="rounded-lg border bg-white p-6">
          <h3 className="mb-4 font-semibold">Información general</h3>
          <dl className="space-y-3 text-sm">
            <Row label="Estado" value={STATUS_LABEL[t.status] ?? t.status} />
            <Row label="Tipo" value={t.vehicle_type === 'taxi' ? 'Taxi' : 'Moto'} />
            <Row label="Método de pago" value={t.payment_method === 'cash' ? 'Efectivo' : 'Saldo'} />
            <Row label="Tarifa calculada" value={t.calculated_fare != null ? `$${t.calculated_fare.toFixed(2)}` : '—'} />
            <Row label="Tarifa final" value={t.final_fare != null ? `$${t.final_fare.toFixed(2)}` : '—'} />
            <Row label="Fecha solicitud" value={formatDate(t.requested_at)} />
            <Row label="Fecha aceptado" value={formatDate(t.accepted_at ?? null)} />
            <Row label="Fecha inicio" value={formatDate(t.started_at ?? null)} />
            <Row label="Fecha completado" value={formatDate(t.completed_at ?? null)} />
            <Row label="Fecha cancelado" value={formatDate(t.cancelled_at ?? null)} />
          </dl>
        </div>

        <div className="space-y-4">
          <div className="rounded-lg border bg-white p-6">
            <h3 className="mb-4 font-semibold">Ruta</h3>
            <dl className="space-y-3 text-sm">
              <Row label="Origen" value={t.origin_address ?? '—'} />
              <Row label="Destino" value={t.destination_address ?? '—'} />
            </dl>
          </div>

          <div className="rounded-lg border bg-white p-6">
            <h3 className="mb-4 font-semibold">Pasajero</h3>
            <dl className="space-y-2 text-sm">
              <Row label="Nombre" value={t.profiles?.full_name ?? '—'} />
              <Row label="Teléfono" value={t.profiles?.phone ?? '—'} />
            </dl>
          </div>

          {t.drivers && (
            <div className="rounded-lg border bg-white p-6">
              <h3 className="mb-4 font-semibold">Conductor</h3>
              <dl className="space-y-2 text-sm">
                <Row label="Nombre" value={t.drivers.profiles?.full_name ?? '—'} />
                <Row label="Teléfono" value={t.drivers.profiles?.phone ?? '—'} />
                <Row label="Placa" value={t.drivers.license_plate} />
                <Row label="Vehículo" value={`${t.drivers.vehicle_model} (${t.drivers.vehicle_color})`} />
              </dl>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}

function Row({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex justify-between gap-4">
      <dt className="text-muted-foreground">{label}</dt>
      <dd className="font-medium">{value}</dd>
    </div>
  )
}
