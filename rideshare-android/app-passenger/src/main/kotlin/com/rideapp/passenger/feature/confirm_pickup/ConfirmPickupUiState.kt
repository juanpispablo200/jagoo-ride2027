package com.rideapp.passenger.feature.confirm_pickup

data class ConfirmPickupUiState(
    val pickupLat: Double = -3.9985,
    val pickupLng: Double = -79.2047,
    val pickupAddress: String = "",
    val isLoadingAddress: Boolean = false,
    val destinationLat: Double = 0.0,
    val destinationLng: Double = 0.0,
    val destinationName: String = ""
)
