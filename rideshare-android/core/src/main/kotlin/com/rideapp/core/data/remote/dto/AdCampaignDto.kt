package com.rideapp.core.data.remote.dto

import com.rideapp.core.domain.model.AdCampaign
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AdCampaignDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("description") val description: String? = null,
    @SerialName("media_type") val mediaType: String = "banner",
    @SerialName("media_url") val mediaUrl: String,
    @SerialName("target_url") val targetUrl: String? = null,
    @SerialName("placement") val placement: String = "passenger_home",
    @SerialName("audience") val audience: String = "both",
    @SerialName("priority") val priority: Int = 0,
)

fun AdCampaignDto.toDomain(): AdCampaign = AdCampaign(
    id = id,
    title = title,
    description = description,
    mediaType = mediaType,
    mediaUrl = mediaUrl,
    targetUrl = targetUrl,
    placement = placement,
    audience = audience,
    priority = priority,
)
