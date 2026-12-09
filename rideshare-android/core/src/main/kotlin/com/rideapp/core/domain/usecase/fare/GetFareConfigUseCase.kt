package com.rideapp.core.domain.usecase.fare

import com.rideapp.core.domain.model.FareConfig
import com.rideapp.core.domain.repository.FareRepository
import javax.inject.Inject

class GetFareConfigUseCase @Inject constructor(
    private val repository: FareRepository
) {
    suspend operator fun invoke(): Result<List<FareConfig>> =
        repository.getFareConfig()
}
