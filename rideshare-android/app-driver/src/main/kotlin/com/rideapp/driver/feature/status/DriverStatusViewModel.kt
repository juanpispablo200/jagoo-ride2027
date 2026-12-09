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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

data class DriverStatusUiState(
    val isOnline: Boolean = false,
    val driverName: String = "",
    val driverId: String = "",
    val earningsToday: Double = 0.0,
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
    }

    private fun loadDriverData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching {
                val client = supabaseClientProvider.client
                val uid = client.auth.currentUserOrNull()?.id ?: return@launch

                // Cargar datos del conductor
                val driver = client.postgrest["drivers"]
                    .select { filter { eq("profile_id", uid) } }
                    .decodeSingle<Map<String, Any?>>()

                val profile = client.postgrest["profiles"]
                    .select { filter { eq("id", uid) } }
                    .decodeSingle<Map<String, Any?>>()

                val driverId = (driver["id"] as? String) ?: ""

                // Calcular ganancias del día
                val today = java.time.LocalDate.now().toString()
                val walletResult = client.postgrest["wallets"]
                    .select { filter { eq("profile_id", uid) } }
                    .decodeSingle<Map<String, Any?>>()
                val walletId = (walletResult["id"] as? String) ?: ""

                val earnings = if (walletId.isNotEmpty()) {
                    client.postgrest["wallet_transactions"].select {
                        filter {
                            eq("wallet_id", walletId)
                            eq("type", "trip_earning")
                            gte("created_at", "${today}T00:00:00Z")
                        }
                    }.decodeList<Map<String, Any?>>()
                        .sumOf { (it["amount"] as? Double) ?: 0.0 }
                } else 0.0

                // Actualizar FCM token
                val fcmToken = FirebaseMessaging.getInstance().token.await()
                runCatching {
                    client.postgrest["profiles"].update(mapOf("fcm_token" to fcmToken)) {
                        filter { eq("id", uid) }
                    }
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isOnline = (driver["is_online"] as? Boolean) ?: false,
                        driverId = driverId,
                        driverName = (profile["full_name"] as? String) ?: "",
                        earningsToday = earnings,
                    )
                }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun toggleOnlineStatus() {
        viewModelScope.launch {
            val currentState = _uiState.value
            val newOnline = !currentState.isOnline
            runCatching {
                val client = supabaseClientProvider.client
                val uid = client.auth.currentUserOrNull()?.id ?: return@launch
                client.postgrest["drivers"].update(mapOf("is_online" to newOnline)) {
                    filter { eq("profile_id", uid) }
                }
                _uiState.update { it.copy(isOnline = newOnline) }

                if (newOnline) {
                    // Iniciar LocationBroadcastService
                    val intent = Intent(context, LocationBroadcastService::class.java).apply {
                        putExtra(LocationBroadcastService.EXTRA_DRIVER_ID, currentState.driverId)
                    }
                    context.startForegroundService(intent)
                } else {
                    // Detener LocationBroadcastService
                    context.stopService(Intent(context, LocationBroadcastService::class.java))
                }
            }.onFailure { e ->
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
