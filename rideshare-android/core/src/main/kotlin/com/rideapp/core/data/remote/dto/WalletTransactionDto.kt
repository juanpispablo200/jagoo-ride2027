package com.rideapp.core.data.remote.dto

import com.rideapp.core.domain.model.WalletTransaction
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WalletTransactionDto(
    @SerialName("id") val id: String,
    @SerialName("wallet_id") val wallet_id: String,
    @SerialName("trip_id") val trip_id: String? = null,
    @SerialName("ref_id") val ref_id: String? = null,
    @SerialName("type") val type: String,
    @SerialName("amount") val amount: Double,
    @SerialName("balance_before") val balance_before: Double,
    @SerialName("balance_after") val balance_after: Double,
    @SerialName("description") val description: String? = null,
    @SerialName("created_at") val created_at: String,
) {
    fun toWalletTransaction(): WalletTransaction = WalletTransaction(
        id = id,
        walletId = wallet_id,
        tripId = trip_id,
        refId = ref_id,
        type = type,
        amount = amount,
        balanceBefore = balance_before,
        balanceAfter = balance_after,
        description = description,
        createdAt = created_at,
    )
}
