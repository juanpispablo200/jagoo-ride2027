package com.rideapp.core.domain.repository

interface ReportRepository {
    suspend fun submitReport(
        type: String,
        description: String,
        tripId: String? = null,
        reportedId: String? = null,
    ): Result<Unit>
}
