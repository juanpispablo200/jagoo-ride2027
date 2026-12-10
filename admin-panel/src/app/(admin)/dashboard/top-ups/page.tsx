'use client'

import { useState } from 'react'
import TopUpsTable from '@/components/top-ups/TopUpsTable'
import { useTopUps } from '@/hooks/useTopUps'

export default function TopUpsPage() {
  const [statusFilter, setStatusFilter] = useState('pending')

  const { topUps, isLoading, error, refetch } = useTopUps({
    status: statusFilter,
  })

  return (
    <div>
      <h2 className="mb-2 text-2xl font-bold">Recargas de Saldo</h2>
      <p className="mb-4 text-sm text-muted-foreground">
        Aprueba o rechaza las solicitudes de recarga de saldo de los pasajeros.
      </p>

      {/* Filtros */}
      <div className="mb-4 flex flex-wrap gap-3">
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
        >
          <option value="todos">Todas</option>
          <option value="pending">Pendientes</option>
          <option value="approved">Aprobadas</option>
          <option value="rejected">Rechazadas</option>
        </select>
      </div>

      {error && (
        <div className="mb-4 rounded-md bg-red-50 p-3 text-sm text-red-700">{error}</div>
      )}

      {isLoading ? (
        <div className="rounded-md border bg-white p-8 text-center text-muted-foreground">
          Cargando solicitudes...
        </div>
      ) : (
        <TopUpsTable topUps={topUps} onRefresh={refetch} />
      )}
    </div>
  )
}
