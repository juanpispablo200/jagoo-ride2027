package com.rideapp.driver.feature.trip_request

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.core.ui.theme.BackgroundLight
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.ErrorColor
import com.rideapp.core.ui.theme.MotoBlue
import com.rideapp.core.ui.theme.MotoBlueSoft
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.TaxiAmberDark
import com.rideapp.core.ui.theme.TaxiAmberSoft
import com.rideapp.core.ui.theme.TextSecondary

@Composable
fun TripRequestScreen(
    tripId: String,
    originAddress: String,
    destinationAddress: String,
    estimatedFare: Double,
    vehicleType: String,
    onAccepted: (String) -> Unit,
    onRejected: () -> Unit,
    viewModel: TripRequestViewModel = hiltViewModel(),
) {
    LaunchedEffect(tripId) {
        viewModel.loadTripRequest(tripId, originAddress, destinationAddress, estimatedFare, vehicleType)
    }

    val uiState by viewModel.uiState.collectAsState()
    val event by viewModel.events.collectAsState()
    val isTaxi = vehicleType.equals("taxi", ignoreCase = true)

    LaunchedEffect(event) {
        when (val e = event) {
            is TripRequestEvent.Accepted -> { viewModel.consumeEvent(); onAccepted(e.tripId) }
            is TripRequestEvent.Rejected -> { viewModel.consumeEvent(); onRejected() }
            is TripRequestEvent.Timeout -> { viewModel.consumeEvent(); onRejected() }
            null -> {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, BorderSubtle),
            shadowElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isTaxi) TaxiAmberSoft else MotoBlueSoft,
                ) {
                    Text(
                        text = if (isTaxi) "Solicitud de Taxi" else "Solicitud de Moto",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isTaxi) TaxiAmberDark else MotoBlue,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }

                // Cuenta regresiva circular
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(96.dp)) {
                    CircularProgressIndicator(
                        progress = { uiState.timerProgress },
                        modifier = Modifier.fillMaxSize(),
                        strokeWidth = 7.dp,
                        color = if (uiState.timerProgress > 0.35f) Primary else ErrorColor,
                        trackColor = BorderSubtle,
                        strokeCap = StrokeCap.Round,
                    )
                    Text(
                        text = "${uiState.timerSeconds}s",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnBackgroundLight,
                    )
                }

                Text(
                    text = "\$%.2f".format(estimatedFare),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Primary,
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = "Origen", tint = Primary)
                        Text(text = originAddress, style = MaterialTheme.typography.bodyMedium, color = OnBackgroundLight)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.Place, contentDescription = "Destino", tint = ErrorColor)
                        Text(text = destinationAddress, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }

                uiState.error?.let { err ->
                    Text(text = err, color = ErrorColor, style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { viewModel.rejectTrip(tripId) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ErrorColor.copy(alpha = 0.5f)),
                        enabled = !uiState.isAccepting && !uiState.isRejecting,
                    ) {
                        Text("Rechazar", color = ErrorColor, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = { viewModel.acceptTrip(tripId) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !uiState.isAccepting && !uiState.isRejecting,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    ) {
                        if (uiState.isAccepting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Aceptar", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
