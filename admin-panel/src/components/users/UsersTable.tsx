'use client'

import { useState } from 'react'
import {
  deactivateUser,
  activateUser,
  getUserWalletDetail,
  getUserTripsWithRoutes,
  type AdminUserRow,
  type UserTripRouteRow,
} from '@/actions/users'
import type { TripStatus, WalletTransaction } from '@/types/database.types'
import {
  ExternalLink,
  MapPin,
  Navigation,
  Route,
  Wallet,
  X,
} from 'lucide-react'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'

interface UsersTableProps {
  users: AdminUserRow[]
  onRefresh: () => void
}

const ROLE_LABEL: Record<string, string> = {
  passenger: 'Pasajero',
  driver: 'Conductor',
  admin: 'Admin',
}

const ROLE_COLOR: Record<string, string> = {
  passenger: 'bg-[#EAF1FE] text-[#2B59C3]',
  driver: 'bg-[#E3F2EB] text-[#0D6E4F]',
  admin: 'bg-[#F3E8FF] text-[#6B21A8]',
}

const TRIP_STATUS: Record<TripStatus, { label: string; color: string }> = {
  requested: { label: 'Solicitado', color: 'bg-gray-100 text-gray-700' },
  accepted: { label: 'Aceptado', color: 'bg-[#E9F5EE] text-[#005A2B]' },
  driver_arrived: { label: 'Conductor llegó', color: 'bg-[#E9F5EE] text-[#005A2B]' },
  in_progress: { label: 'En curso', color: 'bg-[#00783A] text-white' },
  completed: { label: 'Completado', color: 'bg-emerald-100 text-emerald-800' },
  cancelled: { label: 'Cancelado', color: 'bg-red-100 text-red-700' },
}

