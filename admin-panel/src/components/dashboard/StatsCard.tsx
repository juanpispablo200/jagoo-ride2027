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
  iconBgClassName = 'bg-[#E9F5EE] text-[#0B5D2E]',
}: StatsCardProps) {
  return (
    <div className="group relative overflow-hidden rounded-2xl border border-[#E2EAE5] bg-white p-5 shadow-[0_1px_3px_rgba(11,93,46,0.04)] transition-all duration-200 hover:-translate-y-0.5 hover:border-[#C7DDD0] hover:shadow-[0_10px_24px_rgba(11,93,46,0.08)]">
      <span className="absolute inset-x-0 top-0 h-[3px] bg-gradient-to-r from-[#0B5D2E] via-[#137A40] to-[#FFD026] opacity-0 transition-opacity duration-200 group-hover:opacity-100" />
      <div className="flex items-start justify-between gap-3">
        <p className="text-[12px] font-semibold uppercase tracking-wide text-[#5A6B60]">
          {title}
        </p>
        <div
          className={cn(
            'flex h-10 w-10 flex-shrink-0 items-center justify-center rounded-xl ring-1 ring-black/[0.04]',
            iconBgClassName
          )}
        >
          {icon}
        </div>
      </div>
      <div className="mt-2.5 text-[28px] font-bold tracking-tight text-[#101C15] tabular-nums">
        {value}
      </div>
      {description && (
        <p className="mt-1.5 text-xs font-medium text-[#6B7C72]">{description}</p>
      )}
    </div>
  )
}
