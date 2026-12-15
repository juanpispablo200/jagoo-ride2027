package com.rideapp.passenger.feature.wallet

import com.rideapp.core.domain.model.AppNotification
import com.rideapp.core.domain.model.RechargeRequest
import com.rideapp.core.domain.model.WalletTransaction

data class WalletUiState(
    val balance: Double = 0.0,
    val transactions: List<WalletTransaction> = emptyList(),
    val recharges: List<RechargeRequest> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: String? = null,
    val currentOffset: Int = 0,
)
