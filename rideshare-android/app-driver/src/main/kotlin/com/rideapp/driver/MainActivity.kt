package com.rideapp.driver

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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleTripRequestIntent(intent)
    }

    private fun handleTripRequestIntent(intent: Intent?) {
        if (intent?.action == "com.rideapp.driver.TRIP_REQUEST") {
            val tripId = intent.getStringExtra("trip_id") ?: return
            pendingTripRequest = IncomingTripPayload(
                tripId = tripId,
                originAddress = intent.getStringExtra("origin_address") ?: "",
                destinationAddress = intent.getStringExtra("destination_address") ?: "",
                estimatedFare = intent.getDoubleExtra("estimated_fare", 0.0),
                vehicleType = intent.getStringExtra("vehicle_type") ?: "taxi",
            )
        }
    }
}
