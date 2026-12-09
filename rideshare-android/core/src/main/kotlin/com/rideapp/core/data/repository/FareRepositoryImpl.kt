package com.rideapp.core.data.repository

import com.rideapp.core.data.remote.dto.FareConfigDto
import com.rideapp.core.domain.model.FareConfig
import com.rideapp.core.domain.model.VehicleType
import com.rideapp.core.domain.repository.FareRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import javax.inject.Inject
import kotlin.math.max

class FareRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : FareRepository {

    override suspend fun getFareConfig(): Result<List<FareConfig>> =
        runCatching {
            supabase.postgrest
                .from("fare_config")
                .select()
                .decodeList<FareConfigDto>()
                .map { it.toFareConfig() }
        }

    override suspend fun calculateFare(
        vehicleType: VehicleType,
        distanceKm: Double,
        durationMin: Double
    ): Result<Double> = runCatching {
        val configs = supabase.postgrest
            .from("fare_config")
            .select()
            .decodeList<FareConfigDto>()

        val config = configs.firstOrNull {
            it.vehicleType.equals(vehicleType.name, ignoreCase = true)
        } ?: error("Tarifa no encontrada para ${vehicleType.name}")

        val raw = config.baseFare + distanceKm * config.perKm + durationMin * config.perMinute
        max(raw, config.minimumFare)
    }
}
