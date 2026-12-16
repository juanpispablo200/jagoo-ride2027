import { listAuditLogs } from '@/actions/audit-logs'
import PageHero from '@/components/layout/PageHero'

const ACTION_LABELS: Record<string, string> = {
  update_wallet_settings: 'Actualización de ajustes y comisión',
  approve_top_up: 'Aprobación de recarga',
  reject_top_up: 'Rechazo de recarga',
  mark_withdrawal_paid: 'Pago de retiro a conductor',
  reject_withdrawal: 'Rechazo de retiro',
  approve_driver: 'Aprobación de conductor',
  block_driver: 'Bloqueo de conductor',
  deactivate_user: 'Desactivación de usuario',
  activate_user: 'Activación de usuario',
  cancel_trip: 'Cancelación administrativa de viaje',
  update_fare_config: 'Actualización de tarifas',
  update_report_status: 'Actualización de reporte de soporte',
}

export default async function AuditPage() {
  const { success, logs, error } = await listAuditLogs(100)

  return (
    <div className="space-y-6">
      <PageHero
        badge="Seguridad y Cumplimiento"
        title="Auditoría del Sistema"
        description="Bitácora inmutable de acciones administrativas críticas sobre usuarios, conductores, tarifas y billeteras."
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
        logs.length > 0 && (
          <div className="overflow-x-auto rounded-2xl border border-[#E2EAE5] bg-white shadow-[0_1px_3px_rgba(11,93,46,0.04)]">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-[#E4ECE7] bg-[#F6F9F7] text-[11.5px] font-semibold uppercase tracking-wider text-[#5A6B60]">
                <tr>
                  <th className="px-4 py-3.5">Fecha</th>
                  <th className="px-4 py-3.5">Administrador</th>
                  <th className="px-4 py-3.5">Acción</th>
                  <th className="px-4 py-3.5">Entidad</th>
                  <th className="px-4 py-3.5">Detalle</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#EDF2EF]">
                {logs.map((log) => (
                  <tr key={log.id} className="transition-colors hover:bg-[#F7FAF8]">
                    <td className="whitespace-nowrap px-4 py-3.5 text-xs text-[#5A6B60]">
                      {new Date(log.created_at).toLocaleString('es-EC', {
                        day: '2-digit',
                        month: 'short',
                        year: 'numeric',
                        hour: '2-digit',
                        minute: '2-digit',
                      })}
                    </td>
                    <td className="px-4 py-3.5 font-semibold text-[#101C15]">
                      {log.profiles?.full_name ?? 'Sistema'}
                    </td>
                    <td className="px-4 py-3.5">
                      <span className="inline-flex rounded-full bg-[#E9F5EE] px-2.5 py-1 text-xs font-semibold text-[#0B5D2E]">
                        {ACTION_LABELS[log.action] ?? log.action}
                      </span>
                    </td>
                    <td className="px-4 py-3.5 font-mono text-xs text-[#4B5A53]">
                      {log.entity_type}
                      {log.entity_id ? ` · ${log.entity_id.slice(0, 8)}` : ''}
                    </td>
                    <td className="max-w-xs truncate px-4 py-3.5 font-mono text-xs text-[#5A6B60]">
                      {JSON.stringify(log.details)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )
      )}
    </div>
  )
}
