import { redirect } from 'next/navigation'
import { createClient } from '@/lib/supabase/server'
import Sidebar from '@/components/layout/Sidebar'
import Header from '@/components/layout/Header'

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
    .select('role, full_name')
    .eq('id', user.id)
    .single()

  if (profile?.role !== 'admin') {
    redirect('/login?error=no_admin')
  }

  return (
    <div className="flex h-screen overflow-hidden bg-[#F6F8F7]">
      <Sidebar />
      <div className="flex flex-1 flex-col overflow-hidden">
        <Header
          userName={profile.full_name || 'Administrador'}
          userEmail={user.email ?? 'admin@rideapp.com'}
        />
        <main className="flex-1 overflow-y-auto bg-[#F6F8F7] px-6 py-6 lg:px-8">
          {children}
        </main>
      </div>
    </div>
  )
}
