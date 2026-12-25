import { redirect } from 'next/navigation'
import { Megaphone } from 'lucide-react'
import { requireAdminRole } from '@/lib/supabase/require-admin'
import { listAdCampaigns } from '@/actions/ads'
import AdsManagerClient from '@/components/ads/AdsManagerClient'

export const dynamic = 'force-dynamic'

export default async function AdsPage() {
  let adminRole: 'super_admin' | 'ads_manager' | 'moderator' | 'finance' | 'auditor'
  try {
    const ctx = await requireAdminRole(['super_admin', 'ads_manager', 'auditor'])
    adminRole = ctx.adminRole
  } catch {
    redirect('/dashboard')
  }

  const campaigns = await listAdCampaigns().catch(() => [])
  const canEdit = adminRole === 'super_admin' || adminRole === 'ads_manager'

  return (
    <div className="space-y-6">
      <div className="rounded-2xl bg-[#181B2A] px-6 py-5 text-white shadow-sm">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#FFD000] text-[#181B2A]">
            <Megaphone className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-xl font-bold tracking-tight">
              Publicidad y Comunicados · GAD Municipal de Tena
            </h1>
            <p className="text-xs text-white/75">
              Gestiona banners y videos cortos visibles en Jagoo Ride Tena (Pasajero y Conductor).
            </p>
          </div>
        </div>
      </div>

      <AdsManagerClient initialCampaigns={campaigns} canEdit={canEdit} />
    </div>
  )
}
