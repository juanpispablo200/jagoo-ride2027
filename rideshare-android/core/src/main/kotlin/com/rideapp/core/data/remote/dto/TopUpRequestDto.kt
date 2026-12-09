package com.rideapp.core.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TopUpRequestDto(
    @SerialName("id") val id: String,
    @SerialName("user_id") val user_id: String,
    @SerialName("amount") val amount: Double,
    @SerialName("method") val method: String,
    @SerialName("status") val status: String,
    @SerialName("admin_notes") val admin_notes: String? = null,
    @SerialName("created_at") val created_at: String,
    @SerialName("updated_at") val updated_at: String,
)
