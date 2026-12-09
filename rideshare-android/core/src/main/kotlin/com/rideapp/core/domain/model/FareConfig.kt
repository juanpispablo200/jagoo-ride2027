package com.rideapp.core.domain.model

data class FareConfig(
    val vehicleType: VehicleType,
    val baseFare: Double,
    val perKm: Double,
    val perMinute: Double,
    val minimumFare: Double
)
