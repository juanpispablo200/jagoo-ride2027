'use client'

import { useState } from 'react'
import { usePathname, useRouter } from 'next/navigation'
import Link from 'next/link'
import { Bell, LogOut, Menu, Search } from 'lucide-react'
import { createClient } from '@/lib/supabase/client'
import {
  canRoleAccessPath,
  getRoleHomePath,
  type AdminSubrole,
} from '@/lib/admin-roles'

interface HeaderProps {
  userName: string
  userEmail?: string
  adminRole?: AdminSubrole
  onOpenMobileMenu?: () => void
}

const ROUTE_TITLES: Record<string, string> = {
  '/dashboard': 'Resumen',
  '/dashboard/ads': 'Publicidad y Comunicados',
  '/dashboard/drivers': 'Conductores',
  '/dashboard/trips': 'Viajes',
  '/dashboard/users': 'Usuarios',
  '/dashboard/fare-config': 'Tarifas',
  '/dashboard/top-ups': 'Recargas de Billetera',
  '/dashboard/withdrawals': 'Finanzas Conductores',
  '/dashboard/payments': 'Pagos de Pasajeros',
  '/dashboard/reports': 'Reportes',
  '/dashboard/audit': 'Auditoría',
  '/dashboard/settings': 'Ajustes de Billetera',
}

export default function Header({
  userName,
  userEmail = 'admin@jagooride.com',
  adminRole = 'super_admin',
  onOpenMobileMenu,
}: HeaderProps) {
  const router = useRouter()
  const pathname = usePathname()
  const [searchQuery, setSearchQuery] = useState('')
  const [signingOut, setSigningOut] = useState(false)

  const initial = (userName || 'A').trim().charAt(0).toUpperCase()
  const pageTitle =
    Object.entries(ROUTE_TITLES)
      .sort((a, b) => b[0].length - a[0].length)
      .find(([route]) => pathname === route || pathname.startsWith(route + '/'))?.[1] ??
    'Consola'

  const canSeeReports = canRoleAccessPath(adminRole, '/dashboard/reports')
  const showQuickSearch = adminRole !== 'ads_manager'

  async function handleSignOut() {
    setSigningOut(true)
    const supabase = createClient()
    await supabase.auth.signOut()
    window.location.href = '/login'
  }

  function handleSearchSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const q = searchQuery.trim().toLowerCase()
    let target = getRoleHomePath(adminRole)

    if (q.includes('publicidad') || q.includes('anuncio') || q.includes('banner')) {
      target = '/dashboard/ads'
    } else if (q.includes('viaje') || q.includes('trip')) {
      target = '/dashboard/trips'
    } else if (q.includes('tarifa') || q.includes('precio')) {
      target = '/dashboard/fare-config'
    } else if (q.includes('recarga')) {
      target = '/dashboard/top-ups'
    } else if (q.includes('retiro') || q.includes('finanza')) {
      target = '/dashboard/withdrawals'
    } else if (q.includes('pago')) {
      target = '/dashboard/payments'
    } else if (q.includes('reporte')) {
      target = '/dashboard/reports'
    } else if (q.includes('conductor') || q.includes('taxi')) {
      target = '/dashboard/drivers'
    } else if (q.includes('usuario')) {
      target = '/dashboard/users'
    }

    if (!canRoleAccessPath(adminRole, target)) {
      target = getRoleHomePath(adminRole)
    }
    router.push(target)
  }

  const searchPlaceholder =
    adminRole === 'finance'
      ? 'Ir a recargas, retiros, pagos...'
      : adminRole === 'moderator'
      ? 'Ir a conductores, viajes, usuarios...'
      : 'Ir a conductores, viajes, tarifas...'

  return (
    <header className="flex h-16 flex-shrink-0 items-center justify-between gap-4 border-b border-[#E4EAE6] bg-white px-4 sm:px-6 lg:px-10">
      <div className="flex items-center gap-3 sm:gap-6">
        {onOpenMobileMenu && (
          <button
            type="button"
            onClick={onOpenMobileMenu}
            className="flex h-9 w-9 items-center justify-center rounded-lg border border-[#E4EAE6] bg-white text-[#111C18] hover:bg-[#F4F7F5] lg:hidden"
            aria-label="Abrir menú"
          >
            <Menu className="h-5 w-5" />
          </button>
        )}
        <span className="hidden text-sm font-semibold text-[#111C18] md:inline">
          {pageTitle}
        </span>

        {showQuickSearch && (
          <form onSubmit={handleSearchSubmit} className="relative w-44 sm:w-80">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#83948B]" />
            <input
              type="search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder={searchPlaceholder}
              className="h-9 w-full rounded-lg border border-[#E4EAE6] bg-[#F8FAF9] pl-9 pr-3 text-sm text-[#111C18] placeholder:text-[#83948B] transition-colors focus:border-[#0B5D2E] focus:bg-white focus:outline-none"
            />
          </form>
        )}
      </div>

      {/* Right actions */}
      <div className="flex items-center gap-2.5">
        {canSeeReports && (
          <Link
            href="/dashboard/reports"
            title="Ver reportes y alertas"
            className="flex h-9 w-9 items-center justify-center rounded-lg border border-[#E4EAE6] bg-white text-[#4B5A53] transition-colors hover:bg-[#F4F7F5] hover:text-[#0B5D2E]"
          >
            <Bell className="h-4 w-4" />
          </Link>
        )}

        <div className="mx-1 hidden h-5 w-px bg-[#E4EAE6] sm:block" />

        <div className="hidden items-center gap-2.5 sm:flex">
          <div className="flex h-8 w-8 items-center justify-center rounded-full bg-[#0B5D2E] text-xs font-bold text-[#FFD600] ring-2 ring-[#FFF8D6]">
            {initial}
          </div>
          <div className="leading-tight">
            <p className="text-xs font-semibold text-[#111C18]">{userName}</p>
            <p className="text-[11px] text-[#64746C]">{userEmail}</p>
          </div>
        </div>

        <button
          type="button"
          onClick={handleSignOut}
          disabled={signingOut}
          title="Cerrar sesión"
          className="flex h-9 items-center gap-1.5 rounded-lg border border-[#E4EAE6] bg-white px-3 text-xs font-semibold text-[#4B5A53] transition-colors hover:border-[#DC2626]/30 hover:bg-[#FEF2F2] hover:text-[#B91C1C] disabled:opacity-50"
        >
          <LogOut className="h-3.5 w-3.5" />
          <span className="hidden md:inline">{signingOut ? 'Saliendo...' : 'Salir'}</span>
        </button>
      </div>
    </header>
  )
}
