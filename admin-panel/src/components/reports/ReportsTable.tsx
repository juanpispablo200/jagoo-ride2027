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
      <div className="rounded-md border bg-white p-8 text-center text-muted-foreground">
        No hay reportes con los filtros seleccionados.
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
                <TableRow key={report.id}>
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
                  <TableCell>
                    <button
                      onClick={() => setEditingReport(report)}
                      className="rounded px-2 py-1 text-xs font-medium text-[#0B5D2E] hover:bg-[#EDF6F1]"
                    >
                      Editar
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
