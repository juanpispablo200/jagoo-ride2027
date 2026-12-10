package com.rideapp.core.data.repository

import com.rideapp.core.domain.repository.ReportRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

class ReportRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : ReportRepository {

    override suspend fun submitReport(
        type: String,
        description: String,
        tripId: String?,
        reportedId: String?,
    ): Result<Unit> = runCatching {
        val userId = supabase.auth.currentUserOrNull()?.id
            ?: error("Usuario no autenticado")

        supabase.postgrest
            .from("reports")
            .insert(
                buildJsonObject {
                    put("reporter_id", userId)
                    put("type", type)
                    put("description", description.trim())
                    if (!tripId.isNullOrBlank()) put("trip_id", tripId)
                    if (!reportedId.isNullOrBlank()) put("reported_id", reportedId)
                }
            )
        Unit
    }
}
