'use client'

import Link from 'next/link'
import { usePathname } from 'next/navigation'
import {
  LayoutDashboard,
  Car,
  MapPin,
  DollarSign,
  Users,
  Flag,
  CreditCard,
} from 'lucide-react'
import { cn } from '@/lib/utils'

const navItems = [
  { label: 'Dashboard', href: '/dashboard', icon: LayoutDashboard },
  { label: 'Conductores', href: '/dashboard/drivers', icon: Car },
  { label: 'Viajes', href: '/dashboard/trips', icon: MapPin },
  { label: 'Tarifas', href: '/dashboard/fare-config', icon: DollarSign },
  { label: 'Usuarios', href: '/dashboard/users', icon: Users },
  { label: 'Reportes', href: '/dashboard/reports', icon: Flag },
  { label: 'Recargas', href: '/dashboard/top-ups', icon: CreditCard },
]

export default function Sidebar() {
  const pathname = usePathname()

  return (
    <aside className="flex h-screen w-64 flex-shrink-0 flex-col bg-[#1F2937] text-[#F9FAFB]">
      <div className="flex h-16 items-center border-b border-white/10 px-6">
        <span className="text-xl font-bold tracking-tight">RideApp</span>
      </div>

      <nav className="flex-1 space-y-1 px-3 py-4">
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
                'flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium transition-colors',
                isActive
                  ? 'bg-[#1A56DB] text-white'
                  : 'text-[#9CA3AF] hover:bg-white/10 hover:text-[#F9FAFB]'
              )}
            >
              <Icon className="h-5 w-5 flex-shrink-0" />
              {item.label}
            </Link>
          )
        })}
      </nav>
    </aside>
  )
}
