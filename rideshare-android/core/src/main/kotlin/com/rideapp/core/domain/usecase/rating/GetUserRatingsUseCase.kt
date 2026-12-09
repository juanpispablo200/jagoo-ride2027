package com.rideapp.core.domain.usecase.rating

import com.rideapp.core.domain.model.Rating
import com.rideapp.core.domain.repository.RatingRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetUserRatingsUseCase @Inject constructor(
    private val ratingRepository: RatingRepository,
) {
    operator fun invoke(userId: String): Flow<List<Rating>> =
        ratingRepository.getRatingsForUser(userId)
}
