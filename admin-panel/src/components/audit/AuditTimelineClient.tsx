'use client'

import { useMemo, useState } from 'react'
import { Search } from 'lucide-react'

export interface AuditLogItem {
  id: string
  action: string
  entity_type: string
  entity_id: string | null
  details: Record<string, unknown> | null
  created_at: string
  profiles?: {
    full_name?: string | null
  } | null
}

type CategoryKey = 'all' | 'ads' | 'finance' | 'operations' | 'settings'

interface ActionMeta {
  label: string
  category: Exclude<CategoryKey, 'all'>
  tone: 'emerald' | 'blue' | 'amber' | 'rose' | 'slate'
  icon: string
}

const ACTION_META: Record<string, ActionMeta> = {
  create_ad_campaign: {
    label: 'Anuncio publicado',
    category: 'ads',
    tone: 'blue',
    icon: '/icons/tena-v2/conductores/solicitud.svg',
  },
  update_ad_campaign: {
    label: 'Anuncio actualizado',
    category: 'ads',
    tone: 'blue',
    icon: '/icons/tena-v2/conductores/solicitud.svg',
  },
  toggle_ad_campaign: {
    label: 'Estado de anuncio cambiado',
    category: 'ads',
    tone: 'amber',
    icon: '/icons/tena-v2/conductores/solicitud.svg',
  },
  delete_ad_campaign: {
    label: 'Anuncio eliminado',
    category: 'ads',
    tone: 'rose',
    icon: '/icons/tena-v2/conductores/solicitud.svg',
  },
  approve_top_up: {
    label: 'Recarga aprobada',
    category: 'finance',
    tone: 'emerald',
    icon: '/icons/tena-v2/pasajeros/billetera.svg',
  },
  reject_top_up: {
    label: 'Recarga rechazada',
    category: 'finance',
    tone: 'rose',
    icon: '/icons/tena-v2/pasajeros/billetera.svg',
  },
  mark_withdrawal_paid: {
    label: 'Retiro pagado',
    category: 'finance',
    tone: 'emerald',
    icon: '/icons/tena-v2/conductores/ganancias.svg',
  },
  reject_withdrawal: {
    label: 'Retiro rechazado',
    category: 'finance',
    tone: 'rose',
    icon: '/icons/tena-v2/conductores/ganancias.svg',
  },
  approve_driver: {
    label: 'Conductor aprobado',
    category: 'operations',
    tone: 'emerald',
    icon: '/icons/tena-v2/conductores/inicio.svg',
  },
  block_driver: {
    label: 'Conductor bloqueado',
    category: 'operations',
    tone: 'rose',
    icon: '/icons/tena-v2/conductores/inicio.svg',
  },
  deactivate_user: {
    label: 'Usuario desactivado',
    category: 'operations',
    tone: 'rose',
    icon: '/icons/tena-v2/pasajeros/cuenta.svg',
  },
  activate_user: {
    label: 'Usuario reactivado',
    category: 'operations',
    tone: 'emerald',
    icon: '/icons/tena-v2/pasajeros/cuenta.svg',
  },
  cancel_trip: {
    label: 'Viaje cancelado',
    category: 'operations',
    tone: 'amber',
    icon: '/icons/tena-v2/conductores/ruta.svg',
  },
  update_fare_config: {
    label: 'Tarifas actualizadas',
    category: 'settings',
    tone: 'amber',
    icon: '/icons/tena-v2/conductores/comision.svg',
  },
  update_wallet_settings: {
    label: 'Ajustes de billetera',
    category: 'settings',
    tone: 'slate',
    icon: '/icons/tena-v2/pasajeros/configuracion.svg',
  },
  update_report_status: {
    label: 'Reporte actualizado',
    category: 'operations',
    tone: 'blue',
    icon: '/icons/tena-v2/pasajeros/seguridad.svg',
  },
}

const ENTITY_LABELS: Record<string, string> = {
  ad_campaigns: 'Publicidad',
  top_up_requests: 'Recarga de billetera',
  withdrawal_requests: 'Retiro de conductor',
  drivers: 'Conductor',
  profiles: 'Usuario',
  trips: 'Viaje',
  fare_config: 'Tarifas',
  app_settings: 'Configuración',
  support_reports: 'Soporte',
}

