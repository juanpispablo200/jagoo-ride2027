package com.rideapp.core.data.remote.dto

import com.rideapp.core.domain.model.Wallet
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WalletDto(
    @SerialName("id") val id: String,
    @SerialName("profile_id") val profileId: String,
    @SerialName("balance") val balance: Double
) {
    fun toWallet(): Wallet = Wallet(
        id = id,
        profileId = profileId,
        balance = balance
    )
}
