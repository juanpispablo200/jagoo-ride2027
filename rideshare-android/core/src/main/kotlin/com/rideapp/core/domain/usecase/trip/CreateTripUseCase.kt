package com.rideapp.core.domain.usecase.trip

import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.model.TripCreationData
import com.rideapp.core.domain.repository.TripRepository
import javax.inject.Inject

class CreateTripUseCase @Inject constructor(
    private val repository: TripRepository
) {
    suspend operator fun invoke(data: TripCreationData): Result<Trip> =
        repository.createTrip(data)
}
