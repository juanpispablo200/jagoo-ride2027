package com.rideapp.core.domain.model

data class Wallet(
    val id: String,
    val profileId: String,
    val balance: Double,
    val commissionOwed: Double = 0.0,
    val lifetimeEarned: Double = 0.0,
)
