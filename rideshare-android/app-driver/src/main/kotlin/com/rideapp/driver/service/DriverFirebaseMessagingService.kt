package com.rideapp.driver.service

import android.content.Intent
import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.rideapp.core.data.remote.SupabaseClientProvider
import com.rideapp.driver.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class DriverFirebaseMessagingService : FirebaseMessagingService() {

    @Inject lateinit var supabaseClientProvider: SupabaseClientProvider
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val data = remoteMessage.data
        when (data["type"]) {
            "trip_request" -> {
                val tripId = data["trip_id"] ?: return
                // Lanzar MainActivity con acción para abrir TripRequestScreen
                val intent = Intent(this, MainActivity::class.java).apply {
                    action = "com.rideapp.driver.TRIP_REQUEST"
                    putExtra("trip_id", tripId)
                    putExtra("origin_address", data["origin_address"] ?: "")
                    putExtra("destination_address", data["destination_address"] ?: "")
                    putExtra("estimated_fare", data["estimated_fare"]?.toDoubleOrNull() ?: 0.0)
                    putExtra("vehicle_type", data["vehicle_type"] ?: "taxi")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(intent)
            }
        }
    }

    override fun onNewToken(token: String) {
        Log.d("FCM", "Nuevo token FCM del conductor: $token")
        scope.launch {
            runCatching {
                val client = supabaseClientProvider.client
                val uid = client.auth.currentUserOrNull()?.id ?: return@launch
                client.postgrest["profiles"].update(mapOf("fcm_token" to token)) {
                    filter { eq("id", uid) }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
