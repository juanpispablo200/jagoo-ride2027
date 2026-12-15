package com.rideapp.core.data.remote.dto

import com.rideapp.core.domain.model.RechargeRequest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TopUpRequestDto(
    @SerialName("id") val id: String,
    @SerialName("user_id") val user_id: String,
    @SerialName("amount") val amount: Double,
    @SerialName("method") val method: String,
    @SerialName("reference") val reference: String? = null,
    @SerialName("receipt_url") val receipt_url: String? = null,
    @SerialName("status") val status: String,
    @SerialName("admin_notes") val admin_notes: String? = null,
    @SerialName("reject_reason") val reject_reason: String? = null,
    @SerialName("created_at") val created_at: String,
    @SerialName("reviewed_at") val reviewed_at: String? = null,
    @SerialName("updated_at") val updated_at: String? = null,
) {
    fun toDomain(): RechargeRequest = RechargeRequest(
        id = id,
        userId = user_id,
        amount = amount,
        method = method,
        reference = reference,
        receiptUrl = receipt_url,
        status = status,
        rejectReason = reject_reason ?: admin_notes,
        createdAt = created_at,
        reviewedAt = reviewed_at,
    )
}
