package com.rideapp.passenger.feature.searching_driver

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.model.TripStatus
import com.rideapp.core.domain.repository.TripRepository
import com.rideapp.core.domain.usecase.trip.CancelTripUseCase
import com.rideapp.core.domain.usecase.trip.ObserveTripStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

sealed class SearchingDriverNavEvent {
    data class GoToActiveTrip(val tripId: String) : SearchingDriverNavEvent()
    object GoToHome : SearchingDriverNavEvent()
}

@HiltViewModel
class SearchingDriverViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val observeTripStatusUseCase: ObserveTripStatusUseCase,
    private val cancelTripUseCase: CancelTripUseCase,
    private val tripRepository: TripRepository,
    private val supabase: SupabaseClient,
) : ViewModel() {

    private val tripId: String = savedStateHandle.get<String>("tripId") ?: ""

    private val _uiState = MutableStateFlow(SearchingDriverUiState())
    val uiState: StateFlow<SearchingDriverUiState> = _uiState.asStateFlow()

    private val _navEvent = MutableSharedFlow<SearchingDriverNavEvent>(
        replay = 1,
        extraBufferCapacity = 1,
    )
    val navEvent: SharedFlow<SearchingDriverNavEvent> = _navEvent.asSharedFlow()

    init {
        loadTripDetails()
        observeTripStatus()
        triggerDriverAssignment()
    }

    private fun triggerDriverAssignment() {
        if (tripId.isBlank()) return
        viewModelScope.launch {
            tripRepository.requestDriverAssignment(tripId)
        }
    }

    fun refreshTripStatus() {
        loadTripDetails()
    }

    private fun loadTripDetails() {
        if (tripId.isBlank()) return
        viewModelScope.launch {
            runCatching {
                val trip = supabase.postgrest["trips"]
                    .select { filter { eq("id", tripId) } }
                    .decodeSingle<JsonObject>()
                val currentStatus = TripStatus.fromString(
                    trip["status"]?.jsonPrimitive?.contentOrNull ?: "requested"
                )
                if (currentStatus == TripStatus.ACCEPTED ||
                    currentStatus == TripStatus.DRIVER_ARRIVED ||
                    currentStatus == TripStatus.IN_PROGRESS
                ) {
                    _navEvent.tryEmit(SearchingDriverNavEvent.GoToActiveTrip(tripId))
                    return@runCatching
                }
                _uiState.update {
                    it.copy(
                        calculatedFare = trip["calculated_fare"]?.jsonPrimitive?.doubleOrNull,
                        paymentMethod = trip["payment_method"]?.jsonPrimitive?.contentOrNull ?: "cash",
                        vehicleType = trip["vehicle_type"]?.jsonPrimitive?.contentOrNull ?: "taxi",
                        originAddress = trip["origin_address"]?.jsonPrimitive?.contentOrNull ?: "",
                        destinationAddress = trip["destination_address"]?.jsonPrimitive?.contentOrNull ?: "",
                        originLat = trip["origin_lat"]?.jsonPrimitive?.doubleOrNull ?: -0.9938,
                        originLng = trip["origin_lng"]?.jsonPrimitive?.doubleOrNull ?: -77.8129,
                    )
                }
            }
        }
    }

    private fun observeTripStatus() {
        viewModelScope.launch {
            runCatching {
                withTimeout(120_000L) {
                    observeTripStatusUseCase(tripId).collect { status ->
                        when (status) {
                            TripStatus.ACCEPTED,
                            TripStatus.DRIVER_ARRIVED,
                            TripStatus.IN_PROGRESS -> {
                                _navEvent.emit(SearchingDriverNavEvent.GoToActiveTrip(tripId))
                            }
                            TripStatus.CANCELLED,
                            TripStatus.COMPLETED -> {
                                _navEvent.emit(SearchingDriverNavEvent.GoToHome)
                            }
                            TripStatus.NO_DRIVER_FOUND -> {
                                _uiState.update { it.copy(timedOut = true) }
                            }
                            else -> {}
                        }
                    }
                }
            }.onFailure { e ->
                when (e) {
                    is TimeoutCancellationException -> {
                        cancelTripUseCase(tripId, "Tiempo de espera agotado sin conductor")
                        _uiState.update { it.copy(timedOut = true) }
                    }
                    else -> {
                        _uiState.update { it.copy(error = "Error al buscar conductor") }
                    }
                }
            }
        }
    }

    fun onCancelClicked(reason: String = "Cancelado por el pasajero durante la búsqueda") {
        viewModelScope.launch {
            _uiState.update { it.copy(isCancelling = true) }
            cancelTripUseCase(tripId, reason)
                .onSuccess {
                    _uiState.update { it.copy(isCancelling = false) }
                    _navEvent.emit(SearchingDriverNavEvent.GoToHome)
                }
                .onFailure {
                    _uiState.update { it.copy(isCancelling = false, error = "No se pudo cancelar el viaje") }
                }
        }
    }
}
