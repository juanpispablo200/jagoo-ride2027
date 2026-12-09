package com.rideapp.passenger.feature.active_trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.rideapp.core.data.remote.SupabaseClientProvider
import dagger.hilt.android.lifecycle.HiltViewModel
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

    fun loadTrip(tripId: String) {
        _uiState.update { it.copy(tripId = tripId, isLoading = true) }
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client

                val trip = client.postgrest["trips"]
                    .select { filter { eq("id", tripId) } }
                    .decodeSingle<Map<String, Any?>>()

                val driverId = trip["driver_id"] as? String ?: return@runCatching
                val driver = client.postgrest["drivers"]
                    .select { filter { eq("id", driverId) } }
                    .decodeSingle<Map<String, Any?>>()

                val driverProfileId = driver["profile_id"] as? String ?: ""
                val driverProfile = client.postgrest["profiles"]
                    .select { filter { eq("id", driverProfileId) } }
                    .decodeSingle<Map<String, Any?>>()

                val driverInfo = DriverInfo(
                    name = driverProfile["full_name"] as? String ?: "",
                    profileId = driverProfileId,
                    phone = driverProfile["phone"] as? String ?: "",
                    avatarUrl = driverProfile["avatar_url"] as? String,
                    avgRating = (driver["avg_rating"] as? Double) ?: 5.0,
                    licensePlate = driver["license_plate"] as? String ?: "",
                    vehicleType = driver["vehicle_type"] as? String ?: "taxi",
                    vehicleModel = driver["vehicle_model"] as? String ?: "",
                    vehicleColor = driver["vehicle_color"] as? String ?: "",
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        tripStatus = trip["status"] as? String ?: "accepted",
                        driverInfo = driverInfo,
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
                val flow = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
                    table = "trips"
                    filter = "id=eq.$tripId"
                }
                channel.subscribe()
                flow.collect { update ->
                    val newStatus = update.record["status"] as? String ?: return@collect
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
                val flow = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                    table = "trip_locations"
                    filter = "trip_id=eq.$tripId"
                }
                channel.subscribe()
                flow.collect { insert ->
                    val lat = insert.record["lat"] as? Double ?: return@collect
                    val lng = insert.record["lng"] as? Double ?: return@collect
                    _uiState.update { it.copy(driverLocation = LatLng(lat, lng)) }
                }
            }
        }
    }

    fun consumeEvent() { _events.value = null }
    fun clearError() = _uiState.update { it.copy(error = null) }
}