const PLACEMENT_LABELS: Record<string, string> = {
  passenger_home: 'Inicio Pasajero',
  driver_home: 'Inicio Conductor',
  both: 'Pasajero y Conductor',
}

const MEDIA_LABELS: Record<string, string> = {
  banner: 'Imagen',
  image: 'Imagen',
  video: 'Video',
}

const STATUS_LABELS: Record<string, string> = {
  approved: 'Aprobado',
  rejected: 'Rechazado',
  paid: 'Pagado',
  pending: 'Pendiente',
  active: 'Activo',
  inactive: 'Inactivo',
  blocked: 'Bloqueado',
  resolved: 'Resuelto',
  cancelled: 'Cancelado',
}

const DETAIL_KEY_LABELS: Record<string, string> = {
  title: 'Título',
  amount: 'Monto',
  placement: 'Ubicación',
  media_type: 'Formato',
  status: 'Estado',
  is_active: 'Estado',
  reason: 'Motivo',
  notes: 'Nota',
  commission_rate: 'Comisión',
  platform_commission_pct: 'Comisión',
  base_fare: 'Tarifa base',
  per_km: 'Por km',
  license_plate: 'Placa',
  bank_name: 'Banco',
  role: 'Rol',
  admin_role: 'Área',
}

const HIDDEN_KEYS = new Set([
  'id',
  'user_id',
  'driver_id',
  'profile_id',
  'trip_id',
  'campaign_id',
  'admin_id',
  'media_url',
  'target_url',
  'receipt_url',
])

const TONE_BADGE: Record<ActionMeta['tone'], string> = {
  emerald: 'bg-[#E9F6EF] text-[#00783A] ring-1 ring-[#00783A]/15',
  blue: 'bg-sky-50 text-sky-800 ring-1 ring-sky-200/80',
  amber: 'bg-amber-50 text-amber-900 ring-1 ring-amber-200/80',
  rose: 'bg-rose-50 text-rose-800 ring-1 ring-rose-200/80',
  slate: 'bg-slate-100 text-slate-700 ring-1 ring-slate-200/80',
}

function isUuidLike(val: string): boolean {
  return /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(val)
}

function formatDetailChips(details: Record<string, unknown> | null): { label: string; value: string; highlight?: boolean }[] {
  if (!details || typeof details !== 'object') return []
  const chips: { label: string; value: string; highlight?: boolean }[] = []

  for (const [key, raw] of Object.entries(details)) {
    if (raw === null || raw === undefined || raw === '') continue
    if (HIDDEN_KEYS.has(key) || key.endsWith('_id')) continue
    if (typeof raw === 'string' && isUuidLike(raw)) continue
    if (typeof raw === 'object') continue

    const label = DETAIL_KEY_LABELS[key] ?? key.replace(/_/g, ' ')
    let value = String(raw)
    let highlight = false

    if (key === 'amount' || key === 'base_fare' || key === 'per_km') {
      const num = Number(raw)
      if (!Number.isNaN(num)) {
        value = `$${num.toFixed(2)}`
        highlight = true
      }
    } else if (key === 'commission_rate' || key === 'platform_commission_pct') {
      const num = Number(raw)
      if (!Number.isNaN(num)) {
        value = `${num}%`
        highlight = true
      }
    } else if (key === 'placement') {
      value = PLACEMENT_LABELS[value] ?? value
    } else if (key === 'media_type') {
      value = MEDIA_LABELS[value] ?? value
    } else if (key === 'status') {
      value = STATUS_LABELS[value] ?? value
    } else if (key === 'is_active') {
      value = raw ? 'Activo' : 'Pausado'
    } else if (key === 'title') {
      value = `“${value}”`
      highlight = true
    }

    chips.push({ label, value, highlight })
  }

  return chips.slice(0, 4)
}

function getActionMeta(action: string): ActionMeta {
  return (
    ACTION_META[action] ?? {
      label: action.replace(/_/g, ' ').replace(/^\w/, (c) => c.toUpperCase()),
      category: 'operations',
      tone: 'slate',
      icon: '/icons/tena-v2/pasajeros/seguridad.svg',
    }
  )
}

