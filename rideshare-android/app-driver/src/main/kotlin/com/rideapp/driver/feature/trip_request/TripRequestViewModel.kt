package com.rideapp.driver.feature.trip_request

import com.rideapp.core.util.toUserFriendlyMessage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.data.remote.SupabaseClientProvider
import com.rideapp.core.domain.model.TripRequest
import com.rideapp.core.domain.model.VehicleType
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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

data class TripRequestUiState(
    val tripRequest: TripRequest? = null,
    val originLat: Double = -0.9938,
    val originLng: Double = -77.8129,
    val timerProgress: Float = 1f,
    val timerSeconds: Int = 15,
    val isAccepting: Boolean = false,
    val isRejecting: Boolean = false,
    val error: String? = null,
)

sealed class TripRequestEvent {
    data class Accepted(val tripId: String) : TripRequestEvent()
    object Rejected : TripRequestEvent()
    object Timeout : TripRequestEvent()
}

@HiltViewModel
class TripRequestViewModel @Inject constructor(
    private val supabaseClientProvider: SupabaseClientProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TripRequestUiState())
    val uiState: StateFlow<TripRequestUiState> = _uiState

    private val _events = MutableStateFlow<TripRequestEvent?>(null)
    val events: StateFlow<TripRequestEvent?> = _events

    private var timerJob: Job? = null

    fun loadTripRequest(
        tripId: String,
        originAddress: String,
        destinationAddress: String,
        estimatedFare: Double,
        vehicleType: String,
    ) {
        val vehicleTypeEnum = runCatching {
            VehicleType.valueOf(vehicleType.uppercase())
        }.getOrDefault(VehicleType.TAXI)

        val request = TripRequest(
            tripId = tripId,
            originAddress = originAddress,
            destinationAddress = destinationAddress,
            estimatedDistanceKm = 0.0,
            estimatedFare = estimatedFare,
            vehicleType = vehicleTypeEnum,
        )
        _uiState.update { it.copy(tripRequest = request) }
        viewModelScope.launch {
            runCatching {
                val trip = supabaseClientProvider.client.postgrest["trips"]
                    .select { filter { eq("id", tripId) } }
                    .decodeSingle<JsonObject>()
                val status = trip["status"]?.jsonPrimitive?.contentOrNull
                val isOpen = status == null || status == "requested" || status == "searching"
                if (!isOpen) {
                    // El viaje ya fue aceptado, cancelado o expiró: cerrar pantalla sin bucle
                    timerJob?.cancel()
                    _events.value = TripRequestEvent.Timeout
                    return@launch
                }
                val lat = trip["origin_lat"]?.jsonPrimitive?.doubleOrNull
                val lng = trip["origin_lng"]?.jsonPrimitive?.doubleOrNull
                if (lat != null && lng != null) {
                    _uiState.update { it.copy(originLat = lat, originLng = lng) }
                }
            }
        }
        startTimer(tripId)
    }

    private fun startTimer(tripId: String) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var seconds = 35
            _uiState.update { it.copy(timerSeconds = seconds, timerProgress = 1f) }
            while (seconds > 0) {
                delay(1000)
                seconds--
                _uiState.update { it.copy(timerSeconds = seconds, timerProgress = seconds / 35f) }
            }
            rejectInternal(tripId, timeout = true)
        }
    }

    fun acceptTrip(tripId: String) {
        timerJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(isAccepting = true, error = null) }
            runCatching {
                val client = supabaseClientProvider.client
                val uid = client.auth.currentUserOrNull()?.id ?: error("Usuario no autenticado")

                // Verificar que el viaje siga disponible ('requested' o 'searching') antes de aceptarlo
                val currentTrip = client.postgrest["trips"]
                    .select { filter { eq("id", tripId) } }
                    .decodeSingle<JsonObject>()
                val currentStatus = currentTrip["status"]?.jsonPrimitive?.contentOrNull
                if (currentStatus != "requested" && currentStatus != "searching") {
                    _events.value = TripRequestEvent.Timeout
                    return@launch
                }

                val driver = client.postgrest["drivers"]
                    .select { filter { eq("profile_id", uid) } }
                    .decodeSingle<JsonObject>()
                val driverId = driver["id"]?.jsonPrimitive?.contentOrNull
                    ?: error("Conductor no encontrado")
                val now = java.time.Instant.now().toString()

                client.postgrest["trips"].update(
                    buildJsonObject {
                        put("driver_id", driverId)
                        put("status", "accepted")
                        put("accepted_at", now)
                    }
                ) {
                    filter {
                        eq("id", tripId)
                        eq("status", currentStatus)
                    }
                }

                client.postgrest["trip_assignments"].update(
                    buildJsonObject {
                        put("response", "accepted")
                        put("responded_at", now)
                    }
                ) {
                    filter {
                        eq("trip_id", tripId)
                        eq("driver_id", driverId)
                    }
                }

                _events.value = TripRequestEvent.Accepted(tripId)
            }.onFailure { e ->
                _uiState.update { it.copy(isAccepting = false, error = e.toUserFriendlyMessage()) }
            }
        }
    }

    fun rejectTrip(tripId: String) {
        timerJob?.cancel()
        viewModelScope.launch { rejectInternal(tripId, timeout = false) }
    }

    private suspend fun rejectInternal(tripId: String, timeout: Boolean) {
        _uiState.update { it.copy(isRejecting = true) }
        runCatching {
            val client = supabaseClientProvider.client
            val uid = client.auth.currentUserOrNull()?.id ?: return
            val driver = client.postgrest["drivers"]
                .select { filter { eq("profile_id", uid) } }
                .decodeSingle<JsonObject>()
            val driverId = driver["id"]?.jsonPrimitive?.contentOrNull ?: return

            client.postgrest["trip_assignments"].update(
                buildJsonObject {
                    put("response", if (timeout) "timeout" else "rejected")
                    put("responded_at", java.time.Instant.now().toString())
                }
            ) {
                filter {
                    eq("trip_id", tripId)
                    eq("driver_id", driverId)
                }
            }
        }
        _events.value = if (timeout) TripRequestEvent.Timeout else TripRequestEvent.Rejected
    }

    fun consumeEvent() { _events.value = null }
}
