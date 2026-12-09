import { cn } from '@/lib/utils'
import type { DriverStatus } from '@/types/database.types'

interface DriverStatusBadgeProps {
  status: DriverStatus
}

const statusConfig: Record<DriverStatus, { label: string; className: string }> = {
  pending: {
    label: 'Pendiente',
    className: 'bg-yellow-100 text-yellow-800',
  },
  approved: {
    label: 'Aprobado',
    className: 'bg-green-100 text-green-800',
  },
  blocked: {
    label: 'Bloqueado',
    className: 'bg-red-100 text-red-800',
  },
}

export default function DriverStatusBadge({ status }: DriverStatusBadgeProps) {
  const config = statusConfig[status]
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium',
        config.className
      )}
    >
      {config.label}
    </span>
  )
}
