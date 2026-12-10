package com.rideapp.passenger.feature.search_destination

import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.rideapp.core.domain.model.RecentDestination

data class SearchDestinationUiState(
    val query: String = "",
    val suggestions: List<AutocompletePrediction> = emptyList(),
    val recentDestinations: List<RecentDestination> = emptyList(),
    val favoriteNames: Set<String> = emptySet(),
    val pickupLat: Double = -3.9985,
    val pickupLng: Double = -79.2047,
    val pickupAddress: String = "Ubicación actual · Loja",
    val isLoading: Boolean = false,
    val error: String? = null,
)
