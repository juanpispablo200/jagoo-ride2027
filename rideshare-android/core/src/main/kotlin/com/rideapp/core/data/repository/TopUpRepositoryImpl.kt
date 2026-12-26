package com.rideapp.core.data.repository

import com.rideapp.core.data.remote.dto.AppNotificationDto
import com.rideapp.core.data.remote.dto.TopUpRequestDto
import com.rideapp.core.data.remote.dto.WalletSettingsDto
import com.rideapp.core.domain.model.AppNotification
import com.rideapp.core.domain.model.RechargeRequest
import com.rideapp.core.domain.model.WalletSettings
import com.rideapp.core.domain.repository.TopUpRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

class TopUpRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
) : TopUpRepository {

    private suspend fun requireUserId(): String {
        supabase.auth.awaitInitialization()
        return supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Tu sesión expiró. Vuelve a iniciar sesión.")
    }

    override suspend fun getWalletSettings(): Result<WalletSettings> = runCatching {
        supabase.auth.awaitInitialization()
        supabase.postgrest
            .from("wallet_settings")
            .select()
            .decodeSingle<WalletSettingsDto>()
            .toDomain()
    }

    override suspend fun uploadReceipt(bytes: ByteArray, fileExtension: String): Result<String> =
        runCatching {
            val userId = requireUserId()
            val ext = fileExtension.lowercase().ifBlank { "jpg" }
            val path = "$userId/recharge_${System.currentTimeMillis()}.$ext"
            val bucket = supabase.storage.from("receipts")
            bucket.upload(path, bytes) { upsert = true }
            path
        }

    override suspend fun submitTopUpRequest(
        amount: Double,
        method: String,
        reference: String?,
        receiptUrl: String?,
    ): Result<Unit> = runCatching {
        val userId = requireUserId()

        supabase.postgrest
            .from("top_up_requests")
            .insert(
                buildJsonObject {
                    put("user_id", userId)
                    put("amount", amount)
                    put("method", method)
                    if (!reference.isNullOrBlank()) put("reference", reference.trim())
                    if (!receiptUrl.isNullOrBlank()) put("receipt_url", receiptUrl.trim())
                }
            )
        Unit
    }

    override suspend fun getMyTopUpRequests(): Result<List<RechargeRequest>> = runCatching {
        val userId = requireUserId()
        supabase.postgrest
            .from("top_up_requests")
            .select {
                filter { eq("user_id", userId) }
                order("created_at", Order.DESCENDING)
                limit(30)
            }
            .decodeList<TopUpRequestDto>()
            .map { it.toDomain() }
    }

    override suspend fun getUnreadWalletNotifications(): Result<List<AppNotification>> = runCatching {
        supabase.auth.awaitInitialization()
        val userId = supabase.auth.currentUserOrNull()?.id ?: return@runCatching emptyList()
        supabase.postgrest
            .from("notifications")
            .select {
                filter {
                    eq("user_id", userId)
                    eq("is_read", false)
                    isIn("type", listOf("recharge_approved", "recharge_rejected", "withdrawal_paid", "withdrawal_rejected"))
                }
                order("sent_at", Order.DESCENDING)
                limit(10)
            }
            .decodeList<AppNotificationDto>()
            .map { it.toDomain() }
            .distinctBy { "${it.type}|${it.body}" }
    }

    override suspend fun markNotificationRead(notificationId: String): Result<Unit> = runCatching {
        supabase.postgrest
            .from("notifications")
            .update(
                buildJsonObject {
                    put("is_read", true)
                    put("read_at", java.time.Instant.now().toString())
                }
            ) {
                filter { eq("id", notificationId) }
            }
        Unit
    }
}
