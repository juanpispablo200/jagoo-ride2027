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
    title: 'GESTIÓN',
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
    title: 'CONFIGURACIÓN',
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
          'group relative flex items-center justify-between rounded-2xl px-3 py-2.5 text-[14px] font-medium transition-all duration-150',
          isActive
            ? 'bg-[#FFC800] font-semibold text-[#0B4D26] shadow-md shadow-black/15'
            : 'text-[#DCEEE3] hover:bg-white/10 hover:text-white'
        )}
      >
        <span className="flex items-center gap-3 min-w-0">
          <span
            className={cn(
              'flex h-8 w-8 flex-shrink-0 items-center justify-center rounded-xl transition-colors',
              isActive
                ? 'bg-[#E5B200] text-[#0B4D26]'
                : 'bg-transparent text-[#B8DEC7] group-hover:text-white'
            )}
          >
            <Icon className="h-[18px] w-[18px]" />
          </span>
          <span className="truncate">{item.label}</span>
        </span>

        <span className="flex items-center gap-1.5 flex-shrink-0">
          {badgeCount > 0 && (
            <span
              className={cn(
                'inline-flex min-w-[20px] items-center justify-center rounded-full px-1.5 py-0.5 text-[11px] font-bold',
                isActive
                  ? 'bg-[#0B5D2E] text-white'
                  : 'bg-[#FFC800] text-[#141E17]'
              )}
            >
              {badgeCount}
            </span>
          )}
          {isActive && badgeCount === 0 && (
            <span className="h-2 w-2 rounded-full bg-[#0B5D2E]" />
          )}
        </span>
      </Link>
    )
  }

  return (
    <aside className="flex h-screen w-64 flex-shrink-0 flex-col bg-[#0F6B36] text-white shadow-xl">
      {/* Brand */}
      <div className="flex h-16 items-center justify-between border-b border-white/10 px-5">
        <Link
          href="/dashboard"
          className="flex items-center gap-3 transition-opacity hover:opacity-95"
        >
          <img
            src="/jagoo-logo.png"
            alt="Jagoo Ride"
            className="h-10 w-10 rounded-xl bg-white/95 object-cover p-0.5 shadow-sm"
          />
          <div className="leading-tight">
            <span className="block text-[15px] font-bold tracking-tight text-white">
              Jagoo Ride
            </span>
            <span className="block text-[11px] font-medium text-[#B8DEC7]">
              Panel Admin
            </span>
          </div>
        </Link>
        {onCloseMobile ? (
          <button
            type="button"
            onClick={onCloseMobile}
            className="rounded-lg p-1.5 text-[#DCEEE3] hover:bg-white/10 lg:hidden"
            aria-label="Cerrar menú"
          >
            <X className="h-5 w-5" />
          </button>
        ) : (
          <span className="rounded-md bg-[#FFC800] px-2 py-0.5 text-[10px] font-extrabold tracking-wide text-[#0B4D26]">
            ADMIN
          </span>
        )}
      </div>

      {/* Navigation */}
      <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-4">
        <div>{renderLink(topItem)}</div>

        {navGroups.map((group) => (
          <div key={group.title}>
            <p className="mb-2 px-3 text-[11px] font-bold uppercase tracking-wider text-[#8DC3A3]">
              {group.title}
            </p>
            <div className="space-y-1">{group.items.map(renderLink)}</div>
          </div>
        ))}
      </nav>

      {/* Footer */}
      <div className="border-t border-white/10 px-5 py-3.5">
        <div className="flex items-center justify-between text-xs">
          <div className="flex items-center gap-2">
            <span className="h-2 w-2 rounded-full bg-[#FFC800]" />
            <span className="font-medium text-[#DCEEE3]">Operación activa</span>
          </div>
          <span className="text-[11px] text-[#8DC3A3]">v1.2</span>
        </div>
      </div>
    </aside>
  )
}
