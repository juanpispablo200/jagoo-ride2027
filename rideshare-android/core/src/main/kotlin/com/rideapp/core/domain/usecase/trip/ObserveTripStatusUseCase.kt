package com.rideapp.core.domain.usecase.trip

import com.rideapp.core.domain.model.TripStatus
import com.rideapp.core.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveTripStatusUseCase @Inject constructor(
    private val repository: TripRepository
) {
    operator fun invoke(tripId: String): Flow<TripStatus> =
        repository.observeTripStatus(tripId)
}
