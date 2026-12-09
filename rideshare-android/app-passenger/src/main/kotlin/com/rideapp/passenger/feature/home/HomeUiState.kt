package com.rideapp.passenger.feature.home

import com.rideapp.core.domain.model.RecentDestination

data class HomeUiState(
    val userName: String = "",
    val recentDestinations: List<RecentDestination> = emptyList(),
    val passengerLat: Double? = null,
    val passengerLng: Double? = null
)
