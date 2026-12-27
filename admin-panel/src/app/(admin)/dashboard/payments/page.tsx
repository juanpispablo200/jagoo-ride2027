import Link from 'next/link'
import { listPassengerPayments } from '@/actions/payments'
import PageHero from '@/components/layout/PageHero'

export default async function PassengerPaymentsPage({
  searchParams,
}: {
  searchParams?: { method?: string }
}) {
  const method = searchParams?.method ?? 'todos'
  const { success, payments, totalCollected, cashTotal, walletTotal, count, error } =
    await listPassengerPayments(method)

  const filters = [
    { key: 'todos', label: 'Todos' },
    { key: 'cash', label: 'Efectivo' },
    { key: 'balance', label: 'Saldo Tena Se Mueve' },
  ]

  return (
    <div className="space-y-6">
      <PageHero
        badge="Ingresos de Viajes"
        title="Pagos de Pasajeros"
        description="Historial consolidado de cobros de viajes completados en efectivo y billetera Tena Se Mueve."
        actions={
          <div className="flex items-center gap-1 rounded-xl bg-black/20 p-1 backdrop-blur-sm">
            {filters.map((f) => {
              const active = method === f.key
              return (
                <Link
                  key={f.key}
                  href={f.key === 'todos' ? '/dashboard/payments' : `/dashboard/payments?method=${f.key}`}
                  className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-all ${
                    active
                      ? 'bg-[#FFD026] text-[#07361B] shadow-sm'
                      : 'text-[#D6EAE0] hover:bg-white/10 hover:text-white'
                  }`}
                >
                  {f.label}
                </Link>
              )
            })}
          </div>
        }
      />

      {/* KPIs */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <div className="rounded-2xl border border-[#E4EAE6] bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-[#5A6B60]">
            Total recaudado ({count} viajes)
          </p>
          <p className="mt-2 text-2xl font-bold text-[#0B5D2E]">
            ${totalCollected.toFixed(2)}
          </p>
        </div>
        <div className="rounded-2xl border border-[#E4EAE6] bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-[#5A6B60]">
            Cobros en efectivo
          </p>
          <p className="mt-2 text-2xl font-bold text-[#141E17]">
            ${cashTotal.toFixed(2)}
          </p>
        </div>
        <div className="rounded-2xl border border-[#E4EAE6] bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase tracking-wide text-[#5A6B60]">
            Cobros con saldo billetera
          </p>
          <p className="mt-2 text-2xl font-bold text-[#141E17]">
            ${walletTotal.toFixed(2)}
          </p>
        </div>
      </div>

      {!success && (
        <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          {error ?? 'No se pudieron cargar los pagos.'}
        </div>
      )}

      {success && payments.length === 0 ? (
        <div className="rounded-2xl border border-[#E4EAE6] bg-white p-10 text-center text-sm text-[#5A6B60]">
          Aún no hay viajes completados con el filtro seleccionado.
        </div>
      ) : (
        payments.length > 0 && (
          <div className="overflow-x-auto rounded-2xl border border-[#E4EAE6] bg-white shadow-sm">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-[#E4EAE6] bg-[#F8FAF9] text-xs font-semibold uppercase tracking-wide text-[#5A6B60]">
                <tr>
                  <th className="px-4 py-3">Fecha</th>
                  <th className="px-4 py-3">Pasajero</th>
                  <th className="px-4 py-3">Conductor</th>
                  <th className="px-4 py-3">Servicio</th>
                  <th className="px-4 py-3">Método</th>
                  <th className="px-4 py-3 text-right">Monto</th>
                  <th className="px-4 py-3 text-right">Viaje</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#EEF2EF]">
                {payments.map((p) => (
                  <tr key={p.id} className="hover:bg-[#F8FAF9]">
                    <td className="whitespace-nowrap px-4 py-3 text-xs text-[#5A6B60]">
                      {new Date(p.date).toLocaleString('es-EC', {
                        day: '2-digit',
                        month: 'short',
                        year: 'numeric',
                        hour: '2-digit',
                        minute: '2-digit',
                      })}
                    </td>
                    <td className="px-4 py-3 font-medium text-[#141E17]">
                      {p.passenger_name}
                    </td>
                    <td className="px-4 py-3 text-[#4B5A53]">
                      {p.driver_name}
                    </td>
                    <td className="px-4 py-3">
                      <span
                        className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                          p.vehicle_type === 'moto'
                            ? 'bg-[#EDF6F1] text-[#0B5D2E]'
                            : 'bg-[#FFF8D6] text-[#7A5900]'
                        }`}
                      >
                        {p.vehicle_type === 'moto' ? 'Moto' : 'Taxi'}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-xs font-medium text-[#141E17]">
                      {p.payment_method === 'cash' ? 'Efectivo' : 'Saldo Tena Se Mueve'}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right font-bold text-[#0B5D2E]">
                      ${p.fare.toFixed(2)}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3 text-right">
                      <Link
                        href={`/dashboard/trips/${p.id}`}
                        className="text-xs font-semibold text-[#0B5D2E] hover:underline"
                      >
                        Ver viaje
                      </Link>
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
