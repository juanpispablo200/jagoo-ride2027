package com.rideapp.core.data.repository

import com.rideapp.core.data.remote.dto.TripDto
import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.model.TripCreationData
import com.rideapp.core.domain.model.TripStatus
import com.rideapp.core.domain.repository.TripRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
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

    override fun observeTripStatus(tripId: String): Flow<TripStatus> = callbackFlow {
        // Create a dedicated channel for this trip's status updates
        val channel = supabase.realtime.channel("trip_status_$tripId")

        // Register the Postgres CDC listener before subscribing
        val changeFlow = channel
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

        // Forward emissions from the change flow to the callbackFlow channel
        val collectionJob = launch {
            changeFlow.collect { status ->
                trySend(status)
            }
        }

        // subscribe() opens the WebSocket connection; without this the flow never emits
        channel.subscribe()

        awaitClose {
            collectionJob.cancel()
            launch {
                supabase.realtime.removeChannel(channel)
            }
        }
    }

    override suspend fun getPassengerTripHistory(limit: Int, offset: Int): Result<List<Trip>> =
        runCatching {
            val passengerId = supabase.auth.currentUserOrNull()?.id
                ?: error("Usuario no autenticado")

            supabase.postgrest
                .from("trips")
                .select {
                    filter { eq("passenger_id", passengerId) }
                    order("requested_at", Order.DESCENDING)
                    range(offset.toLong(), (offset + limit - 1).toLong())
                }
                .decodeList<TripDto>()
                .map { it.toTrip() }
        }
}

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

    override fun observeTripStatus(tripId: String): Flow<TripStatus> = callbackFlow {
        // Create a dedicated channel for this trip's status updates
        val channel = supabase.realtime.channel("trip_status_$tripId")

        // Register the Postgres CDC listener before subscribing
        val changeFlow = channel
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

        // Forward emissions from the change flow to the callbackFlow channel
        val collectionJob = launch {
            changeFlow.collect { status ->
                trySend(status)
            }
        }

        // subscribe() opens the WebSocket connection; without this the flow never emits
        channel.subscribe()

        awaitClose {
            collectionJob.cancel()
            launch {
                supabase.realtime.removeChannel(channel)
            }
        }
    }
}
