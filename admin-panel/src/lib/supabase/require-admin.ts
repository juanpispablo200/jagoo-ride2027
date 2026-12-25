import { createClient as createServerClient } from '@/lib/supabase/server'
import { createClient as createAdminClient } from '@/lib/supabase/admin'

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

export interface AdminContext {
  userId: string
  adminRole: AdminSubrole
}

/**
 * Valida la sesión real con Supabase Auth (getUser), rol 'admin', estado activo
 * y opcionalmente un conjunto permitido de sub-roles administrativos.
 */
export async function requireAdminRole(
  allowedRoles?: AdminSubrole[]
): Promise<AdminContext> {
  const supabase = await createServerClient()
  const {
    data: { user },
  } = await supabase.auth.getUser()

  if (!user) {
    throw new Error('No autenticado')
  }

  const { data: profile } = await supabase
    .from('profiles')
    .select('role, is_active, admin_role')
    .eq('id', user.id)
    .single()

  if (profile?.role !== 'admin' || profile?.is_active === false) {
    throw new Error('Sin permisos de administrador')
  }

  const adminRole: AdminSubrole =
    (profile?.admin_role as AdminSubrole | null) ?? 'super_admin'

  if (allowedRoles && !allowedRoles.includes(adminRole)) {
    throw new Error(
      `Permiso denegado para el rol ${ADMIN_ROLE_LABELS[adminRole]}`
    )
  }

  return { userId: user.id, adminRole }
}

/**
 * Alias retrocompatible para acciones que requieren cualquier administrador activo.
 */
export async function requireAdmin(): Promise<string> {
  const { userId } = await requireAdminRole()
  return userId
}

export async function logAdminAudit(
  actorId: string,
  action: string,
  entityType: string,
  entityId: string | null,
  details: Record<string, unknown> = {}
): Promise<void> {
  try {
    const admin = createAdminClient()
    await admin.from('audit_logs').insert({
      actor_id: actorId,
      action,
      entity_type: entityType,
      entity_id: entityId,
      details,
    })
  } catch {
    // Degrada silenciosamente si aún no se aplica la migración 028
  }
}
