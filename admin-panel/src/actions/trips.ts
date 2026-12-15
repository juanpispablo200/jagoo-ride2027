'use server'

import { createClient as createAdminClient } from '@/lib/supabase/admin'
import { requireAdmin, logAdminAudit } from '@/lib/supabase/require-admin'
import { revalidatePath } from 'next/cache'

export async function adminCancelTrip(
  tripId: string,
  reason: string
): Promise<{ success: boolean; error?: string }> {
  try {
    const adminId = await requireAdmin()
    const cleanReason = reason.trim()
    if (!cleanReason) {
      return { success: false, error: 'Ingresa un motivo de cancelación' }
    }

    const admin = createAdminClient()
    const { data: trip, error: readErr } = await admin
      .from('trips')
      .select('status')
      .eq('id', tripId)
      .single()

    if (readErr || !trip) {
      return { success: false, error: 'Viaje no encontrado' }
    }

    if (trip.status === 'completed' || trip.status === 'cancelled') {
      return { success: false, error: 'El viaje ya se encuentra cerrado' }
    }

    const { error: updErr } = await admin
      .from('trips')
      .update({
        status: 'cancelled',
        cancelled_by: adminId,
        cancel_reason: `[Admin] ${cleanReason}`,
        cancelled_at: new Date().toISOString(),
      })
      .eq('id', tripId)

    if (updErr) throw updErr

    await logAdminAudit(adminId, 'cancel_trip', 'trips', tripId, {
      previous_status: trip.status,
      reason: cleanReason,
    })

    revalidatePath('/dashboard/trips')
    revalidatePath(`/dashboard/trips/${tripId}`)
    return { success: true }
  } catch (err: unknown) {
    return {
      success: false,
      error: err instanceof Error ? err.message : 'Error al cancelar el viaje',
    }
  }
}
