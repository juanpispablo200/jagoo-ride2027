import WalletSettingsForm from '@/components/settings/WalletSettingsForm'

export default function SettingsPage() {
  return (
    <div className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold tracking-tight text-[#141E17]">
          Ajustes de Billetera
        </h2>
        <p className="mt-1 text-sm text-[#5A6B60]">
          Configura las cuentas bancarias receptoras de Jagoo Ride y los límites de recargas y retiros.
        </p>
      </div>

      <WalletSettingsForm />
    </div>
  )
}
