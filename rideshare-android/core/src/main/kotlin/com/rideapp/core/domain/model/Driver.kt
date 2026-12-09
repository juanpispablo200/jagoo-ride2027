package com.rideapp.core.domain.model

data class Driver(
    val id: String,
    val profileId: String,
    val vehicleType: VehicleType,
    val status: DriverStatus,
    val isOnline: Boolean,
    val licensePlate: String,
    val vehicleBrand: String,
    val vehicleModel: String,
    val vehicleYear: Int?,
    val vehicleColor: String?,
    val avgRating: Double,
    val totalTrips: Int
)
