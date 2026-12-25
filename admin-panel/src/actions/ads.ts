'use server'

import { revalidatePath } from 'next/cache'
import { createClient as createAdminClient } from '@/lib/supabase/admin'
import {
  requireAdminRole,
  logAdminAudit,
  type AdminSubrole,
} from '@/lib/supabase/require-admin'

export interface AdCampaign {
  id: string
  title: string
  description: string | null
  media_type: 'banner' | 'video'
  media_url: string
  target_url: string | null
  placement: 'passenger_home' | 'passenger_searching' | 'driver_offline' | 'all'
  audience: 'passenger' | 'driver' | 'both'
  is_active: boolean
  priority: number
  starts_at: string | null
  ends_at: string | null
  impressions_count: number
  clicks_count: number
  created_by: string | null
  created_at: string
}

export async function listAdCampaigns(): Promise<AdCampaign[]> {
  await requireAdminRole(['super_admin', 'ads_manager', 'auditor'])
  const admin = createAdminClient()
  const { data, error } = await admin
    .from('ad_campaigns')
    .select('*')
    .order('priority', { ascending: false })
    .order('created_at', { ascending: false })

  if (error) {
    throw new Error(error.message)
  }
  return (data ?? []) as AdCampaign[]
}

export async function createAdCampaign(input: {
  title: string
  description?: string
  media_type: 'banner' | 'video'
  media_url: string
  target_url?: string
  placement: 'passenger_home' | 'passenger_searching' | 'driver_offline' | 'all'
  audience: 'passenger' | 'driver' | 'both'
  priority?: number
  starts_at?: string | null
  ends_at?: string | null
}): Promise<{ ok: true; id: string } | { ok: false; error: string }> {
  try {
    const { userId } = await requireAdminRole(['super_admin', 'ads_manager'])
    const title = input.title.trim()
    const mediaUrl = input.media_url.trim()
    if (title.length < 2) {
      return { ok: false, error: 'El título debe tener al menos 2 caracteres.' }
    }
    if (!mediaUrl.startsWith('http://') && !mediaUrl.startsWith('https://')) {
      return { ok: false, error: 'La URL de imagen o video debe ser válida (https://).' }
    }

    const admin = createAdminClient()
    const { data, error } = await admin
      .from('ad_campaigns')
      .insert({
        title,
        description: input.description?.trim() || null,
        media_type: input.media_type,
        media_url: mediaUrl,
        target_url: input.target_url?.trim() || null,
        placement: input.placement,
        audience: input.audience,
        priority: Number.isFinite(input.priority) ? Number(input.priority) : 0,
        starts_at: input.starts_at || null,
        ends_at: input.ends_at || null,
        created_by: userId,
      })
      .select('id')
      .single()

    if (error || !data) {
      return { ok: false, error: error?.message ?? 'No se pudo crear el anuncio.' }
    }

    await logAdminAudit(userId, 'create_ad_campaign', 'ad_campaigns', data.id, {
      title,
      media_type: input.media_type,
      placement: input.placement,
    })

    revalidatePath('/dashboard/ads')
    return { ok: true, id: data.id }
  } catch (err) {
    return { ok: false, error: err instanceof Error ? err.message : 'Error inesperado' }
  }
}

export async function toggleAdCampaign(
  id: string,
  isActive: boolean
): Promise<{ ok: true } | { ok: false; error: string }> {
  try {
    const { userId } = await requireAdminRole(['super_admin', 'ads_manager'])
    const admin = createAdminClient()
    const { error } = await admin
      .from('ad_campaigns')
      .update({ is_active: isActive })
      .eq('id', id)

    if (error) return { ok: false, error: error.message }

    await logAdminAudit(userId, isActive ? 'activate_ad' : 'pause_ad', 'ad_campaigns', id)
    revalidatePath('/dashboard/ads')
    return { ok: true }
  } catch (err) {
    return { ok: false, error: err instanceof Error ? err.message : 'Error inesperado' }
  }
}

export async function deleteAdCampaign(
  id: string
): Promise<{ ok: true } | { ok: false; error: string }> {
  try {
    const { userId } = await requireAdminRole(['super_admin', 'ads_manager'])
    const admin = createAdminClient()
    const { error } = await admin.from('ad_campaigns').delete().eq('id', id)

    if (error) return { ok: false, error: error.message }

    await logAdminAudit(userId, 'delete_ad_campaign', 'ad_campaigns', id)
    revalidatePath('/dashboard/ads')
    return { ok: true }
  } catch (err) {
    return { ok: false, error: err instanceof Error ? err.message : 'Error inesperado' }
  }
}

export async function assignAdminSubrole(
  targetUserId: string,
  newSubrole: AdminSubrole
): Promise<{ ok: true } | { ok: false; error: string }> {
  try {
    const { userId } = await requireAdminRole(['super_admin'])
    const admin = createAdminClient()
    const { error } = await admin
      .from('profiles')
      .update({ role: 'admin', admin_role: newSubrole })
      .eq('id', targetUserId)

    if (error) return { ok: false, error: error.message }

    await logAdminAudit(userId, 'assign_admin_subrole', 'profiles', targetUserId, {
      admin_role: newSubrole,
    })
    revalidatePath('/dashboard/users')
    return { ok: true }
  } catch (err) {
    return { ok: false, error: err instanceof Error ? err.message : 'Error inesperado' }
  }
}
