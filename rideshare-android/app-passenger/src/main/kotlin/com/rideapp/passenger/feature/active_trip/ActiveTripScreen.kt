package com.rideapp.passenger.feature.active_trip

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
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

private val JagooEmerald = Color(0xFF0B5D2E)
private val JagooIndigo = Color(0xFF3949AB)
private val JagooEmergencyRed = Color(0xFFC62828)
private val RouteBlueCore = Color(0xFF0EA5E9)
private val RouteBlueGlow = Color(0x4D38BDF8)
private val RouteBlueStart = Color(0xFF2563EB)
private val PinGoldStart = Color(0xFFFDE68A)
private val PinGoldEnd = Color(0xFFF3C646)
private val PinTextDark = Color(0xFF3D2E05)
private val SurfaceSoft = Color(0xFFF1F5F3)
private val TextPrimary = Color(0xFF141E17)
private val TextMuted = Color(0xFF5A6B60)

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

    // Encuadrar conductor + punto de abordaje/destino + ruta azul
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
                cameraState.animate(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 160))
            }.onFailure {
                driverLatLng?.let { cameraState.position = CameraPosition.fromLatLngZoom(it, 15.5f) }
            }
        } else if (driverLatLng != null) {
            cameraState.position = CameraPosition.fromLatLngZoom(driverLatLng, 16f)
        }
    }

    val isMoto = uiState.driverInfo.vehicleType.equals("moto", ignoreCase = true)
    val vehicleLabel = if (isMoto) "Moto" else "Taxi"
    val vehicleIcon = if (isMoto) Icons.Default.TwoWheeler else Icons.Default.LocalTaxi

    val etaMinutes = uiState.etaMinutes ?: if (uiState.tripStatus == "driver_arrived") 0 else 2
    val distanceLabel = uiState.distanceMeters?.let { m ->
        if (m < 1000) "$m m" else "${"%.1f".format(m / 1000.0)} km"
    } ?: ""

    val progressFraction = when (uiState.tripStatus) {
        "driver_arrived" -> 1f
        "in_progress" -> {
            val init = (uiState.initialDistanceMeters ?: 1000).coerceAtLeast(100)
            val cur = (uiState.distanceMeters ?: init).coerceIn(0, init)
            (1f - cur.toFloat() / init.toFloat()).coerceIn(0.2f, 0.96f)
        }
        else -> {
            val init = (uiState.initialDistanceMeters ?: 1000).coerceAtLeast(100)
            val cur = (uiState.distanceMeters ?: init).coerceIn(0, init)
            (1f - cur.toFloat() / init.toFloat()).coerceIn(0.25f, 0.92f)
        }
    }

    val statusTitle = when (uiState.tripStatus) {
        "driver_arrived" -> "¡Tu conductor llegó!"
        "in_progress" -> "Viaje en curso"
        else -> "Conductor en camino"
    }
    val statusSubtitle = when (uiState.tripStatus) {
        "driver_arrived" -> "Te espera en el punto de abordaje"
        "in_progress" -> buildString {
            append("Llegas en $etaMinutes min")
            if (distanceLabel.isNotBlank()) append(" · $distanceLabel")
        }
        else -> buildString {
            append("Llega en $etaMinutes min")
            if (distanceLabel.isNotBlank()) append(" · $distanceLabel")
        }
    }

    fun dialPhone(phone: String) {
        if (phone.isBlank()) return
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Mapa con ruta azul y marcadores personalizados (Moto/Taxi + Punto de abordaje)
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false,
                compassEnabled = false,
                mapToolbarEnabled = false,
            ),
            contentPadding = PaddingValues(top = 132.dp, bottom = 370.dp),
        ) {
            // Línea azul luminosa de navegación
            if (uiState.routePoints.size >= 2) {
                Polyline(
                    points = uiState.routePoints,
                    color = RouteBlueGlow,
                    width = 24f,
                    jointType = JointType.ROUND,
                    startCap = RoundCap(),
                    endCap = RoundCap(),
                    zIndex = 1f,
                )
                Polyline(
                    points = uiState.routePoints,
                    color = RouteBlueCore,
                    width = 11f,
                    jointType = JointType.ROUND,
                    startCap = RoundCap(),
                    endCap = RoundCap(),
                    zIndex = 2f,
                )
            }

            // Marcador de Punto de abordaje o Destino
            targetLatLng?.let { target ->
                MarkerComposable(
                    keys = arrayOf(uiState.tripStatus, target.latitude, target.longitude),
                    state = MarkerState(position = target),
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
                                color = TextPrimary,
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
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Punto de abordaje",
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }
            }

            // Marcador en vivo del conductor (Moto o Taxi)
            driverLatLng?.let { loc ->
                MarkerComposable(
                    keys = arrayOf(isMoto, loc.latitude, loc.longitude),
                    state = MarkerState(position = loc),
                    zIndex = 4f,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0x330EA5E9)),
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isMoto) Color(0xFF1E3A8A) else Color(0xFFFACC15),
                            border = BorderStroke(2.5.dp, Color.White),
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = vehicleIcon,
                                    contentDescription = vehicleLabel,
                                    tint = if (isMoto) Color.White else TextPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Tarjeta superior flotante: Estado + ETA + Barra azul con Moto/Taxi ──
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
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusTitle,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.tripStatus == "driver_arrived") JagooEmerald else TextPrimary,
                        )
                        Text(
                            text = statusSubtitle,
                            fontSize = 13.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    ) {
                        Text(
                            text = if (uiState.tripStatus == "driver_arrived") "Aquí" else "$etaMinutes min",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = RouteBlueStart,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                // Barra de progreso azul con ícono de Moto o Taxi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFE2E8F0)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(RouteBlueStart, RouteBlueCore)
                                    )
                                ),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isMoto) Color(0xFFE0F2FE) else Color(0xFFFEF9C3),
                        border = BorderStroke(1.dp, if (isMoto) Color(0xFF7DD3FC) else Color(0xFFFDE047)),
                        modifier = Modifier.size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = vehicleIcon,
                                contentDescription = vehicleLabel,
                                tint = if (isMoto) Color(0xFF0369A1) else Color(0xFF854D0E),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // ── Tarjeta inferior flotante: Conductor + PIN dorado + Mensajes + Acciones ──
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            color = Color.White.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, Color(0xFFE6ECE8)),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFD5DFD9)),
                )

                // Fila del conductor: Foto + Nombre + Rating 10/10 + Pill de Placa
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(modifier = Modifier.size(54.dp)) {
                            AsyncImage(
                                model = uiState.driverInfo.avatarUrl
                                    ?: "https://ui-avatars.com/api/?name=${Uri.encode(uiState.driverInfo.name.ifBlank { "Conductor" })}&background=0B5D2E&color=fff&bold=true",
                                contentDescription = "Foto del conductor",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, Color(0xFFE2E8F0), CircleShape),
                            )
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Verificado",
                                tint = RouteBlueStart,
                                modifier = Modifier
                                    .size(19.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(Color.White),
                            )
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "${"%.1f".format(uiState.driverInfo.avgRating)} / 10 · $vehicleLabel",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextMuted,
                                )
                            }
                        }
                    }

                    // Pill de placa con ícono de Moto o Taxi
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceSoft,
                        border = BorderStroke(1.dp, Color(0xFFDDE5E0)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = vehicleIcon,
                                contentDescription = vehicleLabel,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = uiState.driverInfo.licensePlate.ifBlank { vehicleLabel.uppercase() },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                            )
                        }
                    }
                }

                // Banner dorado de PIN DE ABORDAJE
                if (uiState.pinCode.isNotBlank() && (uiState.tripStatus == "accepted" || uiState.tripStatus == "driver_arrived")) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(PinGoldStart, PinGoldEnd)
                                )
                            )
                            .border(1.dp, Color(0xFFEAB308), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PIN DE ABORDAJE",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    color = PinTextDark,
                                )
                                Text(
                                    text = "Dile este código al conductor al subir",
                                    fontSize = 11.5.sp,
                                    color = PinTextDark.copy(alpha = 0.82f),
                                )
                            }
                            Text(
                                text = uiState.pinCode,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp,
                                color = PinTextDark,
                            )
                        }
                    }
                }

                // Barra de mensaje rápido + chips + botón circular verde de llamada
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToChat(tripId) },
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceSoft,
                        border = BorderStroke(1.dp, Color(0xFFE0E7E3)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Enviar mensaje a ${uiState.driverInfo.name.substringBefore(" ").ifBlank { "conductor" }}...",
                                        fontSize = 12.5.sp,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Abrir chat",
                                    tint = JagooEmerald,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                listOf("Ya voy", "Estoy aquí", "¿Por dónde?").forEach { chip ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, Color(0xFFD7E0DB)),
                                        modifier = Modifier.clickable { onNavigateToChat(tripId) },
                                    ) {
                                        Text(
                                            text = chip,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { dialPhone(uiState.driverInfo.phone) },
                        shape = CircleShape,
                        color = Color(0xFF16A34A),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Llamar",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }

                // Error con Reintentar
                uiState.error?.let { err ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = err,
                            color = JagooEmergencyRed,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { viewModel.loadTrip(tripId) }) {
                            Text("Reintentar", fontWeight = FontWeight.Bold, color = JagooEmerald)
                        }
                    }
                }

                // 3 botones principales tipo píldora: Chatear · Llamar · SOS 911
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onNavigateToChat(tripId) },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = JagooIndigo),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Chatear", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = { dialPhone(uiState.driverInfo.phone) },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = JagooEmerald),
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Llamar", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = { dialPhone("911") },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = JagooEmergencyRed),
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SOS · 911", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                // 2 botones inferiores: Compartir viaje · Cancelar viaje
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val loc = uiState.driverLocation ?: uiState.originLocation ?: defaultLocation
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
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color(0xFFD0DBD4)),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Compartir viaje", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }

                    if (uiState.tripStatus == "accepted" || uiState.tripStatus == "driver_arrived") {
                        OutlinedButton(
                            onClick = { viewModel.cancelActiveTrip("Cancelado por el pasajero en viaje activo") },
                            enabled = !uiState.isCancelling,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0xFFD0DBD4)),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (uiState.isCancelling) "Cancelando..." else "Cancelar viaje",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        if (uiState.isLoading) {
            CircularProgressIndicator(
                color = JagooEmerald,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}
