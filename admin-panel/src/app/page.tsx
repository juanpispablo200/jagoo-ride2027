import { createClient } from '@/lib/supabase/server'
import JagooLandingPage from '@/components/landing/JagooLandingPage'

export default async function RootPage() {
  let isAdmin = false
  try {
    const supabase = await createClient()
    const {
      data: { user },
    } = await supabase.auth.getUser()

    if (user) {
      const { data: profile } = await supabase
        .from('profiles')
        .select('role, is_active')
        .eq('id', user.id)
        .single()

      isAdmin = profile?.role === 'admin' && profile?.is_active !== false
    }
  } catch {
    isAdmin = false
  }

  return <JagooLandingPage isAdmin={isAdmin} />
}
