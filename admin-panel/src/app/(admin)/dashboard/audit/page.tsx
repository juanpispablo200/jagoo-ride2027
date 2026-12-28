import { listAuditLogs } from '@/actions/audit-logs'
import PageHero from '@/components/layout/PageHero'
import AuditTimelineClient from '@/components/audit/AuditTimelineClient'

export default async function AuditPage() {
  const { success, logs, error } = await listAuditLogs(100)

  return (
    <div className="space-y-6">
      <PageHero
        badge="Seguridad y Cumplimiento"
        title="Auditoría del Sistema"
        description="Historial claro y verificable de cada acción administrativa sobre publicidad, usuarios, conductores, tarifas y billeteras."
      />

      {!success && (
        <div className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
          {error?.includes('audit_logs')
            ? 'Aplica la migración 028 en Supabase SQL Editor para activar el registro de auditoría.'
            : error ?? 'No se pudieron cargar los registros de auditoría.'}
        </div>
      )}

      {success && logs.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-[#D3E0D8] bg-white p-12 text-center">
          <p className="text-sm font-bold text-[#101C15]">Sin eventos registrados aún</p>
          <p className="mt-1 text-xs text-[#5A6B60]">
            Cada aprobación de recarga, pago de retiro o cambio de configuración quedará registrado aquí automáticamente.
          </p>
        </div>
      ) : (
        logs.length > 0 && <AuditTimelineClient logs={logs} />
      )}
    </div>
  )
}
