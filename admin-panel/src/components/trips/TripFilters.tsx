'use client'

import { Car, LayoutGrid, Search, Truck } from 'lucide-react'

interface TripFiltersProps {
  statusFilter: string
  catalogFilter: 'todos' | 'auto' | 'camioneta'
  dateFilter: string
  searchQuery: string
  onStatusChange: (value: string) => void
  onCatalogChange: (value: 'todos' | 'auto' | 'camioneta') => void
  onDateChange: (value: string) => void
  onSearchChange: (value: string) => void
}

export default function TripFilters({
  statusFilter,
  catalogFilter,
  dateFilter,
  searchQuery,
  onStatusChange,
  onCatalogChange,
  onDateChange,
  onSearchChange,
}: TripFiltersProps) {
  const hasFilters =
    statusFilter !== 'todos' ||
    catalogFilter !== 'todos' ||
    Boolean(dateFilter) ||
    Boolean(searchQuery.trim())

  return (
    <div className="space-y-3">
      {/* Buscador principal por nombre de persona (pasajero/conductor), placa o dirección */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
        <div className="relative flex-1">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#6B7E74]" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => onSearchChange(e.target.value)}
            placeholder="Buscar por nombre (ej. Juan, Pau), conductor, placa o dirección..."
            className="w-full rounded-xl border border-[#DCE6E0] bg-[#F6F9F7] py-2.5 pl-10 pr-4 text-sm text-[#13261B] placeholder:text-[#6B7E74] focus:border-[#00783A] focus:bg-white focus:outline-none"
          />
        </div>

        <select
          value={statusFilter}
          onChange={(e) => onStatusChange(e.target.value)}
          className="rounded-xl border border-[#DCE6E0] bg-white px-3.5 py-2.5 text-sm font-medium text-[#13261B] focus:border-[#00783A] focus:outline-none"
        >
          <option value="todos">Todos los estados</option>
          <option value="activos">Activos ahora</option>
          <option value="requested">Solicitado</option>
          <option value="accepted">Aceptado</option>
          <option value="driver_arrived">Conductor llegó</option>
          <option value="in_progress">En curso</option>
          <option value="completed">Completado</option>
          <option value="cancelled">Cancelado</option>
        </select>

        <input
          type="date"
          value={dateFilter}
          onChange={(e) => onDateChange(e.target.value)}
          className="rounded-xl border border-[#DCE6E0] bg-white px-3.5 py-2.5 text-sm text-[#13261B] focus:border-[#00783A] focus:outline-none"
        />
      </div>

      {/* 3 catálogos de taxi: Todos, Autos, Camionetas */}
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-2">
          <span className="mr-1 text-xs font-bold uppercase tracking-wider text-[#5A6F63]">
            Catálogo:
          </span>
          {(
            [
              { value: 'todos', label: 'Todos', icon: 'all' },
              { value: 'auto', label: 'Autos', icon: 'auto' },
              { value: 'camioneta', label: 'Camionetas', icon: 'camioneta' },
            ] as const
          ).map((tab) => {
            const active = catalogFilter === tab.value
            return (
              <button
                key={tab.value}
                type="button"
                onClick={() => onCatalogChange(tab.value)}
                className={`inline-flex items-center gap-1.5 rounded-xl px-3.5 py-1.5 text-xs font-bold transition ${
                  active
                    ? 'bg-[#00783A] text-white shadow-xs'
                    : 'border border-[#DCE6E0] bg-[#F6F9F7] text-[#3E5247] hover:bg-[#E9F5EE]'
                }`}
              >
                {tab.icon === 'all' && <LayoutGrid className="h-3.5 w-3.5" />}
                {tab.icon === 'auto' && <Car className="h-3.5 w-3.5" />}
                {tab.icon === 'camioneta' && <Truck className="h-3.5 w-3.5" />}
                {tab.label}
              </button>
            )
          })}
        </div>

        {hasFilters && (
          <button
            type="button"
            onClick={() => {
              onStatusChange('todos')
              onCatalogChange('todos')
              onDateChange('')
              onSearchChange('')
            }}
            className="text-xs font-bold text-[#00783A] hover:underline"
          >
            Limpiar filtros
          </button>
        )}
      </div>
    </div>
  )
}
