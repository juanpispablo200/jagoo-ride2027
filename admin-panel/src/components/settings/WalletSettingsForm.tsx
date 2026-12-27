'use client'

import { useState, useEffect, useCallback } from 'react'
import { getWalletSettings, updateWalletSettings } from '@/actions/wallet-settings'
import type { JagooBankAccount } from '@/types/database.types'
import {
  Plus,
  Trash2,
  Landmark,
  Percent,
  Save,
  RefreshCw,
  ShieldCheck,
  CheckCircle2,
  AlertCircle,
  CreditCard,
} from 'lucide-react'

const EMPTY_ACCOUNT: JagooBankAccount = {
  bank: '',
  account_type: 'Corriente',
  account_number: '',
  holder_name: 'Tena Se Mueve',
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
      setFeedback('Ajustes de billetera guardados y aplicados en tiempo real.')
      await loadSettings()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al guardar ajustes')
    } finally {
      setIsSaving(false)
    }
  }

  const previewCommission = Math.min(50, Math.max(0, Number(commissionPercent) || 0))
  const sampleFare = 5.0
  const sampleJagoo = (sampleFare * previewCommission) / 100
  const sampleDriver = sampleFare - sampleJagoo

  if (isLoading) {
    return (
      <div className="space-y-5">
        <div className="h-32 w-full animate-pulse rounded-2xl bg-[#0B5D2E]/15" />
        <div className="grid gap-5 lg:grid-cols-12">
          <div className="h-80 animate-pulse rounded-2xl bg-white lg:col-span-5" />
          <div className="h-80 animate-pulse rounded-2xl bg-white lg:col-span-7" />
        </div>
      </div>
    )
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-6">
      {/* Banner Ejecutivo Superior */}
      <div className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-[#0A532A] via-[#0B5D2E] to-[#0E6E37] p-6 text-white shadow-[0_8px_28px_rgba(11,93,46,0.18)]">
        <div className="pointer-events-none absolute -right-12 -top-12 h-44 w-44 rounded-full bg-[#FFD026]/15 blur-2xl" />
        <div className="relative flex flex-col gap-5 lg:flex-row lg:items-center lg:justify-between">
          <div>
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#FFD026]/20 px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-[#FFD026] ring-1 ring-[#FFD026]/30">
              Tesorería y Reglas de Operación
            </span>
            <h2 className="mt-2.5 text-2xl font-bold tracking-tight text-white">
              Ajustes de Billetera
            </h2>
            <p className="mt-1 max-w-xl text-sm text-[#D6EAE0]">
              Define la comisión por viaje, límites de recargas/retiros y las cuentas bancarias visibles para tus pasajeros.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            <button
              type="button"
              onClick={loadSettings}
              disabled={isSaving}
              className="inline-flex items-center gap-1.5 rounded-xl bg-white/10 px-3.5 py-2.5 text-xs font-semibold text-white ring-1 ring-white/20 transition-colors hover:bg-white/20 disabled:opacity-50"
            >
              <RefreshCw className="h-3.5 w-3.5" />
              Recargar
            </button>
            <button
              type="submit"
              disabled={isSaving}
              className="inline-flex items-center gap-2 rounded-xl bg-[#FFD026] px-5 py-2.5 text-xs font-extrabold text-[#07361B] shadow-md transition-all hover:bg-[#f5c416] disabled:opacity-50"
            >
              <Save className="h-4 w-4" />
              {isSaving ? 'Guardando...' : 'Guardar ajustes'}
            </button>
          </div>
        </div>
      </div>

      {error && (
        <div className="flex items-center gap-2.5 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-700">
          <AlertCircle className="h-4 w-4 flex-shrink-0" />
          <span>{error}</span>
        </div>
      )}
      {feedback && (
        <div className="flex items-center gap-2.5 rounded-xl border border-[#B7DFCA] bg-[#E8F4ED] px-4 py-3 text-sm font-semibold text-[#0B5D2E]">
          <CheckCircle2 className="h-4 w-4 flex-shrink-0" />
          <span>{feedback}</span>
        </div>
      )}

      {/* Layout Ejecutivo de 2 Columnas */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        {/* Columna Izquierda: Comisión y Límites */}
        <div className="space-y-6 lg:col-span-5">
          <div className="rounded-2xl border border-[#E2EAE5] bg-white p-6 shadow-[0_1px_3px_rgba(11,93,46,0.04)]">
            <div className="mb-5 flex items-center gap-3 border-b border-[#EDF2EF] pb-4">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#FFF8D6] text-[#0B5D2E] ring-1 ring-[#FFD026]/40">
                <Percent className="h-5 w-5" />
              </div>
              <div>
                <h3 className="text-base font-bold text-[#101C15]">
                  Comisión y Límites Financieros
                </h3>
                <p className="text-xs text-[#5A6B60]">
                  Validados automáticamente en las funciones RPC de Supabase.
                </p>
              </div>
            </div>

            <div className="space-y-4">
              <div>
                <label className="mb-1.5 block text-[11.5px] font-bold uppercase tracking-wider text-[#5A6B60]">
                  Comisión Tena Se Mueve
                </label>
                <div className="relative">
                  <input
                    type="number"
                    step="0.5"
                    min="0"
                    max="50"
                    value={commissionPercent}
                    onChange={(e) => setCommissionPercent(e.target.value)}
                    className="w-full rounded-xl border border-[#DCE5DF] bg-[#F8FAF9] py-2.5 pl-4 pr-12 text-base font-bold text-[#101C15] tabular-nums transition-colors focus:border-[#0B5D2E] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]/15"
                    required
                  />
                  <span className="pointer-events-none absolute right-3.5 top-1/2 -translate-y-1/2 rounded-md bg-[#E9F5EE] px-2 py-0.5 text-xs font-bold text-[#0B5D2E]">
                    %
                  </span>
                </div>
                <p className="mt-1 text-xs text-[#6B7C72]">
                  Porcentaje retenido por cada viaje completado (0% – 50%).
                </p>
              </div>

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-[11.5px] font-bold uppercase tracking-wider text-[#5A6B60]">
                    Retiro Mínimo
                  </label>
                  <div className="relative">
                    <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-sm font-bold text-[#5A6B60]">
                      $
                    </span>
                    <input
                      type="number"
                      step="0.01"
                      min="1"
                      value={minWithdrawal}
                      onChange={(e) => setMinWithdrawal(e.target.value)}
                      className="w-full rounded-xl border border-[#DCE5DF] bg-[#F8FAF9] py-2.5 pl-8 pr-12 text-sm font-bold text-[#101C15] tabular-nums transition-colors focus:border-[#0B5D2E] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]/15"
                      required
                    />
                    <span className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-[11px] font-semibold text-[#7A8A82]">
                      USD
                    </span>
                  </div>
                </div>

                <div>
                  <label className="mb-1.5 block text-[11.5px] font-bold uppercase tracking-wider text-[#5A6B60]">
                    Recarga Máxima
                  </label>
                  <div className="relative">
                    <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-sm font-bold text-[#5A6B60]">
                      $
                    </span>
                    <input
                      type="number"
                      step="0.01"
                      min="5"
                      value={maxRecharge}
                      onChange={(e) => setMaxRecharge(e.target.value)}
                      className="w-full rounded-xl border border-[#DCE5DF] bg-[#F8FAF9] py-2.5 pl-8 pr-12 text-sm font-bold text-[#101C15] tabular-nums transition-colors focus:border-[#0B5D2E] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]/15"
                      required
                    />
                    <span className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-[11px] font-semibold text-[#7A8A82]">
                      USD
                    </span>
                  </div>
                </div>
              </div>
            </div>

            {/* Simulador en vivo de reparto por viaje */}
            <div className="mt-5 rounded-xl border border-[#D4E6DC] bg-[#F3F9F6] p-4">
              <div className="flex items-center justify-between text-xs font-bold text-[#0B5D2E]">
                <span>Simulador en vivo · Viaje de $5.00</span>
                <ShieldCheck className="h-4 w-4" />
              </div>
              <div className="mt-3 grid grid-cols-2 gap-3">
                <div className="rounded-lg bg-white p-2.5 ring-1 ring-[#E2EAE5]">
                  <span className="block text-[10.5px] font-semibold uppercase text-[#5A6B60]">
                    Comisión Tena Se Mueve ({previewCommission.toFixed(1)}%)
                  </span>
                  <span className="mt-0.5 block text-lg font-extrabold text-[#0B5D2E] tabular-nums">
                    ${sampleJagoo.toFixed(2)}
                  </span>
                </div>
                <div className="rounded-lg bg-white p-2.5 ring-1 ring-[#E2EAE5]">
                  <span className="block text-[10.5px] font-semibold uppercase text-[#5A6B60]">
                    Neto Conductor
                  </span>
                  <span className="mt-0.5 block text-lg font-extrabold text-[#101C15] tabular-nums">
                    ${sampleDriver.toFixed(2)}
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Columna Derecha: Cuentas Bancarias de Jagoo Ride */}
        <div className="lg:col-span-7">
          <div className="rounded-2xl border border-[#E2EAE5] bg-white p-6 shadow-[0_1px_3px_rgba(11,93,46,0.04)]">
            <div className="mb-5 flex flex-wrap items-center justify-between gap-3 border-b border-[#EDF2EF] pb-4">
              <div className="flex items-center gap-3">
                <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#E9F5EE] text-[#0B5D2E]">
                  <Landmark className="h-5 w-5" />
                </div>
                <div>
                  <h3 className="text-base font-bold text-[#101C15]">
                    Cuentas Bancarias Receptoras
                  </h3>
                  <p className="text-xs text-[#5A6B60]">
                    Visibles al pasajero al transferir o depositar saldo a su billetera.
                  </p>
                </div>
              </div>

              <button
                type="button"
                onClick={handleAddAccount}
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#0B5D2E] px-3.5 py-2 text-xs font-bold text-white shadow-xs transition-colors hover:bg-[#094a24]"
              >
                <Plus className="h-3.5 w-3.5 text-[#FFD026]" />
                Agregar cuenta
              </button>
            </div>

            <div className="space-y-5">
              {accounts.map((acc, idx) => (
                <div
                  key={idx}
                  className="overflow-hidden rounded-2xl border border-[#DCE5DF] bg-[#F9FBFA]"
                >
                  {/* Mini vista previa estilo tarjeta bancaria */}
                  <div className="flex items-center justify-between bg-gradient-to-r from-[#0B5D2E] to-[#12733C] px-4 py-3 text-white">
                    <div className="flex items-center gap-2.5">
                      <CreditCard className="h-4 w-4 text-[#FFD026]" />
                      <span className="text-xs font-bold tracking-wide">
                        {acc.bank.trim() || `Cuenta bancaria #${idx + 1}`}
                      </span>
                      <span className="rounded-full bg-white/15 px-2 py-0.5 text-[10px] font-semibold text-[#E8F4ED]">
                        {acc.account_type || 'Corriente'}
                      </span>
                    </div>
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-xs font-bold text-[#FFD026]">
                        {acc.account_number.trim() || '••••••••••'}
                      </span>
                      {accounts.length > 1 && (
                        <button
                          type="button"
                          onClick={() => handleRemoveAccount(idx)}
                          className="rounded-lg bg-white/10 p-1.5 text-white/90 transition-colors hover:bg-red-500/80 hover:text-white"
                          title="Eliminar cuenta"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      )}
                    </div>
                  </div>

                  {/* Campos de edición */}
                  <div className="grid gap-3.5 p-4 sm:grid-cols-2">
                    <div>
                      <label className="mb-1 block text-[11px] font-bold uppercase tracking-wider text-[#5A6B60]">
                        Banco *
                      </label>
                      <input
                        type="text"
                        placeholder="Ej. Banco Pichincha"
                        value={acc.bank}
                        onChange={(e) => handleAccountChange(idx, 'bank', e.target.value)}
                        className="w-full rounded-xl border border-[#DCE5DF] bg-white px-3.5 py-2 text-sm font-medium text-[#101C15] focus:border-[#0B5D2E] focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]/15"
                        required
                      />
                    </div>

                    <div>
                      <label className="mb-1 block text-[11px] font-bold uppercase tracking-wider text-[#5A6B60]">
                        Tipo de cuenta *
                      </label>
                      <select
                        value={acc.account_type}
                        onChange={(e) => handleAccountChange(idx, 'account_type', e.target.value)}
                        className="w-full rounded-xl border border-[#DCE5DF] bg-white px-3.5 py-2 text-sm font-medium text-[#101C15] focus:border-[#0B5D2E] focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]/15"
                      >
                        <option value="Corriente">Corriente</option>
                        <option value="Ahorros">Ahorros</option>
                      </select>
                    </div>

                    <div>
                      <label className="mb-1 block text-[11px] font-bold uppercase tracking-wider text-[#5A6B60]">
                        Número de cuenta *
                      </label>
                      <input
                        type="text"
                        placeholder="Ej. 2100458921"
                        value={acc.account_number}
                        onChange={(e) => handleAccountChange(idx, 'account_number', e.target.value)}
                        className="w-full rounded-xl border border-[#DCE5DF] bg-white px-3.5 py-2 font-mono text-sm font-semibold text-[#101C15] focus:border-[#0B5D2E] focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]/15"
                        required
                      />
                    </div>

                    <div>
                      <label className="mb-1 block text-[11px] font-bold uppercase tracking-wider text-[#5A6B60]">
                        RUC / Cédula del titular
                      </label>
                      <input
                        type="text"
                        placeholder="Ej. 1191785420001"
                        value={acc.holder_id}
                        onChange={(e) => handleAccountChange(idx, 'holder_id', e.target.value)}
                        className="w-full rounded-xl border border-[#DCE5DF] bg-white px-3.5 py-2 font-mono text-sm text-[#101C15] focus:border-[#0B5D2E] focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]/15"
                      />
                    </div>

                    <div className="sm:col-span-2">
                      <label className="mb-1 block text-[11px] font-bold uppercase tracking-wider text-[#5A6B60]">
                        Titular de la cuenta
                      </label>
                      <input
                        type="text"
                        placeholder="Ej. Tena Se Mueve"
                        value={acc.holder_name}
                        onChange={(e) => handleAccountChange(idx, 'holder_name', e.target.value)}
                        className="w-full rounded-xl border border-[#DCE5DF] bg-white px-3.5 py-2 text-sm font-medium text-[#101C15] focus:border-[#0B5D2E] focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]/15"
                      />
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>

      {/* Barra inferior de confirmación */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#E2EAE5] bg-white px-6 py-4 shadow-[0_1px_3px_rgba(11,93,46,0.04)]">
        <div className="text-xs font-medium text-[#5A6B60]">
          {updatedAt
            ? `Última actualización registrada: ${new Date(updatedAt).toLocaleString('es-EC', {
                day: '2-digit',
                month: 'short',
                year: 'numeric',
                hour: '2-digit',
                minute: '2-digit',
              })}`
            : 'Sin cambios recientes'}
        </div>

        <button
          type="submit"
          disabled={isSaving}
          className="inline-flex items-center gap-2 rounded-xl bg-[#0B5D2E] px-5 py-2.5 text-sm font-bold text-white shadow-sm transition-colors hover:bg-[#094a24] disabled:opacity-50"
        >
          <Save className="h-4 w-4 text-[#FFD026]" />
          {isSaving ? 'Guardando...' : 'Guardar ajustes'}
        </button>
      </div>
    </form>
  )
}
