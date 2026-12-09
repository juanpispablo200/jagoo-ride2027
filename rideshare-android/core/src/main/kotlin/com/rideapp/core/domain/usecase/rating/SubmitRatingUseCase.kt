package com.rideapp.core.domain.usecase.rating

import com.rideapp.core.domain.repository.RatingRepository
import javax.inject.Inject

class SubmitRatingUseCase @Inject constructor(
    private val ratingRepository: RatingRepository,
) {
    suspend operator fun invoke(
        tripId: String,
        ratedUserId: String,
        stars: Int,
        comment: String?,
    ): Result<Unit> = ratingRepository.submitRating(tripId, ratedUserId, stars, comment)
}
