package com.rideapp.core.domain.repository

import com.rideapp.core.domain.model.FareConfig
import com.rideapp.core.domain.model.VehicleType

interface FareRepository {
    suspend fun getFareConfig(): Result<List<FareConfig>>
    suspend fun calculateFare(
        vehicleType: VehicleType,
        distanceKm: Double,
        durationMin: Double
    ): Result<Double>
}
