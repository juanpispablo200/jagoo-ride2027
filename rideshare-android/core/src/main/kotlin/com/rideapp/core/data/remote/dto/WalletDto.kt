package com.rideapp.core.data.remote.dto

import com.rideapp.core.domain.model.Wallet
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WalletDto(
    @SerialName("id") val id: String,
    @SerialName("profile_id") val profileId: String,
    @SerialName("balance") val balance: Double,
    @SerialName("commission_owed") val commissionOwed: Double = 0.0,
    @SerialName("lifetime_earned") val lifetimeEarned: Double = 0.0,
) {
    fun toWallet(): Wallet = Wallet(
        id = id,
        profileId = profileId,
        balance = balance,
        commissionOwed = commissionOwed,
        lifetimeEarned = lifetimeEarned,
    )
}
