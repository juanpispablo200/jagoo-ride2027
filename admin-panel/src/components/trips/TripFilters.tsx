'use client'

interface TripFiltersProps {
  statusFilter: string
  vehicleTypeFilter: string
  dateFilter: string
  onStatusChange: (value: string) => void
  onVehicleTypeChange: (value: string) => void
  onDateChange: (value: string) => void
}

export default function TripFilters({
  statusFilter,
  vehicleTypeFilter,
  dateFilter,
  onStatusChange,
  onVehicleTypeChange,
  onDateChange,
}: TripFiltersProps) {
  return (
    <div className="flex flex-wrap gap-3">
      <select
        value={statusFilter}
        onChange={(e) => onStatusChange(e.target.value)}
        className="rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]"
      >
        <option value="todos">Todos los estados</option>
        <option value="activos">Activos</option>
        <option value="requested">Solicitado</option>
        <option value="accepted">Aceptado</option>
        <option value="driver_arrived">Conductor llegó</option>
        <option value="in_progress">En curso</option>
        <option value="completed">Completado</option>
        <option value="cancelled">Cancelado</option>
      </select>

      <select
        value={vehicleTypeFilter}
        onChange={(e) => onVehicleTypeChange(e.target.value)}
        className="rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]"
      >
        <option value="todos">Todos los tipos</option>
        <option value="taxi">Taxi</option>
        <option value="moto">Moto</option>
      </select>

      <input
        type="date"
        value={dateFilter}
        onChange={(e) => onDateChange(e.target.value)}
        className="rounded-md border border-gray-300 bg-white px-3 py-1.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]"
      />

      {(statusFilter !== 'todos' || vehicleTypeFilter !== 'todos' || dateFilter) && (
        <button
          onClick={() => {
            onStatusChange('todos')
            onVehicleTypeChange('todos')
            onDateChange('')
          }}
          className="rounded-md px-3 py-1.5 text-sm text-gray-600 hover:text-gray-900"
        >
          Limpiar filtros
        </button>
      )}
    </div>
  )
}
