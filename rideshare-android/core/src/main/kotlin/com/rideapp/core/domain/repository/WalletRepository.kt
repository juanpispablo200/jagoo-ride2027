package com.rideapp.core.domain.repository

import com.rideapp.core.domain.model.WalletTransaction

interface WalletRepository {
    suspend fun getWalletBalance(): Result<Double>
    suspend fun getTransactions(limit: Int, offset: Int): Result<List<WalletTransaction>>
    suspend fun getEarningsBetween(from: String, to: String): Result<Double>
}
