package com.rideapp.core.data.repository

import com.rideapp.core.data.remote.dto.TripDto
import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.model.TripCreationData
import com.rideapp.core.domain.model.TripStatus
import com.rideapp.core.domain.repository.TripRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperation
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject

class TripRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : TripRepository {

    // Scope externo para limpieza de canales Realtime (ver RatingRepositoryImpl)
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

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

    override suspend fun requestDriverAssignment(tripId: String): Result<Unit> =
        runCatching {
            supabase.functions.invoke(
                function = "assign-driver",
                body = buildJsonObject { put("trip_id", tripId) }
            )
            Unit
        }

    override suspend fun verifyTripPin(tripId: String, pin: String): Result<Unit> =
        runCatching {
            val response = supabase.postgrest.rpc(
                function = "verify_trip_pin",
                parameters = buildJsonObject {
                    put("p_trip_id", tripId)
                    put("p_pin", pin.trim())
                }
            ).decodeAs<JsonObject>()
            val ok = response["success"]?.jsonPrimitive?.booleanOrNull == true
            if (!ok) {
                error(response["error"]?.jsonPrimitive?.contentOrNull ?: "PIN incorrecto")
            }
            Unit
        }

    override suspend fun cancelTrip(tripId: String, reason: String?): Result<Unit> =
        runCatching {
            val uid = supabase.auth.currentUserOrNull()?.id
            supabase.postgrest
                .from("trips")
                .update(
                    buildJsonObject {
                        put("status", "cancelled")
                        uid?.let { put("cancelled_by", it) }
                        reason?.trim()?.takeIf { it.isNotEmpty() }?.let { put("cancel_reason", it) }
                    }
                ) {
                    filter { eq("id", tripId) }
                }
            Unit
        }

    override fun observeTripStatus(tripId: String): Flow<TripStatus> = callbackFlow {
        var lastEmitted: TripStatus? = null
        fun emitIfChanged(status: TripStatus) {
            if (status != lastEmitted) {
                lastEmitted = status
                trySend(status)
            }
        }

        // Realtime WebSocket (si el engine HTTP lo soporta)
        var channelRef: io.github.jan.supabase.realtime.RealtimeChannel? = null
        val realtimeJob = launch {
            runCatching {
                val channel = supabase.realtime.channel("trip_status_$tripId")
                channelRef = channel
                val changeFlow = channel
                    .postgresChangeFlow<PostgresAction.Update>(schema = "public") {
                        table = "trips"
                        filter(FilterOperation("id", FilterOperator.EQ, tripId))
                    }
                    .mapNotNull { update ->
                        val statusValue = update.record["status"]
                            ?.toString()
                            ?.trim('"')
                            ?: return@mapNotNull null
                        TripStatus.fromString(statusValue)
                    }
                channel.subscribe()
                changeFlow.collect { status -> emitIfChanged(status) }
            }
        }

        // Polling REST de respaldo cada 2s (garantiza transición instantánea con ktor-client-android)
        val pollingJob = launch {
            while (isActive) {
                runCatching {
                    val row = supabase.postgrest["trips"]
                        .select { filter { eq("id", tripId) } }
                        .decodeSingle<JsonObject>()
                    val statusValue = row["status"]?.jsonPrimitive?.contentOrNull
                    if (statusValue != null) {
                        val status = TripStatus.fromString(statusValue)
                        emitIfChanged(status)
                        if (status == TripStatus.COMPLETED ||
                            status == TripStatus.CANCELLED ||
                            status == TripStatus.NO_DRIVER_FOUND
                        ) {
                            return@launch
                        }
                    }
                }
                delay(2_000L)
            }
        }

        awaitClose {
            realtimeJob.cancel()
            pollingJob.cancel()
            val ch = channelRef
            if (ch != null) {
                cleanupScope.launch {
                    runCatching { supabase.realtime.removeChannel(ch) }
                }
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
