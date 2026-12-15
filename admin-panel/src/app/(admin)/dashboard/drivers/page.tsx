'use client'

import { useState } from 'react'
import { useDrivers, type DriverFilter } from '@/hooks/useDrivers'
import DriverTable from '@/components/drivers/DriverTable'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'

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
    <div>
      <h2 className="mb-6 text-2xl font-bold">Gestión de Conductores</h2>

      {error && (
        <div className="mb-4 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      )}

      <div className="mb-4 flex gap-2">
        {tabs.map((tab) => (
          <Button
            key={tab.value}
            variant={filter === tab.value ? 'default' : 'outline'}
            size="sm"
            onClick={() => setFilter(tab.value)}
            className={cn(filter === tab.value && 'bg-primary text-white')}
          >
            {tab.label}
          </Button>
        ))}
      </div>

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
