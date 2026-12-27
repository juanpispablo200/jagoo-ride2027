package com.rideapp.driver.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.rideapp.core.data.remote.SupabaseClientProvider
import dagger.hilt.android.AndroidEntryPoint
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

@AndroidEntryPoint
class LocationBroadcastService : Service() {

    @Inject lateinit var supabaseClientProvider: SupabaseClientProvider

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null
    private var activeDriverId: String? = null
    private var activeTripId: String? = null
    private var activeDriverChannel: RealtimeChannel? = null
    private var subscribedDriverId: String? = null

    companion object {
        const val CHANNEL_ID = "location_service_channel"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_DRIVER_ID = "driver_id"
        const val EXTRA_TRIP_ID = "trip_id"
        const val ACTION_UPDATE_TRIP = "com.rideapp.driver.UPDATE_TRIP"
        const val ACTION_CLEAR_TRIP = "com.rideapp.driver.CLEAR_TRIP"
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_UPDATE_TRIP -> activeTripId = intent.getStringExtra(EXTRA_TRIP_ID)
            ACTION_CLEAR_TRIP -> activeTripId = null
            else -> {
                val driverId = intent?.getStringExtra(EXTRA_DRIVER_ID)
                if (driverId.isNullOrBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                activeDriverId = driverId
                activeTripId = intent.getStringExtra(EXTRA_TRIP_ID)
                startLocationUpdates()
            }
        }
        return START_NOT_STICKY
    }

    private fun startLocationUpdates() {
        // Evitar callbacks duplicados si el servicio se inicia más de una vez
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
            locationCallback = null
        }

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 3500L
        ).setMinUpdateIntervalMillis(3000L).build()

        val supabase = supabaseClientProvider.client

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                val driverId = activeDriverId ?: return
                val tripId = activeTripId

                serviceScope.launch {
                    // Esperar sesión autenticada; nunca enviar PATCH sin JWT (evita 401 permission denied)
                    runCatching { supabase.auth.awaitInitialization() }
                    if (supabase.auth.currentSessionOrNull() == null) return@launch

                    if (tripId != null) {
                        // Viaje en curso: INSERT en trip_locations con JsonObject tipado
                        runCatching {
                            supabase.postgrest["trip_locations"].insert(
                                buildJsonObject {
                                    put("trip_id", tripId)
                                    put("driver_id", driverId)
                                    put("lat", location.latitude)
                                    put("lng", location.longitude)
                                    put("heading", location.bearing.toDouble())
                                    put("speed_kmh", (location.speed * 3.6).toDouble())
                                }
                            )
                        }
                    } else {
                        // Sin viaje activo: Broadcast al canal del conductor (suscrito una sola vez)
                        runCatching {
                            val ch = if (activeDriverChannel != null && subscribedDriverId == driverId) {
                                activeDriverChannel!!
                            } else {
                                activeDriverChannel?.let { old -> runCatching { supabase.realtime.removeChannel(old) } }
                                val newCh = supabase.realtime.channel("driver:$driverId")
                                newCh.subscribe()
                                activeDriverChannel = newCh
                                subscribedDriverId = driverId
                                newCh
                            }
                            ch.broadcast(
                                event = "location",
                                message = buildJsonObject {
                                    put("lat", location.latitude)
                                    put("lng", location.longitude)
                                    put("heading", location.bearing.toDouble())
                                }
                            )
                        }
                    }

                    // Actualizar ubicación actual en la tabla drivers (por drivers.id)
                    runCatching {
                        supabase.postgrest["drivers"].update(
                            buildJsonObject {
                                put("current_lat", location.latitude)
                                put("current_lng", location.longitude)
                                put("location_updated_at", java.time.Instant.now().toString())
                            }
                        ) {
                            filter { eq("id", driverId) }
                        }
                    }
                }
            }
        }
        locationCallback = callback

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                callback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            stopSelf()
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Tena Se Mueve Conductor")
            .setContentText("En línea — buscando viajes")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Servicio de ubicación Tena Se Mueve",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Notificación persistente mientras el conductor está en línea" }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        val ch = activeDriverChannel
        activeDriverChannel = null
        subscribedDriverId = null
        if (ch != null) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { supabaseClientProvider.client.realtime.removeChannel(ch) }
            }
        }
        serviceScope.cancel()
    }
}
