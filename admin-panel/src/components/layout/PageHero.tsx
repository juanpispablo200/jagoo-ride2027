import React from 'react'

interface PageHeroProps {
  badge: string
  title: string
  description: string
  actions?: React.ReactNode
}

export default function PageHero({
  badge,
  title,
  description,
  actions,
}: PageHeroProps) {
  return (
    <div className="relative overflow-hidden rounded-2xl border border-slate-200/90 bg-white px-6 py-5 shadow-[0_1px_2px_rgba(15,23,42,0.03)]">
      <div className="absolute inset-x-0 top-0 h-[3px] bg-gradient-to-r from-[#0B5D2E] via-[#15803D] to-[#EAB308]" />
      <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <span className="inline-flex items-center rounded-md bg-emerald-50 px-2.5 py-0.5 text-[11px] font-bold uppercase tracking-wider text-[#0B5D2E] ring-1 ring-emerald-200/80">
            {badge}
          </span>
          <h1 className="mt-2 text-2xl font-bold tracking-tight text-slate-900">
            {title}
          </h1>
          <p className="mt-1 max-w-2xl text-sm text-slate-500">
            {description}
          </p>
        </div>
        {actions && (
          <div className="flex flex-wrap items-center gap-2.5">{actions}</div>
        )}
      </div>
    </div>
  )
}
