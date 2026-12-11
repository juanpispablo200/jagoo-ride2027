package com.rideapp.core.data.remote.dto

import com.rideapp.core.domain.model.PaymentMethod
import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.model.TripStatus
import com.rideapp.core.domain.model.VehicleType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TripDto(
    @SerialName("id") val id: String,
    @SerialName("passenger_id") val passengerId: String,
    @SerialName("driver_id") val driverId: String? = null,
    @SerialName("vehicle_type") val vehicleType: String,
    @SerialName("status") val status: String,
    @SerialName("origin_lat") val originLat: Double,
    @SerialName("origin_lng") val originLng: Double,
    @SerialName("origin_address") val originAddress: String? = null,
    @SerialName("destination_lat") val destinationLat: Double,
    @SerialName("destination_lng") val destinationLng: Double,
    @SerialName("destination_address") val destinationAddress: String? = null,
    @SerialName("estimated_distance_km") val estimatedDistanceKm: Double? = null,
    @SerialName("estimated_duration_min") val estimatedDurationMin: Double? = null,
    @SerialName("calculated_fare") val calculatedFare: Double? = null,
    @SerialName("payment_method") val paymentMethod: String,
    @SerialName("requested_at") val requestedAt: String? = null,
    @SerialName("cancelled_at") val cancelledAt: String? = null
) {
    fun toTrip(): Trip = Trip(
        id = id,
        passengerId = passengerId,
        driverId = driverId,
        vehicleType = when (vehicleType.lowercase()) {
            "moto" -> VehicleType.MOTO
            "taxi_plus" -> VehicleType.TAXI_PLUS
            else -> VehicleType.TAXI
        },
        status = TripStatus.fromString(status),
        originLat = originLat,
        originLng = originLng,
        originAddress = originAddress ?: "",
        destinationLat = destinationLat,
        destinationLng = destinationLng,
        destinationAddress = destinationAddress ?: "",
        estimatedDistanceKm = estimatedDistanceKm,
        estimatedDurationMin = estimatedDurationMin,
        calculatedFare = calculatedFare,
        paymentMethod = when (paymentMethod.lowercase()) {
            "balance" -> PaymentMethod.BALANCE
            else -> PaymentMethod.CASH
        },
        requestedAt = requestedAt
    )
}
