package com.rideapp.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class RecentDestination(
    val name: String,
    val lat: Double,
    val lng: Double,
    val address: String = ""
)
