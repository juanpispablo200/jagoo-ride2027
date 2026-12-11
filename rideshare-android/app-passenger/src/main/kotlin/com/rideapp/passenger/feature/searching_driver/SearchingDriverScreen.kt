package com.rideapp.passenger.feature.searching_driver

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.ui.components.RideAppMap
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth

private val LOJA_CENTER = LatLng(-3.9985, -79.2047)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchingDriverScreen(
    onNavigateToActiveTrip: (tripId: String) -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSafety: () -> Unit = {},
    viewModel: SearchingDriverViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val horizontalMargin = rememberHorizontalMargin()
    var showCancelSheet by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.navEvent.collect { event ->
            when (event) {
                is SearchingDriverNavEvent.GoToActiveTrip -> onNavigateToActiveTrip(event.tripId)
                SearchingDriverNavEvent.GoToHome -> onNavigateToHome()
            }
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LOJA_CENTER, 15f)
    }

    fun shareTrip() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Acabo de solicitar un viaje en RideApp (Loja). En unos instantes te confirmo la placa del conductor.",
            )
        }
        context.startActivity(Intent.createChooser(intent, "Compartir viaje"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PassengerDarkColors.Background),
    ) {
        // ── Mapa oscuro superior + botones flotantes (minimizar + Seguridad) ─
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.36f),
        ) {
            RideAppMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                darkStyle = true,
            ) {
                Marker(state = MarkerState(position = LOJA_CENTER), title = "Punto de partida")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = horizontalMargin, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = { showCancelSheet = true },
                    shape = CircleShape,
                    color = PassengerDarkColors.Sheet,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Opciones del viaje",
                            tint = Color.White,
                        )
                    }
                }

                Surface(
                    onClick = onNavigateToSafety,
                    shape = RoundedCornerShape(24.dp),
                    color = PassengerDarkColors.Sheet,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    shadowElevation = 6.dp,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = PassengerDarkColors.BlueDot,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Seguridad",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        // ── Hoja inferior oscura "Viaje solicitado" ──────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.64f),
            contentAlignment = Alignment.TopCenter,
        ) {
            Surface(
                modifier = Modifier
                    .responsiveMaxWidth()
                    .fillMaxSize(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = PassengerDarkColors.Sheet,
                border = BorderStroke(1.dp, PassengerDarkColors.Border),
                shadowElevation = 14.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = horizontalMargin, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .background(PassengerDarkColors.Border, RoundedCornerShape(2.dp))
                            .align(Alignment.CenterHorizontally),
                    )

                    if (uiState.timedOut) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Sin conductor disponible",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "No encontramos un conductor disponible en este momento en Loja. Intenta nuevamente.",
                            fontSize = 14.sp,
                            color = PassengerDarkColors.TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = onNavigateToHome,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = PassengerDarkColors.Background,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                        ) {
                            Text("Volver al inicio", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Viaje solicitado",
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = "Buscando conductor cercano en Loja...",
                                fontSize = 13.sp,
                                color = PassengerDarkColors.TextMuted,
                            )
                        }

                        // Barra de progreso indeterminada azul/blanca sobre fondo oscuro
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = PassengerDarkColors.BlueDot,
                            trackColor = PassengerDarkColors.CardAlt,
                            strokeCap = StrokeCap.Round,
                        )

                        // Tarjeta "Espera en el punto de partida"
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PassengerDarkColors.Card,
                            border = BorderStroke(1.dp, PassengerDarkColors.Border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Detalles de RideApp",
                                        fontSize = 12.sp,
                                        color = PassengerDarkColors.TextMuted,
                                    )
                                    Text(
                                        text = "Espera en tu punto de partida",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = PassengerDarkColors.EmeraldTint,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Payments,
                                                contentDescription = null,
                                                tint = PassengerDarkColors.EmeraldBright,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "Tarifa confirmada",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = PassengerDarkColors.EmeraldBright,
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = { showCancelSheet = true },
                                    shape = RoundedCornerShape(12.dp),
                                    color = PassengerDarkColors.CardAlt,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.MoreHoriz,
                                            contentDescription = "Más opciones",
                                            tint = Color.White,
                                        )
                                    }
                                }
                            }
                        }

                        // Tarjeta real de seguridad: compartir ubicación del viaje
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PassengerDarkColors.Card,
                            border = BorderStroke(1.dp, PassengerDarkColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { shareTrip() },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF1E3A5F),
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ShareLocation,
                                            contentDescription = null,
                                            tint = Color(0xFF93C5FD),
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Permite que un contacto siga tu viaje",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "Comparte tu estado por WhatsApp mientras llega tu conductor.",
                                        fontSize = 12.sp,
                                        color = PassengerDarkColors.TextMuted,
                                    )
                                }
                            }
                        }

                        uiState.error?.let { err ->
                            Surface(shape = RoundedCornerShape(12.dp), color = PassengerDarkColors.ErrorBg, modifier = Modifier.fillMaxWidth()) {
                                Text(err, color = PassengerDarkColors.ErrorText, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        OutlinedButton(
                            onClick = { showCancelSheet = true },
                            enabled = !uiState.isCancelling,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, PassengerDarkColors.Danger.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF87171)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                        ) {
                            if (uiState.isCancelling) {
                                CircularProgressIndicator(color = Color(0xFFF87171), strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Cancelar solicitud", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCancelSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCancelSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PassengerDarkColors.Sheet,
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("¿Cancelar solicitud?", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    IconButton(onClick = { showCancelSheet = false }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.White)
                    }
                }
                Text(
                    text = "Si cancelas ahora dejaremos de buscar un conductor para este recorrido.",
                    fontSize = 14.sp,
                    color = PassengerDarkColors.TextMuted,
                )
                Button(
                    onClick = {
                        showCancelSheet = false
                        viewModel.onCancelClicked()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp),
                ) {
                    Text("Sí, cancelar viaje", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { showCancelSheet = false },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp),
                ) {
                    Text("Seguir esperando", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
