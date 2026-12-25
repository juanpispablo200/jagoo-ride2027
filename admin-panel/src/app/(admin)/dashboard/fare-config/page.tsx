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

  return (
    <div className="space-y-6">
      <PageHero
        badge="Motor de Precios · GAD Tena"
        title="Configuración de Tarifas de Taxi"
        description="Define tarifa base, costo por kilómetro, minuto, tarifa mínima y multiplicador nocturno para el servicio oficial de Taxi."
      />

      {taxiConfig ? (
        <div className="max-w-2xl">
          <FareConfigForm vehicleType="taxi" initialConfig={taxiConfig} />
        </div>
      ) : (
        <div className="rounded-2xl border border-[#EAEAEA] bg-white p-8 text-center text-sm text-[#7A7A7A]">
          No se encontró la configuración de tarifas de Taxi en Supabase.
        </div>
      )}
    </div>
  )
}
