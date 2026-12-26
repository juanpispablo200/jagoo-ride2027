package com.rideapp.driver.feature.history

import com.rideapp.core.util.toUserFriendlyMessage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.data.remote.SupabaseClientProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

data class DriverTripItem(
    val id: String,
    val status: String,
    val originAddress: String,
    val destinationAddress: String,
    val fare: Double,
    val paymentMethod: String,
    val requestedAt: String,
)

data class DriverTripHistoryUiState(
    val isLoading: Boolean = true,
    val trips: List<DriverTripItem> = emptyList(),
    val error: String? = null,
)

@HiltViewModel
class DriverTripHistoryViewModel @Inject constructor(
    private val supabaseClientProvider: SupabaseClientProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DriverTripHistoryUiState())
    val uiState: StateFlow<DriverTripHistoryUiState> = _uiState.asStateFlow()

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val client = supabaseClientProvider.client
                val uid = client.auth.currentUserOrNull()?.id ?: error("Usuario no autenticado")
                val driver = client.postgrest["drivers"]
                    .select { filter { eq("profile_id", uid) } }
                    .decodeSingle<JsonObject>()
                val driverId = driver["id"]?.jsonPrimitive?.contentOrNull ?: error("Conductor no encontrado")

                val rows = client.postgrest["trips"]
                    .select {
                        filter { eq("driver_id", driverId) }
                        order("requested_at", Order.DESCENDING)
                        limit(50)
                    }
                    .decodeList<JsonObject>()

                val items = rows.map { row ->
                    DriverTripItem(
                        id = row["id"]?.jsonPrimitive?.contentOrNull ?: "",
                        status = row["status"]?.jsonPrimitive?.contentOrNull ?: "completed",
                        originAddress = row["origin_address"]?.jsonPrimitive?.contentOrNull ?: "Origen",
                        destinationAddress = row["destination_address"]?.jsonPrimitive?.contentOrNull ?: "Destino",
                        fare = row["final_fare"]?.jsonPrimitive?.doubleOrNull
                            ?: row["calculated_fare"]?.jsonPrimitive?.doubleOrNull
                            ?: 0.0,
                        paymentMethod = row["payment_method"]?.jsonPrimitive?.contentOrNull ?: "cash",
                        requestedAt = row["requested_at"]?.jsonPrimitive?.contentOrNull ?: "",
                    )
                }

                _uiState.update { it.copy(isLoading = false, trips = items) }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.toUserFriendlyMessage("No se pudo cargar el historial de viajes"),
                    )
                }
            }
        }
    }
}
