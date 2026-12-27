package com.rideapp.passenger.feature.active_trip

import com.rideapp.core.util.toUserFriendlyMessage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import com.rideapp.core.data.remote.SupabaseClientProvider
import com.rideapp.core.domain.usecase.trip.CancelTripUseCase
import com.rideapp.passenger.data.remote.directions.DirectionsApiService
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
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class DriverInfo(
    val name: String = "",
    val profileId: String = "",
    val phone: String = "",
    val avatarUrl: String? = null,
    val avgRating: Double = 10.0,
    val licensePlate: String = "",
    val vehicleType: String = "taxi",
    val vehicleModel: String = "",
    val vehicleColor: String = "",
)

data class ActiveTripUiState(
    val tripId: String = "",
    val tripStatus: String = "accepted",
    val pinCode: String = "",
    val driverInfo: DriverInfo = DriverInfo(),
    val driverLocation: LatLng? = null,
    val originLocation: LatLng? = null,
    val destinationLocation: LatLng? = null,
    val originAddress: String = "",
    val destinationAddress: String = "",
    val routePoints: List<LatLng> = emptyList(),
    val etaMinutes: Int? = null,
    val distanceMeters: Int? = null,
    val initialDistanceMeters: Int? = null,
    val isLoading: Boolean = false,
    val isCancelling: Boolean = false,
    val error: String? = null,
)

sealed class ActiveTripEvent {
    object TripCompleted : ActiveTripEvent()
    object TripCancelled : ActiveTripEvent()
}

