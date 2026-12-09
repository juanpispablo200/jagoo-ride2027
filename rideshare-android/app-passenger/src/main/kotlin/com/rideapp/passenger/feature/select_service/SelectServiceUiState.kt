package com.rideapp.passenger.feature.select_service

import com.google.android.gms.maps.model.LatLng
import com.rideapp.core.domain.model.PaymentMethod
import com.rideapp.core.domain.model.VehicleType

data class SelectServiceUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val routePoints: List<LatLng> = emptyList(),
    val taxiFare: Double? = null,
    val motoFare: Double? = null,
    val walletBalance: Double = 0.0,
    val selectedVehicleType: VehicleType? = null,
    val selectedPaymentMethod: PaymentMethod = PaymentMethod.CASH,
    val distanceKm: Double = 0.0,
    val durationMin: Double = 0.0,
    val isCreatingTrip: Boolean = false
)
