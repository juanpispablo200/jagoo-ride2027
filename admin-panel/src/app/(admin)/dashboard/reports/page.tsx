'use client'

import { useState } from 'react'
import ReportsTable from '@/components/reports/ReportsTable'
import { useReports } from '@/hooks/useReports'

export default function ReportsPage() {
  const [statusFilter, setStatusFilter] = useState('todos')

  const { reports, isLoading, error, refetch } = useReports({
    status: statusFilter,
  })

  return (
    <div>
      <h2 className="mb-2 text-2xl font-bold">Gestión de Reportes</h2>
      <p className="mb-4 text-sm text-muted-foreground">
        Revisa y actualiza el estado de los reportes de los usuarios.
      </p>

      {/* Filtros */}
      <div className="mb-4 flex flex-wrap gap-3">
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
        >
          <option value="todos">Todos los estados</option>
          <option value="open">Abiertos</option>
          <option value="in_review">En revisión</option>
          <option value="resolved">Resueltos</option>
          <option value="dismissed">Descartados</option>
        </select>
      </div>

      {error && (
        <div className="mb-4 rounded-md bg-red-50 p-3 text-sm text-red-700">{error}</div>
      )}

      {isLoading ? (
        <div className="rounded-md border bg-white p-8 text-center text-muted-foreground">
          Cargando reportes...
        </div>
      ) : (
        <ReportsTable reports={reports} onRefresh={refetch} />
      )}
    </div>
  )
}
