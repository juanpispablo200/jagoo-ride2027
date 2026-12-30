'use client'

import { useState } from 'react'
import { Report } from '@/types/database.types'
import { updateReportStatus } from '@/actions/reports'
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'

interface ReportsTableProps {
  reports: Report[]
  onRefresh: () => void
}

const STATUS_CONFIG: Record<string, { label: string; color: string }> = {
  open: { label: 'Abierto', color: 'bg-red-100 text-red-700' },
  in_review: { label: 'En revisión', color: 'bg-yellow-100 text-yellow-700' },
  resolved: { label: 'Resuelto', color: 'bg-green-100 text-green-700' },
  dismissed: { label: 'Descartado', color: 'bg-gray-100 text-gray-600' },
}

function truncate(text: string, maxLen: number): string {
  return text.length > maxLen ? text.substring(0, maxLen) + '…' : text
}

interface EditModalProps {
  report: Report
  onClose: () => void
  onSaved: () => void
}

function EditModal({ report, onClose, onSaved }: EditModalProps) {
  const [status, setStatus] = useState(report.status)
  const [notes, setNotes] = useState(report.admin_notes ?? '')
  const [isSaving, setIsSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const handleSave = async () => {
    setIsSaving(true)
    setError(null)
    try {
      const result = await updateReportStatus(report.id, status, notes)
      if (result.success) {
        onSaved()
      } else {
        setError(result.error ?? 'Error al guardar')
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al guardar')
    } finally {
      setIsSaving(false)
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40">
      <div className="w-full max-w-md rounded-xl bg-white p-6 shadow-xl">
        <h3 className="mb-4 text-lg font-bold">Actualizar reporte</h3>

        <p className="mb-4 text-sm text-gray-600">{report.description}</p>

        <div className="mb-4">
          <label className="mb-1 block text-sm font-medium">Estado</label>
          <select
            value={status}
            onChange={(e) => setStatus(e.target.value as 'open' | 'in_review' | 'resolved' | 'dismissed')}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]"
          >
            <option value="open">Abierto</option>
            <option value="in_review">En revisión</option>
            <option value="resolved">Resuelto</option>
            <option value="dismissed">Descartado</option>
          </select>
        </div>

        <div className="mb-4">
          <label className="mb-1 block text-sm font-medium">Notas del admin</label>
          <textarea
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            rows={3}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-[#0B5D2E]"
            placeholder="Agrega notas de revisión..."
          />
        </div>

        {error && <p className="mb-3 text-sm text-red-600">{error}</p>}

        <div className="flex justify-end gap-2">
          <button
            onClick={onClose}
            className="rounded-md px-4 py-2 text-sm text-gray-600 hover:bg-gray-100"
          >
            Cancelar
          </button>
          <button
            onClick={handleSave}
            disabled={isSaving}
            className="rounded-md bg-[#0B5D2E] px-4 py-2 text-sm font-medium text-white hover:bg-[#094A24] disabled:opacity-50"
          >
            {isSaving ? 'Guardando...' : 'Guardar'}
          </button>
        </div>
      </div>
    </div>
  )
}

export default function ReportsTable({ reports, onRefresh }: ReportsTableProps) {
  const [editingReport, setEditingReport] = useState<Report | null>(null)

  if (reports.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-[#D3E0D8] bg-[#F8FBF9] px-6 py-12 text-center">
        <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-[#E9F5EE] text-[#0B5D2E]">
          <svg className="h-6 w-6" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth={2}>
            <path strokeLinecap="round" strokeLinejoin="round" d="M9 12l2 2 4-4m5.618-4.016A11.955 11.955 0 0112 2.944a11.955 11.955 0 01-8.618 3.04A12.02 12.02 0 003 9c0 5.591 3.824 10.29 9 11.622 5.176-1.332 9-6.03 9-11.622 0-1.042-.133-2.052-.382-3.016z" />
          </svg>
        </div>
        <h4 className="mt-3 text-sm font-bold text-[#101C15]">
          Todo en orden · Sin incidentes pendientes
        </h4>
        <p className="mt-1 max-w-sm text-xs text-[#5A6B60]">
          No existen reportes registrados para el filtro seleccionado. Cuando un pasajero o conductor envíe una incidencia, aparecerá aquí lista para revisión.
        </p>
      </div>
    )
  }

  return (
    <>
      {editingReport && (
        <EditModal
          report={editingReport}
          onClose={() => setEditingReport(null)}
          onSaved={() => { setEditingReport(null); onRefresh() }}
        />
      )}

      <div className="rounded-md border bg-white">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Reportado por</TableHead>
              <TableHead>Tipo</TableHead>
              <TableHead>Descripción</TableHead>
              <TableHead>Estado</TableHead>
              <TableHead>Fecha</TableHead>
              <TableHead>Acciones</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {reports.map((report) => {
              const statusConfig = STATUS_CONFIG[report.status] ?? { label: report.status, color: 'bg-gray-100' }
              const reporter = (report as unknown as { profiles?: { full_name: string } }).profiles

              const dateFormatted = new Date(report.created_at).toLocaleDateString('es-EC', {
                day: '2-digit',
                month: 'short',
                year: 'numeric',
              })

              return (
                <TableRow
                  key={report.id}
                  onClick={() => setEditingReport(report)}
                  className="cursor-pointer transition-colors hover:bg-[#F5FAF7]"
                >
                  <TableCell className="font-medium">{reporter?.full_name ?? '—'}</TableCell>
                  <TableCell>{report.type}</TableCell>
                  <TableCell className="max-w-xs text-sm text-muted-foreground">
                    {truncate(report.description, 60)}
                  </TableCell>
                  <TableCell>
                    <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${statusConfig.color}`}>
                      {statusConfig.label}
                    </span>
                  </TableCell>
                  <TableCell className="text-sm text-muted-foreground">{dateFormatted}</TableCell>
                  <TableCell onClick={(e) => e.stopPropagation()}>
                    <button
                      type="button"
                      onClick={() => setEditingReport(report)}
                      className="rounded-lg bg-[#E9F5EE] px-3 py-1.5 text-xs font-bold text-[#005A2B] hover:bg-[#D7ECE0]"
                    >
                      Revisar
                    </button>
                  </TableCell>
                </TableRow>
              )
            })}
          </TableBody>
        </Table>
      </div>
    </>
  )
}
