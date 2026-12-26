package com.rideapp.passenger.feature.select_service

import com.google.android.gms.maps.model.LatLng
import com.rideapp.core.domain.model.PaymentMethod
import com.rideapp.core.domain.model.VehicleType

enum class RideTier(
    val displayName: String,
    val capacity: Int,
    val vehicleType: VehicleType,
) {
    TAXI("Taxi", 4, VehicleType.TAXI),
    MOTO("Moto", 1, VehicleType.MOTO),
}

data class NearbyTaxiMarker(
    val id: String,
    val lat: Double,
    val lng: Double,
    val distanceKm: Double,
    val licensePlate: String,
)

data class SelectServiceUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val routePoints: List<LatLng> = emptyList(),
    val nearbyTaxis: List<NearbyTaxiMarker> = emptyList(),
    val taxiFare: Double? = null,
    val motoFare: Double? = null,
    val walletBalance: Double = 0.0,
    val selectedTier: RideTier = RideTier.TAXI,
    val selectedPaymentMethod: PaymentMethod = PaymentMethod.CASH,
    val distanceKm: Double = 0.0,
    val durationMin: Double = 0.0,
    val isCreatingTrip: Boolean = false,
) {
    val selectedVehicleType: VehicleType
        get() = selectedTier.vehicleType

    val selectedFare: Double?
        get() = when (selectedTier) {
            RideTier.TAXI -> taxiFare
            RideTier.MOTO -> motoFare
        }
}
