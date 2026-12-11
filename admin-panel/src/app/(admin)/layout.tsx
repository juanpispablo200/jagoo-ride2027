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
    <div className="flex h-screen overflow-hidden bg-[#F8FAF9]">
      <Sidebar />
      <div className="flex flex-1 flex-col overflow-hidden">
        <Header
          userName={profile.full_name || 'Administrador'}
          userEmail={user.email ?? 'admin@jagooride.com'}
        />
        <main className="flex-1 overflow-y-auto bg-[#F8FAF9] px-6 py-6 lg:px-10 lg:py-8">
          {children}
        </main>
      </div>
    </div>
  )
}
