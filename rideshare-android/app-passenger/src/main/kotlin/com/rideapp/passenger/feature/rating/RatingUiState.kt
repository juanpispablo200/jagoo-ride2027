package com.rideapp.passenger.feature.rating

data class RatingUiState(
    val stars: Int = 0,
    val comment: String = "",
    val isLoading: Boolean = false,
    val isSubmitted: Boolean = false,
    val error: String? = null,
)
