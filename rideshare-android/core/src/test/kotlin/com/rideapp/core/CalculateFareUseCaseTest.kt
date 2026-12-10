package com.rideapp.core

import com.rideapp.core.domain.model.FareConfig
import com.rideapp.core.domain.model.VehicleType
import com.rideapp.core.domain.repository.FareRepository
import com.rideapp.core.domain.usecase.fare.CalculateFareUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max

class CalculateFareUseCaseTest {

    private val fakeFareRepository = object : FareRepository {
        private val configs = mapOf(
            VehicleType.TAXI to FareConfig(VehicleType.TAXI, baseFare = 1.50, perKm = 0.70, perMinute = 0.12, minimumFare = 3.00),
            VehicleType.MOTO to FareConfig(VehicleType.MOTO, baseFare = 1.00, perKm = 0.50, perMinute = 0.08, minimumFare = 2.00),
        )

        override suspend fun getFareConfigs(): Result<List<FareConfig>> =
            Result.success(configs.values.toList())

        override suspend fun calculateFare(
            vehicleType: VehicleType,
            distanceKm: Double,
            durationMin: Double
        ): Result<Double> {
            val c = configs[vehicleType] ?: return Result.failure(IllegalArgumentException("No config"))
            val raw = c.baseFare + (distanceKm * c.perKm) + (durationMin * c.perMinute)
            return Result.success(max(raw, c.minimumFare))
        }
    }

    private val useCase = CalculateFareUseCase(fakeFareRepository)

    @Test
    fun `taxi short trip respects minimum fare`() = runTest {
        val result = useCase(VehicleType.TAXI, distanceKm = 0.5, durationMin = 2.0)
        assertTrue(result.isSuccess)
        assertEquals(3.00, result.getOrThrow(), 0.001)
    }

    @Test
    fun `taxi longer trip computes base plus distance plus duration`() = runTest {
        // 1.50 + 5.0 * 0.70 + 10.0 * 0.12 = 1.50 + 3.50 + 1.20 = 6.20
        val result = useCase(VehicleType.TAXI, distanceKm = 5.0, durationMin = 10.0)
        assertTrue(result.isSuccess)
        assertEquals(6.20, result.getOrThrow(), 0.001)
    }

    @Test
    fun `moto short trip respects minimum fare`() = runTest {
        val result = useCase(VehicleType.MOTO, distanceKm = 0.4, durationMin = 1.0)
        assertTrue(result.isSuccess)
        assertEquals(2.00, result.getOrThrow(), 0.001)
    }

    @Test
    fun `moto longer trip computes accurately`() = runTest {
        // 1.00 + 4.0 * 0.50 + 8.0 * 0.08 = 1.00 + 2.00 + 0.64 = 3.64
        val result = useCase(VehicleType.MOTO, distanceKm = 4.0, durationMin = 8.0)
        assertTrue(result.isSuccess)
        assertEquals(3.64, result.getOrThrow(), 0.001)
    }
}
