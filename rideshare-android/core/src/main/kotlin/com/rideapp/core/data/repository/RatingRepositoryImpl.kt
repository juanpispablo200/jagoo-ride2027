package com.rideapp.core.data.repository

import com.rideapp.core.data.remote.dto.RatingDto
import com.rideapp.core.domain.model.Rating
import com.rideapp.core.domain.repository.RatingRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

class RatingRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : RatingRepository {

    override suspend fun submitRating(
        tripId: String,
        ratedUserId: String,
        stars: Int,
        comment: String?,
    ): Result<Unit> = runCatching {
        val raterId = supabase.auth.currentUserOrNull()?.id
            ?: error("Usuario no autenticado")

        supabase.postgrest
            .from("ratings")
            .insert(
                buildJsonObject {
                    put("trip_id", tripId)
                    put("rater_id", raterId)
                    put("rated_id", ratedUserId)
                    put("stars", stars)
                    if (comment != null) put("comment", comment)
                }
            )
        Unit
    }

    override fun getRatingsForUser(userId: String): Flow<List<Rating>> = callbackFlow {
        val channel = supabase.realtime.channel("ratings-$userId")

        // Load initial list
        val initial = runCatching {
            supabase.postgrest
                .from("ratings")
                .select { filter { eq("rated_id", userId) } }
                .decodeList<RatingDto>()
                .map { it.toRating() }
        }.getOrDefault(emptyList())
        trySend(initial)

        val changeFlow = channel
            .postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                table = "ratings"
                filter = "rated_id=eq.$userId"
            }

        val job = launch {
            changeFlow.collect { _ ->
                // Reload on new rating
                val updated = runCatching {
                    supabase.postgrest
                        .from("ratings")
                        .select { filter { eq("rated_id", userId) } }
                        .decodeList<RatingDto>()
                        .map { it.toRating() }
                }.getOrDefault(emptyList())
                trySend(updated)
            }
        }

        channel.subscribe()

        awaitClose {
            job.cancel()
            launch { supabase.realtime.removeChannel(channel) }
        }
    }
}
