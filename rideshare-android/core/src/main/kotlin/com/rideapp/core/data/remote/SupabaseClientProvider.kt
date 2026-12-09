package com.rideapp.core.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

/**
 * Creates and returns a configured [SupabaseClient].
 * The URL and key are injected from BuildConfig — never hardcoded.
 */
fun createSupabaseClient(supabaseUrl: String, supabaseKey: String): SupabaseClient =
    createSupabaseClient(
        supabaseUrl = supabaseUrl,
        supabaseKey = supabaseKey
    ) {
        install(Auth)
        install(Postgrest)
        install(Storage)
        install(Realtime)
        install(Functions)
    }

/**
 * Injectable wrapper for [SupabaseClient].
 * ViewModels receive this via Hilt instead of [SupabaseClient] directly,
 * allowing them to access the client through the [client] property.
 */
class SupabaseClientProvider(val client: SupabaseClient)
