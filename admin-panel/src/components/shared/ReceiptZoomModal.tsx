'use client'

import { useState } from 'react'
import { ExternalLink, RotateCcw, X, ZoomIn, ZoomOut } from 'lucide-react'

interface ReceiptZoomModalProps {
  title: string
  imageUrl: string
  subtitle?: string
  onClose: () => void
}

export default function ReceiptZoomModal({
  title,
  imageUrl,
  subtitle,
  onClose,
}: ReceiptZoomModalProps) {
  const [zoom, setZoom] = useState(1)

  return (
    <div
      role="dialog"
      aria-modal="true"
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/65 p-4 backdrop-blur-xs"
    >
      <div className="flex max-h-[92vh] w-full max-w-3xl flex-col overflow-hidden rounded-2xl border border-[#E4EAE6] bg-white shadow-2xl">
        {/* Header */}
        <div className="flex items-center justify-between border-b border-[#E4EAE6] px-5 py-3.5">
          <div>
            <h3 className="text-base font-bold text-[#111C18]">{title}</h3>
            {subtitle && <p className="text-xs text-[#64746C]">{subtitle}</p>}
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => setZoom((z) => Math.max(0.5, Number((z - 0.25).toFixed(2))))}
              title="Alejar"
              className="flex h-8 w-8 items-center justify-center rounded-lg border border-[#E4EAE6] text-[#4B5A53] hover:bg-[#F4F7F5]"
            >
              <ZoomOut className="h-4 w-4" />
            </button>
            <span className="min-w-[46px] text-center text-xs font-semibold text-[#111C18]">
              {Math.round(zoom * 100)}%
            </span>
            <button
              type="button"
              onClick={() => setZoom((z) => Math.min(3, Number((z + 0.25).toFixed(2))))}
              title="Acercar"
              className="flex h-8 w-8 items-center justify-center rounded-lg border border-[#E4EAE6] text-[#4B5A53] hover:bg-[#F4F7F5]"
            >
              <ZoomIn className="h-4 w-4" />
            </button>
            <button
              type="button"
              onClick={() => setZoom(1)}
              title="Restablecer zoom"
              className="flex h-8 w-8 items-center justify-center rounded-lg border border-[#E4EAE6] text-[#4B5A53] hover:bg-[#F4F7F5]"
            >
              <RotateCcw className="h-4 w-4" />
            </button>
            <a
              href={imageUrl}
              target="_blank"
              rel="noopener noreferrer"
              title="Abrir en nueva pestaña"
              className="flex h-8 w-8 items-center justify-center rounded-lg border border-[#E4EAE6] text-[#0B5D2E] hover:bg-[#EDF6F1]"
            >
              <ExternalLink className="h-4 w-4" />
            </a>
            <button
              type="button"
              onClick={onClose}
              title="Cerrar"
              className="ml-1 flex h-8 w-8 items-center justify-center rounded-lg border border-[#E4EAE6] text-[#4B5A53] hover:bg-red-50 hover:text-red-600"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        {/* Zoomable image viewport */}
        <div className="flex flex-1 items-center justify-center overflow-auto bg-[#F3F6F4] p-6">
          <img
            src={imageUrl}
            alt={title}
            style={{ transform: `scale(${zoom})`, transformOrigin: 'center center' }}
            className="max-h-[68vh] max-w-full rounded-xl object-contain shadow-sm transition-transform duration-150"
          />
        </div>
      </div>
    </div>
  )
}
