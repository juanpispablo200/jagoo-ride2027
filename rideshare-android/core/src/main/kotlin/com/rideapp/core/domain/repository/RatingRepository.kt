package com.rideapp.core.domain.repository

import com.rideapp.core.domain.model.Rating
import kotlinx.coroutines.flow.Flow

interface RatingRepository {
    suspend fun submitRating(tripId: String, ratedUserId: String, stars: Int, comment: String?): Result<Unit>
    fun getRatingsForUser(userId: String): Flow<List<Rating>>
}
