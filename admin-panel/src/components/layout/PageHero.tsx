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
    <div className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-[#0A532A] via-[#0B5D2E] to-[#0E6E37] p-6 text-white shadow-[0_8px_28px_rgba(11,93,46,0.16)]">
      <div className="pointer-events-none absolute -right-12 -top-12 h-44 w-44 rounded-full bg-[#FFD026]/15 blur-2xl" />
      <div className="relative flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-[#FFD026]/20 px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-[#FFD026] ring-1 ring-[#FFD026]/30">
            {badge}
          </span>
          <h2 className="mt-2 text-2xl font-bold tracking-tight text-white">
            {title}
          </h2>
          <p className="mt-1 max-w-2xl text-sm text-[#D6EAE0]">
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
