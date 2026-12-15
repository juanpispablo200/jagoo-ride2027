package com.rideapp.core.domain.repository

import com.rideapp.core.domain.model.AppNotification
import com.rideapp.core.domain.model.RechargeRequest
import com.rideapp.core.domain.model.WalletSettings

interface TopUpRepository {
    suspend fun getWalletSettings(): Result<WalletSettings>
    suspend fun uploadReceipt(bytes: ByteArray, fileExtension: String = "jpg"): Result<String>
    suspend fun submitTopUpRequest(
        amount: Double,
        method: String,
        reference: String? = null,
        receiptUrl: String? = null,
    ): Result<Unit>
    suspend fun getMyTopUpRequests(): Result<List<RechargeRequest>>
    suspend fun getUnreadWalletNotifications(): Result<List<AppNotification>>
    suspend fun markNotificationRead(notificationId: String): Result<Unit>
}
