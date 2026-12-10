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
  iconBgClassName = 'bg-[#E6F4EE] text-[#0D6E4F]',
}: StatsCardProps) {
  return (
    <div className="rounded-2xl border border-[#E6EBE8] bg-white p-5 transition-shadow hover:shadow-sm">
      <div className="flex items-start justify-between gap-3">
        <p className="text-sm font-medium text-[#4B5563]">{title}</p>
        <div
          className={cn(
            'flex h-9 w-9 flex-shrink-0 items-center justify-center rounded-xl',
            iconBgClassName
          )}
        >
          {icon}
        </div>
      </div>
      <div className="mt-2 text-3xl font-bold tracking-tight text-[#111C18]">
        {value}
      </div>
      {description && (
        <p className="mt-1.5 text-xs text-[#6B7280]">{description}</p>
      )}
    </div>
  )
}
