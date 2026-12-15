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

const navGroups = [
  {
    title: 'Operaciones',
    items: [
      { label: 'Resumen', href: '/dashboard', icon: LayoutGrid, badgeKey: null },
      { label: 'Viajes', href: '/dashboard/trips', icon: MapPin, badgeKey: null },
      { label: 'Conductores', href: '/dashboard/drivers', icon: CarFront, badgeKey: null },
    ],
  },
  {
    title: 'Administración',
    items: [
      { label: 'Usuarios', href: '/dashboard/users', icon: Users, badgeKey: null },
      { label: 'Tarifas', href: '/dashboard/fare-config', icon: DollarSign, badgeKey: null },
      { label: 'Recargas', href: '/dashboard/top-ups', icon: CreditCard, badgeKey: 'recharges' as const },
      { label: 'Retiros', href: '/dashboard/withdrawals', icon: Landmark, badgeKey: 'withdrawals' as const },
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

  return (
    <aside className="flex h-screen w-64 flex-shrink-0 flex-col border-r border-[#E4EAE6] bg-white">
      {/* Brand */}
      <div className="flex h-16 items-center justify-between border-b border-[#EEF2EF] px-5">
        <Link
          href="/dashboard"
          className="flex items-center gap-3 transition-opacity hover:opacity-90"
        >
          <img
            src="/jagoo-logo.png"
            alt="Jagoo Ride"
            className="h-10 w-10 rounded-xl object-cover shadow-xs"
          />
          <div className="leading-tight">
            <span className="block text-[15px] font-bold tracking-tight text-[#111C18]">
              Jagoo Ride
            </span>
            <span className="block text-[11px] font-medium text-[#64746C]">
              Consola Ops
            </span>
          </div>
        </Link>
        {onCloseMobile ? (
          <button
            type="button"
            onClick={onCloseMobile}
            className="rounded-lg p-1.5 text-[#4B5A53] hover:bg-[#F4F7F5] lg:hidden"
            aria-label="Cerrar menú"
          >
            <X className="h-5 w-5" />
          </button>
        ) : (
          <span className="rounded-md bg-[#FFF8D6] px-2 py-0.5 text-[10px] font-bold tracking-wide text-[#0B5D2E]">
            ADMIN
          </span>
        )}
      </div>

      {/* Navigation grouped */}
      <nav className="flex-1 space-y-6 overflow-y-auto px-3 py-5">
        {navGroups.map((group) => (
          <div key={group.title}>
            <p className="mb-2 px-3 text-[11px] font-semibold uppercase tracking-wider text-[#83948B]">
              {group.title}
            </p>
            <div className="space-y-0.5">
              {group.items.map((item) => {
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
                    className={cn(
                      'group relative flex items-center justify-between rounded-lg px-3 py-2 text-[13.5px] font-medium transition-colors',
                      isActive
                        ? 'bg-[#EDF6F1] font-semibold text-[#0B5D2E]'
                        : 'text-[#4B5A53] hover:bg-[#F4F7F5] hover:text-[#111C18]'
                    )}
                  >
                    {isActive && (
                      <span className="absolute left-0 top-1.5 bottom-1.5 w-[3px] rounded-r-full bg-[#FFD600]" />
                    )}
                    <span className="flex items-center gap-3">
                      <Icon
                        className={cn(
                          'h-[17px] w-[17px] flex-shrink-0 transition-colors',
                          isActive
                            ? 'text-[#0B5D2E]'
                            : 'text-[#7A8A82] group-hover:text-[#111C18]'
                        )}
                      />
                      {item.label}
                    </span>

                    {badgeCount > 0 && (
                      <span className="inline-flex min-w-[20px] items-center justify-center rounded-full bg-[#FFD600] px-1.5 py-0.5 text-[11px] font-bold text-[#141C18]">
                        {badgeCount}
                      </span>
                    )}
                  </Link>
                )
              })}
            </div>
          </div>
        ))}
      </nav>

      {/* Minimal operational status footer */}
      <div className="border-t border-[#EEF2EF] px-5 py-3.5">
        <div className="flex items-center justify-between text-xs">
          <div className="flex items-center gap-2">
            <span className="h-2 w-2 rounded-full bg-[#0B5D2E]" />
            <span className="font-medium text-[#2E3C35]">Operación activa</span>
          </div>
          <span className="text-[11px] text-[#83948B]">v1.1</span>
        </div>
      </div>
    </aside>
  )
}
