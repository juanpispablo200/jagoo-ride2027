package com.rideapp.passenger.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.rideapp.core.data.remote.SupabaseClientProvider
import com.rideapp.passenger.MainActivity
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
class PassengerFirebaseMessagingService : FirebaseMessagingService() {

    @Inject lateinit var supabaseClientProvider: SupabaseClientProvider
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        const val CHANNEL_ID = "passenger_notifications"
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val data = remoteMessage.data
        val (title, body) = when (data["type"]) {
            "trip_accepted" -> Pair("Conductor asignado", "Tu conductor está en camino")
            "driver_arrived" -> Pair("Conductor llegó", "Tu conductor está esperando")
            "trip_completed" -> Pair("Viaje completado", "Tu viaje ha finalizado")
            else -> Pair(
                remoteMessage.notification?.title ?: "RideApp",
                remoteMessage.notification?.body ?: ""
            )
        }
        showNotification(title, body, data["trip_id"])
    }

    override fun onNewToken(token: String) {
        Log.d("FCM", "Nuevo token FCM del pasajero: $token")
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

    private fun showNotification(title: String, body: String, tripId: String?) {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Notificaciones RideApp",
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)

        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            tripId?.let { putExtra("trip_id", it) }
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
