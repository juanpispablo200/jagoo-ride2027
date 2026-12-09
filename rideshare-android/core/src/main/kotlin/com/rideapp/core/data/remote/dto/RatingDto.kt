package com.rideapp.core.data.remote.dto

import com.rideapp.core.domain.model.Rating
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RatingDto(
    @SerialName("id") val id: String,
    @SerialName("trip_id") val trip_id: String,
    @SerialName("rater_id") val rater_id: String,
    @SerialName("rated_id") val rated_id: String,
    @SerialName("stars") val stars: Int,
    @SerialName("comment") val comment: String? = null,
    @SerialName("created_at") val created_at: String,
) {
    fun toRating(): Rating = Rating(
        id = id,
        tripId = trip_id,
        raterId = rater_id,
        ratedId = rated_id,
        stars = stars,
        comment = comment,
        createdAt = created_at,
    )
}