@HiltViewModel
class ActiveTripViewModel @Inject constructor(
    private val supabaseClientProvider: SupabaseClientProvider,
    private val cancelTripUseCase: CancelTripUseCase,
    private val directionsApiService: DirectionsApiService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActiveTripUiState())
    val uiState: StateFlow<ActiveTripUiState> = _uiState

    private val _events = MutableStateFlow<ActiveTripEvent?>(null)
    val events: StateFlow<ActiveTripEvent?> = _events

    private var statusChannel: RealtimeChannel? = null
    private var locationChannel: RealtimeChannel? = null
    private var pollingJob: Job? = null
    private var lastRoutedOrigin: LatLng? = null
    private var lastRoutedStatus: String? = null
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun loadTrip(tripId: String) {
        _uiState.update { it.copy(tripId = tripId, isLoading = true, error = null) }
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client

                val trip = client.postgrest["trips"]
                    .select { filter { eq("id", tripId) } }
                    .decodeSingle<JsonObject>()

                val driverId = trip["driver_id"]?.jsonPrimitive?.contentOrNull
                if (driverId.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "Aún no hay un conductor asignado a este viaje. Pulsa reintentar.",
                        )
                    }
                    return@runCatching
                }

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
                    avgRating = driver["avg_rating"]?.jsonPrimitive?.doubleOrNull ?: 10.0,
                    licensePlate = driver["license_plate"]?.jsonPrimitive?.contentOrNull ?: "",
                    vehicleType = driver["vehicle_type"]?.jsonPrimitive?.contentOrNull
                        ?: trip["vehicle_type"]?.jsonPrimitive?.contentOrNull
                        ?: "taxi",
                    vehicleModel = driver["vehicle_model"]?.jsonPrimitive?.contentOrNull ?: "",
                    vehicleColor = driver["vehicle_color"]?.jsonPrimitive?.contentOrNull ?: "",
                )

                val initialLat = driver["current_lat"]?.jsonPrimitive?.doubleOrNull
                val initialLng = driver["current_lng"]?.jsonPrimitive?.doubleOrNull
                val initialDriverLoc = if (initialLat != null && initialLng != null) {
                    LatLng(initialLat, initialLng)
                } else null

                val origLat = trip["origin_lat"]?.jsonPrimitive?.doubleOrNull
                val origLng = trip["origin_lng"]?.jsonPrimitive?.doubleOrNull
                val originLoc = if (origLat != null && origLng != null) LatLng(origLat, origLng) else null

                val destLat = trip["destination_lat"]?.jsonPrimitive?.doubleOrNull
                val destLng = trip["destination_lng"]?.jsonPrimitive?.doubleOrNull
                val destLoc = if (destLat != null && destLng != null) LatLng(destLat, destLng) else null

                val initialStatus = trip["status"]?.jsonPrimitive?.contentOrNull ?: "accepted"
                val tripPin = trip["pin_code"]?.jsonPrimitive?.contentOrNull ?: ""

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        tripStatus = initialStatus,
                        pinCode = tripPin,
                        driverInfo = driverInfo,
                        driverLocation = initialDriverLoc ?: it.driverLocation,
                        originLocation = originLoc ?: it.originLocation,
                        destinationLocation = destLoc ?: it.destinationLocation,
                        originAddress = trip["origin_address"]?.jsonPrimitive?.contentOrNull ?: "",
                        destinationAddress = trip["destination_address"]?.jsonPrimitive?.contentOrNull ?: "",
                    )
                }

                if (initialStatus == "completed") {
                    val alreadyRated = runCatching {
                        client.postgrest["ratings"]
                            .select { filter { eq("trip_id", tripId) } }
                            .decodeList<JsonObject>()
                            .isNotEmpty()
                    }.getOrDefault(false)
                    _events.value = if (alreadyRated) ActiveTripEvent.TripCancelled else ActiveTripEvent.TripCompleted
                    return@launch
                } else if (initialStatus == "cancelled" || initialStatus == "no_driver_found") {
                    _events.value = ActiveTripEvent.TripCancelled
                    return@launch
                }

                refreshRouteIfNeeded(force = true)
                subscribeToTripStatus(tripId)
                subscribeToDriverLocation(tripId)
                startTripPolling(tripId, driverId)
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.toUserFriendlyMessage()) }
            }
        }
    }

    private fun refreshRouteIfNeeded(force: Boolean = false) {
        val state = _uiState.value
        val from = state.driverLocation ?: state.originLocation ?: return
        val to = if (state.tripStatus == "in_progress") {
            state.destinationLocation ?: return
        } else {
            state.originLocation ?: return
        }

        val movedMeters = lastRoutedOrigin?.let { haversineMeters(it, from) } ?: Double.MAX_VALUE
        if (!force && lastRoutedStatus == state.tripStatus && movedMeters < 35.0) {
            updateLiveMetrics(from, to)
            return
        }

        lastRoutedOrigin = from
        lastRoutedStatus = state.tripStatus

        viewModelScope.launch {
            val result = directionsApiService.getDirections(
                originLat = from.latitude,
                originLng = from.longitude,
                destLat = to.latitude,
                destLng = to.longitude,
            )
            result.onSuccess { dir ->
                val decoded = runCatching { PolyUtil.decode(dir.encodedPolyline) }
                    .getOrDefault(emptyList())
                val points = if (decoded.size >= 2) decoded else listOf(from, to)
                val distM = max(0, (dir.distanceKm * 1000.0).roundToInt())
                val eta = max(1, dir.durationMin.roundToInt())
                _uiState.update { cur ->
                    cur.copy(
                        routePoints = points,
                        distanceMeters = distM,
                        etaMinutes = eta,
                        initialDistanceMeters = cur.initialDistanceMeters ?: max(distM, 100),
                    )
                }
            }.onFailure {
                val distM = haversineMeters(from, to).roundToInt()
                val eta = max(1, (distM / 400.0).roundToInt())
                _uiState.update { cur ->
                    cur.copy(
                        routePoints = listOf(from, to),
                        distanceMeters = distM,
                        etaMinutes = eta,
                        initialDistanceMeters = cur.initialDistanceMeters ?: max(distM, 100),
                    )
                }
            }
        }
    }

    private fun updateLiveMetrics(from: LatLng, to: LatLng) {
        val distM = haversineMeters(from, to).roundToInt()
        val eta = max(1, (distM / 400.0).roundToInt())
        _uiState.update { cur ->
            cur.copy(
                distanceMeters = distM,
                etaMinutes = eta,
                initialDistanceMeters = cur.initialDistanceMeters ?: max(distM, 100),
            )
        }
    }

    private fun haversineMeters(a: LatLng, b: LatLng): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLng = Math.toRadians(b.longitude - a.longitude)
        val sinLat = sin(dLat / 2)
        val sinLng = sin(dLng / 2)
        val h = sinLat * sinLat + cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sinLng * sinLng
        return 2 * r * atan2(sqrt(h), sqrt(1 - h))
    }

    private fun startTripPolling(tripId: String, driverId: String) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            val client = supabaseClientProvider.client
            while (isActive) {
                delay(2_500L)
                runCatching {
                    val trip = client.postgrest["trips"]
                        .select { filter { eq("id", tripId) } }
                        .decodeSingle<JsonObject>()
                    val newStatus = trip["status"]?.jsonPrimitive?.contentOrNull
                    val statusChanged = newStatus != null && newStatus != _uiState.value.tripStatus
                    if (newStatus != null) {
                        _uiState.update { it.copy(tripStatus = newStatus) }
                        when (newStatus) {
                            "completed" -> {
                                _events.value = ActiveTripEvent.TripCompleted
                                return@launch
                            }
                            "cancelled" -> {
                                _events.value = ActiveTripEvent.TripCancelled
                                return@launch
                            }
                        }
                    }
                    val driver = client.postgrest["drivers"]
                        .select { filter { eq("id", driverId) } }
                        .decodeSingle<JsonObject>()
                    val lat = driver["current_lat"]?.jsonPrimitive?.doubleOrNull
                    val lng = driver["current_lng"]?.jsonPrimitive?.doubleOrNull
                    if (lat != null && lng != null) {
                        _uiState.update { it.copy(driverLocation = LatLng(lat, lng)) }
                    }
                    refreshRouteIfNeeded(force = statusChanged)
                }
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
                    val changed = newStatus != _uiState.value.tripStatus
                    _uiState.update { it.copy(tripStatus = newStatus) }
                    if (changed) refreshRouteIfNeeded(force = true)
                    when (newStatus) {
                        "completed" -> _events.value = ActiveTripEvent.TripCompleted
                        "cancelled" -> _events.value = ActiveTripEvent.TripCancelled
                    }
                }
            }
        }
    }

    fun cancelActiveTrip(reason: String = "Cancelado por el pasajero") {
        val id = _uiState.value.tripId
        if (id.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCancelling = true, error = null) }
            cancelTripUseCase(id, reason)
                .onSuccess {
                    _uiState.update { it.copy(isCancelling = false) }
                    _events.value = ActiveTripEvent.TripCancelled
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isCancelling = false, error = e.toUserFriendlyMessage("No se pudo cancelar el viaje"))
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
                    refreshRouteIfNeeded(force = false)
                }
            }
        }
    }

    fun consumeEvent() { _events.value = null }
    fun clearError() = _uiState.update { it.copy(error = null) }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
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