function formatDateTime(iso: string) {
  const date = new Date(iso)
  return {
    date: date.toLocaleDateString('es-EC', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    }),
    time: date.toLocaleTimeString('es-EC', {
      hour: '2-digit',
      minute: '2-digit',
    }),
  }
}

export default function AuditTimelineClient({ logs }: { logs: AuditLogItem[] }) {
  const [category, setCategory] = useState<CategoryKey>('all')
  const [query, setQuery] = useState('')

  const stats = useMemo(() => {
    const todayStr = new Date().toDateString()
    let today = 0
    let finance = 0
    let ads = 0
    for (const log of logs) {
      if (new Date(log.created_at).toDateString() === todayStr) today++
      const meta = getActionMeta(log.action)
      if (meta.category === 'finance') finance++
      if (meta.category === 'ads') ads++
    }
    return { total: logs.length, today, finance, ads }
  }, [logs])

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase()
    return logs.filter((log) => {
      const meta = getActionMeta(log.action)
      if (category !== 'all' && meta.category !== category) return false
      if (!q) return true
      const actor = (log.profiles?.full_name ?? 'Sistema').toLowerCase()
      const entity = (ENTITY_LABELS[log.entity_type] ?? log.entity_type).toLowerCase()
      const chipsText = formatDetailChips(log.details)
        .map((c) => `${c.label} ${c.value}`)
        .join(' ')
        .toLowerCase()
      return (
        meta.label.toLowerCase().includes(q) ||
        actor.includes(q) ||
        entity.includes(q) ||
        chipsText.includes(q)
      )
    })
  }, [logs, category, query])

  const filters: { key: CategoryKey; label: string }[] = [
    { key: 'all', label: 'Todos' },
    { key: 'ads', label: 'Publicidad' },
    { key: 'finance', label: 'Finanzas' },
    { key: 'operations', label: 'Operación' },
    { key: 'settings', label: 'Ajustes' },
  ]

  return (
    <div className="space-y-5">
      {/* KPIs ejecutivos */}
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        <div className="rounded-2xl border border-[#E2EAE5] bg-white p-4 shadow-[0_1px_2px_rgba(11,93,46,0.04)]">
          <span className="text-[11px] font-semibold uppercase tracking-wider text-[#5A6B60]">
            Eventos registrados
          </span>
          <p className="mt-1 text-2xl font-extrabold tracking-tight text-[#101C15]">
            {stats.total}
          </p>
        </div>
        <div className="rounded-2xl border border-[#E2EAE5] bg-white p-4 shadow-[0_1px_2px_rgba(11,93,46,0.04)]">
          <span className="text-[11px] font-semibold uppercase tracking-wider text-[#5A6B60]">
            Actividad de hoy
          </span>
          <p className="mt-1 text-2xl font-extrabold tracking-tight text-[#00783A]">
            {stats.today}
          </p>
        </div>
        <div className="rounded-2xl border border-[#E2EAE5] bg-white p-4 shadow-[0_1px_2px_rgba(11,93,46,0.04)]">
          <span className="text-[11px] font-semibold uppercase tracking-wider text-[#5A6B60]">
            Movimientos financieros
          </span>
          <p className="mt-1 text-2xl font-extrabold tracking-tight text-[#101C15]">
            {stats.finance}
          </p>
        </div>
        <div className="rounded-2xl border border-[#E2EAE5] bg-white p-4 shadow-[0_1px_2px_rgba(11,93,46,0.04)]">
          <span className="text-[11px] font-semibold uppercase tracking-wider text-[#5A6B60]">
            Cambios en publicidad
          </span>
          <p className="mt-1 text-2xl font-extrabold tracking-tight text-[#101C15]">
            {stats.ads}
          </p>
        </div>
      </div>

      {/* Filtros + Buscador */}
      <div className="flex flex-col gap-3 rounded-2xl border border-[#E2EAE5] bg-white p-3.5 shadow-[0_1px_2px_rgba(11,93,46,0.03)] sm:flex-row sm:items-center sm:justify-between">
        <div className="flex flex-wrap items-center gap-1.5">
          {filters.map((f) => {
            const active = category === f.key
            return (
              <button
                key={f.key}
                type="button"
                onClick={() => setCategory(f.key)}
                className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition-all ${
                  active
                    ? 'bg-[#00783A] text-white shadow-xs'
                    : 'bg-[#F4F7F5] text-[#4B5A53] hover:bg-[#E9F2EC] hover:text-[#101C15]'
                }`}
              >
                {f.label}
              </button>
            )
          })}
        </div>

        <div className="relative w-full sm:w-64">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#7B8C82]" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Buscar acción, monto o anuncio..."
            className="w-full rounded-xl border border-[#DCE6E0] bg-[#F8FBF9] py-2 pl-9 pr-3 text-xs text-[#101C15] placeholder:text-[#7B8C82] focus:border-[#00783A] focus:bg-white focus:outline-none"
          />
        </div>
      </div>

      {/* Lista limpia tipo línea de tiempo (0% JSON, 100% legible en celular y PC) */}
      {filtered.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-[#D3E0D8] bg-white p-10 text-center">
          <p className="text-sm font-bold text-[#101C15]">Sin resultados para este filtro</p>
          <p className="mt-1 text-xs text-[#5A6B60]">
            Prueba seleccionando otra categoría o limpiando el texto de búsqueda.
          </p>
        </div>
      ) : (
        <div className="divide-y divide-[#EDF2EF] overflow-hidden rounded-2xl border border-[#E2EAE5] bg-white shadow-[0_1px_3px_rgba(11,93,46,0.04)]">
          {filtered.map((log) => {
            const meta = getActionMeta(log.action)
            const entityLabel = ENTITY_LABELS[log.entity_type] ?? log.entity_type
            const chips = formatDetailChips(log.details)
            const dt = formatDateTime(log.created_at)
            const actorName =
              log.profiles?.full_name?.replace(/Jagoo Ride/gi, 'Tena Se Mueve') ?? 'Sistema'

            return (
              <div
                key={log.id}
                className="flex flex-col gap-3 p-4 transition-colors hover:bg-[#F9FCFA] sm:flex-row sm:items-center sm:justify-between sm:px-5"
              >
                <div className="flex items-start gap-3.5">
                  {/* Ícono oficial ilustrado */}
                  <div className="flex h-10 w-10 flex-shrink-0 items-center justify-center rounded-xl border border-[#E2EAE5] bg-[#F6FAF7] p-2">
                    <img
                      src={meta.icon}
                      alt=""
                      className="h-full w-full object-contain"
                    />
                  </div>

                  <div className="min-w-0 space-y-1.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <span
                        className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-bold ${TONE_BADGE[meta.tone]}`}
                      >
                        {meta.label}
                      </span>
                      <span className="text-xs font-medium text-[#5A6B60]">
                        en <strong className="font-semibold text-[#101C15]">{entityLabel}</strong>
                      </span>
                    </div>

                    {/* Chips legibles en español (sin JSON crudo) */}
                    {chips.length > 0 && (
                      <div className="flex flex-wrap items-center gap-1.5">
                        {chips.map((chip, idx) => (
                          <span
                            key={`${log.id}-c-${idx}`}
                            className={`inline-flex items-center gap-1 rounded-lg px-2 py-0.5 text-xs ${
                              chip.highlight
                                ? 'bg-[#FFF9E6] font-bold text-[#7A5900] ring-1 ring-[#F2B705]/40'
                                : 'bg-[#F3F6F4] font-medium text-[#3A4A42]'
                            }`}
                          >
                            <span className="text-[#6B7C72]">{chip.label}:</span>
                            <span>{chip.value}</span>
                          </span>
                        ))}
                      </div>
                    )}

                    <p className="text-[11.5px] text-[#6B7C72]">
                      Realizado por <span className="font-semibold text-[#2C3B33]">{actorName}</span>
                    </p>
                  </div>
                </div>

                {/* Fecha y hora alineadas */}
                <div className="flex items-center justify-between border-t border-[#F0F4F2] pt-2 text-right sm:block sm:border-t-0 sm:pt-0">
                  <span className="text-xs font-semibold text-[#101C15] sm:block">
                    {dt.date}
                  </span>
                  <span className="text-[11.5px] text-[#6B7C72] sm:mt-0.5 sm:block">
                    {dt.time}
                  </span>
                </div>
              </div>
            )
          })}
        </div>
      )}
    </div>
  )
}
