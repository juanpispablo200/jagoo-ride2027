package com.rideapp.passenger.feature.trip_history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.usecase.trip.GetTripHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PAGE_SIZE = 20

@HiltViewModel
class TripHistoryViewModel @Inject constructor(
    private val getTripHistoryUseCase: GetTripHistoryUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TripHistoryUiState())
    val uiState: StateFlow<TripHistoryUiState> = _uiState

    init {
        loadHistory()
    }

    fun loadHistory() {
        _uiState.update { it.copy(isLoading = true, error = null, currentOffset = 0, trips = emptyList()) }
        viewModelScope.launch {
            getTripHistoryUseCase(limit = PAGE_SIZE, offset = 0)
                .fold(
                    onSuccess = { trips ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                trips = trips,
                                currentOffset = trips.size,
                                hasMore = trips.size == PAGE_SIZE,
                            )
                        }
                    },
                    onFailure = { e ->
                        _uiState.update { it.copy(isLoading = false, error = e.message) }
                    }
                )
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (!state.hasMore || state.isLoadingMore) return
        _uiState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            getTripHistoryUseCase(limit = PAGE_SIZE, offset = state.currentOffset)
                .fold(
                    onSuccess = { newTrips ->
                        _uiState.update {
                            it.copy(
                                isLoadingMore = false,
                                trips = it.trips + newTrips,
                                currentOffset = it.currentOffset + newTrips.size,
                                hasMore = newTrips.size == PAGE_SIZE,
                            )
                        }
                    },
                    onFailure = { e ->
                        _uiState.update { it.copy(isLoadingMore = false, error = e.message) }
                    }
                )
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
