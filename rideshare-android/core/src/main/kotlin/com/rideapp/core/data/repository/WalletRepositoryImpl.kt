package com.rideapp.core.data.repository

import com.rideapp.core.data.remote.dto.ProfileBankDto
import com.rideapp.core.data.remote.dto.WalletDto
import com.rideapp.core.data.remote.dto.WalletTransactionDto
import com.rideapp.core.data.remote.dto.WithdrawalRequestDto
import com.rideapp.core.domain.model.SavedBankDetails
import com.rideapp.core.domain.model.WalletTransaction
import com.rideapp.core.domain.model.WithdrawalRequest
import com.rideapp.core.domain.repository.WalletRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

class WalletRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : WalletRepository {

    private suspend fun requireCurrentUserId(): String {
        supabase.auth.awaitInitialization()
        return supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Tu sesión expiró. Vuelve a iniciar sesión.")
    }

    private suspend fun getMyWalletOrNull(): WalletDto? {
        val uid = requireCurrentUserId()
        return supabase.postgrest
            .from("wallets")
            .select { filter { eq("profile_id", uid) } }
            .decodeSingleOrNull<WalletDto>()
    }

    override suspend fun getWalletBalance(): Result<Double> =
        runCatching {
            getMyWalletOrNull()?.balance ?: 0.0
        }

    override suspend fun getWalletSummary(): Result<com.rideapp.core.domain.model.Wallet?> =
        runCatching {
            getMyWalletOrNull()?.toWallet()
        }

    override suspend fun getTransactions(limit: Int, offset: Int): Result<List<WalletTransaction>> =
        runCatching {
            val wallet = getMyWalletOrNull() ?: return@runCatching emptyList()

            supabase.postgrest
                .from("wallet_transactions")
                .select {
                    filter { eq("wallet_id", wallet.id) }
                    order("created_at", Order.DESCENDING)
                    range(offset.toLong(), (offset + limit - 1).toLong())
                }
                .decodeList<WalletTransactionDto>()
                .map { it.toWalletTransaction() }
        }

    override suspend fun getEarningsBetween(from: String, to: String): Result<Double> =
        runCatching {
            val wallet = getMyWalletOrNull() ?: return@runCatching 0.0

            supabase.postgrest
                .from("wallet_transactions")
                .select {
                    filter {
                        eq("wallet_id", wallet.id)
                        eq("type", "trip_earning")
                        gte("created_at", from)
                        lt("created_at", to)
                    }
                }
                .decodeList<WalletTransactionDto>()
                .sumOf { it.amount }
        }

    override suspend fun getSavedBankDetails(): Result<SavedBankDetails> = runCatching {
        val uid = requireCurrentUserId()
        supabase.postgrest
            .from("profiles")
            .select { filter { eq("id", uid) } }
            .decodeSingleOrNull<ProfileBankDto>()
            ?.toDomain()
            ?: SavedBankDetails()
    }

    override suspend fun getMyWithdrawals(): Result<List<WithdrawalRequest>> = runCatching {
        val uid = requireCurrentUserId()
        supabase.postgrest
            .from("withdrawal_requests")
            .select {
                filter { eq("driver_id", uid) }
                order("created_at", Order.DESCENDING)
                limit(30)
            }
            .decodeList<WithdrawalRequestDto>()
            .map { it.toDomain() }
    }

    override suspend fun requestWithdrawal(
        amount: Double,
        bank: String,
        accountType: String,
        accountNumber: String,
        holderIdNumber: String,
    ): Result<Double> = runCatching {
        val result = supabase.postgrest.rpc(
            function = "request_withdrawal",
            parameters = buildJsonObject {
                put("p_amount", amount)
                put("p_bank", bank.trim())
                put("p_account_type", accountType.trim().lowercase())
                put("p_account_number", accountNumber.trim())
                put("p_holder_id_number", holderIdNumber.trim())
            },
        ).decodeAs<JsonObject>()
        result["balance_after"]?.jsonPrimitive?.doubleOrNull ?: 0.0
    }

    override suspend fun getReceiptSignedUrl(storagePath: String): Result<String> = runCatching {
        if (storagePath.startsWith("http")) return@runCatching storagePath
        supabase.storage.from("receipts").createSignedUrl(storagePath, expiresIn = 3600.seconds)
    }
}
