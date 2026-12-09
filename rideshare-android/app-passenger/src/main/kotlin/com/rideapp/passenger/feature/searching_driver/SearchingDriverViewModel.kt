package com.rideapp.passenger.feature.searching_driver

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.model.TripStatus
import com.rideapp.core.domain.usecase.trip.CancelTripUseCase
import com.rideapp.core.domain.usecase.trip.ObserveTripStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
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
import javax.inject.Inject

sealed class SearchingDriverNavEvent {
    data class GoToActiveTrip(val tripId: String) : SearchingDriverNavEvent()
    object GoToHome : SearchingDriverNavEvent()
}

@HiltViewModel
class SearchingDriverViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val observeTripStatusUseCase: ObserveTripStatusUseCase,
    private val cancelTripUseCase: CancelTripUseCase
) : ViewModel() {

    private val tripId: String = savedStateHandle.get<String>("tripId") ?: ""

    private val _uiState = MutableStateFlow(SearchingDriverUiState())
    val uiState: StateFlow<SearchingDriverUiState> = _uiState.asStateFlow()

    private val _navEvent = MutableSharedFlow<SearchingDriverNavEvent>()
    val navEvent: SharedFlow<SearchingDriverNavEvent> = _navEvent.asSharedFlow()

    init {
        observeTripStatus()
    }

    private fun observeTripStatus() {
        viewModelScope.launch {
            runCatching {
                withTimeout(120_000L) {
                    observeTripStatusUseCase(tripId).collect { status ->
                        when (status) {
                            TripStatus.ACCEPTED -> {
                                _navEvent.emit(SearchingDriverNavEvent.GoToActiveTrip(tripId))
                            }
                            TripStatus.CANCELLED -> {
                                _navEvent.emit(SearchingDriverNavEvent.GoToHome)
                            }
                            else -> { /* Sin cambio de navegación */ }
                        }
                    }
                }
            }.onFailure { e ->
                when (e) {
                    is TimeoutCancellationException -> {
                        // Timeout de 2 minutos: cancelar el viaje
                        cancelTripUseCase(tripId)
                        _uiState.update { it.copy(timedOut = true) }
                    }
                    else -> {
                        _uiState.update { it.copy(error = "Error al buscar conductor") }
                    }
                }
            }
        }
    }

    fun onCancelClicked() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCancelling = true) }
            cancelTripUseCase(tripId)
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
