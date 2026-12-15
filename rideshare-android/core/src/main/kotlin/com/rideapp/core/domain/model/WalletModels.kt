package com.rideapp.core.domain.model

data class JagooBankAccount(
    val bank: String,
    val accountType: String,
    val accountNumber: String,
    val holderName: String,
    val holderId: String = "",
)

data class WalletSettings(
    val bankAccounts: List<JagooBankAccount>,
    val minWithdrawal: Double = 5.0,
    val maxRecharge: Double = 100.0,
)

data class RechargeRequest(
    val id: String,
    val userId: String,
    val amount: Double,
    val method: String,
    val reference: String?,
    val receiptUrl: String?,
    val status: String,         // pending, approved, rejected
    val rejectReason: String?,
    val createdAt: String,
    val reviewedAt: String?,
)

data class WithdrawalRequest(
    val id: String,
    val driverId: String,
    val amount: Double,
    val bank: String,
    val accountType: String,
    val accountNumber: String,
    val holderIdNumber: String,
    val status: String,         // pending, paid, rejected
    val receiptUrl: String?,
    val rejectReason: String?,
    val createdAt: String,
    val reviewedAt: String?,
)

data class SavedBankDetails(
    val bankName: String = "",
    val accountType: String = "ahorros",
    val accountNumber: String = "",
    val holderIdNumber: String = "",
)

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val type: String,
    val isRead: Boolean,
    val sentAt: String,
)
