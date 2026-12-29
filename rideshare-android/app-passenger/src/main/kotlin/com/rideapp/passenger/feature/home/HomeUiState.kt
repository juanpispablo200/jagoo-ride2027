package com.rideapp.passenger.feature.home

import com.rideapp.core.domain.model.AdCampaign
import com.rideapp.core.domain.model.RecentDestination

data class HomeNearbyTaxi(
    val id: String,
    val lat: Double,
    val lng: Double,
    val distanceKm: Double,
    val licensePlate: String,
)

data class HomeUiState(
    val userName: String = "",
    val recentDestinations: List<RecentDestination> = emptyList(),
    val ads: List<AdCampaign> = emptyList(),
    val passengerLat: Double? = null,
    val passengerLng: Double? = null,
    val pickupLabel: String = "Tu ubicación en Tena",
    val nearbyTaxis: List<HomeNearbyTaxi> = emptyList(),
)
