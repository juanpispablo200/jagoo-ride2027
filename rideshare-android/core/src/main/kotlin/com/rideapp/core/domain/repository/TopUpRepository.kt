package com.rideapp.core.domain.repository

interface TopUpRepository {
    suspend fun submitTopUpRequest(amount: Double, method: String): Result<Unit>
}
