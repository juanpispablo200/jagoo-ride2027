package com.rideapp.core.data.repository

import com.rideapp.core.data.remote.dto.TripDto
import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.model.TripCreationData
import com.rideapp.core.domain.model.TripStatus
import com.rideapp.core.domain.repository.TripRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onCompletion
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

class TripRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : TripRepository {

    override suspend fun createTrip(data: TripCreationData): Result<Trip> =
        runCatching {
            val passengerId = supabase.auth.currentUserOrNull()?.id
                ?: error("Usuario no autenticado")

            val tripDto = supabase.postgrest
                .from("trips")
                .insert(
                    buildJsonObject {
                        put("passenger_id", passengerId)
                        put("vehicle_type", data.vehicleType.name.lowercase())
                        put("status", "requested")
                        put("origin_lat", data.originLat)
                        put("origin_lng", data.originLng)
                        put("origin_address", data.originAddress)
                        put("destination_lat", data.destinationLat)
                        put("destination_lng", data.destinationLng)
                        put("destination_address", data.destinationAddress)
                        put("estimated_distance_km", data.estimatedDistanceKm)
                        put("estimated_duration_min", data.estimatedDurationMin)
                        put("calculated_fare", data.calculatedFare)
                        put("payment_method", data.paymentMethod.name.lowercase())
                    }
                ) {
                    select()
                }
                .decodeSingle<TripDto>()

            tripDto.toTrip()
        }

    override suspend fun cancelTrip(tripId: String): Result<Unit> =
        runCatching {
            supabase.postgrest
                .from("trips")
                .update(
                    buildJsonObject {
                        put("status", "cancelled")
                    }
                ) {
                    filter { eq("id", tripId) }
                }
            Unit
        }

    override fun observeTripStatus(tripId: String): Flow<TripStatus> {
        // Create a named channel for this trip
        val channel: RealtimeChannel = supabase.realtime.channel("trip_status_$tripId")

        // postgresChangeFlow sets up the listener; subscribe() activates the channel
        return channel
            .postgresChangeFlow<PostgresAction.Update>(schema = "public") {
                table = "trips"
                filter = "id=eq.$tripId"
            }
            .mapNotNull { update ->
                val statusValue = update.record["status"]
                    ?.toString()
                    ?.trim('"')
                    ?: return@mapNotNull null
                TripStatus.fromString(statusValue)
            }
            .onCompletion {
                // Clean up the channel when the collector cancels
                supabase.realtime.removeChannel(channel)
            }
    }
}
