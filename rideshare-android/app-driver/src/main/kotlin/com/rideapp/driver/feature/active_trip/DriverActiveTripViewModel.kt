package com.rideapp.driver.feature.active_trip

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.data.remote.SupabaseClientProvider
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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject

data class DriverActiveTripUiState(
    val tripId: String = "",
    val tripStatus: String = "accepted",
    val passengerName: String = "",
    val passengerPhone: String = "",
    val passengerProfileId: String = "",
    val originAddress: String = "",
    val destinationAddress: String = "",
    val originLat: Double? = null,
    val originLng: Double? = null,
    val destinationLat: Double? = null,
    val destinationLng: Double? = null,
    val finalFare: Double = 0.0,
    val isLoading: Boolean = false,
    val error: String? = null,
)

sealed class DriverActiveTripEvent {
    object TripCompleted : DriverActiveTripEvent()
}

@HiltViewModel
class DriverActiveTripViewModel @Inject constructor(
    private val supabaseClientProvider: SupabaseClientProvider,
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

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        tripStatus = trip["status"]?.jsonPrimitive?.contentOrNull ?: "accepted",
                        passengerName = profile?.get("full_name")?.jsonPrimitive?.contentOrNull ?: "Pasajero",
                        passengerPhone = profile?.get("phone")?.jsonPrimitive?.contentOrNull ?: "",
                        passengerProfileId = passengerId,
                        originAddress = trip["origin_address"]?.jsonPrimitive?.contentOrNull ?: "",
                        destinationAddress = trip["destination_address"]?.jsonPrimitive?.contentOrNull ?: "",
                        originLat = trip["origin_lat"]?.jsonPrimitive?.doubleOrNull,
                        originLng = trip["origin_lng"]?.jsonPrimitive?.doubleOrNull,
                        destinationLat = trip["destination_lat"]?.jsonPrimitive?.doubleOrNull,
                        destinationLng = trip["destination_lng"]?.jsonPrimitive?.doubleOrNull,
                        finalFare = trip["calculated_fare"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                    )
                }

                subscribeToTripChanges(tripId)
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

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
                }
            }
        }
    }

    fun markArrived(tripId: String) {
        updateTripStatus(tripId, "driver_arrived")
        notifyTripStatus(tripId, "driver_arrived")
    }

    fun startTrip(tripId: String) {
        updateTripStatus(tripId, "in_progress")
        val intent = Intent(context, LocationBroadcastService::class.java).apply {
            action = LocationBroadcastService.ACTION_UPDATE_TRIP
            putExtra(LocationBroadcastService.EXTRA_TRIP_ID, tripId)
        }
        context.startService(intent)
    }

    fun finishTrip(tripId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val client = supabaseClientProvider.client
                runCatching {
                    client.functions.invoke(
                        function = "notify-trip-status",
                        body = buildJsonObject {
                            put("trip_id", tripId)
                            put("event_type", "trip_completed")
                        },
                    )
                }
                client.functions.invoke(
                    function = "process-payment",
                    body = buildJsonObject {
                        put("trip_id", tripId)
                    },
                )
                context.startService(Intent(context, LocationBroadcastService::class.java).apply {
                    action = LocationBroadcastService.ACTION_CLEAR_TRIP
                })
                _uiState.update { it.copy(isLoading = false) }
                _events.value = DriverActiveTripEvent.TripCompleted
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message) }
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

    private fun updateTripStatus(tripId: String, status: String) {
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client
                val now = java.time.Instant.now().toString()
                val updates = buildJsonObject {
                    put("status", status)
                    when (status) {
                        "driver_arrived" -> put("driver_arrived_at", now)
                        "in_progress" -> put("started_at", now)
                    }
                }
                client.postgrest["trips"].update(updates) {
                    filter { eq("id", tripId) }
                }
                _uiState.update { it.copy(tripStatus = status) }
            }.onFailure { e ->
                _uiState.update { it.copy(error = e.message) }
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
