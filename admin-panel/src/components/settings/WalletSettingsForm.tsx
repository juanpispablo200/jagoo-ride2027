'use client'

import { useState, useEffect, useCallback } from 'react'
import { getWalletSettings, updateWalletSettings } from '@/actions/wallet-settings'
import type { JagooBankAccount } from '@/types/database.types'
import { Plus, Trash2, Landmark, DollarSign, Save, RefreshCw } from 'lucide-react'

const EMPTY_ACCOUNT: JagooBankAccount = {
  bank: '',
  account_type: 'Corriente',
  account_number: '',
  holder_name: 'Jagoo Ride Ecuador',
  holder_id: '',
}

export default function WalletSettingsForm() {
  const [accounts, setAccounts] = useState<JagooBankAccount[]>([{ ...EMPTY_ACCOUNT }])
  const [minWithdrawal, setMinWithdrawal] = useState<string>('5.00')
  const [maxRecharge, setMaxRecharge] = useState<string>('100.00')
  const [commissionPercent, setCommissionPercent] = useState<string>('15.00')
  const [updatedAt, setUpdatedAt] = useState<string | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [isSaving, setIsSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [feedback, setFeedback] = useState<string | null>(null)

  const loadSettings = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    try {
      const res = await getWalletSettings()
      if (!res.success || !res.settings) {
        setError(res.error ?? 'No se pudieron cargar los ajustes')
        return
      }
      setAccounts(
        res.settings.bank_accounts.length > 0
          ? res.settings.bank_accounts
          : [{ ...EMPTY_ACCOUNT }]
      )
      setMinWithdrawal(Number(res.settings.min_withdrawal ?? 5).toFixed(2))
      setMaxRecharge(Number(res.settings.max_recharge ?? 100).toFixed(2))
      setCommissionPercent(Number(res.settings.commission_percent ?? 15).toFixed(2))
      setUpdatedAt(res.settings.updated_at ?? null)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar ajustes')
    } finally {
      setIsLoading(false)
    }
  }, [])

  useEffect(() => {
    loadSettings()
  }, [loadSettings])

  const handleAccountChange = (index: number, field: keyof JagooBankAccount, value: string) => {
    setAccounts((prev) =>
      prev.map((acc, i) => (i === index ? { ...acc, [field]: value } : acc))
    )
  }

  const handleAddAccount = () => {
    setAccounts((prev) => [...prev, { ...EMPTY_ACCOUNT }])
  }

  const handleRemoveAccount = (index: number) => {
    if (accounts.length <= 1) return
    setAccounts((prev) => prev.filter((_, i) => i !== index))
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setError(null)
    setFeedback(null)

    const minW = Number(minWithdrawal)
    const maxR = Number(maxRecharge)
    const commP = Number(commissionPercent)
    if (Number.isNaN(minW) || minW < 1) {
      setError('El monto mínimo de retiro debe ser al menos $1.00')
      return
    }
    if (Number.isNaN(maxR) || maxR < 5) {
      setError('El monto máximo de recarga debe ser al menos $5.00')
      return
    }
    if (Number.isNaN(commP) || commP < 0 || commP > 50) {
      setError('La comisión de plataforma debe estar entre 0% y 50%')
      return
    }
    if (accounts.some((a) => !a.bank.trim() || !a.account_number.trim())) {
      setError('Cada cuenta bancaria debe tener nombre del banco y número de cuenta')
      return
    }

    setIsSaving(true)
    try {
      const res = await updateWalletSettings({
        bank_accounts: accounts,
        min_withdrawal: minW,
        max_recharge: maxR,
        commission_percent: commP,
      })
      if (!res.success) {
        setError(res.error ?? 'Error al guardar ajustes')
        return
      }
      setFeedback('Ajustes de billetera guardados correctamente')
      await loadSettings()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al guardar ajustes')
    } finally {
      setIsSaving(false)
    }
  }

  if (isLoading) {
    return (
      <div className="rounded-2xl border border-[#E4EAE6] bg-white p-10 text-center text-sm text-[#5A6B60]">
        Cargando ajustes de billetera...
      </div>
    )
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-6">
      {error && (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      )}
      {feedback && (
        <div className="rounded-xl border border-[#B7DFCA] bg-[#E8F4ED] px-4 py-3 text-sm font-medium text-[#0B5D2E]">
          {feedback}
        </div>
      )}

      {/* Límites de Billetera */}
      <div className="rounded-2xl border border-[#E4EAE6] bg-white p-6 shadow-sm">
        <div className="mb-4 flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#FFD600]/20 text-[#0B5D2E]">
            <DollarSign className="h-5 w-5" />
          </div>
          <div>
            <h3 className="text-base font-bold text-[#141E17]">Límites de Billetera</h3>
            <p className="text-xs text-[#5A6B60]">
              Montos validados en base de datos para recargas de pasajeros y retiros de conductores.
            </p>
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-3">
          <div>
            <label className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-[#5A6B60]">
              Comisión Jagoo Ride (%)
            </label>
            <input
              type="number"
              step="0.5"
              min="0"
              max="50"
              value={commissionPercent}
              onChange={(e) => setCommissionPercent(e.target.value)}
              className="w-full rounded-xl border border-[#E4EAE6] bg-[#F8FAF9] px-3.5 py-2.5 text-sm font-semibold text-[#141E17] focus:border-[#0B5D2E] focus:bg-white focus:outline-none"
              required
            />
            <p className="mt-1 text-xs text-[#5A6B60]">Porcentaje retenido por viaje (0%–50%)</p>
          </div>

          <div>
            <label className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-[#5A6B60]">
              Monto mínimo de retiro (USD)
            </label>
            <input
              type="number"
              step="0.01"
              min="1"
              value={minWithdrawal}
              onChange={(e) => setMinWithdrawal(e.target.value)}
              className="w-full rounded-xl border border-[#E4EAE6] bg-[#F8FAF9] px-3.5 py-2.5 text-sm font-semibold text-[#141E17] focus:border-[#0B5D2E] focus:bg-white focus:outline-none"
              required
            />
            <p className="mt-1 text-xs text-[#5A6B60]">Recomendado: $5.00 USD</p>
          </div>

          <div>
            <label className="mb-1.5 block text-xs font-semibold uppercase tracking-wide text-[#5A6B60]">
              Monto máximo por recarga (USD)
            </label>
            <input
              type="number"
              step="0.01"
              min="5"
              value={maxRecharge}
              onChange={(e) => setMaxRecharge(e.target.value)}
              className="w-full rounded-xl border border-[#E4EAE6] bg-[#F8FAF9] px-3.5 py-2.5 text-sm font-semibold text-[#141E17] focus:border-[#0B5D2E] focus:bg-white focus:outline-none"
              required
            />
            <p className="mt-1 text-xs text-[#5A6B60]">Recomendado: $100.00 USD</p>
          </div>
        </div>
      </div>

      {/* Cuentas bancarias de Jagoo Ride */}
      <div className="rounded-2xl border border-[#E4EAE6] bg-white p-6 shadow-sm">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-[#0B5D2E]/10 text-[#0B5D2E]">
              <Landmark className="h-5 w-5" />
            </div>
            <div>
              <h3 className="text-base font-bold text-[#141E17]">
                Cuentas Bancarias de Jagoo Ride
              </h3>
              <p className="text-xs text-[#5A6B60]">
                Se muestran al pasajero al momento de realizar una transferencia o depósito de recarga.
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={handleAddAccount}
            className="inline-flex items-center gap-1.5 rounded-xl border border-[#0B5D2E]/30 bg-[#E8F4ED] px-3.5 py-2 text-xs font-bold text-[#0B5D2E] transition-colors hover:bg-[#d7ecdf]"
          >
            <Plus className="h-4 w-4" />
            Agregar cuenta
          </button>
        </div>

        <div className="space-y-4">
          {accounts.map((acc, idx) => (
            <div
              key={idx}
              className="rounded-xl border border-[#E4EAE6] bg-[#F8FAF9] p-4"
            >
              <div className="mb-3 flex items-center justify-between">
                <span className="inline-flex items-center gap-1.5 rounded-full bg-[#FFD600]/30 px-2.5 py-0.5 text-xs font-bold text-[#141E17]">
                  Cuenta #{idx + 1}
                </span>
                {accounts.length > 1 && (
                  <button
                    type="button"
                    onClick={() => handleRemoveAccount(idx)}
                    className="inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-semibold text-[#B3261E] hover:bg-red-50"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                    Eliminar
                  </button>
                )}
              </div>

              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                <div>
                  <label className="mb-1 block text-xs font-medium text-[#5A6B60]">
                    Banco *
                  </label>
                  <input
                    type="text"
                    placeholder="Ej. Banco Pichincha"
                    value={acc.bank}
                    onChange={(e) => handleAccountChange(idx, 'bank', e.target.value)}
                    className="w-full rounded-xl border border-[#E4EAE6] bg-white px-3 py-2 text-sm text-[#141E17] focus:border-[#0B5D2E] focus:outline-none"
                    required
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-medium text-[#5A6B60]">
                    Tipo de cuenta *
                  </label>
                  <select
                    value={acc.account_type}
                    onChange={(e) => handleAccountChange(idx, 'account_type', e.target.value)}
                    className="w-full rounded-xl border border-[#E4EAE6] bg-white px-3 py-2 text-sm text-[#141E17] focus:border-[#0B5D2E] focus:outline-none"
                  >
                    <option value="Corriente">Corriente</option>
                    <option value="Ahorros">Ahorros</option>
                  </select>
                </div>

                <div>
                  <label className="mb-1 block text-xs font-medium text-[#5A6B60]">
                    Número de cuenta *
                  </label>
                  <input
                    type="text"
                    placeholder="Ej. 2100458921"
                    value={acc.account_number}
                    onChange={(e) => handleAccountChange(idx, 'account_number', e.target.value)}
                    className="w-full rounded-xl border border-[#E4EAE6] bg-white px-3 py-2 font-mono text-sm text-[#141E17] focus:border-[#0B5D2E] focus:outline-none"
                    required
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-medium text-[#5A6B60]">
                    Titular de la cuenta
                  </label>
                  <input
                    type="text"
                    placeholder="Ej. Jagoo Ride S.A.S."
                    value={acc.holder_name}
                    onChange={(e) => handleAccountChange(idx, 'holder_name', e.target.value)}
                    className="w-full rounded-xl border border-[#E4EAE6] bg-white px-3 py-2 text-sm text-[#141E17] focus:border-[#0B5D2E] focus:outline-none"
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-medium text-[#5A6B60]">
                    RUC / Cédula del titular
                  </label>
                  <input
                    type="text"
                    placeholder="Ej. 1191785420001"
                    value={acc.holder_id}
                    onChange={(e) => handleAccountChange(idx, 'holder_id', e.target.value)}
                    className="w-full rounded-xl border border-[#E4EAE6] bg-white px-3 py-2 font-mono text-sm text-[#141E17] focus:border-[#0B5D2E] focus:outline-none"
                  />
                </div>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Footer de guardado */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#E4EAE6] bg-white px-6 py-4 shadow-sm">
        <div className="text-xs text-[#5A6B60]">
          {updatedAt
            ? `Última actualización: ${new Date(updatedAt).toLocaleString('es-EC', {
                day: '2-digit',
                month: 'short',
                year: 'numeric',
                hour: '2-digit',
                minute: '2-digit',
              })}`
            : 'Sin cambios recientes'}
        </div>

        <div className="flex items-center gap-2.5">
          <button
            type="button"
            onClick={loadSettings}
            disabled={isSaving}
            className="inline-flex items-center gap-1.5 rounded-xl border border-[#E4EAE6] bg-white px-4 py-2.5 text-xs font-semibold text-[#141E17] hover:bg-[#F8FAF9] disabled:opacity-50"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            Recargar
          </button>

          <button
            type="submit"
            disabled={isSaving}
            className="inline-flex items-center gap-2 rounded-xl bg-[#0B5D2E] px-5 py-2.5 text-sm font-bold text-white shadow-sm transition-colors hover:bg-[#094a24] disabled:opacity-50"
          >
            <Save className="h-4 w-4 text-[#FFD600]" />
            {isSaving ? 'Guardando...' : 'Guardar ajustes'}
          </button>
        </div>
      </div>
    </form>
  )
}
