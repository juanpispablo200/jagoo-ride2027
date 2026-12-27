package com.rideapp.driver.feature.trip_request

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.ErrorColor
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TextSecondary
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import com.rideapp.core.R as CoreR

private val SoftCardBg = Color(0xFFF5F6F3)
private val LOJA_CENTER = LatLng(-0.9938, -77.8129)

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

    val context = androidx.compose.ui.platform.LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val event by viewModel.events.collectAsState()
    val isMoto = false

    fun clearTripNotification() {
        runCatching {
            context.getSystemService(android.app.NotificationManager::class.java)
                ?.cancel(com.rideapp.driver.service.DriverFirebaseMessagingService.TRIP_REQUEST_NOTIFICATION_ID)
        }
    }

    LaunchedEffect(event) {
        when (val e = event) {
            is TripRequestEvent.Accepted -> {
                clearTripNotification()
                viewModel.consumeEvent()
                onAccepted(e.tripId)
            }
            is TripRequestEvent.Rejected -> {
                clearTripNotification()
                viewModel.consumeEvent()
                onRejected()
            }
            is TripRequestEvent.Timeout -> {
                clearTripNotification()
                viewModel.consumeEvent()
                onRejected()
            }
            null -> {}
        }
    }

    val pickupPosition = LatLng(uiState.originLat, uiState.originLng)
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(pickupPosition, 14.5f)
    }

    LaunchedEffect(uiState.originLat, uiState.originLng) {
        cameraState.position = CameraPosition.fromLatLngZoom(pickupPosition, 14.5f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // ── Mapa de fondo con zona de recogida ────────────────────────────────
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false,
                mapToolbarEnabled = false,
            ),
        ) {
            Marker(
                state = MarkerState(position = pickupPosition),
                title = originAddress.ifBlank { "Punto de recogida" },
            )
        }

        // ── Cabecera flotante blanca "Nueva solicitud" + chip Moto/Taxi ───────
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.dp, BorderSubtle),
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        painter = painterResource(id = CoreR.drawable.ic_driver_solicitud),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = "Nueva solicitud",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnBackgroundLight,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PrimaryContainer,
                ) {
                    Text(
                        text = "Taxi",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // ── Hoja inferior blanca con ganancia, contador, ruta y acciones ──────
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = Color.White,
            shadowElevation = 14.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(BorderSubtle, RoundedCornerShape(2.dp))
                        .align(Alignment.CenterHorizontally),
                )

                // Ganancia estimada + contador circular a la derecha
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Ganancia estimada",
                            fontSize = 13.sp,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "\$%.2f".format(estimatedFare),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Primary,
                        )
                    }

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                        CircularProgressIndicator(
                            progress = { uiState.timerProgress },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 6.dp,
                            color = if (uiState.timerProgress > 0.35f) Primary else ErrorColor,
                            trackColor = SoftCardBg,
                            strokeCap = StrokeCap.Round,
                        )
                        Text(
                            text = "${uiState.timerSeconds}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnBackgroundLight,
                        )
                    }
                }

                // 2 tarjetas métricas compactas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = SoftCardBg,
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text(
                                text = if (isMoto) "Servicio Moto" else "Servicio Taxi",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnBackgroundLight,
                            )
                            Text(
                                text = "Tarifa confirmada",
                                fontSize = 12.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = SoftCardBg,
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text(
                                text = "Tena",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnBackgroundLight,
                            )
                            Text(
                                text = "Pasajero cercano",
                                fontSize = 12.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                // Conector vertical: Recoger en → Destino
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .border(2.5.dp, Primary, CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(32.dp)
                                .background(BorderSubtle),
                        )
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .background(OnBackgroundLight, RoundedCornerShape(3.dp)),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column {
                            Text("Recoger en", fontSize = 12.sp, color = TextSecondary)
                            Text(
                                text = originAddress.ifBlank { "Ubicación del pasajero" },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnBackgroundLight,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Column {
                            Text("Destino", fontSize = 12.sp, color = TextSecondary)
                            Text(
                                text = destinationAddress.ifBlank { "Destino en Tena" },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnBackgroundLight,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                uiState.error?.let { err ->
                    Text(text = err, color = ErrorColor, fontSize = 13.sp)
                }

                // Botones Rechazar + Aceptar viaje (≥ 52 dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { viewModel.rejectTrip(tripId) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        enabled = !uiState.isAccepting && !uiState.isRejecting,
                    ) {
                        Text("Rechazar", color = OnBackgroundLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { viewModel.acceptTrip(tripId) },
                        modifier = Modifier
                            .weight(1.45f)
                            .defaultMinSize(minHeight = 52.dp),
                        shape = RoundedCornerShape(16.dp),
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
                            Text("Aceptar viaje", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
