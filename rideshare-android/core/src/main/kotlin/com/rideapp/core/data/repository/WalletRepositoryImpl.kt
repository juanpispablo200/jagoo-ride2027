package com.rideapp.core.data.repository

import com.rideapp.core.data.remote.dto.WalletDto
import com.rideapp.core.domain.repository.WalletRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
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
}
