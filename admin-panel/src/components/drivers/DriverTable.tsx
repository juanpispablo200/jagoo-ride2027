'use client'

import { useState } from 'react'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import DriverStatusBadge from './DriverStatusBadge'
import {
  approveDriver,
  blockDriver,
  getSignedDocumentUrl,
  updateDriverCategory,
} from '@/actions/drivers'
import { formatDate, formatPhone } from '@/lib/utils'
import type { Driver, VehicleCategory } from '@/types/database.types'
import {
  Car,
  CheckCircle2,
  ExternalLink,
  FileText,
  MapPin,
  ShieldBan,
  Truck,
  X,
} from 'lucide-react'

interface DriverTableProps {
  drivers: Driver[]
  loading: boolean
  page: number
  totalPages: number
  onPageChange: (page: number) => void
  onRefresh: () => void
}

export default function DriverTable({
  drivers,
  loading,
  page,
  totalPages,
  onPageChange,
  onRefresh,
}: DriverTableProps) {
  const [selectedDriver, setSelectedDriver] = useState<Driver | null>(null)
  const [busyId, setBusyId] = useState<string | null>(null)
  const [blockReason, setBlockReason] = useState('')
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null)

  async function handleQuickBlock(driver: Driver, reason?: string) {
    setBusyId(driver.id)
    setFeedback(null)
    const res = await blockDriver(driver.id, reason?.trim() || 'Bloqueado por administración')
    setBusyId(null)
    if (res.error) {
      setFeedback({ type: 'err', text: res.error })
    } else {
      setFeedback({
        type: 'ok',
        text: `Taxi ${driver.license_plate} bloqueado y desconectado.`,
      })
      setBlockReason('')
      if (selectedDriver?.id === driver.id) {
        setSelectedDriver({ ...driver, status: 'blocked', is_online: false })
      }
      onRefresh()
    }
  }

  async function handleQuickApprove(driver: Driver) {
    setBusyId(driver.id)
    setFeedback(null)
    const res = await approveDriver(driver.id)
    setBusyId(null)
    if (res.error) {
      setFeedback({ type: 'err', text: res.error })
    } else {
      setFeedback({
        type: 'ok',
        text: `Taxi ${driver.license_plate} activado y aprobado.`,
      })
      if (selectedDriver?.id === driver.id) {
        setSelectedDriver({ ...driver, status: 'approved' })
      }
      onRefresh()
    }
  }

  async function handleChangeCategory(driver: Driver, category: VehicleCategory) {
    setBusyId(driver.id)
    setFeedback(null)
    const res = await updateDriverCategory(driver.id, category)
    setBusyId(null)
    if (res.error) {
      setFeedback({ type: 'err', text: res.error })
    } else {
      setFeedback({
        type: 'ok',
        text: `Unidad ${driver.license_plate} clasificada como ${category === 'camioneta' ? 'Camioneta' : 'Auto'}.`,
      })
      if (selectedDriver?.id === driver.id) {
        setSelectedDriver({ ...driver, vehicle_category: category })
      }
      onRefresh()
    }
  }

  async function handleOpenDoc(path: string | null) {
    if (!path) return
    const res = await getSignedDocumentUrl(path)
    if (res.url) {
      window.open(res.url, '_blank', 'noopener,noreferrer')
    } else if (res.error) {
      setFeedback({ type: 'err', text: res.error })
    }
  }

  if (loading) {
    return (
      <div className="space-y-3">
        {Array.from({ length: 5 }).map((_, i) => (
          <Skeleton key={i} className="h-12 w-full rounded-md" />
        ))}
      </div>
    )
  }

  return (
    <div className="space-y-4">
      {feedback && (
        <div
          className={`flex items-center justify-between rounded-xl border px-4 py-3 text-sm font-medium ${
            feedback.type === 'ok'
              ? 'border-[#C7E5D4] bg-[#E9F5EE] text-[#005A2B]'
              : 'border-red-200 bg-red-50 text-red-700'
          }`}
        >
          <span>{feedback.text}</span>
          <button type="button" onClick={() => setFeedback(null)} className="opacity-70 hover:opacity-100">
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      <div className="overflow-hidden rounded-2xl border border-[#E2EAE5] bg-white shadow-[0_1px_3px_rgba(11,93,46,0.04)]">
        <Table>
          <TableHeader>
            <TableRow className="bg-[#F6F9F7]">
              <TableHead>Conductor</TableHead>
              <TableHead>Teléfono</TableHead>
              <TableHead>Catálogo</TableHead>
              <TableHead>Placa y Vehículo</TableHead>
              <TableHead>Estado</TableHead>
              <TableHead>Registro</TableHead>
              <TableHead className="text-right">Acción rápida</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {drivers.length === 0 ? (
              <TableRow>
                <TableCell colSpan={7} className="py-10 text-center text-muted-foreground">
                  No hay taxis registrados en este catálogo.
                </TableCell>
              </TableRow>
            ) : (
              drivers.map((driver) => {
                const isCamioneta = driver.vehicle_category === 'camioneta'
                const isBlocked = driver.status === 'blocked'
                const isBusy = busyId === driver.id
                return (
                  <TableRow
                    key={driver.id}
                    onClick={() => setSelectedDriver(driver)}
                    className="cursor-pointer transition-colors hover:bg-[#F5FAF7]"
                  >
                    <TableCell>
                      <div className="flex items-center gap-2.5">
                        <span
                          className={`h-2.5 w-2.5 shrink-0 rounded-full ${
                            driver.is_online && !isBlocked ? 'bg-[#00783A]' : 'bg-gray-300'
                          }`}
                          title={driver.is_online ? 'En línea' : 'Desconectado'}
                        />
                        <span className="font-semibold text-[#13261B]">
                          {driver.profiles?.full_name ?? '—'}
                        </span>
                      </div>
                    </TableCell>
                    <TableCell className="text-sm text-[#465A50]">
                      {formatPhone(driver.profiles?.phone ?? null)}
                    </TableCell>
                    <TableCell>
                      <span className="inline-flex items-center gap-1.5 rounded-full bg-[#E9F5EE] px-2.5 py-1 text-xs font-semibold text-[#005A2B]">
                        {isCamioneta ? <Truck className="h-3.5 w-3.5" /> : <Car className="h-3.5 w-3.5" />}
                        {isCamioneta ? 'Camioneta' : 'Auto'}
                      </span>
                    </TableCell>
                    <TableCell>
                      <div className="font-bold text-[#13261B]">{driver.license_plate}</div>
                      <div className="text-xs text-[#5A6F63]">
                        {[driver.vehicle_brand, driver.vehicle_model].filter(Boolean).join(' ') || 'Taxi Oficial'}
                      </div>
                    </TableCell>
                    <TableCell>
                      <DriverStatusBadge status={driver.status} />
                    </TableCell>
                    <TableCell className="text-xs text-muted-foreground">
                      {formatDate(driver.created_at)}
                    </TableCell>
                    <TableCell
                      className="text-right"
                      onClick={(e) => e.stopPropagation()}
                    >
                      <div className="inline-flex items-center justify-end gap-2">
                        {isBlocked ? (
                          <Button
                            size="sm"
                            disabled={isBusy}
                            onClick={() => handleQuickApprove(driver)}
                            className="bg-[#00783A] text-white hover:bg-[#005A2B]"
                          >
                            <CheckCircle2 className="mr-1.5 h-3.5 w-3.5" />
                            Activar
                          </Button>
                        ) : (
                          <Button
                            size="sm"
                            variant="destructive"
                            disabled={isBusy}
                            onClick={() => handleQuickBlock(driver)}
                          >
                            <ShieldBan className="mr-1.5 h-3.5 w-3.5" />
                            Bloquear
                          </Button>
                        )}
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => setSelectedDriver(driver)}
                        >
                          Detalles
                        </Button>
                      </div>
                    </TableCell>
                  </TableRow>
                )
              })
            )}
          </TableBody>
        </Table>
      </div>

      <div className="flex items-center justify-between">
        <span className="text-sm text-muted-foreground">
          Página {page} de {totalPages}
        </span>
        <div className="flex gap-2">
          <Button
            variant="outline"
            size="sm"
            disabled={page <= 1}
            onClick={() => onPageChange(page - 1)}
          >
            Anterior
          </Button>
          <Button
            variant="outline"
            size="sm"
            disabled={page >= totalPages}
            onClick={() => onPageChange(page + 1)}
          >
            Siguiente
          </Button>
        </div>
      </div>

      {/* Panel lateral de 1 clic con todos los detalles, clasificación y bloqueo claro */}
      {selectedDriver && (
        <div
          className="fixed inset-0 z-50 flex justify-end bg-black/35 backdrop-blur-[1px]"
          onClick={() => setSelectedDriver(null)}
        >
          <div
            className="flex h-full w-full max-w-md flex-col overflow-y-auto bg-white shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between border-b border-[#E2EAE5] bg-[#00783A] px-6 py-4 text-white">
              <div>
                <p className="text-[11px] font-bold uppercase tracking-wider text-white/80">
                  Ficha de Taxi Oficial
                </p>
                <h3 className="text-lg font-extrabold">
                  {selectedDriver.profiles?.full_name ?? 'Conductor'}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setSelectedDriver(null)}
                className="rounded-lg p-1.5 text-white/80 hover:bg-white/15 hover:text-white"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="flex-1 space-y-5 p-6">
              {/* Estado y Placa */}
              <div className="flex items-center justify-between rounded-xl border border-[#E2EAE5] bg-[#F6F9F7] p-4">
                <div>
                  <div className="text-xs font-semibold text-[#5A6F63]">Placa registrada</div>
                  <div className="text-xl font-extrabold text-[#13261B]">
                    {selectedDriver.license_plate}
                  </div>
                  <div className="text-xs text-[#5A6F63]">
                    {[selectedDriver.vehicle_brand, selectedDriver.vehicle_model, selectedDriver.vehicle_year]
                      .filter(Boolean)
                      .join(' · ')}
                  </div>
                </div>
                <div className="flex flex-col items-end gap-1.5">
                  <DriverStatusBadge status={selectedDriver.status} />
                  <span className="text-xs font-semibold text-[#005A2B]">
                    {selectedDriver.is_online ? 'En línea ahora' : 'Desconectado'}
                  </span>
                </div>
              </div>

              {/* Selector de Catálogo: Auto vs Camioneta */}
              <div className="space-y-2">
                <div className="text-xs font-bold uppercase tracking-wider text-[#5A6F63]">
                  Catálogo de unidad
                </div>
                <div className="grid grid-cols-2 gap-2">
                  {(['auto', 'camioneta'] as const).map((cat) => {
                    const active = (selectedDriver.vehicle_category ?? 'auto') === cat
                    return (
                      <button
                        key={cat}
                        type="button"
                        disabled={busyId === selectedDriver.id}
                        onClick={() => handleChangeCategory(selectedDriver, cat)}
                        className={`flex items-center justify-center gap-2 rounded-xl border px-3 py-2.5 text-sm font-bold transition ${
                          active
                            ? 'border-[#00783A] bg-[#00783A] text-white'
                            : 'border-[#DCE6E0] bg-white text-[#13261B] hover:bg-[#F5FAF7]'
                        }`}
                      >
                        {cat === 'camioneta' ? (
                          <Truck className="h-4 w-4" />
                        ) : (
                          <Car className="h-4 w-4" />
                        )}
                        {cat === 'camioneta' ? 'Camioneta' : 'Auto'}
                      </button>
                    )
                  })}
                </div>
              </div>

              {/* Ubicación actual del taxi */}
              <div className="rounded-xl border border-[#E2EAE5] p-4">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2 text-sm font-bold text-[#13261B]">
                    <MapPin className="h-4 w-4 text-[#00783A]" />
                    Última ubicación GPS
                  </div>
                  {selectedDriver.current_lat != null && selectedDriver.current_lng != null && (
                    <a
                      href={`https://www.google.com/maps/search/?api=1&query=${selectedDriver.current_lat},${selectedDriver.current_lng}`}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1 text-xs font-bold text-[#00783A] hover:underline"
                    >
                      Ver en Maps
                      <ExternalLink className="h-3 w-3" />
                    </a>
                  )}
                </div>
                <p className="mt-1.5 text-xs text-[#5A6F63]">
                  {selectedDriver.current_lat != null && selectedDriver.current_lng != null
                    ? `${selectedDriver.current_lat.toFixed(5)}, ${selectedDriver.current_lng.toFixed(5)} · Tena, Napo`
                    : 'Sin señal GPS reciente registrada.'}
                </p>
              </div>

              {/* Datos de contacto y estadísticas */}
              <div className="grid grid-cols-2 gap-3 text-sm">
                <div className="rounded-xl border border-[#E2EAE5] p-3">
                  <div className="text-[11px] font-semibold text-[#5A6F63]">Teléfono</div>
                  <div className="font-bold text-[#13261B]">
                    {formatPhone(selectedDriver.profiles?.phone ?? null)}
                  </div>
                </div>
                <div className="rounded-xl border border-[#E2EAE5] p-3">
                  <div className="text-[11px] font-semibold text-[#5A6F63]">Viajes / Nota</div>
                  <div className="font-bold text-[#13261B]">
                    {selectedDriver.total_trips} viajes · {selectedDriver.avg_rating.toFixed(1)}
                  </div>
                </div>
              </div>

              {/* Documentos */}
              <div className="space-y-2">
                <div className="text-xs font-bold uppercase tracking-wider text-[#5A6F63]">
                  Documentos del conductor
                </div>
                <div className="grid grid-cols-3 gap-2">
                  {[
                    ['Cédula', selectedDriver.cedula_url],
                    ['Licencia', selectedDriver.license_url],
                    ['Vehículo', selectedDriver.vehicle_photo_url],
                  ].map(([label, url]) => (
                    <button
                      key={String(label)}
                      type="button"
                      disabled={!url}
                      onClick={() => handleOpenDoc(url as string | null)}
                      className="flex flex-col items-center gap-1 rounded-xl border border-[#DCE6E0] bg-[#F6F9F7] px-2 py-3 text-xs font-bold text-[#005A2B] transition hover:bg-[#E9F5EE] disabled:opacity-40"
                    >
                      <FileText className="h-4 w-4" />
                      <span>{String(label)}</span>
                    </button>
                  ))}
                </div>
              </div>

              {/* Bloqueo / Activación clara */}
              <div className="space-y-3 rounded-xl border border-[#E2EAE5] bg-[#FAFDFB] p-4">
                <div className="text-xs font-bold uppercase tracking-wider text-[#5A6F63]">
                  Control de acceso del taxi
                </div>
                {selectedDriver.status !== 'blocked' ? (
                  <>
                    <input
                      type="text"
                      value={blockReason}
                      onChange={(e) => setBlockReason(e.target.value)}
                      placeholder="Motivo del bloqueo (opcional)"
                      className="w-full rounded-lg border border-[#DCE6E0] bg-white px-3 py-2 text-sm focus:border-[#00783A] focus:outline-none"
                    />
                    <Button
                      variant="destructive"
                      disabled={busyId === selectedDriver.id}
                      onClick={() => handleQuickBlock(selectedDriver, blockReason)}
                      className="w-full"
                    >
                      <ShieldBan className="mr-2 h-4 w-4" />
                      Bloquear y desconectar taxi
                    </Button>
                  </>
                ) : (
                  <>
                    {selectedDriver.rejection_reason && (
                      <p className="text-xs text-red-700">
                        Motivo actual: {selectedDriver.rejection_reason}
                      </p>
                    )}
                    <Button
                      disabled={busyId === selectedDriver.id}
                      onClick={() => handleQuickApprove(selectedDriver)}
                      className="w-full bg-[#00783A] text-white hover:bg-[#005A2B]"
                    >
                      <CheckCircle2 className="mr-2 h-4 w-4" />
                      Desbloquear y activar taxi
                    </Button>
                  </>
                )}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
