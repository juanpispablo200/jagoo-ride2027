export type AdminSubrole =
  | 'super_admin'
  | 'ads_manager'
  | 'moderator'
  | 'finance'
  | 'auditor'

export const ADMIN_ROLE_LABELS: Record<AdminSubrole, string> = {
  super_admin: 'Super Admin',
  ads_manager: 'Gestor de Publicidad',
  moderator: 'Moderador / Operaciones',
  finance: 'Tesorería / Finanzas',
  auditor: 'Auditor (Solo Lectura)',
}

export const ROLE_HOME_PATHS: Record<AdminSubrole, string> = {
  super_admin: '/dashboard',
  ads_manager: '/dashboard/ads',
  moderator: '/dashboard',
  finance: '/dashboard/top-ups',
  auditor: '/dashboard',
}

/**
 * Prefijos de rutas permitidas por cada rol administrativo.
 * La entrada exacta '/dashboard' se evalúa por igualdad estricta para no abrir subrutas ajenas.
 */
const ROLE_ALLOWED_ROUTES: Record<AdminSubrole, string[]> = {
  super_admin: [
    '/dashboard',
    '/dashboard/ads',
    '/dashboard/users',
    '/dashboard/drivers',
    '/dashboard/trips',
    '/dashboard/withdrawals',
    '/dashboard/payments',
    '/dashboard/top-ups',
    '/dashboard/fare-config',
    '/dashboard/reports',
    '/dashboard/audit',
    '/dashboard/settings',
  ],
  ads_manager: ['/dashboard/ads'],
  moderator: [
    '/dashboard',
    '/dashboard/users',
    '/dashboard/drivers',
    '/dashboard/trips',
    '/dashboard/reports',
  ],
  finance: [
    '/dashboard/top-ups',
    '/dashboard/withdrawals',
    '/dashboard/payments',
    '/dashboard/reports',
    '/dashboard/settings',
  ],
  auditor: [
    '/dashboard',
    '/dashboard/ads',
    '/dashboard/users',
    '/dashboard/drivers',
    '/dashboard/trips',
    '/dashboard/withdrawals',
    '/dashboard/payments',
    '/dashboard/top-ups',
    '/dashboard/reports',
    '/dashboard/audit',
  ],
}

export function getRoleHomePath(role: AdminSubrole): string {
  return ROLE_HOME_PATHS[role] ?? '/dashboard'
}

export function canRoleAccessPath(role: AdminSubrole, pathname: string): boolean {
  if (role === 'super_admin') return true
  const normalized = pathname.replace(/\/+$/, '') || '/'
  const allowed = ROLE_ALLOWED_ROUTES[role] ?? []
  return allowed.some((route) => {
    if (route === '/dashboard') {
      return normalized === '/dashboard'
    }
    return normalized === route || normalized.startsWith(`${route}/`)
  })
}
