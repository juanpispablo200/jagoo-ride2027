package com.rideapp.core.domain.model

data class WalletTransaction(
    val id: String,
    val walletId: String,
    val tripId: String?,
    val type: String,          // trip_payment, trip_earning, top_up, refund, credit, debit, cancellation_fee
    val amount: Double,
    val balanceBefore: Double,
    val balanceAfter: Double,
    val description: String?,
    val createdAt: String,
)
