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
} from 'lucide-react'
import { cn } from '@/lib/utils'

const navGroups = [
  {
    title: 'Operaciones',
    items: [
      { label: 'Resumen', href: '/dashboard', icon: LayoutGrid },
      { label: 'Viajes', href: '/dashboard/trips', icon: MapPin },
      { label: 'Conductores', href: '/dashboard/drivers', icon: CarFront },
    ],
  },
  {
    title: 'Administración',
    items: [
      { label: 'Usuarios', href: '/dashboard/users', icon: Users },
      { label: 'Tarifas', href: '/dashboard/fare-config', icon: DollarSign },
      { label: 'Recargas', href: '/dashboard/top-ups', icon: CreditCard },
      { label: 'Reportes', href: '/dashboard/reports', icon: BarChart2 },
    ],
  },
]

export default function Sidebar() {
  const pathname = usePathname()

  return (
    <aside className="flex h-screen w-64 flex-shrink-0 flex-col border-r border-[#E4EAE6] bg-white">
      {/* Brand */}
      <Link
        href="/dashboard"
        className="flex h-16 items-center justify-between border-b border-[#EEF2EF] px-5 transition-opacity hover:opacity-90"
      >
        <div className="flex items-center gap-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#0B5D2E] text-[#FFD600] shadow-xs">
            <CarFront className="h-5 w-5" />
          </div>
          <div className="leading-tight">
            <span className="block text-[15px] font-bold tracking-tight text-[#111C18]">
              Jagoo Ride
            </span>
            <span className="block text-[11px] font-medium text-[#64746C]">
              Consola Ops
            </span>
          </div>
        </div>
        <span className="rounded-md bg-[#FFF8D6] px-2 py-0.5 text-[10px] font-bold tracking-wide text-[#0B5D2E]">
          LOJA
        </span>
      </Link>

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

                return (
                  <Link
                    key={item.href}
                    href={item.href}
                    className={cn(
                      'group relative flex items-center gap-3 rounded-lg px-3 py-2 text-[13.5px] font-medium transition-colors',
                      isActive
                        ? 'bg-[#EDF6F1] font-semibold text-[#0B5D2E]'
                        : 'text-[#4B5A53] hover:bg-[#F4F7F5] hover:text-[#111C18]'
                    )}
                  >
                    {isActive && (
                      <span className="absolute left-0 top-1.5 bottom-1.5 w-[3px] rounded-r-full bg-[#FFD600]" />
                    )}
                    <Icon
                      className={cn(
                        'h-[17px] w-[17px] flex-shrink-0 transition-colors',
                        isActive
                          ? 'text-[#0B5D2E]'
                          : 'text-[#7A8A82] group-hover:text-[#111C18]'
                      )}
                    />
                    {item.label}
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
            <span className="font-medium text-[#2E3C35]">Loja · Operativo</span>
          </div>
          <span className="text-[11px] text-[#83948B]">v1.0</span>
        </div>
      </div>
    </aside>
  )
}
