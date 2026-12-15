package com.rideapp.core.data.remote.dto

import com.rideapp.core.domain.model.AppNotification
import com.rideapp.core.domain.model.JagooBankAccount
import com.rideapp.core.domain.model.SavedBankDetails
import com.rideapp.core.domain.model.WalletSettings
import com.rideapp.core.domain.model.WithdrawalRequest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class JagooBankAccountDto(
    @SerialName("bank") val bank: String = "",
    @SerialName("account_type") val account_type: String = "Corriente",
    @SerialName("account_number") val account_number: String = "",
    @SerialName("holder_name") val holder_name: String = "Jagoo Ride Ecuador",
    @SerialName("holder_id") val holder_id: String = "",
) {
    fun toDomain(): JagooBankAccount = JagooBankAccount(
        bank = bank,
        accountType = account_type,
        accountNumber = account_number,
        holderName = holder_name,
        holderId = holder_id,
    )
}

@Serializable
data class WalletSettingsDto(
    @SerialName("bank_accounts") val bank_accounts: List<JagooBankAccountDto> = emptyList(),
    @SerialName("min_withdrawal") val min_withdrawal: Double = 5.0,
    @SerialName("max_recharge") val max_recharge: Double = 100.0,
) {
    fun toDomain(): WalletSettings = WalletSettings(
        bankAccounts = bank_accounts.map { it.toDomain() },
        minWithdrawal = min_withdrawal,
        maxRecharge = max_recharge,
    )
}

@Serializable
data class WithdrawalRequestDto(
    @SerialName("id") val id: String,
    @SerialName("driver_id") val driver_id: String,
    @SerialName("amount") val amount: Double,
    @SerialName("bank") val bank: String,
    @SerialName("account_type") val account_type: String,
    @SerialName("account_number") val account_number: String,
    @SerialName("holder_id_number") val holder_id_number: String,
    @SerialName("status") val status: String,
    @SerialName("receipt_url") val receipt_url: String? = null,
    @SerialName("reject_reason") val reject_reason: String? = null,
    @SerialName("created_at") val created_at: String,
    @SerialName("reviewed_at") val reviewed_at: String? = null,
) {
    fun toDomain(): WithdrawalRequest = WithdrawalRequest(
        id = id,
        driverId = driver_id,
        amount = amount,
        bank = bank,
        accountType = account_type,
        accountNumber = account_number,
        holderIdNumber = holder_id_number,
        status = status,
        receiptUrl = receipt_url,
        rejectReason = reject_reason,
        createdAt = created_at,
        reviewedAt = reviewed_at,
    )
}

@Serializable
data class ProfileBankDto(
    @SerialName("bank_name") val bank_name: String? = null,
    @SerialName("bank_account_type") val bank_account_type: String? = null,
    @SerialName("bank_account_number") val bank_account_number: String? = null,
    @SerialName("bank_holder_id") val bank_holder_id: String? = null,
) {
    fun toDomain(): SavedBankDetails = SavedBankDetails(
        bankName = bank_name.orEmpty(),
        accountType = bank_account_type ?: "ahorros",
        accountNumber = bank_account_number.orEmpty(),
        holderIdNumber = bank_holder_id.orEmpty(),
    )
}

@Serializable
data class AppNotificationDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("body") val body: String,
    @SerialName("type") val type: String,
    @SerialName("is_read") val is_read: Boolean = false,
    @SerialName("sent_at") val sent_at: String,
) {
    fun toDomain(): AppNotification = AppNotification(
        id = id,
        title = title,
        body = body,
        type = type,
        isRead = is_read,
        sentAt = sent_at,
    )
}
