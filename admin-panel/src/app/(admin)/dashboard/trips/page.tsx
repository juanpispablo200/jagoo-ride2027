'use client'

import { useState } from 'react'
import TripsTable from '@/components/trips/TripsTable'
import TripFilters from '@/components/trips/TripFilters'
import { useTrips } from '@/hooks/useTrips'
import { RefreshCw } from 'lucide-react'

export default function TripsPage() {
  const [statusFilter, setStatusFilter] = useState('todos')
  const [vehicleTypeFilter, setVehicleTypeFilter] = useState('todos')
  const [dateFilter, setDateFilter] = useState('')

  const { trips, isLoading, error, refetch } = useTrips({
    status: statusFilter,
    vehicleType: vehicleTypeFilter,
    date: dateFilter,
  })

  return (
    <div>
      <div className="mb-4 flex items-center justify-between">
        <div>
          <h2 className="text-2xl font-bold">Historial de Viajes</h2>
          <p className="text-sm text-muted-foreground">
            Viajes activos y completados. Los activos se actualizan en tiempo real.
          </p>
        </div>
        <button
          onClick={refetch}
          className="flex items-center gap-1 rounded-md px-3 py-2 text-sm text-gray-600 hover:bg-gray-100"
        >
          <RefreshCw className="h-4 w-4" />
          Actualizar
        </button>
      </div>

      <div className="mb-4">
        <TripFilters
          statusFilter={statusFilter}
          vehicleTypeFilter={vehicleTypeFilter}
          dateFilter={dateFilter}
          onStatusChange={setStatusFilter}
          onVehicleTypeChange={setVehicleTypeFilter}
          onDateChange={setDateFilter}
        />
      </div>

      {error && (
        <div className="mb-4 rounded-md bg-red-50 p-3 text-sm text-red-700">{error}</div>
      )}

      {isLoading ? (
        <div className="rounded-md border bg-white p-8 text-center text-muted-foreground">
          Cargando viajes...
        </div>
      ) : (
        <TripsTable trips={trips} />
      )}
    </div>
  )
}
