package com.rideapp.passenger.feature.help

import com.rideapp.core.util.toUserFriendlyMessage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.usecase.report.SubmitReportUseCase
import com.rideapp.core.domain.usecase.trip.GetTripHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HelpCenterUiState(
    val recentTrips: List<Trip> = emptyList(),
    val isLoadingTrips: Boolean = true,
    val isSubmitting: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class HelpCenterViewModel @Inject constructor(
    private val getTripHistoryUseCase: GetTripHistoryUseCase,
    private val submitReportUseCase: SubmitReportUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HelpCenterUiState())
    val uiState: StateFlow<HelpCenterUiState> = _uiState.asStateFlow()

    init {
        loadRecentTrips()
    }

    fun loadRecentTrips() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTrips = true, errorMessage = null) }
            getTripHistoryUseCase(limit = 3, offset = 0).fold(
                onSuccess = { trips ->
                    _uiState.update { it.copy(recentTrips = trips, isLoadingTrips = false) }
                },
                onFailure = {
                    _uiState.update { it.copy(recentTrips = emptyList(), isLoadingTrips = false) }
                },
            )
        }
    }

    fun submitReport(
        type: String,
        description: String,
        tripId: String? = null,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
            submitReportUseCase(
                type = type,
                description = description.trim(),
                tripId = tripId,
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            successMessage = "Tu reporte fue enviado al equipo de soporte de RideApp.",
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = e.toUserFriendlyMessage("No se pudo enviar el reporte"),
                        )
                    }
                },
            )
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(successMessage = null, errorMessage = null) }
    }
}
