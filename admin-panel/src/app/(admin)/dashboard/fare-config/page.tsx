import { createClient } from '@/lib/supabase/server'
import FareConfigForm from '@/components/fare-config/FareConfigForm'
import type { FareConfig } from '@/types/database.types'

export default async function FareConfigPage() {
  const supabase = await createClient()

  const { data: configs } = await supabase
    .from('fare_config')
    .select('*')

  const taxiConfig = configs?.find((c: FareConfig) => c.vehicle_type === 'taxi')
  const motoConfig = configs?.find((c: FareConfig) => c.vehicle_type === 'moto')

  return (
    <div>
      <h2 className="mb-6 text-2xl font-bold">Configuración de Tarifas</h2>

      {taxiConfig && motoConfig ? (
        <div className="grid gap-6 sm:grid-cols-2">
          <FareConfigForm vehicleType="taxi" initialConfig={taxiConfig} />
          <FareConfigForm vehicleType="moto" initialConfig={motoConfig} />
        </div>
      ) : (
        <div className="rounded-md border bg-muted/30 p-6 text-muted-foreground">
          No se encontraron configuraciones de tarifas.
        </div>
      )}
    </div>
  )
}
