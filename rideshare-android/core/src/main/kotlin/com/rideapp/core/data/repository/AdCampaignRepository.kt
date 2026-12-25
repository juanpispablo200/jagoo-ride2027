package com.rideapp.core.data.repository

import com.rideapp.core.data.remote.dto.AdCampaignDto
import com.rideapp.core.data.remote.dto.toDomain
import com.rideapp.core.domain.model.AdCampaign
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AdCampaignRepository(
    private val supabase: SupabaseClient,
) {
    /**
     * Obtiene las campañas activas desde Supabase filtradas por ubicación y audiencia.
     * Degrada silenciosamente a lista vacía si hay error de red.
     */
    suspend fun getActiveCampaigns(
        placement: String,
        audience: String,
    ): List<AdCampaign> = runCatching {
        supabase
            .from("ad_campaigns")
            .select {
                filter {
                    eq("is_active", true)
                    or {
                        eq("placement", placement)
                        eq("placement", "all")
                    }
                    or {
                        eq("audience", audience)
                        eq("audience", "both")
                    }
                }
                order("priority", Order.DESCENDING)
                limit(8)
            }
            .decodeList<AdCampaignDto>()
            .map { it.toDomain() }
    }.getOrDefault(emptyList())

    suspend fun trackImpression(adId: String) {
        runCatching {
            supabase.postgrest.rpc(
                function = "increment_ad_impression",
                parameters = buildJsonObject { put("p_ad_id", adId) },
            )
        }
    }

    suspend fun trackClick(adId: String) {
        runCatching {
            supabase.postgrest.rpc(
                function = "increment_ad_click",
                parameters = buildJsonObject { put("p_ad_id", adId) },
            )
        }
    }
}
