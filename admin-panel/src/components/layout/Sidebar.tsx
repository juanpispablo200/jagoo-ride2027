'use client'

import Link from 'next/link'
import { usePathname } from 'next/navigation'
import { X } from 'lucide-react'
import { TenaIcon, type TenaIconName } from '@/components/ui/TenaIcon'
import { cn } from '@/lib/utils'
import {
  ADMIN_ROLE_LABELS,
  canRoleAccessPath,
  getRoleHomePath,
  type AdminSubrole,
} from '@/lib/admin-roles'

interface SidebarProps {
  adminRole?: AdminSubrole
  pendingRechargesCount?: number
  pendingWithdrawalsCount?: number
  onCloseMobile?: () => void
}

type NavItem = {
  label: string
  href: string
  icon: TenaIconName
  illustratedSvg?: string
  badgeKey: 'recharges' | 'withdrawals' | null
  allowedRoles: AdminSubrole[]
}

const ROLE_BADGE_STYLES: Record<AdminSubrole, string> = {
  super_admin: 'bg-emerald-50 text-emerald-800 border-emerald-200/80',
  ads_manager: 'bg-indigo-50 text-indigo-700 border-indigo-200/80',
  moderator: 'bg-sky-50 text-sky-800 border-sky-200/80',
  finance: 'bg-teal-50 text-teal-800 border-teal-200/80',
  auditor: 'bg-slate-100 text-slate-700 border-slate-200',
}

const topItem: NavItem = {
  label: 'Resumen general',
  href: '/dashboard',
  icon: 'inicio',
  illustratedSvg: '/icons/tena-v2/pasajeros/inicio.svg',
  badgeKey: null,
  allowedRoles: ['super_admin', 'moderator', 'auditor'],
}

const navGroups: { title: string; items: NavItem[] }[] = [
  {
    title: 'Operación',
    items: [
      {
        label: 'Publicidad',
        href: '/dashboard/ads',
        icon: 'notificacion',
        illustratedSvg: '/icons/tena-v2/conductores/solicitud.svg',
        badgeKey: null,
        allowedRoles: ['super_admin', 'ads_manager', 'auditor'],
      },
      {
        label: 'Usuarios',
        href: '/dashboard/users',
        icon: 'perfil',
        illustratedSvg: '/icons/tena-v2/pasajeros/cuenta.svg',
        badgeKey: null,
        allowedRoles: ['super_admin', 'moderator', 'auditor'],
      },
      {
        label: 'Conductores',
        href: '/dashboard/drivers',
        icon: 'conductor',
        illustratedSvg: '/icons/tena-v2/conductores/inicio.svg',
        badgeKey: null,
        allowedRoles: ['super_admin', 'moderator', 'auditor'],
      },
      {
        label: 'Viajes',
        href: '/dashboard/trips',
        icon: 'pedir-taxi',
        illustratedSvg: '/icons/tena-v2/conductores/ruta.svg',
        badgeKey: null,
        allowedRoles: ['super_admin', 'moderator', 'auditor'],
      },
    ],
  },
  {
    title: 'Tesorería',
    items: [
      {
        label: 'Recargas billetera',
        href: '/dashboard/top-ups',
        icon: 'pago',
        illustratedSvg: '/icons/tena-v2/pasajeros/billetera.svg',
        badgeKey: 'recharges',
        allowedRoles: ['super_admin', 'finance', 'auditor'],
      },
      {
        label: 'Retiros conductores',
        href: '/dashboard/withdrawals',
        icon: 'ganancias',
        illustratedSvg: '/icons/tena-v2/conductores/ganancias.svg',
        badgeKey: 'withdrawals',
        allowedRoles: ['super_admin', 'finance', 'auditor'],
      },
      {
        label: 'Pagos pasajeros',
        href: '/dashboard/payments',
        icon: 'pago',
        illustratedSvg: '/icons/tena-v2/pasajeros/saldo.svg',
        badgeKey: null,
        allowedRoles: ['super_admin', 'finance', 'auditor'],
      },
    ],
  },
  {
    title: 'Control y ajustes',
    items: [
      {
        label: 'Tarifas',
        href: '/dashboard/fare-config',
        icon: 'calificar',
        illustratedSvg: '/icons/tena-v2/conductores/comision.svg',
        badgeKey: null,
        allowedRoles: ['super_admin'],
      },
      {
        label: 'Reportes',
        href: '/dashboard/reports',
        icon: 'historial',
        illustratedSvg: '/icons/tena-v2/conductores/viajes.svg',
        badgeKey: null,
        allowedRoles: ['super_admin', 'moderator', 'finance', 'auditor'],
      },
      {
        label: 'Auditoría',
        href: '/dashboard/audit',
        icon: 'emergencia',
        illustratedSvg: '/icons/tena-v2/pasajeros/seguridad.svg',
        badgeKey: null,
        allowedRoles: ['super_admin', 'auditor'],
      },
      {
        label: 'Ajustes',
        href: '/dashboard/settings',
        icon: 'ajustes',
        illustratedSvg: '/icons/tena-v2/pasajeros/configuracion.svg',
        badgeKey: null,
        allowedRoles: ['super_admin', 'finance'],
      },
    ],
  },
]

