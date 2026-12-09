'use client'

import { useEffect, useState } from 'react'
import { getSignedDocumentUrl } from '@/actions/drivers'
import { Skeleton } from '@/components/ui/skeleton'

interface DocumentViewerProps {
  storagePath: string | null
  label: string
}

export default function DocumentViewer({ storagePath, label }: DocumentViewerProps) {
  const [url, setUrl] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!storagePath) return

    setLoading(true)
    setError(null)

    getSignedDocumentUrl(storagePath).then((result) => {
      if (result.error) {
        setError(result.error)
      } else if (result.url) {
        setUrl(result.url)
      }
      setLoading(false)
    })
  }, [storagePath])

  if (!storagePath) {
    return (
      <div className="rounded-md border bg-muted/30 p-4 text-sm text-muted-foreground">
        {label}: Sin documento
      </div>
    )
  }

  if (loading) {
    return <Skeleton className="h-40 w-full rounded-md" />
  }

  if (error) {
    return (
      <div className="rounded-md border border-red-200 bg-red-50 p-4 text-sm text-red-700">
        Error al cargar {label}: {error}
      </div>
    )
  }

  if (!url) return null

  const isPdf = url.toLowerCase().includes('.pdf') || storagePath.toLowerCase().endsWith('.pdf')

  return (
    <div className="space-y-2">
      <p className="text-sm font-medium text-muted-foreground">{label}</p>
      {isPdf ? (
        <a
          href={url}
          target="_blank"
          rel="noopener noreferrer"
          className="inline-flex items-center gap-1 rounded-md border bg-white px-3 py-2 text-sm font-medium text-primary hover:bg-muted/30"
        >
          Ver PDF
        </a>
      ) : (
        <img
          src={url}
          alt={label}
          className="max-w-full rounded-md border object-contain"
          style={{ maxHeight: '300px' }}
        />
      )}
    </div>
  )
}
