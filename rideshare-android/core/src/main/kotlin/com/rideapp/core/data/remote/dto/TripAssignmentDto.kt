package com.rideapp.core.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TripAssignmentDto(
    val id: String = "",
    @SerialName("trip_id") val tripId: String = "",
    @SerialName("driver_id") val driverId: String = "",
    @SerialName("notified_at") val notifiedAt: String = "",
    val response: String? = null,
    @SerialName("responded_at") val respondedAt: String? = null,
)
