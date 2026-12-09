package com.rideapp.driver.feature.earnings

import com.rideapp.core.domain.model.WalletTransaction

data class EarningsUiState(
    val balance: Double = 0.0,
    val earningsToday: Double = 0.0,
    val earningsWeek: Double = 0.0,
    val earningsMonth: Double = 0.0,
    val transactions: List<WalletTransaction> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: String? = null,
    val currentOffset: Int = 0,
)
