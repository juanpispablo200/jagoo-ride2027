'use client'

import { useState } from 'react'
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogFooter,
  DialogClose,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { approveDriver, blockDriver } from '@/actions/drivers'

interface ApproveBlockDialogProps {
  driverId: string
  driverName: string
  action: 'approve' | 'block'
  open: boolean
  onOpenChange: (open: boolean) => void
  onSuccess: () => void
}

export default function ApproveBlockDialog({
  driverId,
  driverName,
  action,
  open,
  onOpenChange,
  onSuccess,
}: ApproveBlockDialogProps) {
  const [note, setNote] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const isBlock = action === 'block'
  const title = isBlock ? 'Bloquear conductor' : 'Aprobar conductor'

  async function handleConfirm() {
    if (isBlock && !note.trim()) {
      setError('Debes indicar una razón para bloquear al conductor.')
      return
    }

    setLoading(true)
    setError(null)

    const result = isBlock
      ? await blockDriver(driverId, note.trim() || undefined)
      : await approveDriver(driverId, note.trim() || undefined)

    setLoading(false)

    if (result.error) {
      setError(result.error)
    } else {
      setNote('')
      onOpenChange(false)
      onSuccess()
    }
  }

  function handleOpenChange(value: boolean) {
    if (!loading) {
      setNote('')
      setError(null)
      onOpenChange(value)
    }
  }

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
        </DialogHeader>

        <div className="space-y-4 py-2">
          <p className="text-sm text-muted-foreground">
            Conductor: <span className="font-medium text-foreground">{driverName}</span>
          </p>

          <div className="space-y-2">
            <Label htmlFor="note">
              {isBlock ? 'Razón del bloqueo (requerido)' : 'Nota (opcional)'}
            </Label>
            <Textarea
              id="note"
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder={isBlock ? 'Indica el motivo del bloqueo...' : 'Nota opcional...'}
              rows={3}
            />
          </div>

          {error && (
            <div className="rounded-md bg-red-50 border border-red-200 p-3 text-sm text-red-700">
              {error}
            </div>
          )}
        </div>

        <DialogFooter className="gap-2">
          <DialogClose asChild>
            <Button variant="outline" disabled={loading}>
              Cancelar
            </Button>
          </DialogClose>
          <Button
            onClick={handleConfirm}
            disabled={loading}
            className={isBlock ? 'bg-red-600 hover:bg-red-700 text-white' : 'bg-green-600 hover:bg-green-700 text-white'}
          >
            {loading ? 'Procesando...' : isBlock ? 'Bloquear' : 'Aprobar'}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
