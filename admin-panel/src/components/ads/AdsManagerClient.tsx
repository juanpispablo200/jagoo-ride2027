'use client'

import { useState, useTransition } from 'react'
import {
  Megaphone,
  Video,
  Image as ImageIcon,
  Plus,
  Trash2,
  Power,
  Eye,
  MousePointerClick,
  Upload,
  ExternalLink,
} from 'lucide-react'
import { createClient } from '@/lib/supabase/client'
import {
  createAdCampaign,
  toggleAdCampaign,
  deleteAdCampaign,
  type AdCampaign,
} from '@/actions/ads'

interface AdsManagerClientProps {
  initialCampaigns: AdCampaign[]
  canEdit: boolean
}

const PLACEMENT_LABELS: Record<AdCampaign['placement'], string> = {
  passenger_home: 'Pasajero · Inicio (Banner)',
  passenger_searching: 'Pasajero · Buscando conductor (Video/Banner)',
  driver_offline: 'Conductor · Desconectado',
  all: 'Todas las ubicaciones',
}

const AUDIENCE_LABELS: Record<AdCampaign['audience'], string> = {
  passenger: 'Solo Pasajeros',
  driver: 'Solo Conductores',
  both: 'Pasajeros y Conductores',
}

export default function AdsManagerClient({
  initialCampaigns,
  canEdit,
}: AdsManagerClientProps) {
  const [campaigns, setCampaigns] = useState<AdCampaign[]>(initialCampaigns)
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [mediaType, setMediaType] = useState<'banner' | 'video'>('banner')
  const [mediaUrl, setMediaUrl] = useState('')
  const [targetUrl, setTargetUrl] = useState('')
  const [placement, setPlacement] =
    useState<AdCampaign['placement']>('passenger_home')
  const [audience, setAudience] = useState<AdCampaign['audience']>('passenger')
  const [priority, setPriority] = useState('10')
  const [uploading, setUploading] = useState(false)
  const [message, setMessage] = useState<{ type: 'ok' | 'err'; text: string } | null>(
    null
  )
  const [isPending, startTransition] = useTransition()

  const totalImpressions = campaigns.reduce(
    (acc, c) => acc + (c.impressions_count ?? 0),
    0
  )
  const totalClicks = campaigns.reduce((acc, c) => acc + (c.clicks_count ?? 0), 0)
  const activeCount = campaigns.filter((c) => c.is_active).length

  const handleFileUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    if (!file) return
    setUploading(true)
    setMessage(null)
    try {
      const supabase = createClient()
      const ext = file.name.split('.').pop()?.toLowerCase() || 'png'
      const path = `campaigns/${Date.now()}-${Math.random().toString(36).slice(2, 8)}.${ext}`
      const { error } = await supabase.storage
        .from('ads-media')
        .upload(path, file, { upsert: false })
      if (error) throw error
      const { data } = supabase.storage.from('ads-media').getPublicUrl(path)
      setMediaUrl(data.publicUrl)
      if (file.type.startsWith('video/')) {
        setMediaType('video')
      } else {
        setMediaType('banner')
      }
      setMessage({ type: 'ok', text: 'Archivo subido correctamente a Supabase Storage.' })
    } catch (err) {
      setMessage({
        type: 'err',
        text: err instanceof Error ? err.message : 'Error al subir el archivo.',
      })
    } finally {
      setUploading(false)
    }
  }

  const handleCreate = (e: React.FormEvent) => {
    e.preventDefault()
    setMessage(null)
    startTransition(async () => {
      const res = await createAdCampaign({
        title,
        description,
        media_type: mediaType,
        media_url: mediaUrl,
        target_url: targetUrl,
        placement,
        audience,
        priority: Number(priority) || 0,
      })
      if (!res.ok) {
        setMessage({ type: 'err', text: res.error })
        return
      }
      setCampaigns((prev) => [
        {
          id: res.id,
          title: title.trim(),
          description: description.trim() || null,
          media_type: mediaType,
          media_url: mediaUrl.trim(),
          target_url: targetUrl.trim() || null,
          placement,
          audience,
          is_active: true,
          priority: Number(priority) || 0,
          starts_at: null,
          ends_at: null,
          impressions_count: 0,
          clicks_count: 0,
          created_by: null,
          created_at: new Date().toISOString(),
        },
        ...prev,
      ])
      setTitle('')
      setDescription('')
      setMediaUrl('')
      setTargetUrl('')
      setMessage({ type: 'ok', text: 'Campaña publicitaria publicada.' })
    })
  }

  const handleToggle = (item: AdCampaign) => {
    startTransition(async () => {
      const res = await toggleAdCampaign(item.id, !item.is_active)
      if (res.ok) {
        setCampaigns((prev) =>
          prev.map((c) => (c.id === item.id ? { ...c, is_active: !c.is_active } : c))
        )
      }
    })
  }

  const handleDelete = (id: string) => {
    if (!window.confirm('¿Eliminar esta campaña publicitaria?')) return
    startTransition(async () => {
      const res = await deleteAdCampaign(id)
      if (res.ok) {
        setCampaigns((prev) => prev.filter((c) => c.id !== id))
      }
    })
  }

  return (
    <div className="space-y-6">
      {/* KPIs */}
      <div className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-2xl border border-[#EAEAEA] bg-white p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase tracking-wider text-[#7A7A7A]">
            <span>Campañas activas</span>
            <Megaphone className="h-4 w-4 text-[#019E2B]" />
          </div>
          <p className="mt-2 text-3xl font-bold tabular-nums text-[#181B2A]">
            {activeCount} <span className="text-sm font-medium text-[#7A7A7A]">/ {campaigns.length}</span>
          </p>
        </div>
        <div className="rounded-2xl border border-[#EAEAEA] bg-white p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase tracking-wider text-[#7A7A7A]">
            <span>Impresiones totales</span>
            <Eye className="h-4 w-4 text-[#181B2A]" />
          </div>
          <p className="mt-2 text-3xl font-bold tabular-nums text-[#181B2A]">
            {totalImpressions.toLocaleString('es-EC')}
          </p>
        </div>
        <div className="rounded-2xl border border-[#EAEAEA] bg-white p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase tracking-wider text-[#7A7A7A]">
            <span>Clics registrados</span>
            <MousePointerClick className="h-4 w-4 text-[#019E2B]" />
          </div>
          <p className="mt-2 text-3xl font-bold tabular-nums text-[#181B2A]">
            {totalClicks.toLocaleString('es-EC')}
          </p>
        </div>
      </div>

      {/* Formulario de nueva campaña */}
      {canEdit && (
        <form
          onSubmit={handleCreate}
          className="rounded-2xl border border-[#EAEAEA] bg-white p-6 space-y-4"
        >
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-lg font-bold text-[#181B2A]">
                Nueva campaña (Banner o Video corto)
              </h2>
              <p className="text-xs text-[#7A7A7A]">
                Publica anuncios de comercios locales de Tena o comunicados del GAD en las apps.
              </p>
            </div>
          </div>

          {message && (
            <div
              className={`rounded-xl px-4 py-2.5 text-sm font-medium ${
                message.type === 'ok'
                  ? 'bg-[#E6F6EC] text-[#016E1E]'
                  : 'bg-[#FCEEEE] text-[#B3261E]'
              }`}
            >
              {message.text}
            </div>
          )}

          <div className="grid gap-4 md:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#1C1B1F]">
                Título de la campaña *
              </label>
              <input
                type="text"
                required
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="Ej. Festival de la Guayusa — GAD Tena"
                className="w-full rounded-xl border border-[#EAEAEA] bg-[#F7F7F7] px-3.5 py-2.5 text-sm text-[#1C1B1F] focus:border-[#181B2A] focus:bg-white focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#1C1B1F]">
                Tipo de formato *
              </label>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setMediaType('banner')}
                  className={`flex flex-1 items-center justify-center gap-2 rounded-xl border px-3 py-2.5 text-sm font-semibold transition ${
                    mediaType === 'banner'
                      ? 'border-[#181B2A] bg-[#181B2A] text-white'
                      : 'border-[#EAEAEA] bg-[#F7F7F7] text-[#40505D]'
                  }`}
                >
                  <ImageIcon className="h-4 w-4" /> Banner
                </button>
                <button
                  type="button"
                  onClick={() => setMediaType('video')}
                  className={`flex flex-1 items-center justify-center gap-2 rounded-xl border px-3 py-2.5 text-sm font-semibold transition ${
                    mediaType === 'video'
                      ? 'border-[#181B2A] bg-[#181B2A] text-white'
                      : 'border-[#EAEAEA] bg-[#F7F7F7] text-[#40505D]'
                  }`}
                >
                  <Video className="h-4 w-4" /> Video MP4
                </button>
              </div>
            </div>
          </div>

          <div className="grid gap-4 md:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#1C1B1F]">
                Archivo multimedia (Subir o pegar URL https://) *
              </label>
              <div className="flex gap-2">
                <input
                  type="url"
                  required
                  value={mediaUrl}
                  onChange={(e) => setMediaUrl(e.target.value)}
                  placeholder="https://... (imagen PNG/JPG o video MP4)"
                  className="w-full rounded-xl border border-[#EAEAEA] bg-[#F7F7F7] px-3.5 py-2.5 text-sm text-[#1C1B1F] focus:border-[#181B2A] focus:bg-white focus:outline-none"
                />
                <label className="inline-flex cursor-pointer items-center gap-1.5 whitespace-nowrap rounded-xl border border-[#181B2A] bg-white px-3.5 py-2.5 text-xs font-bold text-[#181B2A] hover:bg-[#F7F7F7]">
                  <Upload className="h-4 w-4" />
                  {uploading ? 'Subiendo...' : 'Subir'}
                  <input
                    type="file"
                    accept="image/*,video/mp4,video/webm"
                    onChange={handleFileUpload}
                    disabled={uploading}
                    className="hidden"
                  />
                </label>
              </div>
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-[#1C1B1F]">
                Enlace al tocar el anuncio (Web / WhatsApp)
              </label>
              <input
                type="url"
                value={targetUrl}
                onChange={(e) => setTargetUrl(e.target.value)}
                placeholder="https://tena.gob.ec/ o https://wa.me/593..."
                className="w-full rounded-xl border border-[#EAEAEA] bg-[#F7F7F7] px-3.5 py-2.5 text-sm text-[#1C1B1F] focus:border-[#181B2A] focus:bg-white focus:outline-none"
              />
            </div>
          </div>

          <div className="grid gap-4 md:grid-cols-3">
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#1C1B1F]">
                Ubicación en la app
              </label>
              <select
                value={placement}
                onChange={(e) =>
                  setPlacement(e.target.value as AdCampaign['placement'])
                }
                className="w-full rounded-xl border border-[#EAEAEA] bg-[#F7F7F7] px-3 py-2.5 text-sm text-[#1C1B1F]"
              >
                {Object.entries(PLACEMENT_LABELS).map(([k, v]) => (
                  <option key={k} value={k}>
                    {v}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#1C1B1F]">
                Audiencia
              </label>
              <select
                value={audience}
                onChange={(e) =>
                  setAudience(e.target.value as AdCampaign['audience'])
                }
                className="w-full rounded-xl border border-[#EAEAEA] bg-[#F7F7F7] px-3 py-2.5 text-sm text-[#1C1B1F]"
              >
                {Object.entries(AUDIENCE_LABELS).map(([k, v]) => (
                  <option key={k} value={k}>
                    {v}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#1C1B1F]">
                Prioridad (mayor = sale primero)
              </label>
              <input
                type="number"
                value={priority}
                onChange={(e) => setPriority(e.target.value)}
                className="w-full rounded-xl border border-[#EAEAEA] bg-[#F7F7F7] px-3.5 py-2.5 text-sm tabular-nums text-[#1C1B1F]"
              />
            </div>
          </div>

          <div className="flex justify-end">
            <button
              type="submit"
              disabled={isPending || uploading}
              className="inline-flex items-center gap-2 rounded-xl bg-[#FFD000] px-5 py-2.5 text-sm font-bold text-[#181B2A] shadow-sm transition hover:bg-[#FCB900] disabled:opacity-60"
            >
              <Plus className="h-4 w-4" />
              {isPending ? 'Publicando...' : 'Publicar anuncio'}
            </button>
          </div>
        </form>
      )}

      {/* Lista de campañas */}
      <div className="rounded-2xl border border-[#EAEAEA] bg-white overflow-hidden">
        <div className="border-b border-[#EAEAEA] px-6 py-4">
          <h3 className="text-base font-bold text-[#181B2A]">
            Campañas registradas ({campaigns.length})
          </h3>
        </div>
        {campaigns.length === 0 ? (
          <div className="px-6 py-12 text-center text-sm text-[#7A7A7A]">
            Aún no hay anuncios publicados. Crea tu primer banner o video institucional arriba.
          </div>
        ) : (
          <div className="divide-y divide-[#EAEAEA]">
            {campaigns.map((ad) => (
              <div
                key={ad.id}
                className="flex flex-col gap-4 px-6 py-4 sm:flex-row sm:items-center sm:justify-between"
              >
                <div className="flex items-start gap-4">
                  <div className="h-16 w-28 flex-shrink-0 overflow-hidden rounded-xl border border-[#EAEAEA] bg-[#181B2A] flex items-center justify-center">
                    {ad.media_type === 'video' ? (
                      <video
                        src={ad.media_url}
                        className="h-full w-full object-cover"
                        muted
                      />
                    ) : (
                      <img
                        src={ad.media_url}
                        alt={ad.title}
                        className="h-full w-full object-cover"
                      />
                    )}
                  </div>
                  <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-bold text-[#181B2A]">{ad.title}</span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                          ad.is_active
                            ? 'bg-[#E6F6EC] text-[#016E1E]'
                            : 'bg-[#F7F7F7] text-[#7A7A7A]'
                        }`}
                      >
                        {ad.is_active ? 'Activo' : 'Pausado'}
                      </span>
                      <span className="rounded-full bg-[#181B2A]/10 px-2.5 py-0.5 text-[11px] font-semibold text-[#181B2A]">
                        {ad.media_type === 'video' ? 'Video' : 'Banner'}
                      </span>
                    </div>
                    <p className="mt-1 text-xs text-[#7A7A7A]">
                      {PLACEMENT_LABELS[ad.placement]} · {AUDIENCE_LABELS[ad.audience]} · Prioridad {ad.priority}
                    </p>
                    <div className="mt-1.5 flex items-center gap-4 text-xs font-medium text-[#40505D] tabular-nums">
                      <span>{ad.impressions_count} vistas</span>
                      <span>{ad.clicks_count} clics</span>
                      {ad.target_url && (
                        <a
                          href={ad.target_url}
                          target="_blank"
                          rel="noreferrer"
                          className="inline-flex items-center gap-1 text-[#019E2B] hover:underline"
                        >
                          Enlace <ExternalLink className="h-3 w-3" />
                        </a>
                      )}
                    </div>
                  </div>
                </div>

                {canEdit && (
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => handleToggle(ad)}
                      disabled={isPending}
                      className="inline-flex items-center gap-1.5 rounded-xl border border-[#EAEAEA] px-3 py-2 text-xs font-semibold text-[#181B2A] hover:bg-[#F7F7F7]"
                    >
                      <Power className="h-3.5 w-3.5" />
                      {ad.is_active ? 'Pausar' : 'Activar'}
                    </button>
                    <button
                      type="button"
                      onClick={() => handleDelete(ad.id)}
                      disabled={isPending}
                      className="inline-flex items-center gap-1.5 rounded-xl border border-[#FCEEEE] bg-[#FCEEEE] px-3 py-2 text-xs font-semibold text-[#B3261E] hover:bg-[#f9dede]"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                      Eliminar
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
