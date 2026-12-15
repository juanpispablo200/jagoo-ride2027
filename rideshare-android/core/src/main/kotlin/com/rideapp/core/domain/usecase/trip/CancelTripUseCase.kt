package com.rideapp.core.domain.usecase.trip

import com.rideapp.core.domain.repository.TripRepository
import javax.inject.Inject

class CancelTripUseCase @Inject constructor(
    private val repository: TripRepository
) {
    suspend operator fun invoke(tripId: String, reason: String? = null): Result<Unit> =
        repository.cancelTrip(tripId, reason)
}
