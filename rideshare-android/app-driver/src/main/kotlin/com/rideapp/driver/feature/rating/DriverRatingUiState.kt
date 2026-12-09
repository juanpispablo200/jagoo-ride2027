package com.rideapp.driver.feature.rating

data class DriverRatingUiState(
    val stars: Int = 0,
    val comment: String = "",
    val isLoading: Boolean = false,
    val isSubmitted: Boolean = false,
    val error: String? = null,
)
