package com.rideapp.passenger.feature.active_trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.rideapp.core.data.remote.SupabaseClientProvider
import dagger.hilt.android.lifecycle.HiltViewModel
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
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

data class DriverInfo(
    val name: String = "",
    val profileId: String = "",
    val phone: String = "",
    val avatarUrl: String? = null,
    val avgRating: Double = 5.0,
    val licensePlate: String = "",
    val vehicleType: String = "taxi",
    val vehicleModel: String = "",
    val vehicleColor: String = "",
)

data class ActiveTripUiState(
    val tripId: String = "",
    val tripStatus: String = "accepted",
    val driverInfo: DriverInfo = DriverInfo(),
    val driverLocation: LatLng? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

sealed class ActiveTripEvent {
    object TripCompleted : ActiveTripEvent()
}

@HiltViewModel
class ActiveTripViewModel @Inject constructor(
    private val supabaseClientProvider: SupabaseClientProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActiveTripUiState())
    val uiState: StateFlow<ActiveTripUiState> = _uiState

    private val _events = MutableStateFlow<ActiveTripEvent?>(null)
    val events: StateFlow<ActiveTripEvent?> = _events

    private var statusChannel: RealtimeChannel? = null
    private var locationChannel: RealtimeChannel? = null
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun loadTrip(tripId: String) {
        _uiState.update { it.copy(tripId = tripId, isLoading = true, error = null) }
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client

                val trip = client.postgrest["trips"]
                    .select { filter { eq("id", tripId) } }
                    .decodeSingle<JsonObject>()

                val driverId = trip["driver_id"]?.jsonPrimitive?.contentOrNull ?: return@runCatching
                val driver = client.postgrest["drivers"]
                    .select { filter { eq("id", driverId) } }
                    .decodeSingle<JsonObject>()

                val driverProfileId = driver["profile_id"]?.jsonPrimitive?.contentOrNull ?: ""
                val driverProfile = if (driverProfileId.isNotEmpty()) {
                    runCatching {
                        client.postgrest["profiles"]
                            .select { filter { eq("id", driverProfileId) } }
                            .decodeSingle<JsonObject>()
                    }.getOrNull()
                } else null

                val driverInfo = DriverInfo(
                    name = driverProfile?.get("full_name")?.jsonPrimitive?.contentOrNull ?: "Conductor",
                    profileId = driverProfileId,
                    phone = driverProfile?.get("phone")?.jsonPrimitive?.contentOrNull ?: "",
                    avatarUrl = driverProfile?.get("avatar_url")?.jsonPrimitive?.contentOrNull,
                    avgRating = driver["avg_rating"]?.jsonPrimitive?.doubleOrNull ?: 5.0,
                    licensePlate = driver["license_plate"]?.jsonPrimitive?.contentOrNull ?: "",
                    vehicleType = driver["vehicle_type"]?.jsonPrimitive?.contentOrNull ?: "taxi",
                    vehicleModel = driver["vehicle_model"]?.jsonPrimitive?.contentOrNull ?: "",
                    vehicleColor = driver["vehicle_color"]?.jsonPrimitive?.contentOrNull ?: "",
                )

                val initialLat = driver["current_lat"]?.jsonPrimitive?.doubleOrNull
                val initialLng = driver["current_lng"]?.jsonPrimitive?.doubleOrNull
                val initialLocation = if (initialLat != null && initialLng != null) {
                    LatLng(initialLat, initialLng)
                } else null

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        tripStatus = trip["status"]?.jsonPrimitive?.contentOrNull ?: "accepted",
                        driverInfo = driverInfo,
                        driverLocation = initialLocation ?: it.driverLocation,
                    )
                }

                subscribeToTripStatus(tripId)
                subscribeToDriverLocation(tripId)
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    private fun subscribeToTripStatus(tripId: String) {
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client
                val channel = client.realtime.channel("passenger-trip-status-$tripId")
                statusChannel = channel
                val flow = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
                    table = "trips"
                    filter(FilterOperation("id", FilterOperator.EQ, tripId))
                }
                channel.subscribe()
                flow.collect { update ->
                    val newStatus = update.record["status"]?.jsonPrimitive?.contentOrNull ?: return@collect
                    _uiState.update { it.copy(tripStatus = newStatus) }
                    if (newStatus == "completed" || newStatus == "cancelled") {
                        _events.value = ActiveTripEvent.TripCompleted
                    }
                }
            }
        }
    }

    private fun subscribeToDriverLocation(tripId: String) {
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client
                val channel = client.realtime.channel("passenger-driver-location-$tripId")
                locationChannel = channel
                val flow = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                    table = "trip_locations"
                    filter(FilterOperation("trip_id", FilterOperator.EQ, tripId))
                }
                channel.subscribe()
                flow.collect { insert ->
                    val lat = insert.record["lat"]?.jsonPrimitive?.doubleOrNull ?: return@collect
                    val lng = insert.record["lng"]?.jsonPrimitive?.doubleOrNull ?: return@collect
                    _uiState.update { it.copy(driverLocation = LatLng(lat, lng)) }
                }
            }
        }
    }

    fun consumeEvent() { _events.value = null }
    fun clearError() = _uiState.update { it.copy(error = null) }

    override fun onCleared() {
        super.onCleared()
        val ch1 = statusChannel
        val ch2 = locationChannel
        statusChannel = null
        locationChannel = null
        if (ch1 != null || ch2 != null) {
            cleanupScope.launch {
                ch1?.let { runCatching { supabaseClientProvider.client.realtime.removeChannel(it) } }
                ch2?.let { runCatching { supabaseClientProvider.client.realtime.removeChannel(it) } }
                cleanupScope.cancel()
            }
        } else {
            cleanupScope.cancel()
        }
    }
}
