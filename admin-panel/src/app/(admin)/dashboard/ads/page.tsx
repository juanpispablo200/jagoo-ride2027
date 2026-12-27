import { redirect } from 'next/navigation'
import { requireAdminRole } from '@/lib/supabase/require-admin'
import { listAdCampaigns } from '@/actions/ads'
import AdsManagerClient from '@/components/ads/AdsManagerClient'
import PageHero from '@/components/layout/PageHero'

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
      <PageHero
        badge="Publicidad · GAD Municipal de Tena"
        title="Publicidad y Comunicados"
        description="Publica banners y videos cortos que se muestran en vivo dentro de Jagoo Ride Tena (Pasajero y Conductor)."
      />

      <AdsManagerClient initialCampaigns={campaigns} canEdit={canEdit} />
    </div>
  )
}
