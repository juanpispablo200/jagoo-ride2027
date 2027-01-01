package com.rideapp.passenger.feature.home

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.ui.components.AdBannerCarousel
import com.rideapp.core.ui.components.LocationBannerState
import com.rideapp.core.ui.components.LocationStateBanner
import com.rideapp.core.ui.components.RideAppMap
import com.rideapp.core.ui.components.isGpsEnabled
import com.rideapp.core.ui.components.isNetworkAvailable
import com.rideapp.passenger.R
import com.rideapp.passenger.ui.FloatingBottomBarClearance
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth
import kotlinx.coroutines.launch
import java.util.Locale
import com.rideapp.core.R as CoreR

private val TenaCenter = LatLng(-0.9938, -77.8129)

@Composable
fun HomeScreen(
    onNavigateToSearch: (preferredVehicle: String) -> Unit,
    onNavigateToSearchWithPreset: (preset: String, preferredVehicle: String) -> Unit,
    onNavigateToWallet: () -> Unit = {},
    onNavigateToSafety: () -> Unit = {},
    onSelectTab: (PassengerTab) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val horizontalMargin = rememberHorizontalMargin()
    val coroutineScope = rememberCoroutineScope()

    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    val bannerState = remember { mutableStateOf(LocationBannerState.OK) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(TenaCenter, 15.2f)
    }

    LaunchedEffect(uiState.passengerLat, uiState.passengerLng) {
        val lat = uiState.passengerLat
        val lng = uiState.passengerLng
        if (lat != null && lng != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), 15.8f),
                durationMs = 600,
            )
        }
    }

    fun refreshBannerState(wasRequested: Boolean = permissionRequested) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        bannerState.value = when {
            !isNetworkAvailable(context) -> LocationBannerState.OFFLINE
            !granted -> {
                val activity = context as? Activity
                val showRationale = activity != null &&
                    ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                    )
                if (wasRequested && !showRationale) {
                    LocationBannerState.PERMISSION_PERMANENTLY_DENIED
                } else {
                    LocationBannerState.PERMISSION_DENIED
                }
            }
            !isGpsEnabled(context) -> LocationBannerState.GPS_DISABLED
            else -> LocationBannerState.OK
        }
        if (granted && isGpsEnabled(context)) {
            viewModel.fetchCurrentLocation()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        permissionRequested = true
        refreshBannerState(wasRequested = true)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {}

    LaunchedEffect(Unit) {
        val alreadyGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        refreshBannerState(wasRequested = false)
        if (!alreadyGranted) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshBannerState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PassengerDarkColors.Background),
    ) {
        // ── Mapa principal a pantalla completa estilo Ktaxi (diurno limpio) ──
        RideAppMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            darkStyle = false,
        ) {
            uiState.nearbyTaxis.forEach { taxi ->
                Marker(
                    state = MarkerState(position = LatLng(taxi.lat, taxi.lng)),
                    title = "Taxi Oficial · ${taxi.licensePlate}",
                    snippet = "${String.format(Locale.US, "%.1f", taxi.distanceKm)} km de ti",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN),
                )
            }
        }

        // ── Pin central fijo estilo Ktaxi ("Aquí te recogemos") ──────────────
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-86).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF005A2B),
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = "Aquí te recogemos",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(Color(0x3300783A), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(Color.White, CircleShape)
                        .padding(3.dp)
                        .background(Color(0xFF00783A), CircleShape),
                )
            }
        }

        // ── Cabecera flotante minimalista arriba del mapa ────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = horizontalMargin, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.tena_se_mueve_mark),
                            contentDescription = "Tena Se Mueve Pasajero",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(36.dp),
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Tena Se Mueve",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PassengerDarkColors.TextPrimary,
                                    maxLines = 1,
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFE9F5EE),
                                ) {
                                    Text(
                                        text = "PASAJERO",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF005A2B),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(Color(0xFF00783A), CircleShape),
                                )
                                Text(
                                    text = if (uiState.nearbyTaxis.isNotEmpty()) {
                                        val count = uiState.nearbyTaxis.size
                                        "$count ${if (count == 1) "taxi cerca" else "taxis cerca"}"
                                    } else {
                                        "Taxis oficiales · Tena"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF005A2B),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onNavigateToSafety,
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = CoreR.drawable.ic_pax_seguridad),
                                contentDescription = "Seguridad ECU 911",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            viewModel.fetchCurrentLocation()
                            val lat = uiState.passengerLat ?: TenaCenter.latitude
                            val lng = uiState.passengerLng ?: TenaCenter.longitude
                            coroutineScope.launch {
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), 15.8f),
                                    durationMs = 450,
                                )
                            }
                        },
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = CoreR.drawable.ic_pax_ubicacion),
                                contentDescription = "Centrar mi ubicación",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            LocationStateBanner(
                state = bannerState.value,
                onRequestPermission = {
                    permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                },
            )
        }

        // ── Zona inferior: Carrusel publicitario + Tarjeta centrada estilo Ktaxi ──
        Column(
            modifier = Modifier
                .responsiveMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(
                    start = horizontalMargin,
                    end = horizontalMargin,
                    bottom = FloatingBottomBarClearance + 10.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (uiState.ads.isNotEmpty()) {
                AdBannerCarousel(
                    campaigns = uiState.ads,
                    onImpression = { viewModel.trackAdImpression(it) },
                    onClick = { viewModel.trackAdClick(it.id) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, PassengerDarkColors.Border),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Vehículo propio de Tena + ubicación actual
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFE9F5EE),
                            modifier = Modifier.size(54.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_ride_taxi),
                                contentDescription = "Camioneta Taxi Oficial Tena",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PUNTO DE RECOGIDA",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = Color(0xFF00783A),
                            )
                            Text(
                                text = uiState.pickupLabel,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PassengerDarkColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Surface(
                            onClick = onNavigateToWallet,
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFE9F5EE),
                        ) {
                            Box(
                                modifier = Modifier.padding(10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(id = CoreR.drawable.ic_pax_billetera),
                                    contentDescription = "Billetera",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }

                    // Campo de destino limpio
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PassengerDarkColors.Card,
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onNavigateToSearch("taxi") },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                painter = painterResource(id = CoreR.drawable.ic_pax_buscar),
                                contentDescription = "Buscar destino",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "¿A qué dirección te llevamos?",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PassengerDarkColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Destinos recientes reales en una fila compacta
                    if (uiState.recentDestinations.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                        ) {
                            items(uiState.recentDestinations.take(3)) { dest ->
                                Surface(
                                    onClick = { onNavigateToSearchWithPreset(dest.name, "taxi") },
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFFE9F5EE),
                                    border = BorderStroke(1.dp, Color(0xFFC7E5D4)),
                                ) {
                                    Text(
                                        text = dest.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF005A2B),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Botón principal único estilo Ktaxi en verde del portal administrativo
                    Button(
                        onClick = { onNavigateToSearch("taxi") },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00783A),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text(
                            text = "PEDIR TAXI",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                        )
                    }
                }
            }
        }

        // ── Barra de navegación inferior fija ────────────────────────────────
        RideAppBottomBar(
            selectedTab = PassengerTab.HOME,
            onSelectTab = onSelectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
