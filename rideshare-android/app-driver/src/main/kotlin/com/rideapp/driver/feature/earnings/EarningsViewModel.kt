package com.rideapp.driver.feature.earnings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.repository.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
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
            // Los totales de día/semana/mes se agregan server-side por rango de fechas
            // (trae todas las transacciones trip_earning del rango, no solo una página).
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }

            val startOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val now = Calendar.getInstance()
            val weekAgo = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -7) }
            val monthAgo = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -30) }

            val todayFrom = sdf.format(startOfDay.time)
            val nowStr = sdf.format(now.time)
            val weekFrom = sdf.format(weekAgo.time)
            val monthFrom = sdf.format(monthAgo.time)

            val todayDeferred = async { walletRepository.getEarningsBetween(todayFrom, nowStr) }
            val weekDeferred = async { walletRepository.getEarningsBetween(weekFrom, nowStr) }
            val monthDeferred = async { walletRepository.getEarningsBetween(monthFrom, nowStr) }
            val balanceDeferred = async { walletRepository.getWalletBalance() }
            val txDeferred = async { walletRepository.getTransactions(limit = PAGE_SIZE, offset = 0) }

            val balance = balanceDeferred.await().getOrDefault(0.0)
            val allTx = txDeferred.await().getOrDefault(emptyList())
            val earningTx = allTx.filter { it.type == "trip_earning" }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    balance = balance,
                    earningsToday = todayDeferred.await().getOrDefault(0.0),
                    earningsWeek = weekDeferred.await().getOrDefault(0.0),
                    earningsMonth = monthDeferred.await().getOrDefault(0.0),
                    transactions = earningTx,
                    currentOffset = allTx.size,
                    hasMore = allTx.size == PAGE_SIZE,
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
