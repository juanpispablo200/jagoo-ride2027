'use client'

import { useState, useEffect } from 'react'
import { usePathname } from 'next/navigation'
import Sidebar from '@/components/layout/Sidebar'
import Header from '@/components/layout/Header'

import type { AdminSubrole } from '@/lib/admin-roles'

interface AdminShellProps {
  userName: string
  userEmail: string
  adminRole?: AdminSubrole
  pendingRechargesCount: number
  pendingWithdrawalsCount: number
  children: React.ReactNode
}

export default function AdminShell({
  userName,
  userEmail,
  adminRole = 'super_admin',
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
    <div className="flex h-screen overflow-hidden bg-[#F7F7F7]">
      {/* Escritorio */}
      <div className="hidden lg:flex">
        <Sidebar
          adminRole={adminRole}
          pendingRechargesCount={pendingRechargesCount}
          pendingWithdrawalsCount={pendingWithdrawalsCount}
        />
      </div>

      {/* Móvil Drawer */}
      {mobileMenuOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div
            className="fixed inset-0 bg-[#181B2A]/60 backdrop-blur-xs"
            onClick={() => setMobileMenuOpen(false)}
          />
          <div className="relative z-10 flex h-full">
            <Sidebar
              adminRole={adminRole}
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
          adminRole={adminRole}
          onOpenMobileMenu={() => setMobileMenuOpen(true)}
        />
        <main className="flex-1 overflow-y-auto bg-[#F7F7F7] px-4 py-6 sm:px-6 lg:px-8 lg:py-7">
          <div className="mx-auto max-w-[1440px]">{children}</div>
        </main>
      </div>
    </div>
  )
}
