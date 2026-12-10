'use client'

import { useState } from 'react'
import { useRouter } from 'next/navigation'
import Link from 'next/link'
import { Bell, Search } from 'lucide-react'
import { createClient } from '@/lib/supabase/client'

interface HeaderProps {
  userName: string
  userEmail?: string
}

export default function Header({ userName, userEmail = 'admin@rideapp.com' }: HeaderProps) {
  const router = useRouter()
  const [searchQuery, setSearchQuery] = useState('')
  const [signingOut, setSigningOut] = useState(false)

  const initial = (userName || 'A').trim().charAt(0).toUpperCase()

  async function handleSignOut() {
    setSigningOut(true)
    const supabase = createClient()
    await supabase.auth.signOut()
    window.location.href = '/login'
  }

  function handleSearchSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    const q = searchQuery.trim()
    if (!q) {
      router.push('/dashboard/drivers')
      return
    }
    const lower = q.toLowerCase()
    if (lower.includes('viaje') || lower.includes('trip')) {
      router.push('/dashboard/trips')
    } else if (lower.includes('tarifa') || lower.includes('precio')) {
      router.push('/dashboard/fare-config')
    } else if (lower.includes('recarga')) {
      router.push('/dashboard/top-ups')
    } else if (lower.includes('reporte')) {
      router.push('/dashboard/reports')
    } else {
      router.push('/dashboard/users')
    }
  }

  return (
    <header className="flex h-16 flex-shrink-0 items-center justify-between gap-4 border-b border-[#E6EBE8] bg-white px-6 lg:px-8">
      {/* Search bar */}
      <form onSubmit={handleSearchSubmit} className="relative w-full max-w-sm">
        <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#9CA3AF]" />
        <input
          type="search"
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          placeholder="Buscar conductor, pasajero o viaje..."
          className="h-10 w-full rounded-xl border border-[#E6EBE8] bg-[#F5F7F6] pl-10 pr-4 text-sm text-[#111C18] placeholder:text-[#9CA3AF] transition-colors focus:border-[#0D6E4F] focus:bg-white focus:outline-none"
        />
      </form>

      {/* Right actions */}
      <div className="flex items-center gap-3">
        <Link
          href="/dashboard/reports"
          title="Ver reportes y alertas"
          className="flex h-10 w-10 items-center justify-center rounded-xl border border-[#E6EBE8] bg-white text-[#4B5563] transition-colors hover:bg-[#F5F7F6] hover:text-[#0D6E4F]"
        >
          <Bell className="h-[18px] w-[18px]" />
        </Link>

        <div className="hidden items-center gap-2.5 sm:flex">
          <div className="flex h-9 w-9 items-center justify-center rounded-full bg-[#E6F4EE] text-sm font-semibold text-[#0D6E4F]">
            {initial}
          </div>
          <div className="leading-tight">
            <p className="text-sm font-semibold text-[#111C18]">{userName}</p>
            <p className="text-xs text-[#6B7280]">{userEmail}</p>
          </div>
        </div>

        <button
          type="button"
          onClick={handleSignOut}
          disabled={signingOut}
          className="h-10 rounded-xl border border-[#E6EBE8] bg-white px-4 text-sm font-medium text-[#111C18] transition-colors hover:bg-[#F5F7F6] disabled:opacity-50"
        >
          {signingOut ? 'Saliendo...' : 'Cerrar sesión'}
        </button>
      </div>
    </header>
  )
}
