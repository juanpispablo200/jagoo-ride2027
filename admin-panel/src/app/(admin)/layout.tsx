import { redirect } from 'next/navigation'
import { createClient } from '@/lib/supabase/server'
import { createClient as createAdminClient } from '@/lib/supabase/admin'
import AdminShell from '@/components/layout/AdminShell'

export default async function AdminLayout({
  children,
}: {
  children: React.ReactNode
}) {
  const supabase = await createClient()
  const { data: { user } } = await supabase.auth.getUser()

  if (!user) {
    redirect('/login')
  }

  const { data: profile } = await supabase
    .from('profiles')
    .select('role, full_name, is_active, admin_role')
    .eq('id', user.id)
    .single()

  if (profile?.role !== 'admin' || profile?.is_active === false) {
    redirect('/login?error=no_admin')
  }

  const adminRole =
    (profile?.admin_role as
      | 'super_admin'
      | 'ads_manager'
      | 'moderator'
      | 'finance'
      | 'auditor'
      | null) ?? 'super_admin'

  // Contadores de pendientes para el menú lateral
  let pendingRechargesCount = 0
  let pendingWithdrawalsCount = 0
  try {
    const admin = createAdminClient()
    const [{ count: recCount }, { count: withCount }] = await Promise.all([
      admin
        .from('top_up_requests')
        .select('id', { count: 'exact', head: true })
        .eq('status', 'pending'),
      admin
        .from('withdrawal_requests')
        .select('id', { count: 'exact', head: true })
        .eq('status', 'pending'),
    ])
    pendingRechargesCount = recCount ?? 0
    pendingWithdrawalsCount = withCount ?? 0
  } catch {
    // Si aún no se ejecuta la migración 027, degrada silenciosamente a 0
  }

  return (
    <AdminShell
      userName={profile.full_name || 'Administrador'}
      userEmail={user.email ?? 'admin@jagooride.com'}
      adminRole={adminRole}
      pendingRechargesCount={pendingRechargesCount}
      pendingWithdrawalsCount={pendingWithdrawalsCount}
    >
      {children}
    </AdminShell>
  )
}
