package com.rideapp.core.data.remote.dto

import com.rideapp.core.domain.model.Driver
import com.rideapp.core.domain.model.DriverStatus
import com.rideapp.core.domain.model.VehicleType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DriverDto(
    @SerialName("id") val id: String,
    @SerialName("profile_id") val profileId: String,
    @SerialName("vehicle_type") val vehicleType: String,
    @SerialName("status") val status: String,
    @SerialName("is_online") val isOnline: Boolean = false,
    @SerialName("license_plate") val licensePlate: String,
    @SerialName("vehicle_brand") val vehicleBrand: String,
    @SerialName("vehicle_model") val vehicleModel: String,
    @SerialName("vehicle_year") val vehicleYear: Int? = null,
    @SerialName("vehicle_color") val vehicleColor: String? = null,
    @SerialName("avg_rating") val avgRating: Double = 5.0,
    @SerialName("total_trips") val totalTrips: Int = 0
) {
    fun toDomain(): Driver = Driver(
        id = id,
        profileId = profileId,
        vehicleType = when (vehicleType.lowercase()) {
            "moto" -> VehicleType.MOTO
            "taxi_plus" -> VehicleType.TAXI_PLUS
            else -> VehicleType.TAXI
        },
        status = when (status.lowercase()) {
            "approved" -> DriverStatus.APPROVED
            "blocked" -> DriverStatus.BLOCKED
            else -> DriverStatus.PENDING
        },
        isOnline = isOnline,
        licensePlate = licensePlate,
        vehicleBrand = vehicleBrand,
        vehicleModel = vehicleModel,
        vehicleYear = vehicleYear,
        vehicleColor = vehicleColor,
        avgRating = avgRating,
        totalTrips = totalTrips
    )
}
