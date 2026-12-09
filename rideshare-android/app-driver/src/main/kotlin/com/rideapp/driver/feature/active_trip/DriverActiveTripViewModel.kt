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
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DriverActiveTripUiState(
    val tripId: String = "",
    val tripStatus: String = "accepted",
    val passengerName: String = "",
    val passengerPhone: String = "",
    val passengerProfileId: String = "",
    val originAddress: String = "",
    val destinationAddress: String = "",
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

    fun loadTrip(tripId: String) {
        _uiState.update { it.copy(tripId = tripId, isLoading = true) }
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client
                val trip = client.postgrest["trips"]
                    .select { filter { eq("id", tripId) } }
                    .decodeSingle<Map<String, Any?>>()

                val passengerId = trip["passenger_id"] as? String ?: ""
                val profile = client.postgrest["profiles"]
                    .select { filter { eq("id", passengerId) } }
                    .decodeSingle<Map<String, Any?>>()

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        tripStatus = trip["status"] as? String ?: "accepted",
                        passengerName = profile["full_name"] as? String ?: "",
                        passengerPhone = profile["phone"] as? String ?: "",
                        passengerProfileId = passengerId,
                        originAddress = trip["origin_address"] as? String ?: "",
                        destinationAddress = trip["destination_address"] as? String ?: "",
                        finalFare = (trip["calculated_fare"] as? Double) ?: 0.0,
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
                val flow = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
                    table = "trips"
                    filter = "id=eq.$tripId"
                }
                channel.subscribe()
                flow.collect { update ->
                    val newStatus = update.record["status"] as? String ?: return@collect
                    _uiState.update { it.copy(tripStatus = newStatus) }
                }
            }
        }
    }

    fun markArrived(tripId: String) {
        updateTripStatus(tripId, "driver_arrived")
        // Notificar al pasajero vía Edge Function
        notifyTripStatus(tripId, "driver_arrived")
    }

    fun startTrip(tripId: String) {
        updateTripStatus(tripId, "in_progress")
        // Notificar al servicio de ubicación que hay un viaje en curso
        val intent = Intent(context, LocationBroadcastService::class.java).apply {
            action = LocationBroadcastService.ACTION_UPDATE_TRIP
            putExtra(LocationBroadcastService.EXTRA_TRIP_ID, tripId)
        }
        context.startService(intent)
    }

    fun finishTrip(tripId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching {
                val client = supabaseClientProvider.client
                // Notificar al pasajero que el viaje se completó
                runCatching {
                    client.functions.invoke(
                        function = "notify-trip-status",
                        body = mapOf("trip_id" to tripId, "event_type" to "trip_completed"),
                    )
                }
                // Invocar Edge Function process-payment
                client.functions.invoke(
                    function = "process-payment",
                    body = mapOf("trip_id" to tripId),
                )
                // Limpiar tripId del servicio de ubicación
                context.startService(Intent(context, LocationBroadcastService::class.java).apply {
                    action = LocationBroadcastService.ACTION_CLEAR_TRIP
                })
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
                    body = mapOf("trip_id" to tripId, "event_type" to eventType),
                )
            }
        }
    }

    private fun updateTripStatus(tripId: String, status: String) {
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client
                val updates = mutableMapOf<String, Any>("status" to status)
                when (status) {
                    "driver_arrived" -> updates["driver_arrived_at"] = java.time.Instant.now().toString()
                    "in_progress" -> updates["started_at"] = java.time.Instant.now().toString()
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
}
