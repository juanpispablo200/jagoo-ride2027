package com.rideapp.passenger.feature.active_trip

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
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
import androidx.compose.ui.res.painterResource
import com.rideapp.core.R as CoreR

// Paleta institucional Uber + GAD Municipal de Tena
private val InstitutionalNavy = Color(0xFF141824)
private val TaxiGold = Color(0xFFFFD000)
private val ArrivedEmerald = Color(0xFF0F766E)
private val EmergencyRed = Color(0xFFB3261E)
private val RouteStrokeCore = Color(0xFF1D4ED8)
private val RouteStrokeHalo = Color(0x3D2563EB)
private val SurfaceNeutral = Color(0xFFF3F5F7)
private val DividerSoft = Color(0xFFEAECEF)
private val TextPrimary = Color(0xFF111827)
private val TextSecondary = Color(0xFF6B7280)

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

    val defaultLocation = LatLng(-0.9938, -77.8129) // Tena, Napo
    val driverLatLng = uiState.driverLocation
    val targetLatLng = if (uiState.tripStatus == "in_progress") {
        uiState.destinationLocation ?: uiState.originLocation
    } else {
        uiState.originLocation
    }
    val initialCenter = driverLatLng ?: targetLatLng ?: defaultLocation
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialCenter, 15.5f)
    }

    // Encuadrar conductor + punto de abordaje/destino + ruta
    LaunchedEffect(driverLatLng, targetLatLng, uiState.routePoints.size) {
        val pts = buildList {
            driverLatLng?.let { add(it) }
            targetLatLng?.let { add(it) }
            if (uiState.routePoints.size >= 2) {
                add(uiState.routePoints.first())
                add(uiState.routePoints.last())
            }
        }
        if (pts.size >= 2) {
            runCatching {
                val boundsBuilder = LatLngBounds.Builder()
                pts.forEach { boundsBuilder.include(it) }
                cameraState.animate(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 150))
            }.onFailure {
                driverLatLng?.let { cameraState.position = CameraPosition.fromLatLngZoom(it, 15.5f) }
            }
        } else if (driverLatLng != null) {
            cameraState.position = CameraPosition.fromLatLngZoom(driverLatLng, 16f)
        }
    }

    val isArrived = uiState.tripStatus == "driver_arrived"
    val isInProgress = uiState.tripStatus == "in_progress"
    val etaMinutes = uiState.etaMinutes ?: if (isArrived) 0 else 3
    val distanceLabel = uiState.distanceMeters?.let { m ->
        if (m < 1000) "$m m" else "${"%.1f".format(m / 1000.0)} km"
    }.orEmpty()

    val rawProgress = when (uiState.tripStatus) {
        "driver_arrived" -> 1f
        "in_progress" -> {
            val init = (uiState.initialDistanceMeters ?: 1000).coerceAtLeast(100)
            val cur = (uiState.distanceMeters ?: init).coerceIn(0, init)
            (1f - cur.toFloat() / init.toFloat()).coerceIn(0.18f, 0.96f)
        }
        else -> {
            val init = (uiState.initialDistanceMeters ?: 1000).coerceAtLeast(100)
            val cur = (uiState.distanceMeters ?: init).coerceIn(0, init)
            (1f - cur.toFloat() / init.toFloat()).coerceIn(0.22f, 0.92f)
        }
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 550),
        label = "trip_progress",
    )

    val statusTitle = when (uiState.tripStatus) {
        "driver_arrived" -> "Tu taxi llegó"
        "in_progress" -> "En viaje al destino"
        else -> "Tu taxi está en camino"
    }
    val statusSubtitle = when (uiState.tripStatus) {
        "driver_arrived" -> "Te espera en el punto de abordaje"
        "in_progress" -> buildString {
            if (uiState.destinationAddress.isNotBlank()) {
                append(uiState.destinationAddress)
            } else {
                append("Llegada estimada en $etaMinutes min")
                if (distanceLabel.isNotBlank()) append(" · $distanceLabel")
            }
        }
        else -> buildString {
            append("Llega en $etaMinutes min")
            if (distanceLabel.isNotBlank()) append(" · $distanceLabel")
        }
    }

    val vehicleDescription = listOf(uiState.driverInfo.vehicleModel, uiState.driverInfo.vehicleColor)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
        .ifBlank { "Taxi Regulado · GAD Tena" }

    val showPin = uiState.pinCode.isNotBlank() && (uiState.tripStatus == "accepted" || isArrived)

    fun dialPhone(phone: String) {
        if (phone.isBlank()) return
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
    }

    fun shareTrip() {
        val loc = uiState.driverLocation ?: uiState.originLocation ?: defaultLocation
        val mapsLink = "https://maps.google.com/?q=${loc.latitude},${loc.longitude}"
        val shareText = buildString {
            append("Estoy en un viaje con Tena Se Mueve.\n")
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
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Mapa a pantalla completa con espacio generoso visible
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false,
                compassEnabled = false,
                mapToolbarEnabled = false,
            ),
            contentPadding = PaddingValues(
                top = 104.dp,
                bottom = if (showPin) 300.dp else 235.dp,
            ),
        ) {
            // Ruta limpia estilo Uber
            if (uiState.routePoints.size >= 2) {
                Polyline(
                    points = uiState.routePoints,
                    color = RouteStrokeHalo,
                    width = 20f,
                    jointType = JointType.ROUND,
                    startCap = RoundCap(),
                    endCap = RoundCap(),
                    zIndex = 1f,
                )
                Polyline(
                    points = uiState.routePoints,
                    color = RouteStrokeCore,
                    width = 10f,
                    jointType = JointType.ROUND,
                    startCap = RoundCap(),
                    endCap = RoundCap(),
                    zIndex = 2f,
                )
            }

            // Pin de abordaje / destino estilo Uber
            targetLatLng?.let { target ->
                MarkerComposable(
                    keys = arrayOf(uiState.tripStatus, target.latitude, target.longitude),
                    state = MarkerState(position = target),
                    zIndex = 3f,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = InstitutionalNavy,
                            shadowElevation = 6.dp,
                        ) {
                            Text(
                                text = if (isInProgress) "Destino" else "Punto de abordaje",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .shadow(4.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(5.dp, if (isInProgress) ArrivedEmerald else InstitutionalNavy, CircleShape),
                        )
                    }
                }
            }

            // Marcador en vivo del Taxi
            driverLatLng?.let { loc ->
                MarkerComposable(
                    keys = arrayOf(loc.latitude, loc.longitude),
                    state = MarkerState(position = loc),
                    zIndex = 4f,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(TaxiGold.copy(alpha = 0.28f)),
                        )
                        Surface(
                            shape = CircleShape,
                            color = TaxiGold,
                            border = BorderStroke(2.5.dp, InstitutionalNavy),
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = CoreR.drawable.ic_pax_opciones),
                                    contentDescription = "Taxi en camino",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Cabecera superior compacta estilo Uber: Estado + ETA + línea de progreso sutil ──
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = BorderStroke(1.dp, DividerSoft),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isArrived) ArrivedEmerald else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = statusSubtitle,
                            fontSize = 13.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isArrived) ArrivedEmerald else InstitutionalNavy,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = if (isArrived) "AQUÍ" else "$etaMinutes",
                                fontSize = if (isArrived) 12.sp else 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isArrived) Color.White else TaxiGold,
                                lineHeight = 16.sp,
                            )
                            if (!isArrived) {
                                Text(
                                    text = "min",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.85f),
                                    lineHeight = 11.sp,
                                )
                            }
                        }
                    }
                }

                // Barra de progreso minimalista integrada al borde inferior
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(SurfaceNeutral),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .background(if (isArrived) ArrivedEmerald else InstitutionalNavy),
                    )
                }
            }
        }

        // ── Contenedor inferior: botón flotante SOS 911 + hoja inferior estilo Uber ──
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            // Botón flotante de seguridad (SOS 911) sobre el mapa, esquina derecha
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Surface(
                    onClick = { dialPhone("911") },
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(1.dp, DividerSoft),
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = CoreR.drawable.ic_pax_ecu_911_white),
                            contentDescription = "Emergencia 911",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = "SOS 911",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                        )
                    }
                }
            }

            // Hoja inferior profesional edge-to-edge
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(20.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = Color.White,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Indicador superior sutil
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFD1D5DB)),
                    )

                    // Franja elegante de PIN de seguridad (solo antes de iniciar el viaje)
                    if (showPin) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = InstitutionalNavy,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "PIN DE ABORDAJE",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = TaxiGold,
                                    )
                                    Text(
                                        text = "Compártelo al subir al taxi",
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.78f),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    uiState.pinCode.forEach { digit ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.White.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, TaxiGold.copy(alpha = 0.55f)),
                                            modifier = Modifier.size(width = 30.dp, height = 34.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = digit.toString(),
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Identidad del conductor y vehículo (diseño limpio tipo Uber)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Avatar con pill de calificación superpuesto
                            Box(
                                contentAlignment = Alignment.TopCenter,
                                modifier = Modifier.width(58.dp),
                            ) {
                                Box(modifier = Modifier.size(54.dp)) {
                                    AsyncImage(
                                        model = uiState.driverInfo.avatarUrl
                                            ?: "https://ui-avatars.com/api/?name=${Uri.encode(uiState.driverInfo.name.ifBlank { "Conductor" })}&background=141824&color=FFD000&bold=true",
                                        contentDescription = "Foto del conductor",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, DividerSoft, CircleShape),
                                    )
                                    Icon(
                                        painter = painterResource(id = CoreR.drawable.ic_drv_aprobado),
                                        contentDescription = "Conductor verificado",
                                        tint = Color.Unspecified,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, DividerSoft),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .offset(y = 8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "%.1f".format(uiState.driverInfo.avgRating),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                        )
                                        Icon(
                                            painter = painterResource(id = CoreR.drawable.ic_drv_calificacion),
                                            contentDescription = null,
                                            tint = Color.Unspecified),
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uiState.driverInfo.name.ifBlank { "Conductor asignado" },
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = vehicleDescription,
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Placa vehicular oficial estilizada
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceNeutral,
                            border = BorderStroke(1.dp, Color(0xFFDDE2E8)),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .width(82.dp)
                                        .height(4.dp)
                                        .background(TaxiGold),
                                )
                                Text(
                                    text = uiState.driverInfo.licensePlate
                                        .ifBlank { "TAXI" }
                                        .uppercase(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp,
                                    color = InstitutionalNavy,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    // Error amigable con reintentar (si aplica)
                    uiState.error?.let { err ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFEF2F2))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = err,
                                color = EmergencyRed,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { viewModel.loadTrip(tripId) }) {
                                Text("Reintentar", fontWeight = FontWeight.Bold, color = InstitutionalNavy)
                            }
                        }
                    }

                    // Barra única de acciones sin duplicados: Mensaje · Llamar · Compartir
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clickable { onNavigateToChat(tripId) },
                            shape = RoundedCornerShape(50),
                            color = SurfaceNeutral,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = CoreR.drawable.ic_tena_chat),
                                    contentDescription = "Enviar mensaje",
                                    tint = InstitutionalNavy,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Enviar mensaje a ${uiState.driverInfo.name.substringBefore(" ").ifBlank { "tu conductor" }}",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Surface(
                            onClick = { dialPhone(uiState.driverInfo.phone) },
                            shape = CircleShape,
                            color = SurfaceNeutral,
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = CoreR.drawable.ic_pax_emergencia),
                                    contentDescription = "Llamar al conductor",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Surface(
                            onClick = { shareTrip() },
                            shape = CircleShape,
                            color = SurfaceNeutral,
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Compartir viaje",
                                    tint = InstitutionalNavy,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    // Pie sutil: Cancelar viaje (solo antes de iniciar el recorrido)
                    if (uiState.tripStatus == "accepted" || isArrived) {
                        HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = uiState.destinationAddress.ifBlank { "Taxi oficial · GAD Tena" },
                                fontSize = 12.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { viewModel.cancelActiveTrip("Cancelado por el pasajero en viaje activo") },
                                enabled = !uiState.isCancelling,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = CoreR.drawable.ic_tena_cancelar),
                                    contentDescription = null,
                                    tint = EmergencyRed,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (uiState.isCancelling) "Cancelando..." else "Cancelar viaje",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmergencyRed,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.isLoading) {
            CircularProgressIndicator(
                color = InstitutionalNavy,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}
