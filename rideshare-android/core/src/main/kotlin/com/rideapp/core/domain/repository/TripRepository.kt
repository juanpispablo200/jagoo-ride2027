package com.rideapp.core.domain.repository

import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.model.TripCreationData
import com.rideapp.core.domain.model.TripStatus
import kotlinx.coroutines.flow.Flow

interface TripRepository {
    suspend fun createTrip(data: TripCreationData): Result<Trip>
    suspend fun requestDriverAssignment(tripId: String): Result<Unit>
    suspend fun verifyTripPin(tripId: String, pin: String): Result<Unit>
    suspend fun cancelTrip(tripId: String, reason: String? = null): Result<Unit>
    fun observeTripStatus(tripId: String): Flow<TripStatus>
    suspend fun getPassengerTripHistory(limit: Int, offset: Int): Result<List<Trip>>
}
