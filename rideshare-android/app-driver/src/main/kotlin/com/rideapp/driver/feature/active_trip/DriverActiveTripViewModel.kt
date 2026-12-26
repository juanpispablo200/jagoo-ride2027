package com.rideapp.driver.feature.active_trip

import com.rideapp.core.util.toUserFriendlyMessage

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.data.remote.SupabaseClientProvider
import com.rideapp.core.domain.repository.TripRepository
import com.rideapp.driver.service.LocationBroadcastService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.filter.FilterOperation
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject

data class DriverActiveTripUiState(
    val tripId: String = "",
    val tripStatus: String = "accepted",
    val passengerName: String = "",
    val passengerPhone: String = "",
    val passengerProfileId: String = "",
    val passengerRating: Double = 10.0,
    val originAddress: String = "",
    val destinationAddress: String = "",
    val originLat: Double? = null,
    val originLng: Double? = null,
    val destinationLat: Double? = null,
    val destinationLng: Double? = null,
    val finalFare: Double = 0.0,
    val distanceKm: Double? = null,
    val durationMin: Int? = null,
    val paymentMethod: String = "efectivo",
    val expectedPin: String? = null,
    val enteredPin: String = "",
    val pinVerified: Boolean = false,
    val pinError: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

sealed class DriverActiveTripEvent {
    object TripCompleted : DriverActiveTripEvent()
    object TripCancelled : DriverActiveTripEvent()
}

@HiltViewModel
class DriverActiveTripViewModel @Inject constructor(
    private val supabaseClientProvider: SupabaseClientProvider,
    private val tripRepository: TripRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DriverActiveTripUiState())
    val uiState: StateFlow<DriverActiveTripUiState> = _uiState

    private val _events = MutableStateFlow<DriverActiveTripEvent?>(null)
    val events: StateFlow<DriverActiveTripEvent?> = _events

    private var tripChannel: RealtimeChannel? = null
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun loadTrip(tripId: String) {
        _uiState.update { it.copy(tripId = tripId, isLoading = true, error = null) }
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client
                val trip = client.postgrest["trips"]
                    .select { filter { eq("id", tripId) } }
                    .decodeSingle<JsonObject>()

                val passengerId = trip["passenger_id"]?.jsonPrimitive?.contentOrNull ?: ""
                val profile = if (passengerId.isNotEmpty()) {
                    runCatching {
                        client.postgrest["profiles"]
                            .select { filter { eq("id", passengerId) } }
                            .decodeSingle<JsonObject>()
                    }.getOrNull()
                } else null

                val paymentRaw = trip["payment_method"]?.jsonPrimitive?.contentOrNull ?: "cash"
                val paymentLabel = when (paymentRaw.lowercase()) {
                    "balance", "wallet" -> "billetera"
                    "card" -> "tarjeta"
                    else -> "efectivo"
                }

                val loadedStatus = trip["status"]?.jsonPrimitive?.contentOrNull ?: "accepted"
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        tripStatus = loadedStatus,
                        passengerName = profile?.get("full_name")?.jsonPrimitive?.contentOrNull ?: "Pasajero",
                        passengerPhone = profile?.get("phone")?.jsonPrimitive?.contentOrNull ?: "",
                        passengerProfileId = passengerId,
                        passengerRating = profile?.get("avg_rating")?.jsonPrimitive?.doubleOrNull ?: 10.0,
                        originAddress = trip["origin_address"]?.jsonPrimitive?.contentOrNull ?: "",
                        destinationAddress = trip["destination_address"]?.jsonPrimitive?.contentOrNull ?: "",
                        originLat = trip["origin_lat"]?.jsonPrimitive?.doubleOrNull,
                        originLng = trip["origin_lng"]?.jsonPrimitive?.doubleOrNull,
                        destinationLat = trip["destination_lat"]?.jsonPrimitive?.doubleOrNull,
                        destinationLng = trip["destination_lng"]?.jsonPrimitive?.doubleOrNull,
                        finalFare = trip["calculated_fare"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                        distanceKm = trip["estimated_distance_km"]?.jsonPrimitive?.doubleOrNull,
                        durationMin = trip["estimated_duration_min"]?.jsonPrimitive?.doubleOrNull?.toInt(),
                        paymentMethod = paymentLabel,
                        expectedPin = null,
                        pinVerified = trip["pin_verified"]?.jsonPrimitive?.booleanOrNull ?: false,
                    )
                }

                if (loadedStatus == "cancelled") {
                    clearLocationServiceTrip()
                    _events.value = DriverActiveTripEvent.TripCancelled
                    return@runCatching
                }

                subscribeToTripChanges(tripId)
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.toUserFriendlyMessage()) }
            }
        }
    }

    private var pollingJob: Job? = null

    private fun subscribeToTripChanges(tripId: String) {
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client
                val channel = client.realtime.channel("driver-trip-$tripId")
                tripChannel = channel
                val flow = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
                    table = "trips"
                    filter(FilterOperation("id", FilterOperator.EQ, tripId))
                }
                channel.subscribe()
                flow.collect { update ->
                    val newStatus = update.record["status"]?.jsonPrimitive?.contentOrNull ?: return@collect
                    _uiState.update { it.copy(tripStatus = newStatus) }
                    if (newStatus == "cancelled") {
                        clearLocationServiceTrip()
                        _events.value = DriverActiveTripEvent.TripCancelled
                    }
                }
            }
        }
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            val client = supabaseClientProvider.client
            while (isActive) {
                delay(3_000L)
                runCatching {
                    val trip = client.postgrest["trips"]
                        .select { filter { eq("id", tripId) } }
                        .decodeSingle<JsonObject>()
                    val newStatus = trip["status"]?.jsonPrimitive?.contentOrNull
                    if (newStatus != null && newStatus != _uiState.value.tripStatus) {
                        _uiState.update { it.copy(tripStatus = newStatus) }
                    }
                    if (newStatus == "cancelled") {
                        clearLocationServiceTrip()
                        _events.value = DriverActiveTripEvent.TripCancelled
                        return@launch
                    } else if (newStatus == "completed") {
                        return@launch
                    }
                }
            }
        }
    }

    fun cancelTrip(tripId: String, reason: String = "Cancelado por el conductor") {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val client = supabaseClientProvider.client
                client.postgrest["trips"].update(
                    buildJsonObject {
                        put("status", "cancelled")
                        put("cancel_reason", reason.ifBlank { "Cancelado por el conductor" })
                    }
                ) {
                    filter { eq("id", tripId) }
                }
                notifyTripStatus(tripId, "trip_cancelled")
                clearLocationServiceTrip()
                _uiState.update { it.copy(isLoading = false, tripStatus = "cancelled") }
                _events.value = DriverActiveTripEvent.TripCancelled
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.toUserFriendlyMessage("No se pudo cancelar el viaje")) }
            }
        }
    }

    private fun clearLocationServiceTrip() {
        runCatching {
            context.startService(Intent(context, LocationBroadcastService::class.java).apply {
                action = LocationBroadcastService.ACTION_CLEAR_TRIP
            })
        }
    }

    fun onPinDigit(digit: String) {
        _uiState.update { state ->
            if (state.enteredPin.length >= 4) state
            else state.copy(enteredPin = state.enteredPin + digit, pinError = null)
        }
    }

    fun onPinBackspace() {
        _uiState.update { state ->
            if (state.enteredPin.isEmpty()) state
            else state.copy(enteredPin = state.enteredPin.dropLast(1), pinError = null)
        }
    }

    fun markArrived(tripId: String) {
        updateTripStatus(tripId, "driver_arrived")
        notifyTripStatus(tripId, "driver_arrived")
    }

    fun verifyPinAndStartTrip(tripId: String) {
        val state = _uiState.value
        if (state.enteredPin.length < 4) {
            _uiState.update { it.copy(pinError = "Ingresa los 4 dígitos del PIN") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, pinError = null) }
            tripRepository.verifyTripPin(tripId, state.enteredPin)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            tripStatus = "in_progress",
                            pinVerified = true,
                            pinError = null,
                        )
                    }
                    val intent = Intent(context, LocationBroadcastService::class.java).apply {
                        action = LocationBroadcastService.ACTION_UPDATE_TRIP
                        putExtra(LocationBroadcastService.EXTRA_TRIP_ID, tripId)
                    }
                    context.startService(intent)
                    notifyTripStatus(tripId, "trip_started")
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pinError = e.toUserFriendlyMessage("PIN incorrecto. Pídele nuevamente su código al pasajero."),
                            enteredPin = "",
                        )
                    }
                }
        }
    }

    fun finishTrip(tripId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val client = supabaseClientProvider.client
                // Primero procesar pago y marcar viaje como completado en backend
                client.functions.invoke(
                    function = "process-payment",
                    body = buildJsonObject {
                        put("trip_id", tripId)
                    },
                )
                // Luego notificar al pasajero que el viaje finalizó
                runCatching {
                    client.functions.invoke(
                        function = "notify-trip-status",
                        body = buildJsonObject {
                            put("trip_id", tripId)
                            put("event_type", "trip_completed")
                        },
                    )
                }
                context.startService(Intent(context, LocationBroadcastService::class.java).apply {
                    action = LocationBroadcastService.ACTION_CLEAR_TRIP
                })
                _uiState.update { it.copy(isLoading = false) }
                _events.value = DriverActiveTripEvent.TripCompleted
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.toUserFriendlyMessage()) }
            }
        }
    }

    private fun notifyTripStatus(tripId: String, eventType: String) {
        viewModelScope.launch {
            runCatching {
                supabaseClientProvider.client.functions.invoke(
                    function = "notify-trip-status",
                    body = buildJsonObject {
                        put("trip_id", tripId)
                        put("event_type", eventType)
                    },
                )
            }
        }
    }

    private fun updateTripStatus(tripId: String, status: String, pinVerified: Boolean = false) {
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client
                val now = java.time.Instant.now().toString()
                val updates = buildJsonObject {
                    put("status", status)
                    when (status) {
                        "driver_arrived" -> put("driver_arrived_at", now)
                        "in_progress" -> {
                            put("started_at", now)
                            if (pinVerified) put("pin_verified", true)
                        }
                    }
                }
                client.postgrest["trips"].update(updates) {
                    filter { eq("id", tripId) }
                }
                _uiState.update {
                    it.copy(
                        tripStatus = status,
                        pinVerified = it.pinVerified || pinVerified,
                        pinError = null,
                    )
                }
            }.onFailure { e ->
                _uiState.update { it.copy(error = e.toUserFriendlyMessage()) }
            }
        }
    }

    fun consumeEvent() { _events.value = null }
    fun clearError() = _uiState.update { it.copy(error = null) }

    override fun onCleared() {
        super.onCleared()
        val ch = tripChannel
        tripChannel = null
        if (ch != null) {
            cleanupScope.launch {
                runCatching { supabaseClientProvider.client.realtime.removeChannel(ch) }
                cleanupScope.cancel()
            }
        } else {
            cleanupScope.cancel()
        }
    }
}
