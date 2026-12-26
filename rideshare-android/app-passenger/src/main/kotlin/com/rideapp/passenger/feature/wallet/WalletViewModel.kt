package com.rideapp.passenger.feature.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.repository.TopUpRepository
import com.rideapp.core.domain.repository.WalletRepository
import com.rideapp.core.util.toUserFriendlyMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PAGE_SIZE = 20

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val topUpRepository: TopUpRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WalletUiState())
    val uiState: StateFlow<WalletUiState> = _uiState

    init {
        loadWallet()
    }

    fun loadWallet() {
        _uiState.update { it.copy(isLoading = true, error = null, currentOffset = 0) }
        viewModelScope.launch {
            val balanceDeferred = async { walletRepository.getWalletBalance() }
            val txDeferred = async { walletRepository.getTransactions(limit = PAGE_SIZE, offset = 0) }
            val rechargesDeferred = async { topUpRepository.getMyTopUpRequests() }
            val notifDeferred = async { topUpRepository.getUnreadWalletNotifications() }

            val balanceResult = balanceDeferred.await()
            val txResult = txDeferred.await()
            val rechargesResult = rechargesDeferred.await()
            val notifResult = notifDeferred.await()

            val balance = balanceResult.getOrDefault(0.0)
            val transactions = txResult.getOrDefault(emptyList())
            val recharges = rechargesResult.getOrDefault(emptyList())
            val notifications = notifResult.getOrDefault(emptyList())

            val rawError = balanceResult.exceptionOrNull()
                ?: txResult.exceptionOrNull()
                ?: rechargesResult.exceptionOrNull()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    balance = balance,
                    transactions = transactions,
                    recharges = recharges,
                    notifications = notifications,
                    currentOffset = transactions.size,
                    hasMore = transactions.size == PAGE_SIZE,
                    error = rawError?.toUserFriendlyMessage("No se pudo cargar tu billetera. Intenta de nuevo."),
                )
            }
        }
    }

    fun dismissNotification(notificationId: String) {
        _uiState.update { state ->
            state.copy(notifications = state.notifications.filterNot { it.id == notificationId })
        }
        viewModelScope.launch {
            topUpRepository.markNotificationRead(notificationId)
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
                        _uiState.update {
                            it.copy(
                                isLoadingMore = false,
                                transactions = it.transactions + newTx,
                                currentOffset = it.currentOffset + newTx.size,
                                hasMore = newTx.size == PAGE_SIZE,
                            )
                        }
                    },
                    onFailure = { e ->
                        _uiState.update {
                            it.copy(
                                isLoadingMore = false,
                                error = e.toUserFriendlyMessage("No se pudieron cargar más movimientos."),
                            )
                        }
                    }
                )
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
