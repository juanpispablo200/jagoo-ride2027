package com.rideapp.core.domain.model

data class WalletTransaction(
    val id: String,
    val walletId: String,
    val tripId: String?,
    val refId: String? = null,
    val type: String,          // trip_payment, trip_earning, top_up, withdrawal, withdrawal_reversal, commission, adjustment, refund, credit, debit, cancellation_fee
    val amount: Double,
    val balanceBefore: Double,
    val balanceAfter: Double,
    val description: String?,
    val createdAt: String,
)
