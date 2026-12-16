'use client'

import { useState } from 'react'
import { useDrivers, type DriverFilter } from '@/hooks/useDrivers'
import DriverTable from '@/components/drivers/DriverTable'
import PageHero from '@/components/layout/PageHero'

const tabs: { label: string; value: DriverFilter }[] = [
  { label: 'Todos', value: 'all' },
  { label: 'Pendientes', value: 'pending' },
  { label: 'Aprobados', value: 'approved' },
  { label: 'Bloqueados', value: 'blocked' },
]

export default function DriversPage() {
  const [filter, setFilter] = useState<DriverFilter>('all')
  const { drivers, loading, error, page, setPage, totalPages } = useDrivers(filter)

  return (
    <div className="space-y-6">
      <PageHero
        badge="Flota Activa"
        title="Gestión de Conductores"
        description="Verifica documentación, aprueba nuevos socios de Taxi y Moto, y controla el estado de la flota."
        actions={
          <div className="flex items-center gap-1 rounded-xl bg-black/20 p-1 backdrop-blur-sm">
            {tabs.map((tab) => (
              <button
                key={tab.value}
                type="button"
                onClick={() => setFilter(tab.value)}
                className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-all ${
                  filter === tab.value
                    ? 'bg-[#FFD026] text-[#07361B] shadow-sm'
                    : 'text-[#D6EAE0] hover:bg-white/10 hover:text-white'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>
        }
      />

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
      />
    </div>
  )
}
