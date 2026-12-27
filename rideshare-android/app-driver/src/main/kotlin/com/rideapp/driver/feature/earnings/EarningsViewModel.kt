package com.rideapp.driver.feature.earnings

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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

private const val PAGE_SIZE = 20

@HiltViewModel
class EarningsViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val topUpRepository: TopUpRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EarningsUiState())
    val uiState: StateFlow<EarningsUiState> = _uiState

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, error = null, currentOffset = 0) }
        viewModelScope.launch {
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
            val walletDeferred = async { walletRepository.getWalletSummary() }
            val txDeferred = async { walletRepository.getTransactions(limit = PAGE_SIZE, offset = 0) }
            val withdrawalsDeferred = async { walletRepository.getMyWithdrawals() }
            val bankDeferred = async { walletRepository.getSavedBankDetails() }
            val settingsDeferred = async { topUpRepository.getWalletSettings() }
            val notifDeferred = async { topUpRepository.getUnreadWalletNotifications() }

            val walletResult = walletDeferred.await()
            val txResult = txDeferred.await()
            val withdrawalsResult = withdrawalsDeferred.await()

            val walletSummary = walletResult.getOrNull()
            val balance = walletSummary?.balance ?: 0.0
            val commissionOwed = walletSummary?.commissionOwed ?: 0.0
            val lifetimeEarned = walletSummary?.lifetimeEarned ?: 0.0
            val allTx = txResult.getOrDefault(emptyList())
            val withdrawals = withdrawalsResult.getOrDefault(emptyList())
            val pendingSum = withdrawals.filter { it.status == "pending" }.sumOf { it.amount }
            val rawError = walletResult.exceptionOrNull() ?: txResult.exceptionOrNull()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    balance = balance,
                    commissionOwed = commissionOwed,
                    lifetimeEarned = lifetimeEarned,
                    pendingWithdrawalAmount = pendingSum,
                    hasPendingWithdrawal = withdrawals.any { w -> w.status == "pending" },
                    minWithdrawal = settingsDeferred.await().getOrNull()?.minWithdrawal ?: 5.0,
                    earningsToday = todayDeferred.await().getOrDefault(0.0),
                    earningsWeek = weekDeferred.await().getOrDefault(0.0),
                    earningsMonth = monthDeferred.await().getOrDefault(0.0),
                    transactions = allTx,
                    withdrawals = withdrawals,
                    savedBank = bankDeferred.await().getOrNull() ?: it.savedBank,
                    notifications = notifDeferred.await().getOrDefault(emptyList()),
                    currentOffset = allTx.size,
                    hasMore = allTx.size == PAGE_SIZE,
                    error = rawError?.toUserFriendlyMessage("No se pudieron cargar tus ganancias."),
                )
            }
        }
    }

    fun requestWithdrawal(
        amount: Double,
        bank: String,
        accountType: String,
        accountNumber: String,
        holderIdNumber: String,
    ) {
        _uiState.update { it.copy(isSubmittingWithdrawal = true, error = null, withdrawalSubmitted = false) }
        viewModelScope.launch {
            walletRepository.requestWithdrawal(
                amount = amount,
                bank = bank,
                accountType = accountType,
                accountNumber = accountNumber,
                holderIdNumber = holderIdNumber,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isSubmittingWithdrawal = false, withdrawalSubmitted = true) }
                    load()
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isSubmittingWithdrawal = false,
                            error = e.toUserFriendlyMessage("No se pudo solicitar el retiro"),
                        )
                    }
                }
            )
        }
    }

    fun openReceipt(storagePath: String) {
        viewModelScope.launch {
            walletRepository.getReceiptSignedUrl(storagePath)
                .onSuccess { url -> _uiState.update { it.copy(receiptViewerUrl = url) } }
                .onFailure { e -> _uiState.update { it.copy(error = e.toUserFriendlyMessage("No se pudo abrir el comprobante")) } }
        }
    }

    fun closeReceipt() = _uiState.update { it.copy(receiptViewerUrl = null) }

    fun dismissNotification(notificationId: String) {
        _uiState.update { state ->
            state.copy(notifications = state.notifications.filterNot { it.id == notificationId })
        }
        viewModelScope.launch {
            topUpRepository.markNotificationRead(notificationId)
        }
    }

    fun resetWithdrawalSubmitted() = _uiState.update { it.copy(withdrawalSubmitted = false) }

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
