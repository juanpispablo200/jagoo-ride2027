package com.rideapp.core.domain.model

data class AdCampaign(
    val id: String,
    val title: String,
    val description: String? = null,
    val mediaType: String = "banner", // "banner" | "video"
    val mediaUrl: String,
    val targetUrl: String? = null,
    val placement: String = "passenger_home",
    val audience: String = "both",
    val priority: Int = 0,
) {
    val isVideo: Boolean get() = mediaType.equals("video", ignoreCase = true)
}
