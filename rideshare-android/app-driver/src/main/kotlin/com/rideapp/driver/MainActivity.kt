package com.rideapp.driver

import android.app.NotificationManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.rideapp.core.ui.theme.RideAppTheme
import com.rideapp.driver.navigation.DriverNavGraph
import com.rideapp.driver.navigation.IncomingTripPayload
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var pendingTripRequest by mutableStateOf<IncomingTripPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        clearDriverNotifications()
        handleTripRequestIntent(intent)
        enableEdgeToEdge()
        setContent {
            RideAppTheme {
                DriverNavGraph(
                    pendingTripRequest = pendingTripRequest,
                    onConsumePendingTripRequest = { pendingTripRequest = null },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Al abrir o volver a la app, eliminar automáticamente avisos viejos de la bandeja
        clearDriverNotifications()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        clearDriverNotifications()
        handleTripRequestIntent(intent)
    }

    private fun clearDriverNotifications() {
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancelAll()
        }
    }

    private fun handleTripRequestIntent(intent: Intent?) {
        if (intent == null) return
        // Evitar que reabrir la app desde "Recientes" vuelva a disparar una notificación vieja
        if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return

        val extras = intent.extras ?: return
        val isTripAction = intent.action == "com.rideapp.driver.TRIP_REQUEST"
        val msgType = extras.getString("type")
        val tripId = extras.getString("trip_id")?.takeIf { it.isNotBlank() } ?: return
        if (!isTripAction && msgType != null && msgType != "trip_request") return

        val fare = extras.getString("estimated_fare")?.toDoubleOrNull()
            ?: extras.getDouble("estimated_fare", 0.0)

        pendingTripRequest = IncomingTripPayload(
            tripId = tripId,
            originAddress = extras.getString("origin_address") ?: "",
            destinationAddress = extras.getString("destination_address") ?: "",
            estimatedFare = fare,
            vehicleType = extras.getString("vehicle_type") ?: "taxi",
        )

        // Limpiar extras y acción para que nunca se reprocese en bucle
        intent.action = null
        intent.removeExtra("trip_id")
        intent.removeExtra("type")
        intent.removeExtra("origin_address")
        intent.removeExtra("destination_address")
        intent.removeExtra("estimated_fare")
        intent.removeExtra("vehicle_type")
    }
}
