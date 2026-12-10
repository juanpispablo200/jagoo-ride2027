'use client'

import { useState } from 'react'
import { useParams, useRouter } from 'next/navigation'
import { ArrowLeft, Star } from 'lucide-react'
import { useDriverDetail } from '@/hooks/useDriverDetail'
import DriverStatusBadge from '@/components/drivers/DriverStatusBadge'
import DocumentViewer from '@/components/drivers/DocumentViewer'
import ApproveBlockDialog from '@/components/drivers/ApproveBlockDialog'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { Separator } from '@/components/ui/separator'
import { formatDate, formatPhone } from '@/lib/utils'

export default function DriverDetailPage() {
  const params = useParams()
  const router = useRouter()
  const driverId = params.id as string

  const { driver, loading, error, refetch } = useDriverDetail(driverId)

  const [approveOpen, setApproveOpen] = useState(false)
  const [blockOpen, setBlockOpen] = useState(false)

  if (loading) {
    return (
      <div className="space-y-4">
        <Skeleton className="h-8 w-48" />
        <Skeleton className="h-64 w-full" />
        <Skeleton className="h-64 w-full" />
      </div>
    )
  }

  if (error || !driver) {
    return (
      <div className="rounded-md border border-red-200 bg-red-50 p-6 text-red-700">
        {error ?? 'Conductor no encontrado.'}
      </div>
    )
  }

  const profile = driver.profiles
  const canApprove = driver.status === 'pending' || driver.status === 'blocked'
  const canBlock = driver.status === 'approved' || driver.status === 'pending'
  const driverName = profile?.full_name ?? 'Conductor'

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-4">
        <Button
          variant="outline"
          size="sm"
          onClick={() => router.push('/dashboard/drivers')}
        >
          <ArrowLeft className="mr-2 h-4 w-4" />
          Volver a conductores
        </Button>
        <div className="flex items-center gap-3">
          <h2 className="text-2xl font-bold">{driverName}</h2>
          <DriverStatusBadge status={driver.status} />
        </div>
      </div>

      {/* Datos personales */}
      <Card>
        <CardHeader>
          <CardTitle>Datos personales</CardTitle>
        </CardHeader>
        <CardContent className="grid gap-3 sm:grid-cols-2">
          <InfoRow label="Nombre completo" value={driverName} />
          <InfoRow label="Teléfono" value={formatPhone(profile?.phone ?? null)} />
          <InfoRow label="Fecha de registro" value={formatDate(driver.created_at)} />
        </CardContent>
      </Card>

      {/* Datos del vehículo */}
      <Card>
        <CardHeader>
          <CardTitle>Datos del vehículo</CardTitle>
        </CardHeader>
        <CardContent className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <InfoRow label="Tipo" value={driver.vehicle_type === 'taxi' ? 'Taxi' : 'Moto'} />
          <InfoRow label="Placa" value={driver.license_plate} />
          <InfoRow label="Marca" value={driver.vehicle_brand} />
          <InfoRow label="Modelo" value={driver.vehicle_model} />
          <InfoRow label="Año" value={driver.vehicle_year?.toString() ?? '—'} />
          <InfoRow label="Color" value={driver.vehicle_color ?? '—'} />
          <div className="sm:col-span-2 lg:col-span-3 flex items-center gap-6">
            <div className="flex items-center gap-1">
              <Star className="h-4 w-4 fill-yellow-400 text-yellow-400" />
              <span className="font-semibold">{driver.avg_rating.toFixed(2)}</span>
              <span className="text-sm text-muted-foreground">calificación</span>
            </div>
            <div>
              <span className="font-semibold">{driver.total_trips}</span>
              <span className="ml-1 text-sm text-muted-foreground">viajes totales</span>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Documentos */}
      <Card>
        <CardHeader>
          <CardTitle>Documentos</CardTitle>
        </CardHeader>
        <CardContent className="grid gap-6 sm:grid-cols-3">
          <DocumentViewer storagePath={driver.cedula_url} label="Cédula" />
          <DocumentViewer storagePath={driver.license_url} label="Licencia de conducir" />
          <DocumentViewer storagePath={driver.vehicle_photo_url} label="Foto del vehículo" />
        </CardContent>
      </Card>

      {/* Acciones */}
      <Card>
        <CardHeader>
          <CardTitle>Acciones</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="flex flex-wrap gap-3">
            {canApprove && (
              <Button
                className="bg-green-600 hover:bg-green-700 text-white"
                onClick={() => setApproveOpen(true)}
              >
                Aprobar conductor
              </Button>
            )}
            {canBlock && (
              <Button
                className="bg-red-600 hover:bg-red-700 text-white"
                onClick={() => setBlockOpen(true)}
              >
                Bloquear conductor
              </Button>
            )}
            {!canApprove && !canBlock && (
              <p className="text-sm text-muted-foreground">No hay acciones disponibles.</p>
            )}
          </div>

          {driver.rejection_reason && (
            <>
              <Separator className="my-4" />
              <div>
                <p className="text-sm font-medium">Nota anterior:</p>
                <p className="mt-1 text-sm text-muted-foreground">{driver.rejection_reason}</p>
              </div>
            </>
          )}
        </CardContent>
      </Card>

      <ApproveBlockDialog
        driverId={driver.id}
        driverName={driverName}
        action="approve"
        open={approveOpen}
        onOpenChange={setApproveOpen}
        onSuccess={refetch}
      />
      <ApproveBlockDialog
        driverId={driver.id}
        driverName={driverName}
        action="block"
        open={blockOpen}
        onOpenChange={setBlockOpen}
        onSuccess={refetch}
      />
    </div>
  )
}

function InfoRow({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <p className="text-xs text-muted-foreground">{label}</p>
      <p className="text-sm font-medium">{value}</p>
    </div>
  )
}
