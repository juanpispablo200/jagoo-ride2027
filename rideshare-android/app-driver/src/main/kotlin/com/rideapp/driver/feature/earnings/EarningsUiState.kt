package com.rideapp.driver.feature.earnings

import com.rideapp.core.domain.model.AppNotification
import com.rideapp.core.domain.model.SavedBankDetails
import com.rideapp.core.domain.model.WalletTransaction
import com.rideapp.core.domain.model.WithdrawalRequest

data class EarningsUiState(
    val balance: Double = 0.0,
    val commissionOwed: Double = 0.0,
    val lifetimeEarned: Double = 0.0,
    val pendingWithdrawalAmount: Double = 0.0,
    val hasPendingWithdrawal: Boolean = false,
    val minWithdrawal: Double = 5.0,
    val earningsToday: Double = 0.0,
    val earningsWeek: Double = 0.0,
    val earningsMonth: Double = 0.0,
    val transactions: List<WalletTransaction> = emptyList(),
    val withdrawals: List<WithdrawalRequest> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val savedBank: SavedBankDetails = SavedBankDetails(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val isSubmittingWithdrawal: Boolean = false,
    val withdrawalSubmitted: Boolean = false,
    val receiptViewerUrl: String? = null,
    val error: String? = null,
    val currentOffset: Int = 0,
)
