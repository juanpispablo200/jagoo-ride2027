'use client'

import { useState, useEffect } from 'react'
import { usePathname } from 'next/navigation'
import Sidebar from '@/components/layout/Sidebar'
import Header from '@/components/layout/Header'

interface AdminShellProps {
  userName: string
  userEmail: string
  pendingRechargesCount: number
  pendingWithdrawalsCount: number
  children: React.ReactNode
}

export default function AdminShell({
  userName,
  userEmail,
  pendingRechargesCount,
  pendingWithdrawalsCount,
  children,
}: AdminShellProps) {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const pathname = usePathname()

  useEffect(() => {
    setMobileMenuOpen(false)
  }, [pathname])

  return (
    <div className="flex h-screen overflow-hidden bg-[#F8FAF9]">
      {/* Escritorio */}
      <div className="hidden lg:flex">
        <Sidebar
          pendingRechargesCount={pendingRechargesCount}
          pendingWithdrawalsCount={pendingWithdrawalsCount}
        />
      </div>

      {/* Móvil Drawer */}
      {mobileMenuOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-black/45"
            onClick={() => setMobileMenuOpen(false)}
          />
          <div className="relative z-10 flex h-full">
            <Sidebar
              pendingRechargesCount={pendingRechargesCount}
              pendingWithdrawalsCount={pendingWithdrawalsCount}
              onCloseMobile={() => setMobileMenuOpen(false)}
            />
          </div>
        </div>
      )}

      <div className="flex flex-1 flex-col overflow-hidden">
        <Header
          userName={userName}
          userEmail={userEmail}
          onOpenMobileMenu={() => setMobileMenuOpen(true)}
        />
        <main className="flex-1 overflow-y-auto bg-[#F8FAF9] px-4 py-5 sm:px-6 lg:px-10 lg:py-8">
          {children}
        </main>
      </div>
    </div>
  )
}
