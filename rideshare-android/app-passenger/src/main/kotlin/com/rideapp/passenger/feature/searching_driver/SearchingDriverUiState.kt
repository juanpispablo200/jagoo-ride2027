package com.rideapp.passenger.feature.searching_driver

data class SearchingDriverUiState(
    val isCancelling: Boolean = false,
    val timedOut: Boolean = false,
    val calculatedFare: Double? = null,
    val paymentMethod: String = "cash",
    val vehicleType: String = "taxi",
    val originAddress: String = "",
    val destinationAddress: String = "",
    val originLat: Double = -0.9938,
    val originLng: Double = -77.8129,
    val error: String? = null,
)
