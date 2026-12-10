package com.rideapp.core

import com.rideapp.core.domain.repository.ReportRepository
import com.rideapp.core.domain.usecase.report.SubmitReportUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubmitReportUseCaseTest {

    private var lastSubmittedDescription: String? = null

    private val fakeRepo = object : ReportRepository {
        override suspend fun submitReport(
            type: String,
            description: String,
            tripId: String?,
            reportedId: String?
        ): Result<Unit> {
            lastSubmittedDescription = description
            return Result.success(Unit)
        }
    }

    private val useCase = SubmitReportUseCase(fakeRepo)

    @Test
    fun `rejects short description under 10 chars`() = runTest {
        val res = useCase(type = "other", description = "corto")
        assertTrue(res.isFailure)
    }

    @Test
    fun `submits valid report through repository`() = runTest {
        val res = useCase(type = "trip", description = "El conductor no llegó al punto de encuentro")
        assertTrue(res.isSuccess)
        assertEquals("El conductor no llegó al punto de encuentro", lastSubmittedDescription)
    }
}
