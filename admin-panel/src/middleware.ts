import { createServerClient, type CookieOptions } from '@supabase/ssr'
import { NextResponse, type NextRequest } from 'next/server'
import {
  canRoleAccessPath,
  getRoleHomePath,
  type AdminSubrole,
} from '@/lib/admin-roles'

export async function middleware(request: NextRequest) {
  let response = NextResponse.next({
    request: {
      headers: request.headers,
    },
  })

  const supabase = createServerClient(
    process.env.NEXT_PUBLIC_SUPABASE_URL!,
    process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY!,
    {
      cookies: {
        get(name: string) {
          return request.cookies.get(name)?.value
        },
        set(name: string, value: string, options: CookieOptions) {
          request.cookies.set({ name, value, ...options })
          response = NextResponse.next({
            request: {
              headers: request.headers,
            },
          })
          response.cookies.set({ name, value, ...options })
        },
        remove(name: string, options: CookieOptions) {
          request.cookies.set({ name, value: '', ...options })
          response = NextResponse.next({
            request: {
              headers: request.headers,
            },
          })
          response.cookies.set({ name, value: '', ...options })
        },
      },
    }
  )

  const { data: { user } } = await supabase.auth.getUser()

  if (!user) {
    return NextResponse.redirect(new URL('/login', request.url))
  }

  const { data: profile } = await supabase
    .from('profiles')
    .select('role, is_active, admin_role')
    .eq('id', user.id)
    .single()

  if (profile?.role !== 'admin' || profile?.is_active === false) {
    return NextResponse.redirect(new URL('/login?error=no_admin', request.url))
  }

  const adminRole: AdminSubrole =
    (profile?.admin_role as AdminSubrole | null) ?? 'super_admin'

  const pathname = request.nextUrl.pathname
  if (!canRoleAccessPath(adminRole, pathname)) {
    const homePath = getRoleHomePath(adminRole)
    if (pathname !== homePath) {
      return NextResponse.redirect(new URL(homePath, request.url))
    }
  }

  return response
}

export const config = {
  matcher: ['/dashboard/:path*'],
}
