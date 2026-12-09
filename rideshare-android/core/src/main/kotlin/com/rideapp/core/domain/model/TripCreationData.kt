package com.rideapp.core.domain.model

data class TripCreationData(
    val vehicleType: VehicleType,
    val originLat: Double,
    val originLng: Double,
    val originAddress: String,
    val destinationLat: Double,
    val destinationLng: Double,
    val destinationAddress: String,
    val estimatedDistanceKm: Double,
    val estimatedDurationMin: Double,
    val calculatedFare: Double,
    val paymentMethod: PaymentMethod
)
