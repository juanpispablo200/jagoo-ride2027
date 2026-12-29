'use client'

import { useState } from 'react'
import TripsTable from '@/components/trips/TripsTable'
import TripFilters from '@/components/trips/TripFilters'
import PageHero from '@/components/layout/PageHero'
import { useTrips } from '@/hooks/useTrips'
import { RefreshCw } from 'lucide-react'

export default function TripsPage() {
  const [statusFilter, setStatusFilter] = useState('todos')
  const [catalogFilter, setCatalogFilter] = useState<'todos' | 'auto' | 'camioneta'>('todos')
  const [dateFilter, setDateFilter] = useState('')
  const [searchQuery, setSearchQuery] = useState('')

  const { trips, isLoading, error, refetch } = useTrips({
    status: statusFilter,
    catalog: catalogFilter,
    date: dateFilter,
    search: searchQuery,
  })

  return (
    <div className="space-y-5">
      <PageHero
        badge="Monitoreo Operativo · Tena"
        title="Viajes y Ubicación en Vivo"
        description="Busca cualquier pasajero o conductor (ej. Juan, Pau) y haz clic en un viaje para ver su ubicación exacta en el mapa."
        actions={
          <button
            type="button"
            onClick={refetch}
            disabled={isLoading}
            className="inline-flex items-center gap-1.5 rounded-xl bg-white/15 px-4 py-2 text-xs font-semibold text-white ring-1 ring-white/25 transition-colors hover:bg-white/25 disabled:opacity-50"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${isLoading ? 'animate-spin' : ''}`} />
            Actualizar
          </button>
        }
      />

      <div className="rounded-2xl border border-[#E2EAE5] bg-white p-4 shadow-[0_1px_3px_rgba(11,93,46,0.04)]">
        <TripFilters
          statusFilter={statusFilter}
          catalogFilter={catalogFilter}
          dateFilter={dateFilter}
          searchQuery={searchQuery}
          onStatusChange={setStatusFilter}
          onCatalogChange={setCatalogFilter}
          onDateChange={setDateFilter}
          onSearchChange={setSearchQuery}
        />
      </div>

      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      )}

      {isLoading ? (
        <div className="space-y-3 rounded-2xl border border-[#E2EAE5] bg-white p-6">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-11 w-full animate-pulse rounded-xl bg-[#F4F7F5]" />
          ))}
        </div>
      ) : (
        <TripsTable trips={trips} />
      )}
    </div>
  )
}
