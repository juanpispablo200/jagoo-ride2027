package com.rideapp.core.domain.repository

import com.rideapp.core.domain.model.SavedBankDetails
import com.rideapp.core.domain.model.Wallet
import com.rideapp.core.domain.model.WalletTransaction
import com.rideapp.core.domain.model.WithdrawalRequest

interface WalletRepository {
    suspend fun getWalletBalance(): Result<Double>
    suspend fun getWalletSummary(): Result<Wallet?>
    suspend fun getTransactions(limit: Int, offset: Int): Result<List<WalletTransaction>>
    suspend fun getEarningsBetween(from: String, to: String): Result<Double>
    suspend fun getSavedBankDetails(): Result<SavedBankDetails>
    suspend fun getMyWithdrawals(): Result<List<WithdrawalRequest>>
    suspend fun requestWithdrawal(
        amount: Double,
        bank: String,
        accountType: String,
        accountNumber: String,
        holderIdNumber: String,
    ): Result<Double>
    suspend fun getReceiptSignedUrl(storagePath: String): Result<String>
}
