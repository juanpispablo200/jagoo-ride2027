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
        private const val TRIP_STATUS_NOTIFICATION_ID = 3001
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val data = remoteMessage.data
        val type = data["type"]
        val (title, body) = when (type) {
            "trip_accepted" -> Pair("Taxi asignado", "Tu taxi está en camino")
            "driver_arrived" -> Pair("Tu taxi llegó", "El conductor te espera en el punto de abordaje")
            "trip_started" -> Pair("Viaje iniciado", "Estás en camino hacia tu destino")
            "trip_completed" -> Pair("Viaje completado", "Gracias por viajar con Jagoo Ride Tena")
            "trip_cancelled" -> Pair("Viaje cancelado", "La solicitud de viaje fue cancelada")
            else -> Pair(
                remoteMessage.notification?.title ?: "Jagoo Ride Tena",
                remoteMessage.notification?.body ?: ""
            )
        }
        val shouldOpenTrip = type != "trip_completed" && type != "trip_cancelled"
        showNotification(
            title = title,
            body = body,
            tripId = if (shouldOpenTrip) data["trip_id"] else null,
            type = type,
        )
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

    private fun showNotification(title: String, body: String, tripId: String?, type: String?) {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Notificaciones Jagoo Ride",
            NotificationManager.IMPORTANCE_HIGH
        )
        manager.createNotificationChannel(channel)

        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            tripId?.let { putExtra("trip_id", it) }
            type?.let { putExtra("type", it) }
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            (tripId ?: type ?: "trip").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .setTimeoutAfter(60_000L)
            .setContentIntent(pendingIntent)
            .build()

        // Usar un ID único por viaje para reemplazar el aviso anterior en lugar de apilar avisos viejos
        manager.notify(TRIP_STATUS_NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
