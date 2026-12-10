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

const navItems = [
  { label: 'Dashboard', href: '/dashboard', icon: LayoutGrid },
  { label: 'Conductores', href: '/dashboard/drivers', icon: CarFront },
  { label: 'Viajes', href: '/dashboard/trips', icon: MapPin },
  { label: 'Tarifas', href: '/dashboard/fare-config', icon: DollarSign },
  { label: 'Usuarios', href: '/dashboard/users', icon: Users },
  { label: 'Reportes', href: '/dashboard/reports', icon: BarChart2 },
  { label: 'Recargas', href: '/dashboard/top-ups', icon: CreditCard },
]

export default function Sidebar() {
  const pathname = usePathname()

  return (
    <aside className="flex h-screen w-64 flex-shrink-0 flex-col border-r border-[#E6EBE8] bg-white">
      {/* Brand */}
      <Link
        href="/dashboard"
        className="flex h-16 items-center gap-3 px-5 transition-opacity hover:opacity-90"
      >
        <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#0D6E4F] text-white shadow-sm">
          <CarFront className="h-5 w-5" />
        </div>
        <span className="text-lg font-bold tracking-tight text-[#111C18]">
          RideApp
        </span>
      </Link>

      {/* Navigation */}
      <nav className="flex-1 space-y-1 px-3 py-3">
        {navItems.map((item) => {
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
                'flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition-all',
                isActive
                  ? 'bg-[#E6F4EE] font-semibold text-[#0D6E4F]'
                  : 'text-[#4B5563] hover:bg-[#F3F6F4] hover:text-[#111C18]'
              )}
            >
              <Icon
                className={cn(
                  'h-[18px] w-[18px] flex-shrink-0',
                  isActive ? 'text-[#0D6E4F]' : 'text-[#6B7280]'
                )}
              />
              {item.label}
            </Link>
          )
        })}
      </nav>

      {/* Bottom status card */}
      <div className="p-4">
        <div className="rounded-2xl border border-[#E6EBE8] bg-[#F5F7F6] p-4">
          <div className="flex items-center gap-2">
            <span className="h-2 w-2 rounded-full bg-[#0D6E4F]" />
            <p className="text-xs font-semibold text-[#111C18]">
              Servicio activo
            </p>
          </div>
          <p className="mt-1.5 text-xs leading-relaxed text-[#6B7280]">
            Taxi y moto en Loja. Los conductores nuevos necesitan tu aprobación.
          </p>
        </div>
      </div>
    </aside>
  )
}
