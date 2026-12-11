package com.rideapp.passenger.feature.searching_driver

data class SearchingDriverUiState(
    val isCancelling: Boolean = false,
    val timedOut: Boolean = false,
    val calculatedFare: Double? = null,
    val paymentMethod: String = "cash",
    val vehicleType: String = "taxi",
    val originAddress: String = "",
    val destinationAddress: String = "",
    val originLat: Double = -3.9985,
    val originLng: Double = -79.2047,
    val error: String? = null,
)
