package com.rideapp.passenger

import android.app.NotificationManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.rideapp.core.ui.theme.RideAppTheme
import com.rideapp.passenger.navigation.PassengerNavGraph
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var pendingTripId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearPassengerNotifications()
        handleNotificationIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            RideAppTheme {
                PassengerNavGraph(
                    pendingTripId = pendingTripId,
                    onConsumePendingTrip = { pendingTripId = null },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Al entrar o volver a la app, limpiar avisos de la bandeja automáticamente
        clearPassengerNotifications()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        clearPassengerNotifications()
        handleNotificationIntent(intent)
    }

    private fun clearPassengerNotifications() {
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancelAll()
        }
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        // Evitar que reabrir la app desde "Recientes" vuelva a abrir un viaje viejo
        if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return

        val msgType = intent.getStringExtra("type")
        val tripId = intent.getStringExtra("trip_id")

        // Limpiar extras de inmediato para que nunca haga bucle
        intent.removeExtra("trip_id")
        intent.removeExtra("type")

        // No reabrir pantalla de viaje activo si el aviso era de viaje completado o cancelado
        if (msgType == "trip_completed" || msgType == "trip_cancelled") return

        if (!tripId.isNullOrBlank()) {
            pendingTripId = tripId
        }
    }
}
