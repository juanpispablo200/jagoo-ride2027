package com.rideapp.driver.feature.active_trip

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.ErrorColor
import com.rideapp.core.ui.theme.MotoBlue
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TaxiAmberDark
import com.rideapp.core.ui.theme.TextSecondary

@Composable
fun DriverActiveTripScreen(
    tripId: String,
    onTripCompleted: (passengerProfileId: String, passengerName: String) -> Unit,
    onNavigateToChat: (tripId: String) -> Unit = {},
    viewModel: DriverActiveTripViewModel = hiltViewModel(),
) {
    LaunchedEffect(tripId) { viewModel.loadTrip(tripId) }

    val uiState by viewModel.uiState.collectAsState()
    val event by viewModel.events.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(event) {
        if (event is DriverActiveTripEvent.TripCompleted) {
            viewModel.consumeEvent()
            onTripCompleted(uiState.passengerProfileId, uiState.passengerName)
        }
    }

    val targetLat = if (uiState.tripStatus == "in_progress") uiState.destinationLat else uiState.originLat
    val targetLng = if (uiState.tripStatus == "in_progress") uiState.destinationLng else uiState.originLng
    val loja = LatLng(targetLat ?: -3.9931, targetLng ?: -79.2042)
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(loja, 15f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, BorderSubtle),
            shadowElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = uiState.passengerName.ifBlank { "Pasajero" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = OnBackgroundLight,
                        )
                        Text(
                            text = when (uiState.tripStatus) {
                                "accepted" -> "En camino a recoger"
                                "driver_arrived" -> "Esperando al pasajero"
                                "in_progress" -> "Viaje en curso"
                                else -> "Procesando..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PrimaryContainer,
                    ) {
                        Text(
                            text = "\$%.2f".format(uiState.finalFare),
                            style = MaterialTheme.typography.titleMedium,
                            color = Primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = "Origen", tint = Primary, modifier = Modifier.size(18.dp))
                    Text(uiState.originAddress, style = MaterialTheme.typography.bodySmall, color = OnBackgroundLight)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Place, contentDescription = "Destino", tint = ErrorColor, modifier = Modifier.size(18.dp))
                    Text(uiState.destinationAddress, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }

                // Acciones rápidas: Navegar, Llamar, Chat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val navUri = if (targetLat != null && targetLng != null) {
                                Uri.parse("google.navigation:q=$targetLat,$targetLng")
                            } else {
                                Uri.parse("geo:-3.9931,-79.2042?q=${Uri.encode(uiState.destinationAddress)}")
                            }
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, navUri))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = "Navegar", modifier = Modifier.size(16.dp), tint = Primary)
                        Spacer(Modifier.width(4.dp))
                        Text("Navegar", color = OnBackgroundLight)
                    }

                    if (uiState.passengerPhone.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${uiState.passengerPhone}"))
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                        ) {
                            Icon(Icons.Default.Call, contentDescription = "Llamar", modifier = Modifier.size(16.dp), tint = Primary)
                            Spacer(Modifier.width(4.dp))
                            Text("Llamar", color = OnBackgroundLight)
                        }
                    }

                    OutlinedButton(
                        onClick = { onNavigateToChat(tripId) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = "Chat", modifier = Modifier.size(16.dp), tint = Primary)
                        Spacer(Modifier.width(4.dp))
                        Text("Chat", color = OnBackgroundLight)
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                uiState.error?.let { err ->
                    Text(text = err, color = ErrorColor, style = MaterialTheme.typography.bodySmall)
                }

                // Botón principal por etapa (min 52dp)
                when (uiState.tripStatus) {
                    "accepted" -> {
                        Button(
                            onClick = { viewModel.markArrived(tripId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary),
                            enabled = !uiState.isLoading,
                        ) { Text("Llegué al pasajero", fontWeight = FontWeight.SemiBold) }
                    }
                    "driver_arrived" -> {
                        Button(
                            onClick = { viewModel.startTrip(tripId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !uiState.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = TaxiAmberDark),
                        ) { Text("Iniciar viaje", fontWeight = FontWeight.SemiBold) }
                    }
                    "in_progress" -> {
                        Button(
                            onClick = { viewModel.finishTrip(tripId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !uiState.isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = MotoBlue),
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("Finalizar viaje", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    else -> {
                        Text(
                            text = "Procesando...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }

        if (uiState.isLoading) {
            CircularProgressIndicator(color = Primary, modifier = Modifier.align(Alignment.Center))
        }
    }
}
