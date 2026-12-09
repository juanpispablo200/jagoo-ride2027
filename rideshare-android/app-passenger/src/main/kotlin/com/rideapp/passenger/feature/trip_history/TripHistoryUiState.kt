package com.rideapp.passenger.feature.trip_history

import com.rideapp.core.domain.model.Trip

data class TripHistoryUiState(
    val trips: List<Trip> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: String? = null,
    val currentOffset: Int = 0,
)
