'use client'

import { useState } from 'react'
import { updateFareConfig } from '@/actions/fare-config'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import type { FareConfig } from '@/types/database.types'

interface FareConfigFormProps {
  vehicleType: 'taxi' | 'moto'
  initialConfig: FareConfig
}

export default function FareConfigForm({ vehicleType, initialConfig }: FareConfigFormProps) {
  const [baseFare, setBaseFare] = useState(String(initialConfig.base_fare))
  const [perKm, setPerKm] = useState(String(initialConfig.per_km))
  const [perMinute, setPerMinute] = useState(String(initialConfig.per_minute))
  const [minimumFare, setMinimumFare] = useState(String(initialConfig.minimum_fare))

  const [loading, setLoading] = useState(false)
  const [success, setSuccess] = useState(false)
  const [error, setError] = useState<string | null>(null)

  function validatePositive(value: string): boolean {
    const num = parseFloat(value)
    return !isNaN(num) && num > 0
  }

  async function handleSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError(null)
    setSuccess(false)

    if (
      !validatePositive(baseFare) ||
      !validatePositive(perKm) ||
      !validatePositive(perMinute) ||
      !validatePositive(minimumFare)
    ) {
      setError('Todos los campos deben ser números positivos.')
      return
    }

    setLoading(true)

    const result = await updateFareConfig(vehicleType, {
      base_fare: parseFloat(baseFare),
      per_km: parseFloat(perKm),
      per_minute: parseFloat(perMinute),
      minimum_fare: parseFloat(minimumFare),
    })

    setLoading(false)

    if (result.error) {
      setError(result.error)
    } else {
      setSuccess(true)
    }
  }

  const title = vehicleType === 'taxi' ? 'Taxi' : 'Moto'

  return (
    <Card>
      <CardHeader>
        <CardTitle>{title}</CardTitle>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="space-y-2">
            <Label htmlFor={`${vehicleType}-base-fare`}>Tarifa base (USD)</Label>
            <Input
              id={`${vehicleType}-base-fare`}
              type="number"
              step="0.01"
              min="0.01"
              value={baseFare}
              onChange={(e) => { setBaseFare(e.target.value); setSuccess(false) }}
              required
            />
          </div>

          <div className="space-y-2">
            <Label htmlFor={`${vehicleType}-per-km`}>Por kilómetro (USD/km)</Label>
            <Input
              id={`${vehicleType}-per-km`}
              type="number"
              step="0.01"
              min="0.01"
              value={perKm}
              onChange={(e) => { setPerKm(e.target.value); setSuccess(false) }}
              required
            />
          </div>

          <div className="space-y-2">
            <Label htmlFor={`${vehicleType}-per-minute`}>Por minuto (USD/min)</Label>
            <Input
              id={`${vehicleType}-per-minute`}
              type="number"
              step="0.01"
              min="0.01"
              value={perMinute}
              onChange={(e) => { setPerMinute(e.target.value); setSuccess(false) }}
              required
            />
          </div>

          <div className="space-y-2">
            <Label htmlFor={`${vehicleType}-minimum-fare`}>Tarifa mínima (USD)</Label>
            <Input
              id={`${vehicleType}-minimum-fare`}
              type="number"
              step="0.01"
              min="0.01"
              value={minimumFare}
              onChange={(e) => { setMinimumFare(e.target.value); setSuccess(false) }}
              required
            />
          </div>

          {error && (
            <div className="rounded-md bg-red-50 border border-red-200 p-3 text-sm text-red-700">
              {error}
            </div>
          )}

          {success && (
            <div className="rounded-md bg-green-50 border border-green-200 p-3 text-sm text-green-700">
              ✓ Cambios guardados
            </div>
          )}

          <Button type="submit" className="w-full" disabled={loading}>
            {loading ? 'Guardando...' : 'Guardar cambios'}
          </Button>
        </form>
      </CardContent>
    </Card>
  )
}
