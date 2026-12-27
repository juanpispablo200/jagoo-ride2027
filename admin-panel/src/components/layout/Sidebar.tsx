'use client'

import Link from 'next/link'
import { usePathname } from 'next/navigation'
import {
  LayoutGrid,
  CarFront,
  MapPin,
  DollarSign,
  Users,
  BarChart2,
  CreditCard,
  Landmark,
  Wallet,
  Settings,
  ShieldCheck,
  Megaphone,
  X,
} from 'lucide-react'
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
  icon: React.ComponentType<{ className?: string }>
  badgeKey: 'recharges' | 'withdrawals' | null
  allowedRoles: AdminSubrole[]
}

const topItem: NavItem = {
  label: 'Dashboard',
  href: '/dashboard',
  icon: LayoutGrid,
  badgeKey: null,
  allowedRoles: ['super_admin', 'moderator', 'auditor'],
}

const navGroups: { title: string; items: NavItem[] }[] = [
  {
    title: 'Gestión',
    items: [
      {
        label: 'Publicidad',
        href: '/dashboard/ads',
        icon: Megaphone,
        badgeKey: null,
        allowedRoles: ['super_admin', 'ads_manager', 'auditor'],
      },
      {
        label: 'Usuarios',
        href: '/dashboard/users',
        icon: Users,
        badgeKey: null,
        allowedRoles: ['super_admin', 'moderator', 'auditor'],
      },
      {
        label: 'Conductores',
        href: '/dashboard/drivers',
        icon: CarFront,
        badgeKey: null,
        allowedRoles: ['super_admin', 'moderator', 'auditor'],
      },
      {
        label: 'Viajes',
        href: '/dashboard/trips',
        icon: MapPin,
        badgeKey: null,
        allowedRoles: ['super_admin', 'moderator', 'auditor'],
      },
      {
        label: 'Finanzas conductores',
        href: '/dashboard/withdrawals',
        icon: Wallet,
        badgeKey: 'withdrawals',
        allowedRoles: ['super_admin', 'finance', 'auditor'],
      },
      {
        label: 'Pagos pasajeros',
        href: '/dashboard/payments',
        icon: CreditCard,
        badgeKey: null,
        allowedRoles: ['super_admin', 'finance', 'auditor'],
      },
      {
        label: 'Recargas billetera',
        href: '/dashboard/top-ups',
        icon: Landmark,
        badgeKey: 'recharges',
        allowedRoles: ['super_admin', 'finance', 'auditor'],
      },
    ],
  },
  {
    title: 'Configuración',
    items: [
      {
        label: 'Tarifas',
        href: '/dashboard/fare-config',
        icon: DollarSign,
        badgeKey: null,
        allowedRoles: ['super_admin'],
      },
      {
        label: 'Reportes',
        href: '/dashboard/reports',
        icon: BarChart2,
        badgeKey: null,
        allowedRoles: ['super_admin', 'moderator', 'finance', 'auditor'],
      },
      {
        label: 'Auditoría',
        href: '/dashboard/audit',
        icon: ShieldCheck,
        badgeKey: null,
        allowedRoles: ['super_admin', 'auditor'],
      },
      {
        label: 'Ajustes',
        href: '/dashboard/settings',
        icon: Settings,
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
    const Icon = item.icon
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
          'group relative flex items-center justify-between rounded-xl px-2.5 py-2 text-[13.5px] font-medium transition-all duration-150',
          isActive
            ? 'bg-[#FFD000] font-semibold text-[#181B2A] shadow-[0_4px_14px_rgba(0,0,0,0.22)]'
            : 'text-white/80 hover:bg-white/[0.08] hover:text-white'
        )}
      >
        <span className="flex min-w-0 items-center gap-2.5">
          <span
            className={cn(
              'flex h-7 w-7 flex-shrink-0 items-center justify-center rounded-lg transition-colors',
              isActive
                ? 'bg-[#181B2A]/10 text-[#181B2A]'
                : 'text-white/60 group-hover:text-white'
            )}
          >
            <Icon className="h-[17px] w-[17px]" />
          </span>
          <span className="truncate">{item.label}</span>
        </span>

        <span className="flex flex-shrink-0 items-center gap-1.5">
          {badgeCount > 0 && (
            <span
              className={cn(
                'inline-flex min-w-[20px] items-center justify-center rounded-full px-1.5 py-0.5 text-[11px] font-bold tabular-nums',
                isActive
                  ? 'bg-[#181B2A] text-white'
                  : 'bg-[#FFD000] text-[#181B2A]'
              )}
            >
              {badgeCount}
            </span>
          )}
          {isActive && badgeCount === 0 && (
            <span className="h-1.5 w-1.5 rounded-full bg-[#181B2A]" />
          )}
        </span>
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
    <aside className="flex h-screen w-[264px] flex-shrink-0 flex-col bg-gradient-to-b from-[#181B2A] via-[#141725] to-[#0E101B] text-white shadow-[4px_0_24px_rgba(24,27,42,0.22)]">
      {/* Brand Header */}
      <div className="flex h-[68px] items-center justify-between border-b border-white/10 px-4">
        <Link
          href={getRoleHomePath(adminRole)}
          className="flex items-center gap-3 transition-opacity hover:opacity-95"
        >
          <div className="flex h-10 w-10 items-center justify-center overflow-hidden rounded-xl bg-[#181B2A] p-1 shadow-sm ring-2 ring-[#FFD000]/60">
            <img
              src="/tena-escudo.png"
              alt="GAD Municipal de Tena"
              className="h-full w-full object-contain"
            />
          </div>
          <div className="leading-tight">
            <span className="block text-[15px] font-bold tracking-tight text-white">
              Jagoo Ride · Tena
            </span>
            <span className="block text-[11px] font-medium text-[#FFD000]">
              GAD Municipal de Tena
            </span>
          </div>
        </Link>
        {onCloseMobile ? (
          <button
            type="button"
            onClick={onCloseMobile}
            className="rounded-lg p-1.5 text-white/80 hover:bg-white/10 lg:hidden"
            aria-label="Cerrar menú"
          >
            <X className="h-5 w-5" />
          </button>
        ) : (
          <span className="rounded-md bg-[#FFD000]/15 px-2 py-0.5 text-[10px] font-bold uppercase tracking-wider text-[#FFD000] ring-1 ring-[#FFD000]/30">
            GAD
          </span>
        )}
      </div>

      {/* Rol activo */}
      <div className="border-b border-white/10 bg-white/[0.03] px-4 py-2">
        <span className="text-[10px] font-semibold uppercase tracking-wider text-white/50">
          Rol activo
        </span>
        <p className="truncate text-xs font-bold text-[#00D084]">
          {ADMIN_ROLE_LABELS[adminRole]}
        </p>
      </div>

      {/* Navigation */}
      <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-4">
        {canRoleAccessPath(adminRole, topItem.href) && (
          <div>{renderLink(topItem)}</div>
        )}

        {visibleGroups.map((group) => (
          <div key={group.title}>
            <p className="mb-1.5 px-3 text-[10.5px] font-bold uppercase tracking-[0.12em] text-white/45">
              {group.title}
            </p>
            <div className="space-y-0.5">{group.items.map(renderLink)}</div>
          </div>
        ))}
      </nav>

      {/* Operational Footer */}
      <div className="border-t border-white/10 bg-black/20 px-4 py-3">
        <div className="flex items-center justify-between text-xs">
          <div className="flex items-center gap-2">
            <span className="relative flex h-2 w-2">
              <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-[#00D084] opacity-60" />
              <span className="relative inline-flex h-2 w-2 rounded-full bg-[#00D084]" />
            </span>
            <span className="font-medium text-white/85">Sistema en línea</span>
          </div>
          <span className="rounded bg-white/10 px-1.5 py-0.5 font-mono text-[10px] text-[#FFD000]">
            v1.5
          </span>
        </div>
      </div>
    </aside>
  )
}
