import { listAuditLogs } from '@/actions/audit-logs'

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
      <div>
        <h2 className="text-2xl font-bold tracking-tight text-[#141E17]">
          Auditoría del Sistema
        </h2>
        <p className="mt-1 text-sm text-[#5A6B60]">
          Registro histórico de acciones críticas realizadas por administradores en Jagoo Ride.
        </p>
      </div>

      {!success && (
        <div className="rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
          {error?.includes('audit_logs')
            ? 'Aplica la migración 028 en Supabase SQL Editor para activar el registro de auditoría.'
            : error ?? 'No se pudieron cargar los registros de auditoría.'}
        </div>
      )}

      {success && logs.length === 0 ? (
        <div className="rounded-2xl border border-[#E4EAE6] bg-white p-10 text-center text-sm text-[#5A6B60]">
          Aún no hay eventos registrados en la bitácora de auditoría.
        </div>
      ) : (
        logs.length > 0 && (
          <div className="overflow-x-auto rounded-2xl border border-[#E4EAE6] bg-white shadow-sm">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-[#E4EAE6] bg-[#F8FAF9] text-xs font-semibold uppercase tracking-wide text-[#5A6B60]">
                <tr>
                  <th className="px-4 py-3">Fecha</th>
                  <th className="px-4 py-3">Administrador</th>
                  <th className="px-4 py-3">Acción</th>
                  <th className="px-4 py-3">Entidad</th>
                  <th className="px-4 py-3">Detalle</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#EEF2EF]">
                {logs.map((log) => (
                  <tr key={log.id} className="hover:bg-[#F8FAF9]">
                    <td className="whitespace-nowrap px-4 py-3 text-xs text-[#5A6B60]">
                      {new Date(log.created_at).toLocaleString('es-EC', {
                        day: '2-digit',
                        month: 'short',
                        year: 'numeric',
                        hour: '2-digit',
                        minute: '2-digit',
                      })}
                    </td>
                    <td className="px-4 py-3 font-medium text-[#111C18]">
                      {log.profiles?.full_name ?? 'Sistema'}
                    </td>
                    <td className="px-4 py-3">
                      <span className="inline-flex rounded-full bg-[#EDF6F1] px-2.5 py-0.5 text-xs font-semibold text-[#0B5D2E]">
                        {ACTION_LABELS[log.action] ?? log.action}
                      </span>
                    </td>
                    <td className="px-4 py-3 font-mono text-xs text-[#4B5A53]">
                      {log.entity_type}
                      {log.entity_id ? ` · ${log.entity_id.slice(0, 8)}` : ''}
                    </td>
                    <td className="max-w-xs truncate px-4 py-3 font-mono text-xs text-[#5A6B60]">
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
