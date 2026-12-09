package com.rideapp.core.domain.usecase.fare

import com.rideapp.core.domain.model.VehicleType
import com.rideapp.core.domain.repository.FareRepository
import javax.inject.Inject

class CalculateFareUseCase @Inject constructor(
    private val repository: FareRepository
) {
    suspend operator fun invoke(
        vehicleType: VehicleType,
        distanceKm: Double,
        durationMin: Double
    ): Result<Double> =
        repository.calculateFare(vehicleType, distanceKm, durationMin)
}
