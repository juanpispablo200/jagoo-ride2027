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
  X,
} from 'lucide-react'
import { cn } from '@/lib/utils'

interface SidebarProps {
  pendingRechargesCount?: number
  pendingWithdrawalsCount?: number
  onCloseMobile?: () => void
}

type NavItem = {
  label: string
  href: string
  icon: React.ComponentType<{ className?: string }>
  badgeKey: 'recharges' | 'withdrawals' | null
}

const topItem: NavItem = {
  label: 'Dashboard',
  href: '/dashboard',
  icon: LayoutGrid,
  badgeKey: null,
}

const navGroups: { title: string; items: NavItem[] }[] = [
  {
    title: 'Gestión',
    items: [
      { label: 'Usuarios', href: '/dashboard/users', icon: Users, badgeKey: null },
      { label: 'Conductores', href: '/dashboard/drivers', icon: CarFront, badgeKey: null },
      { label: 'Viajes', href: '/dashboard/trips', icon: MapPin, badgeKey: null },
      { label: 'Finanzas conductores', href: '/dashboard/withdrawals', icon: Wallet, badgeKey: 'withdrawals' },
      { label: 'Pagos pasajeros', href: '/dashboard/payments', icon: CreditCard, badgeKey: null },
      { label: 'Recargas billetera', href: '/dashboard/top-ups', icon: Landmark, badgeKey: 'recharges' },
    ],
  },
  {
    title: 'Configuración',
    items: [
      { label: 'Tarifas', href: '/dashboard/fare-config', icon: DollarSign, badgeKey: null },
      { label: 'Reportes', href: '/dashboard/reports', icon: BarChart2, badgeKey: null },
      { label: 'Auditoría', href: '/dashboard/audit', icon: ShieldCheck, badgeKey: null },
      { label: 'Ajustes', href: '/dashboard/settings', icon: Settings, badgeKey: null },
    ],
  },
]

export default function Sidebar({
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
            ? 'bg-[#FFD026] font-semibold text-[#07361B] shadow-[0_4px_14px_rgba(0,0,0,0.18)]'
            : 'text-[#D6EAE0] hover:bg-white/[0.08] hover:text-white'
        )}
      >
        <span className="flex min-w-0 items-center gap-2.5">
          <span
            className={cn(
              'flex h-7 w-7 flex-shrink-0 items-center justify-center rounded-lg transition-colors',
              isActive
                ? 'bg-[#07361B]/10 text-[#07361B]'
                : 'text-[#9ECAB2] group-hover:text-white'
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
                  ? 'bg-[#07361B] text-white'
                  : 'bg-[#FFD026] text-[#07361B]'
              )}
            >
              {badgeCount}
            </span>
          )}
          {isActive && badgeCount === 0 && (
            <span className="h-1.5 w-1.5 rounded-full bg-[#07361B]" />
          )}
        </span>
      </Link>
    )
  }

  return (
    <aside className="flex h-screen w-[264px] flex-shrink-0 flex-col bg-gradient-to-b from-[#181B2A] via-[#141725] to-[#0E101B] text-white shadow-[4px_0_24px_rgba(24,27,42,0.22)]">
      {/* Brand Header */}
      <div className="flex h-[68px] items-center justify-between border-b border-white/10 px-4">
        <Link
          href="/dashboard"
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
            className="rounded-lg p-1.5 text-[#D6EAE0] hover:bg-white/10 lg:hidden"
            aria-label="Cerrar menú"
          >
            <X className="h-5 w-5" />
          </button>
        ) : (
          <span className="rounded-md bg-[#FFD026]/15 px-2 py-0.5 text-[10px] font-bold uppercase tracking-wider text-[#FFD026] ring-1 ring-[#FFD026]/30">
            Admin
          </span>
        )}
      </div>

      {/* Navigation */}
      <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-4">
        <div>{renderLink(topItem)}</div>

        {navGroups.map((group) => (
          <div key={group.title}>
            <p className="mb-1.5 px-3 text-[10.5px] font-bold uppercase tracking-[0.12em] text-[#7FB396]">
              {group.title}
            </p>
            <div className="space-y-0.5">{group.items.map(renderLink)}</div>
          </div>
        ))}
      </nav>

      {/* Operational Footer */}
      <div className="border-t border-white/10 bg-black/10 px-4 py-3">
        <div className="flex items-center justify-between text-xs">
          <div className="flex items-center gap-2">
            <span className="relative flex h-2 w-2">
              <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-[#FFD026] opacity-60" />
              <span className="relative inline-flex h-2 w-2 rounded-full bg-[#FFD026]" />
            </span>
            <span className="font-medium text-[#D6EAE0]">Sistema en línea</span>
          </div>
          <span className="rounded bg-white/10 px-1.5 py-0.5 font-mono text-[10px] text-[#B8DEC7]">
            v1.3
          </span>
        </div>
      </div>
    </aside>
  )
}
