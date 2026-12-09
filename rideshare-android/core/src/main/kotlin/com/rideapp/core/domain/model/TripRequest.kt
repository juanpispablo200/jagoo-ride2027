package com.rideapp.core.domain.model

data class TripRequest(
    val tripId: String,
    val originAddress: String,
    val destinationAddress: String,
    val estimatedDistanceKm: Double,
    val estimatedFare: Double,
    val vehicleType: VehicleType,
)
