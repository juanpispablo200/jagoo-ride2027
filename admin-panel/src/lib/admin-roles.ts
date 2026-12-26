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
