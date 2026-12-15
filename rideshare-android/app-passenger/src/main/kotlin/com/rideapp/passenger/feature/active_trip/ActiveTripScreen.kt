package com.rideapp.passenger.feature.active_trip

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun ActiveTripScreen(
    tripId: String,
    onTripCompleted: (driverProfileId: String, driverName: String, driverAvatarUrl: String?) -> Unit,
    onTripCancelled: () -> Unit = {},
    onNavigateToChat: (tripId: String) -> Unit = {},
    viewModel: ActiveTripViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(tripId) { viewModel.loadTrip(tripId) }

    val uiState by viewModel.uiState.collectAsState()
    val event by viewModel.events.collectAsState()

    LaunchedEffect(event) {
        when (event) {
            is ActiveTripEvent.TripCompleted -> {
                viewModel.consumeEvent()
                onTripCompleted(
                    uiState.driverInfo.profileId,
                    uiState.driverInfo.name,
                    uiState.driverInfo.avatarUrl,
                )
            }
            is ActiveTripEvent.TripCancelled -> {
                viewModel.consumeEvent()
                onTripCancelled()
            }
            null -> {}
        }
    }

    val defaultLocation = LatLng(-3.9931, -79.2042)
    val driverLatLng = uiState.driverLocation ?: defaultLocation
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(driverLatLng, 16f)
    }

    // Actualizar cámara cuando se mueve el conductor
    LaunchedEffect(uiState.driverLocation) {
        uiState.driverLocation?.let {
            cameraState.position = CameraPosition.fromLatLngZoom(it, 16f)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Mapa con marcador del conductor
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
        ) {
            uiState.driverLocation?.let { loc ->
                Marker(
                    state = MarkerState(position = loc),
                    title = uiState.driverInfo.name,
                    snippet = uiState.driverInfo.licensePlate,
                )
            }
        }

        // Estado del viaje en la parte superior
        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp, start = 16.dp, end = 16.dp),
            shape = RoundedCornerShape(50),
            colors = CardDefaults.cardColors(
                containerColor = when (uiState.tripStatus) {
                    "driver_arrived" -> Color(0xFF16A34A)
                    "in_progress" -> Color(0xFF1A56DB)
                    else -> MaterialTheme.colorScheme.surface
                }
            ),
        ) {
            Text(
                text = when (uiState.tripStatus) {
                    "accepted" -> "Conductor en camino"
                    "driver_arrived" -> "Conductor llegó"
                    "in_progress" -> "Viaje en curso"
                    else -> "Procesando..."
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge,
                color = when (uiState.tripStatus) {
                    "driver_arrived", "in_progress" -> Color.White
                    else -> MaterialTheme.colorScheme.onSurface
                },
                fontWeight = FontWeight.Bold,
            )
        }

        // Tarjeta inferior con info del conductor
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            elevation = CardDefaults.cardElevation(12.dp),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Info del conductor
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Avatar
                        Card(shape = CircleShape, modifier = Modifier.size(56.dp)) {
                            AsyncImage(
                                model = uiState.driverInfo.avatarUrl
                                    ?: "https://ui-avatars.com/api/?name=${uiState.driverInfo.name}&background=1A56DB&color=fff",
                                contentDescription = "Foto del conductor",
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column {
                            Text(
                                text = uiState.driverInfo.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "★",
                                    color = Color(0xFFF59E0B),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${"%.1f".format(uiState.driverInfo.avgRating)} / 10",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    // Placa y tipo de vehículo
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = uiState.driverInfo.licensePlate,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (uiState.driverInfo.vehicleType.equals("moto", ignoreCase = true)) "Moto" else "Taxi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // PIN de seguridad de abordaje (desde BD)
                if (uiState.pinCode.isNotBlank() && (uiState.tripStatus == "accepted" || uiState.tripStatus == "driver_arrived")) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8D6)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "PIN de abordaje",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0B5D2E),
                                )
                                Text(
                                    text = "Dile este código al conductor al subir",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF5A6B60),
                                )
                            }
                            Text(
                                text = uiState.pinCode,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0B5D2E),
                            )
                        }
                    }
                }

                uiState.error?.let { err ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = err,
                            color = Color(0xFFEF4444),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        androidx.compose.material3.TextButton(
                            onClick = { viewModel.loadTrip(tripId) },
                        ) {
                            Text("Reintentar", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider()

                // Botones de acción
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Llamar al conductor
                    Button(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_DIAL,
                                android.net.Uri.parse("tel:${uiState.driverInfo.phone}")
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Llamar")
                    }

                    // Chat (Fase D)
                    OutlinedButton(
                        onClick = { onNavigateToChat(tripId) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chat")
                    }

                    // SOS
                    Button(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_DIAL,
                                android.net.Uri.parse("tel:911")
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SOS")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val loc = uiState.driverLocation ?: defaultLocation
                            val mapsLink = "https://maps.google.com/?q=${loc.latitude},${loc.longitude}"
                            val shareText = buildString {
                                append("Estoy en un viaje con Jagoo Ride.\n")
                                if (uiState.driverInfo.name.isNotBlank()) {
                                    append("Conductor: ${uiState.driverInfo.name}")
                                    if (uiState.driverInfo.licensePlate.isNotBlank()) {
                                        append(" · Placa: ${uiState.driverInfo.licensePlate}")
                                    }
                                    append("\n")
                                }
                                append("Ubicación en vivo: $mapsLink")
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Compartir viaje"))
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Compartir viaje")
                    }

                    if (uiState.tripStatus == "accepted" || uiState.tripStatus == "driver_arrived") {
                        OutlinedButton(
                            onClick = { viewModel.cancelActiveTrip("Cancelado por el pasajero en viaje activo") },
                            enabled = !uiState.isCancelling,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                        ) {
                            Text(if (uiState.isCancelling) "Cancelando..." else "Cancelar viaje")
                        }
                    }
                }
            }
        }

        if (uiState.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }
}
