package com.rideapp.core.domain.model

data class Rating(
    val id: String,
    val tripId: String,
    val raterId: String,
    val ratedId: String,
    val stars: Int,
    val comment: String?,
    val createdAt: String,
)
