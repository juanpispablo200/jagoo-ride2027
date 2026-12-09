package com.rideapp.core.domain.usecase.trip

import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.repository.TripRepository
import javax.inject.Inject

class GetTripHistoryUseCase @Inject constructor(
    private val tripRepository: TripRepository,
) {
    suspend operator fun invoke(limit: Int = 20, offset: Int = 0): Result<List<Trip>> =
        tripRepository.getPassengerTripHistory(limit, offset)
}
