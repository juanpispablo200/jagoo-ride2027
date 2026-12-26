package com.rideapp.driver.feature.status

import com.rideapp.core.util.toUserFriendlyMessage

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.messaging.FirebaseMessaging
import com.rideapp.core.data.remote.SupabaseClientProvider
import com.rideapp.driver.navigation.IncomingTripPayload
import com.rideapp.driver.service.LocationBroadcastService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.auth.auth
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject

data class DriverStatusUiState(
    val isOnline: Boolean = false,
    val driverName: String = "",
    val vehicleType: String = "taxi",
    val driverId: String = "",
    val earningsToday: Double = 0.0,
    val dailyGoal: Double = 20.0,
    val tripsToday: Int = 0,
    val distanceKmToday: Double = 0.0,
    val onlineMinutes: Int = 0,
    val currentLat: Double = -0.9938,
    val currentLng: Double = -77.8129,
    val ads: List<com.rideapp.core.domain.model.AdCampaign> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class DriverStatusViewModel @Inject constructor(
    private val supabaseClientProvider: SupabaseClientProvider,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val adCampaignRepository =
        com.rideapp.core.data.repository.AdCampaignRepository(supabaseClientProvider.client)

    private val _uiState = MutableStateFlow(DriverStatusUiState())
    val uiState: StateFlow<DriverStatusUiState> = _uiState

    private val _incomingTrip = MutableSharedFlow<IncomingTripPayload>(extraBufferCapacity = 4)
    val incomingTrip: SharedFlow<IncomingTripPayload> = _incomingTrip.asSharedFlow()

    private var assignmentsChannel: RealtimeChannel? = null
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    private var liveLocationCallback: LocationCallback? = null

    init {
        loadDriverData()
        loadOfflineAds()
        startOnlineClock()
        startLiveLocationTracking()
    }

    private fun loadOfflineAds() {
        viewModelScope.launch {
            val ads = adCampaignRepository.getActiveCampaigns(
                placement = "driver_offline",
                audience = "driver",
            )
            _uiState.update { it.copy(ads = ads) }
        }
    }

    fun trackAdImpression(adId: String) {
        viewModelScope.launch { adCampaignRepository.trackImpression(adId) }
    }

    fun trackAdClick(adId: String) {
        viewModelScope.launch { adCampaignRepository.trackClick(adId) }
    }

    @SuppressLint("MissingPermission")
    fun startLiveLocationTracking() {
        if (liveLocationCallback != null) return
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
            .setMinUpdateIntervalMillis(3_000L)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                _uiState.update { it.copy(currentLat = loc.latitude, currentLng = loc.longitude) }
            }
        }
        liveLocationCallback = callback
        runCatching {
            fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }
    }

    private fun startOnlineClock() {
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                if (_uiState.value.isOnline) {
                    _uiState.update { it.copy(onlineMinutes = it.onlineMinutes + 1) }
                }
            }
        }
    }

    fun refresh() = loadDriverData()

    private fun loadDriverData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val client = supabaseClientProvider.client
                val uid = client.auth.currentUserOrNull()?.id ?: error("Usuario no autenticado")

                val driver = client.postgrest["drivers"]
                    .select { filter { eq("profile_id", uid) } }
                    .decodeSingle<JsonObject>()

                val profile = client.postgrest["profiles"]
                    .select { filter { eq("id", uid) } }
                    .decodeSingle<JsonObject>()

                val driverId = driver["id"]?.jsonPrimitive?.contentOrNull ?: ""
                val isOnline = driver["is_online"]?.jsonPrimitive?.booleanOrNull ?: false
                val vehicleType = driver["vehicle_type"]?.jsonPrimitive?.contentOrNull ?: "taxi"
                val currentLat = driver["current_lat"]?.jsonPrimitive?.doubleOrNull ?: -0.9938
                val currentLng = driver["current_lng"]?.jsonPrimitive?.doubleOrNull ?: -77.8129
                val driverName = profile["full_name"]?.jsonPrimitive?.contentOrNull ?: ""

                val today = java.time.LocalDate.now().toString()
                val walletResult = runCatching {
                    client.postgrest["wallets"]
                        .select { filter { eq("profile_id", uid) } }
                        .decodeSingle<JsonObject>()
                }.getOrNull()
                val walletId = walletResult?.get("id")?.jsonPrimitive?.contentOrNull ?: ""

                val earnings = if (walletId.isNotEmpty()) {
                    runCatching {
                        client.postgrest["wallet_transactions"].select {
                            filter {
                                eq("wallet_id", walletId)
                                eq("type", "trip_earning")
                                gte("created_at", "${today}T00:00:00Z")
                            }
                        }.decodeList<JsonObject>()
                            .sumOf { it["amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0 }
                    }.getOrDefault(0.0)
                } else 0.0

                val todayTripsList = if (driverId.isNotEmpty()) {
                    runCatching {
                        client.postgrest["trips"].select {
                            filter {
                                eq("driver_id", driverId)
                                eq("status", "completed")
                                gte("completed_at", "${today}T00:00:00Z")
                            }
                        }.decodeList<JsonObject>()
                    }.getOrDefault(emptyList())
                } else emptyList()

                val tripsToday = todayTripsList.size
                val distanceToday = todayTripsList.sumOf {
                    it["estimated_distance_km"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                }

                runCatching {
                    val fcmToken = FirebaseMessaging.getInstance().token.await()
                    client.postgrest["profiles"].update(
                        buildJsonObject { put("fcm_token", fcmToken) }
                    ) {
                        filter { eq("id", uid) }
                    }
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isOnline = isOnline,
                        driverId = driverId,
                        driverName = driverName,
                        vehicleType = vehicleType,
                        earningsToday = earnings,
                        tripsToday = tripsToday,
                        distanceKmToday = distanceToday,
                        currentLat = currentLat,
                        currentLng = currentLng,
                    )
                }
                if (driverId.isNotEmpty()) {
                    observeTripAssignments(driverId)
                    // Auto-iniciar servicio de ubicación si ya estaba en servicio en BD y tiene permiso GPS
                    if (isOnline && hasLocationPermission()) {
                        val intent = Intent(context, LocationBroadcastService::class.java).apply {
                            putExtra(LocationBroadcastService.EXTRA_DRIVER_ID, driverId)
                        }
                        runCatching { context.startForegroundService(intent) }
                    }
                }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.toUserFriendlyMessage("No se pudieron cargar los datos del conductor"),
                    )
                }
            }
        }
    }

    fun toggleOnlineStatus() {
        viewModelScope.launch {
            val currentState = _uiState.value
            val newOnline = !currentState.isOnline
            if (newOnline) {
                val hasFine = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                val hasCoarse = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasFine && !hasCoarse) {
                    _uiState.update { it.copy(error = "Activa el permiso de ubicación antes de conectarte") }
                    return@launch
                }
            }
            runCatching {
                val client = supabaseClientProvider.client
                val uid = client.auth.currentUserOrNull()?.id ?: error("Usuario no autenticado")
                client.postgrest["drivers"].update(
                    buildJsonObject { put("is_online", newOnline) }
                ) {
                    filter { eq("profile_id", uid) }
                }
                _uiState.update { it.copy(isOnline = newOnline) }

                if (newOnline) {
                    val intent = Intent(context, LocationBroadcastService::class.java).apply {
                        putExtra(LocationBroadcastService.EXTRA_DRIVER_ID, currentState.driverId)
                    }
                    context.startForegroundService(intent)
                } else {
                    context.stopService(Intent(context, LocationBroadcastService::class.java))
                }
            }.onFailure { e ->
                _uiState.update { it.copy(error = e.toUserFriendlyMessage("No se pudo cambiar el estado")) }
            }
        }
    }

    private var lastEmittedTripId: String? = null

    fun checkPendingTripAssignment() {
        val state = _uiState.value
        val driverId = state.driverId
        if (!state.isOnline || driverId.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client
                val pending = client.postgrest["trip_assignments"]
                    .select {
                        filter {
                            eq("driver_id", driverId)
                            exact("response", null)
                        }
                        order("notified_at", io.github.jan.supabase.postgrest.query.Order.DESCENDING)
                        limit(1)
                    }
                    .decodeList<JsonObject>()
                    .firstOrNull() ?: return@runCatching

                val tripId = pending["trip_id"]?.jsonPrimitive?.contentOrNull ?: return@runCatching
                if (tripId == lastEmittedTripId) return@runCatching

                val trip = client.postgrest["trips"]
                    .select { filter { eq("id", tripId) } }
                    .decodeSingleOrNull<JsonObject>() ?: return@runCatching
                if (trip["status"]?.jsonPrimitive?.contentOrNull != "requested") return@runCatching

                lastEmittedTripId = tripId
                runCatching {
                    ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
                        .startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
                }
                _incomingTrip.emit(
                    IncomingTripPayload(
                        tripId = tripId,
                        originAddress = trip["origin_address"]?.jsonPrimitive?.contentOrNull ?: "",
                        destinationAddress = trip["destination_address"]?.jsonPrimitive?.contentOrNull ?: "",
                        estimatedFare = trip["calculated_fare"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                        vehicleType = trip["vehicle_type"]?.jsonPrimitive?.contentOrNull ?: "taxi",
                    )
                )
            }
        }
    }

    private fun observeTripAssignments(driverId: String) {
        if (assignmentsChannel != null) return
        viewModelScope.launch {
            runCatching {
                val client = supabaseClientProvider.client
                val channel = client.realtime.channel("driver-assignments-$driverId")
                assignmentsChannel = channel
                val flow = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                    table = "trip_assignments"
                    filter(FilterOperation("driver_id", FilterOperator.EQ, driverId))
                }
                channel.subscribe()
                flow.collect { insert ->
                    if (!_uiState.value.isOnline) return@collect
                    val response = insert.record["response"]?.jsonPrimitive?.contentOrNull
                    if (response != null) return@collect
                    val tripId = insert.record["trip_id"]?.jsonPrimitive?.contentOrNull ?: return@collect
                    if (tripId == lastEmittedTripId) return@collect
                    runCatching {
                        val trip = client.postgrest["trips"]
                            .select { filter { eq("id", tripId) } }
                            .decodeSingle<JsonObject>()
                        if (trip["status"]?.jsonPrimitive?.contentOrNull != "requested") return@runCatching
                        lastEmittedTripId = tripId
                        runCatching {
                            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
                                .startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
                        }
                        _incomingTrip.emit(
                            IncomingTripPayload(
                                tripId = tripId,
                                originAddress = trip["origin_address"]?.jsonPrimitive?.contentOrNull ?: "",
                                destinationAddress = trip["destination_address"]?.jsonPrimitive?.contentOrNull ?: "",
                                estimatedFare = trip["calculated_fare"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                                vehicleType = trip["vehicle_type"]?.jsonPrimitive?.contentOrNull ?: "taxi",
                            )
                        )
                    }
                }
            }
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }

    private fun hasLocationPermission(): Boolean {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return hasFine || hasCoarse
    }

    override fun onCleared() {
        super.onCleared()
        liveLocationCallback?.let { runCatching { fusedLocationClient.removeLocationUpdates(it) } }
        liveLocationCallback = null
        val ch = assignmentsChannel
        assignmentsChannel = null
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
