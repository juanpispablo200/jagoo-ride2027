package com.rideapp.core.domain.usecase.wallet

import com.rideapp.core.domain.repository.WalletRepository
import javax.inject.Inject

class GetWalletBalanceUseCase @Inject constructor(
    private val repository: WalletRepository
) {
    suspend operator fun invoke(): Result<Double> =
        repository.getWalletBalance()
}
