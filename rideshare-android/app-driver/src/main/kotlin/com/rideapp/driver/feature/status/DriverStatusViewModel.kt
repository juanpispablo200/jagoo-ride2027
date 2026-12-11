package com.rideapp.driver.feature.status

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.messaging.FirebaseMessaging
import com.rideapp.core.data.remote.SupabaseClientProvider
import com.rideapp.driver.service.LocationBroadcastService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    val currentLat: Double = -3.9985,
    val currentLng: Double = -79.2047,
    val isLoading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class DriverStatusViewModel @Inject constructor(
    private val supabaseClientProvider: SupabaseClientProvider,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DriverStatusUiState())
    val uiState: StateFlow<DriverStatusUiState> = _uiState

    init {
        loadDriverData()
        startOnlineClock()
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
                val currentLat = driver["current_lat"]?.jsonPrimitive?.doubleOrNull ?: -3.9985
                val currentLng = driver["current_lng"]?.jsonPrimitive?.doubleOrNull ?: -79.2047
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
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "No se pudieron cargar los datos del conductor",
                    )
                }
            }
        }
    }

    fun toggleOnlineStatus() {
        viewModelScope.launch {
            val currentState = _uiState.value
            val newOnline = !currentState.isOnline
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
                _uiState.update { it.copy(error = e.message ?: "No se pudo cambiar el estado") }
            }
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