export default function UsersTable({ users, onRefresh }: UsersTableProps) {
  const [loadingId, setLoadingId] = useState<string | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)
  const [feedback, setFeedback] = useState<string | null>(null)

  // Panel lateral único de 1 clic por usuario (Carreras + Recorrido + Billetera)
  const [selectedUser, setSelectedUser] = useState<AdminUserRow | null>(null)
  const [drawerTab, setDrawerTab] = useState<'trips' | 'wallet'>('trips')

  const [tripsLoading, setTripsLoading] = useState(false)
  const [tripsError, setTripsError] = useState<string | null>(null)
  const [userTrips, setUserTrips] = useState<UserTripRouteRow[]>([])
  const [selectedTrip, setSelectedTrip] = useState<UserTripRouteRow | null>(null)

  const [walletLoading, setWalletLoading] = useState(false)
  const [walletError, setWalletError] = useState<string | null>(null)
  const [walletDetail, setWalletDetail] = useState<{
    balance: number
    lifetimeEarned: number
    transactions: WalletTransaction[]
  } | null>(null)

  const openUserDrawer = async (user: AdminUserRow, initialTab: 'trips' | 'wallet' = 'trips') => {
    setSelectedUser(user)
    setDrawerTab(initialTab)
    setUserTrips([])
    setSelectedTrip(null)
    setTripsError(null)
    setWalletDetail(null)
    setWalletError(null)

    setTripsLoading(true)
    setWalletLoading(true)

    const [tripsRes, walletRes] = await Promise.all([
      getUserTripsWithRoutes(user.id).catch((err) => ({
        success: false,
        trips: [] as UserTripRouteRow[],
        error: err instanceof Error ? err.message : 'Error al cargar carreras',
      })),
      getUserWalletDetail(user.id).catch((err) => ({
        success: false,
        balance: 0,
        lifetimeEarned: 0,
        transactions: [] as WalletTransaction[],
        error: err instanceof Error ? err.message : 'Error al cargar billetera',
      })),
    ])

    setTripsLoading(false)
    if (!tripsRes.success) {
      setTripsError(tripsRes.error ?? 'Error al cargar carreras')
    } else {
      setUserTrips(tripsRes.trips)
      if (tripsRes.trips.length > 0) {
        setSelectedTrip(tripsRes.trips[0])
      }
    }

    setWalletLoading(false)
    if (!walletRes.success) {
      setWalletError(walletRes.error ?? 'Error al cargar la billetera')
    } else {
      setWalletDetail({
        balance: walletRes.balance,
        lifetimeEarned: walletRes.lifetimeEarned,
        transactions: walletRes.transactions,
      })
    }
  }

  const executeToggleActive = async (user: AdminUserRow) => {
    setLoadingId(user.id)
    setActionError(null)
    setFeedback(null)
    try {
      const result = user.is_active
        ? await deactivateUser(user.id)
        : await activateUser(user.id)
      if (result.success) {
        const nextActive = !user.is_active
        setFeedback(nextActive ? 'Usuario activado correctamente' : 'Usuario desactivado correctamente')
        if (selectedUser?.id === user.id) {
          setSelectedUser({ ...user, is_active: nextActive })
        }
        onRefresh()
      } else {
        setActionError(result.error ?? 'Error al actualizar el usuario')
      }
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Error al actualizar el usuario')
    } finally {
      setLoadingId(null)
    }
  }

  if (users.length === 0) {
    return (
      <div className="rounded-2xl border border-[#E4E7E1] bg-white p-10 text-center">
        <p className="text-sm font-semibold text-[#16211C]">
          No hay usuarios con los filtros seleccionados
        </p>
        <p className="mt-1 text-xs text-[#5B6760]">
          Cambia la búsqueda o los filtros para ver otros registros.
        </p>
      </div>
    )
  }

  return (
    <div className="overflow-hidden rounded-2xl border border-[#E4E7E1] bg-white">
      {actionError && (
        <div className="border-b border-red-200 bg-red-50 px-4 py-2.5 text-sm text-[#B3261E]">
          {actionError}
        </div>
      )}
      {feedback && (
        <div className="border-b border-[#0D6E4F]/20 bg-[#E3F2EB] px-4 py-2.5 text-sm font-medium text-[#0D6E4F]">
          {feedback}
        </div>
      )}

      <div className="overflow-x-auto">
        <Table>
          <TableHeader>
            <TableRow className="bg-[#F5F6F3]/70">
              <TableHead>Usuario (1 clic para ver carreras)</TableHead>
              <TableHead>Teléfono</TableHead>
              <TableHead>Rol</TableHead>
              <TableHead>Carreras</TableHead>
              <TableHead>Estado</TableHead>
              <TableHead className="text-right">Acciones rápidas</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {users.map((user) => {
              const isLoading = loadingId === user.id

              return (
                <TableRow
                  key={user.id}
                  onClick={() => openUserDrawer(user, 'trips')}
                  className="cursor-pointer transition-colors hover:bg-[#F5FAF7]"
                >
                  <TableCell>
                    <div className="font-semibold text-[#16211C]">
                      {user.full_name || 'Sin nombre'}
                    </div>
                    <div className="text-xs text-[#5B6760]">{user.email ?? '—'}</div>
                  </TableCell>
                  <TableCell className="text-sm text-[#5B6760]">
                    {user.phone ?? '—'}
                  </TableCell>
                  <TableCell>
                    <span
                      className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        ROLE_COLOR[user.role] ?? 'bg-gray-100 text-gray-700'
                      }`}
                    >
                      {ROLE_LABEL[user.role] ?? user.role}
                    </span>
                  </TableCell>
                  <TableCell>
                    <span className="inline-flex items-center gap-1 rounded-full bg-[#E9F5EE] px-2.5 py-0.5 text-xs font-bold text-[#005A2B]">
                      {user.total_trips} {user.total_trips === 1 ? 'carrera' : 'carreras'}
                    </span>
                  </TableCell>
                  <TableCell>
                    <span
                      className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        user.is_active
                          ? 'bg-[#E3F2EB] text-[#0D6E4F]'
                          : 'bg-[#FDECEC] text-[#B3261E]'
                      }`}
                    >
                      <span
                        className={`h-1.5 w-1.5 rounded-full ${
                          user.is_active ? 'bg-[#0D6E4F]' : 'bg-[#B3261E]'
                        }`}
                      />
                      {user.is_active ? 'Activo' : 'Inactivo'}
                    </span>
                  </TableCell>
                  <TableCell
                    className="text-right"
                    onClick={(e) => e.stopPropagation()}
                  >
                    <div className="inline-flex flex-wrap items-center justify-end gap-2">
                      <button
                        type="button"
                        onClick={() => openUserDrawer(user, 'trips')}
                        className="inline-flex min-h-[34px] items-center gap-1.5 rounded-lg bg-[#00783A] px-3 py-1.5 text-xs font-bold text-white transition-colors hover:bg-[#005A2B]"
                      >
                        <Route className="h-3.5 w-3.5" />
                        Recorridos
                      </button>
                      <button
                        type="button"
                        onClick={() => openUserDrawer(user, 'wallet')}
                        className="inline-flex min-h-[34px] items-center gap-1.5 rounded-lg border border-[#DCE6E0] bg-white px-3 py-1.5 text-xs font-semibold text-[#16211C] transition-colors hover:bg-[#F5F6F3]"
                      >
                        <Wallet className="h-3.5 w-3.5 text-[#00783A]" />
                        Billetera
                      </button>
                      {user.role !== 'admin' && (
                        <button
                          type="button"
                          onClick={() => executeToggleActive(user)}
                          disabled={isLoading}
                          className={`min-h-[34px] rounded-lg px-3 py-1.5 text-xs font-bold transition-colors ${
                            user.is_active
                              ? 'bg-[#FDECEC] text-[#B3261E] hover:bg-red-100'
                              : 'bg-[#E3F2EB] text-[#0D6E4F] hover:bg-[#d3ebe0]'
                          } disabled:opacity-50`}
                        >
                          {isLoading ? '...' : user.is_active ? 'Desactivar' : 'Activar'}
                        </button>
                      )}
                    </div>
                  </TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
      </div>

      {/* Panel lateral de 1 clic: Carreras, Recorrido en Mapa y Billetera */}
      {selectedUser && (
        <div
          role="dialog"
          aria-modal="true"
          className="fixed inset-0 z-50 flex justify-end bg-black/40 backdrop-blur-[1px]"
          onClick={() => setSelectedUser(null)}
        >
          <div
            className="flex h-full w-full max-w-2xl flex-col overflow-hidden bg-white shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            {/* Cabecera verde institucional */}
            <div className="flex items-center justify-between bg-[#00783A] px-6 py-4 text-white">
              <div>
                <p className="text-[11px] font-bold uppercase tracking-wider text-white/80">
                  {ROLE_LABEL[selectedUser.role] ?? selectedUser.role} ·{' '}
                  {selectedUser.is_active ? 'Cuenta Activa' : 'Cuenta Inactiva'}
                </p>
                <h3 className="text-lg font-extrabold">
                  {selectedUser.full_name || selectedUser.email}
                </h3>
                <p className="text-xs text-white/85">
                  {selectedUser.phone || 'Sin teléfono'} · {selectedUser.email || 'Sin correo'}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setSelectedUser(null)}
                className="rounded-lg p-1.5 text-white/80 hover:bg-white/15 hover:text-white"
                aria-label="Cerrar panel"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {/* Pestañas de 1 clic */}
            <div className="flex items-center justify-between border-b border-[#E2EAE5] bg-[#F6F9F7] px-6 py-2.5">
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setDrawerTab('trips')}
                  className={`inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-bold transition ${
                    drawerTab === 'trips'
                      ? 'bg-[#00783A] text-white'
                      : 'bg-white text-[#3E5247] hover:bg-[#E9F5EE]'
                  }`}
                >
                  <Route className="h-3.5 w-3.5" />
                  Carreras y Recorridos ({userTrips.length})
                </button>
                <button
                  type="button"
                  onClick={() => setDrawerTab('wallet')}
                  className={`inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-bold transition ${
                    drawerTab === 'wallet'
                      ? 'bg-[#00783A] text-white'
                      : 'bg-white text-[#3E5247] hover:bg-[#E9F5EE]'
                  }`}
                >
                  <Wallet className="h-3.5 w-3.5" />
                  Billetera
                </button>
              </div>

              {selectedUser.role !== 'admin' && (
                <button
                  type="button"
                  disabled={loadingId === selectedUser.id}
                  onClick={() => executeToggleActive(selectedUser)}
                  className={`rounded-xl px-3.5 py-2 text-xs font-bold transition ${
                    selectedUser.is_active
                      ? 'bg-[#FDECEC] text-[#B3261E] hover:bg-red-100'
                      : 'bg-[#00783A] text-white hover:bg-[#005A2B]'
                  }`}
                >
                  {selectedUser.is_active ? 'Desactivar cuenta' : 'Activar cuenta'}
                </button>
              )}
            </div>

            {/* Contenido del panel */}
            <div className="flex-1 space-y-5 overflow-y-auto p-6">
              {drawerTab === 'trips' ? (
                tripsLoading ? (
                  <div className="py-12 text-center text-sm text-[#5B6760]">
                    Cargando carreras y recorridos...
                  </div>
                ) : tripsError ? (
                  <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
                    {tripsError}
                  </div>
                ) : userTrips.length === 0 ? (
                  <div className="rounded-2xl border border-dashed border-[#DCE6E0] bg-[#F6F9F7] p-10 text-center">
                    <MapPin className="mx-auto h-8 w-8 text-[#00783A]" />
                    <p className="mt-2 text-sm font-bold text-[#13261B]">
                      Este usuario aún no tiene carreras registradas
                    </p>
                    <p className="mt-1 text-xs text-[#5A6F63]">
                      Cuando realice o atienda viajes en Tena Se Mueve, verás aquí su historial y recorrido exacto.
                    </p>
                  </div>
                ) : (
                  <>
                    {/* Visor inmediato del recorrido de la carrera seleccionada */}
                    {selectedTrip && (
                      <div className="space-y-3 rounded-2xl border border-[#CFE0D6] bg-[#F6F9F7] p-4">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <span className="text-xs font-extrabold uppercase tracking-wider text-[#005A2B]">
                            Recorrido seleccionado
                          </span>
                          <span
                            className={`rounded-full px-2.5 py-0.5 text-xs font-bold ${
                              TRIP_STATUS[selectedTrip.status]?.color ?? 'bg-gray-100 text-gray-700'
                            }`}
                          >
                            {TRIP_STATUS[selectedTrip.status]?.label ?? selectedTrip.status}
                          </span>
                        </div>

                        {(() => {
                          const lat = selectedTrip.origin_lat ?? -0.9938
                          const lng = selectedTrip.origin_lng ?? -77.8129
                          const delta = 0.008
                          const bbox = `${lng - delta},${lat - delta},${lng + delta},${lat + delta}`
                          const osmUrl = `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik&marker=${lat},${lng}`
                          const gmapsUrl =
                            selectedTrip.origin_lat != null &&
                            selectedTrip.origin_lng != null &&
                            selectedTrip.destination_lat != null &&
                            selectedTrip.destination_lng != null
                              ? `https://www.google.com/maps/dir/?api=1&origin=${selectedTrip.origin_lat},${selectedTrip.origin_lng}&destination=${selectedTrip.destination_lat},${selectedTrip.destination_lng}&travelmode=driving`
                              : `https://www.google.com/maps/search/?api=1&query=${lat},${lng}`

                          return (
                            <>
                              <div className="overflow-hidden rounded-xl border border-[#DCE6E0] bg-white">
                                <iframe
                                  title="Mapa del recorrido del usuario"
                                  src={osmUrl}
                                  className="h-48 w-full border-0"
                                  loading="lazy"
                                />
                              </div>

                              <div className="grid gap-2 rounded-xl bg-white p-3.5 text-xs">
                                <div className="flex items-start gap-2">
                                  <span className="mt-1 h-2.5 w-2.5 shrink-0 rounded-full bg-[#00783A]" />
                                  <div>
                                    <span className="font-bold text-[#005A2B]">Origen: </span>
                                    <span className="font-semibold text-[#13261B]">
                                      {selectedTrip.origin_address || 'Ubicación GPS en Tena'}
                                    </span>
                                  </div>
                                </div>
                                <div className="flex items-start gap-2">
                                  <span className="mt-1 h-2.5 w-2.5 shrink-0 rounded-[2px] bg-[#13261B]" />
                                  <div>
                                    <span className="font-bold text-[#13261B]">Destino: </span>
                                    <span className="font-semibold text-[#13261B]">
                                      {selectedTrip.destination_address || 'Destino en Tena'}
                                    </span>
                                  </div>
                                </div>
                                <div className="flex flex-wrap items-center justify-between gap-2 border-t border-[#ECEFED] pt-2 text-[11.5px] text-[#5A6F63]">
                                  <span>
                                    {selectedTrip.role_in_trip === 'driver' ? 'Pasajero: ' : 'Conductor: '}
                                    <strong className="text-[#13261B]">
                                      {selectedTrip.counterpart_name}
                                    </strong>
                                    {selectedTrip.driver_plate ? ` · ${selectedTrip.driver_plate}` : ''}
                                  </span>
                                  <span className="font-extrabold text-[#00783A]">
                                    {selectedTrip.final_fare != null
                                      ? `$${selectedTrip.final_fare.toFixed(2)}`
                                      : selectedTrip.calculated_fare != null
                                      ? `$${selectedTrip.calculated_fare.toFixed(2)}`
                                      : '—'}
                                  </span>
                                </div>
                              </div>

                              <a
                                href={gmapsUrl}
                                target="_blank"
                                rel="noopener noreferrer"
                                className="flex w-full items-center justify-center gap-2 rounded-xl bg-[#00783A] px-4 py-2.5 text-xs font-bold text-white transition hover:bg-[#005A2B]"
                              >
                                <Navigation className="h-4 w-4" />
                                Ver recorrido completo en Google Maps
                                <ExternalLink className="h-3.5 w-3.5" />
                              </a>
                            </>
                          )
                        })()}
                      </div>
                    )}

                    {/* Lista de todas las carreras del usuario (1 clic para cambiar de recorrido) */}
                    <div className="space-y-2">
                      <h4 className="text-xs font-extrabold uppercase tracking-wider text-[#5A6F63]">
                        Todas las carreras ({userTrips.length}) — haz clic en cualquiera
                      </h4>
                      <div className="space-y-2">
                        {userTrips.map((t) => {
                          const isCurrent = selectedTrip?.id === t.id
                          const fare = t.final_fare ?? t.calculated_fare
                          return (
                            <button
                              key={t.id}
                              type="button"
                              onClick={() => setSelectedTrip(t)}
                              className={`w-full rounded-xl border p-3.5 text-left transition ${
                                isCurrent
                                  ? 'border-[#00783A] bg-[#E9F5EE]/70'
                                  : 'border-[#E2EAE5] bg-white hover:bg-[#F6F9F7]'
                              }`}
                            >
                              <div className="flex items-center justify-between gap-2">
                                <span className="text-xs font-bold text-[#5A6F63]">
                                  {new Date(t.requested_at).toLocaleString('es-EC', {
                                    day: '2-digit',
                                    month: 'short',
                                    year: 'numeric',
                                    hour: '2-digit',
                                    minute: '2-digit',
                                  })}
                                </span>
                                <div className="flex items-center gap-2">
                                  <span
                                    className={`rounded-full px-2 py-0.5 text-[11px] font-bold ${
                                      TRIP_STATUS[t.status]?.color ?? 'bg-gray-100 text-gray-700'
                                    }`}
                                  >
                                    {TRIP_STATUS[t.status]?.label ?? t.status}
                                  </span>
                                  <span className="text-xs font-extrabold text-[#13261B]">
                                    {fare != null ? `$${fare.toFixed(2)}` : '—'}
                                  </span>
                                </div>
                              </div>
                              <div className="mt-1.5 truncate text-xs font-semibold text-[#13261B]">
                                {t.origin_address || 'Tena'} → {t.destination_address || 'Destino'}
                              </div>
                            </button>
                          )
                        })}
                      </div>
                    </div>
                  </>
                )
              ) : walletLoading ? (
                <div className="py-12 text-center text-sm text-[#5B6760]">
                  Cargando saldo y movimientos...
                </div>
              ) : walletError ? (
                <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
                  {walletError}
                </div>
              ) : walletDetail ? (
                <>
                  <div className="grid gap-3 sm:grid-cols-2">
                    <div className="rounded-xl border border-[#B7DFCA] bg-[#E8F4ED] p-4">
                      <span className="text-xs font-semibold uppercase tracking-wide text-[#0B5D2E]">
                        Saldo actual
                      </span>
                      <p className="mt-1 text-2xl font-extrabold text-[#0B5D2E]">
                        ${walletDetail.balance.toFixed(2)}
                      </p>
                    </div>
                    <div className="rounded-xl border border-[#E4E7E1] bg-[#F8FAF9] p-4">
                      <span className="text-xs font-semibold uppercase tracking-wide text-[#5B6760]">
                        Total acumulado
                      </span>
                      <p className="mt-1 text-2xl font-extrabold text-[#16211C]">
                        ${walletDetail.lifetimeEarned.toFixed(2)}
                      </p>
                    </div>
                  </div>

                  <div>
                    <h4 className="mb-2 text-sm font-bold text-[#16211C]">
                      Movimientos ({walletDetail.transactions.length})
                    </h4>
                    {walletDetail.transactions.length === 0 ? (
                      <div className="rounded-xl border border-[#E4E7E1] bg-[#F8FAF9] p-6 text-center text-sm text-[#5B6760]">
                        Sin movimientos en la billetera.
                      </div>
                    ) : (
                      <div className="overflow-hidden rounded-xl border border-[#E4E7E1]">
                        <table className="w-full text-left text-xs">
                          <thead className="bg-[#F8FAF9] text-[#5B6760]">
                            <tr>
                              <th className="px-3 py-2.5 font-semibold">Fecha</th>
                              <th className="px-3 py-2.5 font-semibold">Detalle</th>
                              <th className="px-3 py-2.5 text-right font-semibold">Monto</th>
                            </tr>
                          </thead>
                          <tbody className="divide-y divide-[#E4E7E1]">
                            {walletDetail.transactions.map((tx) => {
                              const creditTypes = new Set([
                                'top_up',
                                'recarga',
                                'trip_earning',
                                'withdrawal_reversal',
                                'reverso',
                                'refund',
                                'credit',
                              ])
                              const isPositive =
                                tx.type === 'adjustment' || tx.type === 'ajuste'
                                  ? tx.amount >= 0
                                  : creditTypes.has(tx.type)
                              return (
                                <tr key={tx.id} className="hover:bg-[#F8FAF9]">
                                  <td className="whitespace-nowrap px-3 py-2 text-[#5B6760]">
                                    {new Date(tx.created_at).toLocaleString('es-EC', {
                                      day: '2-digit',
                                      month: 'short',
                                      hour: '2-digit',
                                      minute: '2-digit',
                                    })}
                                  </td>
                                  <td className="px-3 py-2 font-medium text-[#16211C]">
                                    {tx.description || tx.type}
                                  </td>
                                  <td
                                    className={`whitespace-nowrap px-3 py-2 text-right font-bold ${
                                      isPositive ? 'text-[#0B5D2E]' : 'text-[#B3261E]'
                                    }`}
                                  >
                                    {isPositive ? '+' : '-'}${Math.abs(tx.amount).toFixed(2)}
                                  </td>
                                </tr>
                              )
                            })}
                          </tbody>
                        </table>
                      </div>
                    )}
                  </div>
                </>
              ) : null}
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
