package com.rideapp.core.data.repository

import com.rideapp.core.data.remote.dto.WalletDto
import com.rideapp.core.data.remote.dto.WalletTransactionDto
import com.rideapp.core.domain.model.WalletTransaction
import com.rideapp.core.domain.repository.WalletRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import javax.inject.Inject

class WalletRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : WalletRepository {

    override suspend fun getWalletBalance(): Result<Double> =
        runCatching {
            // RLS policy "wallets: usuario ve su propia billetera" filters by auth.uid(),
            // so no explicit filter is needed here.
            val wallet = supabase.postgrest
                .from("wallets")
                .select()
                .decodeSingle<WalletDto>()
            wallet.balance
        }

    override suspend fun getTransactions(limit: Int, offset: Int): Result<List<WalletTransaction>> =
        runCatching {
            // Get the wallet id for the current user first (RLS restricts to current user)
            val wallet = supabase.postgrest
                .from("wallets")
                .select()
                .decodeSingle<WalletDto>()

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
}