export default function Sidebar({
  adminRole = 'super_admin',
  pendingRechargesCount = 0,
  pendingWithdrawalsCount = 0,
  onCloseMobile,
}: SidebarProps) {
  const pathname = usePathname()

  const renderLink = (item: NavItem) => {
    const isActive =
      item.href === '/dashboard'
        ? pathname === '/dashboard'
        : pathname.startsWith(item.href)

    const badgeCount =
      item.badgeKey === 'recharges'
        ? pendingRechargesCount
        : item.badgeKey === 'withdrawals'
        ? pendingWithdrawalsCount
        : 0

    return (
      <Link
        key={item.href}
        href={item.href}
        onClick={onCloseMobile}
        className={cn(
          'group relative flex items-center justify-between rounded-xl px-3 py-2.5 text-[13.5px] font-medium transition-all duration-150',
          isActive
            ? 'bg-[#EDF7F2] font-semibold text-[#0B5D2E]'
            : 'text-slate-600 hover:bg-slate-100/80 hover:text-slate-900'
        )}
      >
        {isActive && (
          <span className="absolute left-0 top-2 bottom-2 w-[3px] rounded-r-full bg-[#0B5D2E]" />
        )}

        <span className="flex min-w-0 items-center gap-2.5">
          <span
            className={cn(
              'flex h-7 w-7 flex-shrink-0 items-center justify-center rounded-lg transition-colors',
              item.illustratedSvg
                ? isActive
                  ? 'bg-white ring-1 ring-[#0B5D2E]/30 shadow-xs'
                  : 'bg-white/90 ring-1 ring-slate-200/70'
                : isActive
                ? 'bg-[#0B5D2E] text-white shadow-xs'
                : 'bg-slate-100 text-[#0B6B4F] group-hover:bg-white group-hover:text-[#0B5D2E]'
            )}
          >
            {item.illustratedSvg ? (
              <img
                src={item.illustratedSvg}
                alt=""
                className={cn('h-[18px] w-[18px] object-contain', !isActive && 'opacity-85')}
              />
            ) : (
              <TenaIcon name={item.icon} className="h-[16px] w-[16px]" />
            )}
          </span>
          <span className="truncate">{item.label}</span>
        </span>

        {badgeCount > 0 && (
          <span
            className={cn(
              'inline-flex min-w-[20px] items-center justify-center rounded-full px-1.5 py-0.5 text-[11px] font-bold tabular-nums',
              isActive
                ? 'bg-[#0B5D2E] text-white'
                : 'bg-amber-100 text-amber-900'
            )}
          >
            {badgeCount}
          </span>
        )}
      </Link>
    )
  }

  const visibleGroups = navGroups
    .map((group) => ({
      ...group,
      items: group.items.filter((item) => item.allowedRoles.includes(adminRole)),
    }))
    .filter((group) => group.items.length > 0)

  return (
    <aside className="flex h-screen w-[264px] flex-shrink-0 flex-col border-r border-slate-200/90 bg-white text-slate-900">
      {/* Brand Header */}
      <div className="flex h-[68px] items-center justify-between border-b border-slate-100 px-4">
        <Link
          href={getRoleHomePath(adminRole)}
          className="flex items-center gap-3 transition-opacity hover:opacity-90"
        >
          <div className="flex h-10 w-10 items-center justify-center overflow-hidden rounded-xl border border-slate-200/90 bg-white p-1 shadow-xs">
            <img
              src="/tena-se-mueve-mark.png"
              alt="Tena Se Mueve"
              className="h-full w-full object-contain"
            />
          </div>
          <div className="leading-tight">
            <span className="block text-[15px] font-bold tracking-tight text-slate-900">
              Tena Se Mueve
            </span>
            <span className="block text-[11px] font-semibold text-[#0B5D2E]">
              GAD Municipal de Tena
            </span>
          </div>
        </Link>
        {onCloseMobile && (
          <button
            type="button"
            onClick={onCloseMobile}
            className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-900 lg:hidden"
            aria-label="Cerrar menú"
          >
            <X className="h-5 w-5" />
          </button>
        )}
      </div>

      {/* Rol activo */}
      <div className="border-b border-slate-100 px-4 py-3">
        <span className="block text-[10px] font-semibold uppercase tracking-wider text-slate-400">
          Área asignada
        </span>
        <span
          className={cn(
            'mt-1 inline-flex items-center rounded-lg border px-2.5 py-1 text-xs font-semibold',
            ROLE_BADGE_STYLES[adminRole]
          )}
        >
          {ADMIN_ROLE_LABELS[adminRole]}
        </span>
      </div>

      {/* Navigation */}
      <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-4">
        {canRoleAccessPath(adminRole, topItem.href) && (
          <div>{renderLink(topItem)}</div>
        )}

        {visibleGroups.map((group) => (
          <div key={group.title}>
            <p className="mb-1.5 px-3 text-[10.5px] font-bold uppercase tracking-[0.1em] text-slate-400">
              {group.title}
            </p>
            <div className="space-y-1">{group.items.map(renderLink)}</div>
          </div>
        ))}
      </nav>

      {/* Operational Footer */}
      <div className="border-t border-slate-100 bg-slate-50/70 px-4 py-3">
        <div className="flex items-center justify-between text-xs">
          <div className="flex items-center gap-2">
            <span className="relative flex h-2 w-2">
              <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-emerald-500 opacity-50" />
              <span className="relative inline-flex h-2 w-2 rounded-full bg-emerald-600" />
            </span>
            <span className="font-medium text-slate-600">Plataforma activa</span>
          </div>
          <span className="rounded-md border border-slate-200 bg-white px-1.5 py-0.5 font-mono text-[10px] font-semibold text-slate-500">
            Tena · v2.0
          </span>
        </div>
      </div>
    </aside>
  )
}
