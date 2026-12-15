package com.rideapp.driver.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.util.Log
import androidx.core.app.NotificationCompat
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

    companion object {
        const val TRIP_REQUEST_CHANNEL_ID = "driver_trip_requests"
        private const val TRIP_REQUEST_NOTIFICATION_ID = 2001
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val data = remoteMessage.data
        when (data["type"]) {
            "trip_request" -> {
                val tripId = data["trip_id"] ?: return
                val originAddress = data["origin_address"] ?: "Nuevo viaje cercano"
                val destinationAddress = data["destination_address"] ?: ""
                val estimatedFare = data["estimated_fare"]?.toDoubleOrNull() ?: 0.0
                val vehicleType = data["vehicle_type"] ?: "taxi"
                showTripRequestNotification(
                    tripId = tripId,
                    originAddress = originAddress,
                    destinationAddress = destinationAddress,
                    estimatedFare = estimatedFare,
                    vehicleType = vehicleType,
                )
            }
            else -> {
                val title = remoteMessage.notification?.title ?: return
                val body = remoteMessage.notification?.body ?: ""
                showGeneralNotification(title, body)
            }
        }
    }

    private fun showTripRequestNotification(
        tripId: String,
        originAddress: String,
        destinationAddress: String,
        estimatedFare: Double,
        vehicleType: String,
    ) {
        val manager = getSystemService(NotificationManager::class.java)
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            TRIP_REQUEST_CHANNEL_ID,
            "Solicitudes de viaje",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Alertas urgentes cuando un pasajero solicita un viaje"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 200, 400)
            setSound(soundUri, audioAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)

        // Android 10+/14: usar PendingIntent + fullScreenIntent en lugar de startActivity() directo desde segundo plano
        val intent = Intent(this, MainActivity::class.java).apply {
            action = "com.rideapp.driver.TRIP_REQUEST"
            putExtra("trip_id", tripId)
            putExtra("origin_address", originAddress)
            putExtra("destination_address", destinationAddress)
            putExtra("estimated_fare", estimatedFare)
            putExtra("vehicle_type", vehicleType)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            tripId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val fareText = if (estimatedFare > 0) " · \$%.2f".format(estimatedFare) else ""
        val vehicleLabel = if (vehicleType.equals("moto", ignoreCase = true)) "Moto" else "Taxi"
        val bodyText = buildString {
            append(originAddress)
            if (destinationAddress.isNotBlank()) append(" → $destinationAddress")
        }

        val notification = NotificationCompat.Builder(this, TRIP_REQUEST_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_directions)
            .setContentTitle("Nueva solicitud $vehicleLabel$fareText")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .setTimeoutAfter(15_000L)
            .build()

        manager.notify(TRIP_REQUEST_NOTIFICATION_ID, notification)
    }

    private fun showGeneralNotification(title: String, body: String) {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            TRIP_REQUEST_CHANNEL_ID,
            "Solicitudes de viaje",
            NotificationManager.IMPORTANCE_HIGH,
        )
        manager.createNotificationChannel(channel)
        val notification = NotificationCompat.Builder(this, TRIP_REQUEST_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        manager.notify(System.currentTimeMillis().toInt(), notification)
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
