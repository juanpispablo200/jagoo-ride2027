package com.rideapp.driver.feature.active_trip

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.JointType
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.RoundCap
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.ErrorColor
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TextSecondary
import java.util.Locale
import androidx.compose.ui.res.painterResource
import com.rideapp.core.R as CoreR
import com.rideapp.driver.R

private val SoftBg = Color(0xFFF3F5F4)
private val KeypadBg = Color(0xFFF1F3F2)
private val DisabledBtnBg = Color(0xFFE3E7E5)
private val DisabledBtnText = Color(0xFF7B8782)

@Composable
fun DriverActiveTripScreen(
    tripId: String,
    onTripCompleted: (passengerProfileId: String, passengerName: String) -> Unit,
    onTripCancelled: () -> Unit = {},
    onNavigateToChat: (tripId: String) -> Unit = {},
    viewModel: DriverActiveTripViewModel = hiltViewModel(),
) {
    LaunchedEffect(tripId) { viewModel.loadTrip(tripId) }

    val uiState by viewModel.uiState.collectAsState()
    val event by viewModel.events.collectAsState()
    val context = LocalContext.current
    val showCancelDialog = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    LaunchedEffect(event) {
        when (event) {
            is DriverActiveTripEvent.TripCompleted -> {
                viewModel.consumeEvent()
                onTripCompleted(uiState.passengerProfileId, uiState.passengerName)
            }
            is DriverActiveTripEvent.TripCancelled -> {
                viewModel.consumeEvent()
                onTripCancelled()
            }
            null -> {}
        }
    }

    val targetLat = if (uiState.tripStatus == "in_progress") uiState.destinationLat else uiState.originLat
    val targetLng = if (uiState.tripStatus == "in_progress") uiState.destinationLng else uiState.originLng
    val targetLatLng = LatLng(targetLat ?: -0.9949, targetLng ?: -77.8128)
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(targetLatLng, 15f)
    }

    LaunchedEffect(targetLat, targetLng) {
        cameraState.position = CameraPosition.fromLatLngZoom(targetLatLng, 15f)
    }

    fun openExternalNavigation() {
        val navUri = if (targetLat != null && targetLng != null) {
            Uri.parse("google.navigation:q=$targetLat,$targetLng")
        } else {
            val addr = if (uiState.tripStatus == "in_progress") uiState.destinationAddress else uiState.originAddress
            Uri.parse("geo:-0.9949,-77.8128?q=${Uri.encode(addr)}")
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, navUri))
        }
    }

    val initials = uiState.passengerName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "PS" }

    val originLatLng = if (uiState.originLat != null && uiState.originLng != null) {
        LatLng(uiState.originLat!!, uiState.originLng!!)
    } else null
    val destLatLng = if (uiState.destinationLat != null && uiState.destinationLng != null) {
        LatLng(uiState.destinationLat!!, uiState.destinationLng!!)
    } else null

    LaunchedEffect(originLatLng, destLatLng, uiState.tripStatus) {
        if (originLatLng != null && destLatLng != null) {
            runCatching {
                val bounds = LatLngBounds.Builder().include(originLatLng).include(destLatLng).build()
                cameraState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 160))
            }.onFailure {
                cameraState.position = CameraPosition.fromLatLngZoom(targetLatLng, 15f)
            }
        } else {
            cameraState.position = CameraPosition.fromLatLngZoom(targetLatLng, 15f)
        }
    }

    val routeBlueCore = Color(0xFF0EA5E9)
    val routeBlueGlow = Color(0x4D38BDF8)
    val routeBlueStart = Color(0xFF2563EB)

    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
        // ── Mapa en vivo con línea azul de ruta ──────────────────────────────
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false,
                mapToolbarEnabled = false,
            ),
            contentPadding = PaddingValues(top = 128.dp, bottom = 310.dp),
        ) {
            if (originLatLng != null && destLatLng != null) {
                val routePts = listOf(originLatLng, destLatLng)
                Polyline(
                    points = routePts,
                    color = routeBlueGlow,
                    width = 24f,
                    jointType = JointType.ROUND,
                    startCap = RoundCap(),
                    endCap = RoundCap(),
                    zIndex = 1f,
                )
                Polyline(
                    points = routePts,
                    color = routeBlueCore,
                    width = 11f,
                    jointType = JointType.ROUND,
                    startCap = RoundCap(),
                    endCap = RoundCap(),
                    zIndex = 2f,
                )
            }

            MarkerComposable(
                keys = arrayOf(uiState.tripStatus, targetLatLng.latitude, targetLatLng.longitude),
                state = MarkerState(position = targetLatLng),
                zIndex = 3f,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        shadowElevation = 4.dp,
                    ) {
                        Text(
                            text = if (uiState.tripStatus == "in_progress") "Destino" else "Punto de abordaje",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnBackgroundLight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0x33EF4444)),
                        )
                        Icon(
                            painter = painterResource(id = CoreR.drawable.ic_drv_mi_ubicacion),
                            contentDescription = null,
                            tint = Color.Unspecified),
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
            }
        }

        // ── Tarjeta superior flotante moderna (igual al estándar pasajero) ───
        val topTitle = when (uiState.tripStatus) {
            "accepted" -> "En camino al pasajero"
            "driver_arrived" -> "En punto de abordaje"
            "in_progress" -> if (uiState.pinVerified) "Viaje en curso · PIN verificado" else "Viaje en curso"
            else -> "Viaje activo"
        }
        val topAddress = if (uiState.tripStatus == "in_progress") {
            uiState.destinationAddress.ifBlank { "Rumbo al destino" }
        } else {
            uiState.originAddress.ifBlank { "Rumbo al punto de recogida" }
        }
        val stageProgress = when (uiState.tripStatus) {
            "accepted" -> 0.38f
            "driver_arrived" -> 0.68f
            "in_progress" -> 0.92f
            else -> 0.5f
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, Color(0xFFE5ECE8)),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = topTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.tripStatus == "in_progress") Primary else OnBackgroundLight,
                        )
                        Text(
                            text = topAddress,
                            fontSize = 12.5.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = { openExternalNavigation() },
                        shape = RoundedCornerShape(12.dp),
                        color = routeBlueStart,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                painter = painterResource(id = CoreR.drawable.ic_drv_ruta),
                                contentDescription = "Navegar",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Navegar",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Barra de progreso azul
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFE2E8F0)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(stageProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(routeBlueStart, routeBlueCore))),
                    )
                }
            }
        }

        // ── Hoja inferior flotante redondeada (Pasos 2, 3 y 4) ───────────────
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .shadow(16.dp, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            color = Color.White.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, Color(0xFFE6ECE8)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFD5DFD9)),
                )
                uiState.error?.let { err ->
                    Text(text = err, color = ErrorColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }

                when (uiState.tripStatus) {
                    // ── Paso 2: Vas por el pasajero ──────────────────────────
                    "accepted" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PrimaryContainer,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = initials,
                                        color = Primary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uiState.passengerName.ifBlank { "Pasajero" },
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnBackgroundLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(id = CoreR.drawable.ic_drv_calificacion),
                                        contentDescription = null,
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", uiState.passengerRating)} · En camino",
                                        fontSize = 13.sp,
                                        color = TextSecondary,
                                    )
                                }
                            }

                            if (uiState.passengerPhone.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        context.startActivity(
                                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${uiState.passengerPhone}"))
                                        )
                                    },
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Icon(painter = painterResource(id = CoreR.drawable.ic_pax_emergencia), contentDescription = "Llamar", tint = Color.Unspecified)
                                }
                            }

                            IconButton(
                                onClick = { onNavigateToChat(tripId) },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(painter = painterResource(id = CoreR.drawable.ic_tena_chat), contentDescription = "Chat", tint = Primary)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Recogida: ${uiState.originAddress.ifBlank { "Ubicación del pasajero" }}",
                                fontSize = 14.sp,
                                color = OnBackgroundLight,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }

                        Button(
                            onClick = { viewModel.markArrived(tripId) },
                            enabled = !uiState.isLoading,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                        ) {
                            Text("Ya llegué", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    // ── Paso 3: Pide el PIN y desbloquea ─────────────────────
                    "driver_arrived" -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = OnBackgroundLight,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Verifica al pasajero",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnBackgroundLight,
                                )
                            }
                            Text(
                                text = "Pídele su PIN de 4 dígitos",
                                fontSize = 13.sp,
                                color = TextSecondary,
                            )
                        }

                        // 4 casillas del PIN
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        ) {
                            for (index in 0 until 4) {
                                val digit = uiState.enteredPin.getOrNull(index)?.toString() ?: ""
                                val isCurrent = index == uiState.enteredPin.length
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(
                                        width = if (isCurrent) 2.dp else 1.dp,
                                        color = if (isCurrent) Primary else BorderSubtle,
                                    ),
                                    modifier = Modifier.size(width = 56.dp, height = 62.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = digit,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = OnBackgroundLight,
                                        )
                                    }
                                }
                            }
                        }

                        uiState.pinError?.let { pinErr ->
                            Text(
                                text = pinErr,
                                color = ErrorColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }

                        // Teclado numérico integrado (1-9, 0, borrar)
                        val rows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("", "0", "DEL"),
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rows.forEach { rowKeys ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowKeys.forEach { key ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = KeypadBg,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(enabled = key.isNotEmpty()) {
                                                    if (key == "DEL") viewModel.onPinBackspace()
                                                    else viewModel.onPinDigit(key)
                                                },
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                when (key) {
                                                    "DEL" -> Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                        contentDescription = "Borrar",
                                                        tint = OnBackgroundLight,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                    else -> Text(
                                                        text = key,
                                                        fontSize = 18.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = OnBackgroundLight,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val canStart = uiState.enteredPin.length == 4 && !uiState.isLoading
                        Button(
                            onClick = { viewModel.verifyPinAndStartTrip(tripId) },
                            enabled = canStart,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Primary,
                                contentColor = Color.White,
                                disabledContainerColor = DisabledBtnBg,
                                disabledContentColor = DisabledBtnText,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                        ) {
                            Text("Iniciar viaje", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // ── Paso 4: Viaje en curso ───────────────────────────────
                    "in_progress" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Destino",
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                )
                                Text(
                                    text = uiState.destinationAddress.ifBlank { "Destino del pasajero" },
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnBackgroundLight,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = uiState.durationMin?.let { "$it min" } ?: "En curso",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnBackgroundLight,
                                )
                                uiState.distanceKm?.let { km ->
                                    Text(
                                        text = String.format(Locale.US, "%.1f km", km),
                                        fontSize = 13.sp,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrimaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Tarifa del viaje \$%.2f · ${uiState.paymentMethod}".format(uiState.finalFare),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedButton(
                                onClick = { openExternalNavigation() },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = CoreR.drawable.ic_drv_ruta),
                                    contentDescription = "Navegar",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Navegar", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = OnBackgroundLight)
                            }

                            Button(
                                onClick = { viewModel.finishTrip(tripId) },
                                enabled = !uiState.isLoading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp),
                            ) {
                                if (uiState.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Text("Finalizar", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (uiState.tripStatus == "cancelled") "Este viaje fue cancelado." else "Procesando...",
                                fontSize = 15.sp,
                                color = TextSecondary,
                            )
                            if (uiState.tripStatus == "cancelled") {
                                Button(
                                    onClick = onTripCancelled,
                                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Volver al inicio", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Barra de seguridad: SOS 911 + Cancelar viaje
                if (uiState.tripStatus in listOf("accepted", "driver_arrived", "in_progress")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:911"))
                                context.startActivity(intent)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ErrorColor.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("SOS 911", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ErrorColor)
                        }
                        if (uiState.tripStatus != "in_progress") {
                            OutlinedButton(
                                onClick = { showCancelDialog.value = true },
                                enabled = !uiState.isLoading,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Cancelar viaje", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        if (showCancelDialog.value) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showCancelDialog.value = false },
                title = { Text("¿Cancelar este viaje?") },
                text = { Text("Se notificará al pasajero que el viaje fue cancelado.") },
                confirmButton = {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            showCancelDialog.value = false
                            viewModel.cancelTrip(tripId)
                        }
                    ) {
                        Text("Sí, cancelar", color = ErrorColor, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { showCancelDialog.value = false }) {
                        Text("Volver")
                    }
                },
            )
        }

        if (uiState.isLoading) {
            CircularProgressIndicator(color = Primary, modifier = Modifier.align(Alignment.Center))
        }
    }
}
