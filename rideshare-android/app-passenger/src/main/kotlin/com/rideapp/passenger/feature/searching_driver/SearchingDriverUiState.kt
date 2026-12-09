package com.rideapp.passenger.feature.searching_driver

data class SearchingDriverUiState(
    val isCancelling: Boolean = false,
    val timedOut: Boolean = false,
    val error: String? = null
)
