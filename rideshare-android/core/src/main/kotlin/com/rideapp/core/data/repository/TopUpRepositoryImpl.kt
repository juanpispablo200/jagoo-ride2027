package com.rideapp.core.data.repository

import com.rideapp.core.domain.repository.TopUpRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

class TopUpRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : TopUpRepository {

    override suspend fun submitTopUpRequest(amount: Double, method: String): Result<Unit> =
        runCatching {
            val userId = supabase.auth.currentUserOrNull()?.id
                ?: error("Usuario no autenticado")

            supabase.postgrest
                .from("top_up_requests")
                .insert(
                    buildJsonObject {
                        put("user_id", userId)
                        put("amount", amount)
                        put("method", method)
                    }
                )
            Unit
        }
}
