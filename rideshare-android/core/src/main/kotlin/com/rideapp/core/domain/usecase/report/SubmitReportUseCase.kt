package com.rideapp.core.domain.usecase.report

import com.rideapp.core.domain.repository.ReportRepository
import javax.inject.Inject

class SubmitReportUseCase @Inject constructor(
    private val repository: ReportRepository,
) {
    suspend operator fun invoke(
        type: String,
        description: String,
        tripId: String? = null,
        reportedId: String? = null,
    ): Result<Unit> {
        if (description.trim().length < 10) {
            return Result.failure(IllegalArgumentException("Describe el problema con al menos 10 caracteres"))
        }
        return repository.submitReport(
            type = type,
            description = description,
            tripId = tripId,
            reportedId = reportedId,
        )
    }
}
