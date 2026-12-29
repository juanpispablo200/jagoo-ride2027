'use client'

import { useState } from 'react'
import {
  useDrivers,
  type DriverCatalogFilter,
  type DriverFilter,
} from '@/hooks/useDrivers'
import DriverTable from '@/components/drivers/DriverTable'
import PageHero from '@/components/layout/PageHero'
import { Car, LayoutGrid, Search, Truck } from 'lucide-react'

const statusTabs: { label: string; value: DriverFilter }[] = [
  { label: 'Todos', value: 'all' },
  { label: 'Pendientes', value: 'pending' },
  { label: 'Aprobados', value: 'approved' },
  { label: 'Bloqueados', value: 'blocked' },
]

const catalogTabs: { label: string; value: DriverCatalogFilter; icon: 'all' | 'auto' | 'camioneta' }[] = [
  { label: 'Todos', value: 'todos', icon: 'all' },
  { label: 'Autos', value: 'auto', icon: 'auto' },
  { label: 'Camionetas', value: 'camioneta', icon: 'camioneta' },
]

export default function DriversPage() {
  const [filter, setFilter] = useState<DriverFilter>('all')
  const [catalog, setCatalog] = useState<DriverCatalogFilter>('todos')
  const [search, setSearch] = useState('')

  const { drivers, loading, error, page, setPage, totalPages, refetch } = useDrivers(
    filter,
    catalog,
    search
  )

  return (
    <div className="space-y-5">
      <PageHero
        badge="Flota de Taxis · Tena"
        title="Gestión de Taxis y Conductores"
        description="Haz clic en cualquier unidad para ver detalles, cambiar catálogo (Auto o Camioneta) o bloquear/activar al instante."
        actions={
          <div className="flex flex-wrap items-center gap-1 rounded-xl bg-black/15 p-1 backdrop-blur-sm">
            {statusTabs.map((tab) => (
              <button
                key={tab.value}
                type="button"
                onClick={() => setFilter(tab.value)}
                className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-all ${
                  filter === tab.value
                    ? 'bg-white text-[#005A2B] shadow-sm'
                    : 'text-[#D6EAE0] hover:bg-white/10 hover:text-white'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>
        }
      />

      {/* Barra de 3 catálogos de taxi (Todos, Autos, Camionetas) + buscador */}
      <div className="flex flex-col gap-3 rounded-2xl border border-[#E2EAE5] bg-white p-4 shadow-[0_1px_3px_rgba(11,93,46,0.04)] sm:flex-row sm:items-center sm:justify-between">
        <div className="flex flex-wrap items-center gap-2">
          <span className="mr-1 text-xs font-bold uppercase tracking-wider text-[#5A6F63]">
            Catálogo:
          </span>
          {catalogTabs.map((tab) => {
            const active = catalog === tab.value
            return (
              <button
                key={tab.value}
                type="button"
                onClick={() => setCatalog(tab.value)}
                className={`inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-bold transition ${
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

        <div className="relative w-full sm:w-72">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#6B7E74]" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Buscar conductor, placa o modelo..."
            className="w-full rounded-xl border border-[#DCE6E0] bg-[#F6F9F7] py-2 pl-9 pr-3 text-sm text-[#13261B] placeholder:text-[#6B7E74] focus:border-[#00783A] focus:bg-white focus:outline-none"
          />
        </div>
      </div>

      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      )}

      <DriverTable
        drivers={drivers}
        loading={loading}
        page={page}
        totalPages={totalPages}
        onPageChange={setPage}
        onRefresh={refetch}
      />
    </div>
  )
}
