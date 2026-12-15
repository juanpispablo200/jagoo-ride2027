import { createClient as createServerClient } from '@/lib/supabase/server'
import { createClient as createAdminClient } from '@/lib/supabase/admin'

/**
 * Valida la sesión real con Supabase Auth (getUser), rol 'admin' y estado activo (is_active !== false).
 * Centralizado para evitar divergencias entre Server Actions y rutas protegidas.
 */
export async function requireAdmin(): Promise<string> {
  const supabase = await createServerClient()
  const {
    data: { user },
  } = await supabase.auth.getUser()

  if (!user) {
    throw new Error('No autenticado')
  }

  const { data: profile } = await supabase
    .from('profiles')
    .select('role, is_active')
    .eq('id', user.id)
    .single()

  if (profile?.role !== 'admin' || profile?.is_active === false) {
    throw new Error('Sin permisos de administrador')
  }

  return user.id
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
