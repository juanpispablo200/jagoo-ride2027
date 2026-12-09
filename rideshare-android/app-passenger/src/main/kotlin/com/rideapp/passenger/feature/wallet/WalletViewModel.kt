package com.rideapp.passenger.feature.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.repository.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PAGE_SIZE = 20

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WalletUiState())
    val uiState: StateFlow<WalletUiState> = _uiState

    init {
        loadWallet()
    }

    fun loadWallet() {
        _uiState.update { it.copy(isLoading = true, error = null, currentOffset = 0, transactions = emptyList()) }
        viewModelScope.launch {
            val balanceResult = walletRepository.getWalletBalance()
            val txResult = walletRepository.getTransactions(limit = PAGE_SIZE, offset = 0)

            val balance = balanceResult.getOrDefault(0.0)
            val transactions = txResult.getOrDefault(emptyList())

            _uiState.update {
                it.copy(
                    isLoading = false,
                    balance = balance,
                    transactions = transactions,
                    currentOffset = transactions.size,
                    hasMore = transactions.size == PAGE_SIZE,
                    error = balanceResult.exceptionOrNull()?.message
                        ?: txResult.exceptionOrNull()?.message,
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
                        _uiState.update { it.copy(isLoadingMore = false, error = e.message) }
                    }
                )
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
