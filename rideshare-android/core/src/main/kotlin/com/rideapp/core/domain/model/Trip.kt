package com.rideapp.core.domain.model

data class Trip(
    val id: String,
    val passengerId: String,
    val driverId: String?,
    val vehicleType: VehicleType,
    val status: TripStatus,
    val originLat: Double,
    val originLng: Double,
    val originAddress: String,
    val destinationLat: Double,
    val destinationLng: Double,
    val destinationAddress: String,
    val estimatedDistanceKm: Double?,
    val estimatedDurationMin: Double?,
    val calculatedFare: Double?,
    val paymentMethod: PaymentMethod,
    val requestedAt: String?
)
