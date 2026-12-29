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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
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

    // Flujo de 2 pasos: 1) Menú en 3 puntos (tarifa + botón cancelar) -> 2) Ventana flotante de confirmación
    var showTripOptionsSheet by remember { mutableStateOf(false) }
    var showConfirmCancelDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, viewModel) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTripStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.navEvent.collect { event ->
            when (event) {
                is SearchingDriverNavEvent.GoToActiveTrip -> onNavigateToActiveTrip(event.tripId)
                SearchingDriverNavEvent.GoToHome -> onNavigateToHome()
            }
        }
    }

    val pickupLatLng = LatLng(uiState.originLat, uiState.originLng)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(pickupLatLng, 15f)
    }

    LaunchedEffect(uiState.originLat, uiState.originLng) {
        cameraPositionState.position = CameraPosition.fromLatLngZoom(pickupLatLng, 15f)
    }

    val vehicleLabel = when (uiState.vehicleType.lowercase()) {
        "moto" -> "Moto"
        "taxi_plus" -> "Taxi Plus"
        else -> "Taxi"
    }
    val paymentLabel = if (uiState.paymentMethod.equals("balance", ignoreCase = true)) "Saldo Tena Se Mueve" else "Efectivo"
    val fareFormatted = uiState.calculatedFare?.let { "\$%.2f".format(it) } ?: "Calculando..."

    fun shareTrip() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Solicité un viaje de $vehicleLabel en Tena Se Mueve hacia ${uiState.destinationAddress.ifBlank { "mi destino" }}. Tarifa: $fareFormatted.",
            )
        }
        context.startActivity(Intent.createChooser(intent, "Compartir viaje"))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PassengerDarkColors.Background),
    ) {
        // ── Mapa oscuro superior + botones flotantes ─────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.36f),
        ) {
            RideAppMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                darkStyle = false,
            ) {
                Marker(state = MarkerState(position = pickupLatLng), title = "Punto de partida")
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
                    onClick = { showTripOptionsSheet = true },
                    shape = CircleShape,
                    color = PassengerDarkColors.Sheet,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Ver detalles del viaje",
                            tint = PassengerDarkColors.TextPrimary,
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
                            color = PassengerDarkColors.TextPrimary,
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
                            color = PassengerDarkColors.TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "No encontramos un conductor de $vehicleLabel disponible en este momento en Tena.",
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
                                containerColor = PassengerDarkColors.BrandYellow,
                                contentColor = PassengerDarkColors.OnBrandYellow,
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
                                color = PassengerDarkColors.TextPrimary,
                            )
                            Text(
                                text = "Buscando conductor de $vehicleLabel cercano...",
                                fontSize = 13.sp,
                                color = PassengerDarkColors.TextMuted,
                            )
                        }

                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = PassengerDarkColors.BlueDot,
                            trackColor = PassengerDarkColors.CardAlt,
                            strokeCap = StrokeCap.Round,
                        )

                        // Tarjeta principal con tarifa exacta + dirección + botón 3 puntos (...)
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
                                        text = "Detalles de $vehicleLabel",
                                        fontSize = 12.sp,
                                        color = PassengerDarkColors.TextMuted,
                                    )
                                    Text(
                                        text = if (uiState.originAddress.isNotBlank())
                                            "Espera cerca de ${uiState.originAddress}"
                                        else "Espera en tu punto de partida",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PassengerDarkColors.TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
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
                                                    imageVector = if (uiState.paymentMethod.equals("balance", ignoreCase = true))
                                                        Icons.Default.AccountBalanceWallet else Icons.Default.Payments,
                                                    contentDescription = null,
                                                    tint = PassengerDarkColors.EmeraldBright,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = "$fareFormatted · $paymentLabel",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PassengerDarkColors.EmeraldBright,
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    onClick = { showTripOptionsSheet = true },
                                    shape = RoundedCornerShape(12.dp),
                                    color = PassengerDarkColors.CardAlt,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.MoreHoriz,
                                            contentDescription = "Ver tarifa y opciones",
                                            tint = PassengerDarkColors.TextPrimary,
                                        )
                                    }
                                }
                            }
                        }

                        // Tarjeta real de seguridad: compartir ubicación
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
                                    color = PassengerDarkColors.BrandYellow,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ShareLocation,
                                            contentDescription = null,
                                            tint = PassengerDarkColors.OnBrandYellow,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Permite que un contacto siga tu viaje",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PassengerDarkColors.TextPrimary,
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
                    }
                }
            }
        }
    }

    // PASO 1: Hoja de los 3 puntos (...) -> muestra tarifa exacta + ruta + botón Cancelar viaje
    if (showTripOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTripOptionsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PassengerDarkColors.Sheet,
            contentColor = PassengerDarkColors.TextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Detalles del viaje", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PassengerDarkColors.TextPrimary)
                    IconButton(onClick = { showTripOptionsSheet = false }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = PassengerDarkColors.TextPrimary)
                    }
                }

                // Tarifa exacta a pagar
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Tarifa a pagar", fontSize = 13.sp, color = PassengerDarkColors.TextMuted)
                            Text("$vehicleLabel · $paymentLabel", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = PassengerDarkColors.TextPrimary)
                        }
                        Text(
                            text = fareFormatted,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PassengerDarkColors.EmeraldBright,
                        )
                    }
                }

                if (uiState.destinationAddress.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Destino", fontSize = 12.sp, color = PassengerDarkColors.TextMuted)
                        Text(uiState.destinationAddress, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = PassengerDarkColors.TextPrimary)
                    }
                }

                HorizontalDivider(color = PassengerDarkColors.Border)

                OutlinedButton(
                    onClick = {
                        showTripOptionsSheet = false
                        showConfirmCancelDialog = true
                    },
                    enabled = !uiState.isCancelling,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PassengerDarkColors.Danger.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF87171)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp),
                ) {
                    if (uiState.isCancelling) {
                        CircularProgressIndicator(color = Color(0xFFF87171), strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text("Cancelar viaje", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // PASO 2: Ventana flotante de confirmación ("¿Estás seguro de cancelar?")
    if (showConfirmCancelDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmCancelDialog = false },
            containerColor = PassengerDarkColors.Card,
            titleContentColor = PassengerDarkColors.TextPrimary,
            textContentColor = PassengerDarkColors.TextMuted,
            title = { Text("¿Estás seguro de cancelar?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Si cancelas ahora dejaremos de buscar un conductor de $vehicleLabel para este viaje ($fareFormatted).")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmCancelDialog = false
                        viewModel.onCancelClicked()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
                ) {
                    Text("Sí, cancelar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmCancelDialog = false }) {
                    Text("Seguir esperando", color = PassengerDarkColors.TextPrimary)
                }
            },
        )
    }
}
