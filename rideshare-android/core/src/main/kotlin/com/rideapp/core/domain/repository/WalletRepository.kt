package com.rideapp.core.domain.repository

interface WalletRepository {
    suspend fun getWalletBalance(): Result<Double>
}
