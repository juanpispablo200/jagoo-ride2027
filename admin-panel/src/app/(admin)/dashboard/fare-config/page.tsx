import { createClient } from '@/lib/supabase/server'
import FareConfigForm from '@/components/fare-config/FareConfigForm'
import PageHero from '@/components/layout/PageHero'
import type { FareConfig } from '@/types/database.types'

export default async function FareConfigPage() {
  const supabase = await createClient()

  const { data: configs } = await supabase
    .from('fare_config')
    .select('*')

  const taxiConfig = configs?.find((c: FareConfig) => c.vehicle_type === 'taxi')
  const motoConfig = configs?.find((c: FareConfig) => c.vehicle_type === 'moto')

  return (
    <div className="space-y-6">
      <PageHero
        badge="Motor de Precios"
        title="Configuración de Tarifas"
        description="Define tarifa base, costo por kilómetro, minuto, tarifa mínima y multiplicador nocturno para Taxi y Moto."
      />

      {taxiConfig && motoConfig ? (
        <div className="grid gap-6 lg:grid-cols-2">
          <FareConfigForm vehicleType="taxi" initialConfig={taxiConfig} />
          <FareConfigForm vehicleType="moto" initialConfig={motoConfig} />
        </div>
      ) : (
        <div className="rounded-2xl border border-[#E2EAE5] bg-white p-8 text-center text-sm text-[#5A6B60]">
          No se encontraron configuraciones de tarifas activas en Supabase.
        </div>
      )}
    </div>
  )
}
