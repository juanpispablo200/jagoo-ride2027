import { cn } from '@/lib/utils'

interface StatsCardProps {
  title: string
  value: number | string
  icon: React.ReactNode
  description?: string
  iconBgClassName?: string
}

export default function StatsCard({
  title,
  value,
  icon,
  description,
  iconBgClassName = 'bg-emerald-50 text-[#0B5D2E]',
}: StatsCardProps) {
  return (
    <div className="rounded-2xl border border-slate-200/90 bg-white p-5 shadow-[0_1px_2px_rgba(15,23,42,0.03)] transition-all duration-150 hover:border-slate-300 hover:shadow-[0_6px_20px_rgba(15,23,42,0.05)]">
      <div className="flex items-start justify-between gap-3">
        <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
          {title}
        </p>
        <div
          className={cn(
            'flex h-9 w-9 flex-shrink-0 items-center justify-center rounded-xl',
            iconBgClassName
          )}
        >
          {icon}
        </div>
      </div>
      <div className="mt-3 text-[28px] font-bold tracking-tight text-slate-900 tabular-nums">
        {value}
      </div>
      {description && (
        <p className="mt-1 text-xs font-medium text-slate-500">{description}</p>
      )}
    </div>
  )
}
