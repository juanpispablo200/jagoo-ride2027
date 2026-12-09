package com.rideapp.driver.feature.earnings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.repository.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

private const val PAGE_SIZE = 20

@HiltViewModel
class EarningsViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EarningsUiState())
    val uiState: StateFlow<EarningsUiState> = _uiState

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, error = null, currentOffset = 0, transactions = emptyList()) }
        viewModelScope.launch {
            val balanceResult = walletRepository.getWalletBalance()
            val txResult = walletRepository.getTransactions(limit = PAGE_SIZE, offset = 0)

            val balance = balanceResult.getOrDefault(0.0)
            val allTx = txResult.getOrDefault(emptyList())

            // Filter trip_earning transactions and compute period sums
            val earningTx = allTx.filter { it.type == "trip_earning" }

            val now = Calendar.getInstance()
            val sdfDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val todayStr = sdfDate.format(now.time)

            val weekAgo = Calendar.getInstance().also { it.add(Calendar.DAY_OF_YEAR, -7) }
            val monthAgo = Calendar.getInstance().also { it.add(Calendar.DAY_OF_YEAR, -30) }

            val earningsToday = earningTx.filter {
                it.createdAt.startsWith(todayStr)
            }.sumOf { it.amount }

            val earningsWeek = earningTx.filter {
                runCatching {
                    val d = sdfDate.parse(it.createdAt.take(10))
                    d != null && !d.before(weekAgo.time)
                }.getOrDefault(false)
            }.sumOf { it.amount }

            val earningsMonth = earningTx.filter {
                runCatching {
                    val d = sdfDate.parse(it.createdAt.take(10))
                    d != null && !d.before(monthAgo.time)
                }.getOrDefault(false)
            }.sumOf { it.amount }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    balance = balance,
                    earningsToday = earningsToday,
                    earningsWeek = earningsWeek,
                    earningsMonth = earningsMonth,
                    transactions = earningTx,
                    currentOffset = allTx.size,
                    hasMore = allTx.size == PAGE_SIZE,
                    error = txResult.exceptionOrNull()?.message,
                )
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (!state.hasMore || state.isLoadingMore) return
        _uiState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            walletRepository.getTransactions(limit = PAGE_SIZE, offset = state.currentOffset)
                .fold(
                    onSuccess = { newTx ->
                        val earningTx = newTx.filter { it.type == "trip_earning" }
                        _uiState.update {
                            it.copy(
                                isLoadingMore = false,
                                transactions = it.transactions + earningTx,
                                currentOffset = it.currentOffset + newTx.size,
                                hasMore = newTx.size == PAGE_SIZE,
                            )
                        }
                    },
                    onFailure = { e ->
                        _uiState.update { it.copy(isLoadingMore = false, error = e.message) }
                    }
                )
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
