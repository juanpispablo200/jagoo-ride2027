package com.rideapp.driver.feature.trip_request

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

    LaunchedEffect(event) {
        when (val e = event) {
            is TripRequestEvent.Accepted -> { viewModel.consumeEvent(); onAccepted(e.tripId) }
            is TripRequestEvent.Rejected -> { viewModel.consumeEvent(); onRejected() }
            is TripRequestEvent.Timeout -> { viewModel.consumeEvent(); onRejected() }
            null -> {}
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "Nueva solicitud",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )

                // Timer circular
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(100.dp)) {
                    CircularProgressIndicator(
                        progress = { uiState.timerProgress },
                        modifier = Modifier.fillMaxSize(),
                        strokeWidth = 8.dp,
                        color = if (uiState.timerProgress > 0.4f) Color(0xFF16A34A) else Color(0xFFEF4444),
                        strokeCap = StrokeCap.Round,
                    )
                    Text(
                        text = "${uiState.timerSeconds}s",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Precio
                Text(
                    text = "\$%.2f".format(estimatedFare),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )

                // Origen
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF16A34A))
                    Text(text = originAddress, style = MaterialTheme.typography.bodyMedium)
                }

                // Destino
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Place, contentDescription = null, tint = Color(0xFFEF4444))
                    Text(text = destinationAddress, style = MaterialTheme.typography.bodyMedium)
                }

                // Tipo de vehículo
                AssistChip(
                    onClick = {},
                    label = { Text(if (vehicleType.equals("taxi", ignoreCase = true)) "Taxi" else "Moto") },
                )

                // Botones
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Rechazar
                    OutlinedButton(
                        onClick = { viewModel.rejectTrip(tripId) },
                        modifier = Modifier.weight(1f),
                        enabled = !uiState.isAccepting && !uiState.isRejecting,
                    ) {
                        Text("Rechazar", color = Color(0xFFEF4444))
                    }

                    // Aceptar
                    Button(
                        onClick = { viewModel.acceptTrip(tripId) },
                        modifier = Modifier.weight(1f),
                        enabled = !uiState.isAccepting && !uiState.isRejecting,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                    ) {
                        if (uiState.isAccepting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text("Aceptar", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
