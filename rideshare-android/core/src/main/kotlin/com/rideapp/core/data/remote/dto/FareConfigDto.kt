package com.rideapp.core.data.remote.dto

import com.rideapp.core.domain.model.FareConfig
import com.rideapp.core.domain.model.VehicleType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FareConfigDto(
    @SerialName("id") val id: String,
    @SerialName("vehicle_type") val vehicleType: String,
    @SerialName("base_fare") val baseFare: Double,
    @SerialName("per_km") val perKm: Double,
    @SerialName("per_minute") val perMinute: Double,
    @SerialName("minimum_fare") val minimumFare: Double,
    @SerialName("is_active") val isActive: Boolean = true
) {
    fun toFareConfig(): FareConfig = FareConfig(
        vehicleType = when (vehicleType.lowercase()) {
            "moto" -> VehicleType.MOTO
            "taxi_plus" -> VehicleType.TAXI_PLUS
            else -> VehicleType.TAXI
        },
        baseFare = baseFare,
        perKm = perKm,
        perMinute = perMinute,
        minimumFare = minimumFare
    )
}
