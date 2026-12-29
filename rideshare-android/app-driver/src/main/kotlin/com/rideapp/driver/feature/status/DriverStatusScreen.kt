package com.rideapp.driver.feature.status

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.ui.components.LocationBannerState
import com.rideapp.core.ui.components.LocationStateBanner
import com.rideapp.core.ui.components.isGpsEnabled
import com.rideapp.core.ui.components.isNetworkAvailable
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TextSecondary
import com.rideapp.driver.navigation.IncomingTripPayload
import com.rideapp.driver.ui.DriverBottomBar
import com.rideapp.driver.ui.DriverTab

private val SoftCardBg = Color(0xFFF3F5F4)

@Composable
fun DriverStatusScreen(
    viewModel: DriverStatusViewModel = hiltViewModel(),
    onTripRequestReceived: (IncomingTripPayload) -> Unit,
    onNavigateToEarnings: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val bannerState = remember { mutableStateOf(LocationBannerState.OK) }

    fun refreshBanner(granted: Boolean, requested: Boolean) {
        bannerState.value = when {
            !isNetworkAvailable(context) -> LocationBannerState.OFFLINE
            !granted -> {
                val activity = context as? Activity
                val rationale = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                )
                if (requested && !rationale) LocationBannerState.PERMISSION_PERMANENTLY_DENIED
                else LocationBannerState.PERMISSION_DENIED
            }
            !isGpsEnabled(context) -> LocationBannerState.GPS_DISABLED
            else -> LocationBannerState.OK
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        refreshBanner(granted, requested = true)
        if (granted) viewModel.startLiveLocationTracking()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {}

    LaunchedEffect(viewModel) {
        viewModel.incomingTrip.collect { payload ->
            onTripRequestReceived(payload)
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        refreshBanner(granted, requested = false)
        if (!granted) permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)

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
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                refreshBanner(granted, requested = false)
                viewModel.checkPendingTripAssignment()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val driverLatLng = LatLng(uiState.currentLat, uiState.currentLng)
    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(driverLatLng, 15f)
    }

    LaunchedEffect(uiState.currentLat, uiState.currentLng) {
        cameraState.position = CameraPosition.fromLatLngZoom(driverLatLng, 15f)
    }

    val cleanName = uiState.driverName.ifBlank { "Conductor" }
    val onlineHours = uiState.onlineMinutes / 60
    val onlineMins = uiState.onlineMinutes % 60
    val onlineTimeLabel = if (onlineHours > 0) "${onlineHours} h ${onlineMins} min" else "${onlineMins} min"

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        // ── Mapa a pantalla completa estilo Uber Driver ──────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraState,
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false,
                    mapToolbarEnabled = false,
                ),
            ) {
                if (uiState.isOnline) {
                    Circle(
                        center = driverLatLng,
                        radius = 300.0,
                        fillColor = Color(0xFF00783A).copy(alpha = 0.14f),
                        strokeColor = Color(0xFF00783A).copy(alpha = 0.45f),
                        strokeWidth = 3f,
                    )
                }
                Marker(
                    state = MarkerState(position = driverLatLng),
                    title = cleanName,
                )
            }

            // ── Barra superior flotante estilo Uber Driver (Cuenta | $Ganancias | Viajes) ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Botón circular flotante: Cuenta
                    Surface(
                        onClick = onNavigateToProfile,
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = cleanName.take(1).uppercase(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Primary,
                            )
                        }
                    }

                    // Cápsula central flotante con ganancias del día (firma visual Uber Driver)
                    Surface(
                        onClick = onNavigateToEarnings,
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF005A2B),
                        shadowElevation = 8.dp,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (uiState.isOnline) Color(0xFF2ED573).copy(alpha = 0.55f)
                            else Color(0xFFF2B705).copy(alpha = 0.45f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        if (uiState.isOnline) Color(0xFF2ED573) else Color(0xFFF2B705),
                                        CircleShape,
                                    ),
                            )
                            Text(
                                text = "\$%.2f".format(uiState.earningsToday),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                        }
                    }

                    // Botón circular flotante: Carreras de hoy
                    Surface(
                        onClick = onNavigateToHistory,
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${uiState.tripsToday}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Primary,
                            )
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

            // ── Contenedor inferior: Botón circular flotante "IR" + Hoja minimalista ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Botón circular icónico "IR" / "PARAR" flotando sobre la hoja (estilo Uber Driver)
                Box(
                    modifier = Modifier.padding(bottom = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        onClick = { if (!uiState.isLoading) viewModel.toggleOnlineStatus() },
                        shape = CircleShape,
                        color = if (uiState.isOnline) Color(0xFFB3261E) else Color(0xFF005A2B),
                        shadowElevation = 12.dp,
                        border = BorderStroke(
                            width = 4.dp,
                            color = if (uiState.isOnline) Color(0xFFFCEEEE) else Color(0xFFF2B705),
                        ),
                        modifier = Modifier.size(84.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(26.dp),
                                )
                            } else {
                                Text(
                                    text = if (uiState.isOnline) "PARAR" else "IR",
                                    fontSize = if (uiState.isOnline) 14.sp else 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    color = if (uiState.isOnline) Color.White else Color(0xFFF2B705),
                                )
                            }
                        }
                    }
                }

                // Hoja inferior minimalista (sin controles duplicados)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = Color.White,
                    shadowElevation = 12.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .background(BorderSubtle, RoundedCornerShape(2.dp)),
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (uiState.isOnline) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .background(Color(0xFF2ED573), CircleShape),
                                    )
                                }
                                Text(
                                    text = if (uiState.isOnline) "Buscando carreras..." else "Estás desconectado",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (uiState.isOnline) Color(0xFF018A26) else OnBackgroundLight,
                                )
                            }
                            Text(
                                text = if (uiState.isOnline) {
                                    "En servicio · Taxi Oficial Tena"
                                } else {
                                    "Toca IR para recibir solicitudes de taxi en Tena"
                                },
                                fontSize = 12.5.sp,
                                color = TextSecondary,
                            )
                        }

                        // Franja métrica compacta estilo suizo (3 columnas separadas por líneas finas)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF5F8F6), RoundedCornerShape(14.dp))
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DriverMiniStat(
                                label = "Hoy",
                                value = "\$%.2f".format(uiState.earningsToday),
                                accent = true,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(28.dp)
                                    .background(BorderSubtle),
                            )
                            DriverMiniStat(
                                label = "Carreras",
                                value = "${uiState.tripsToday}",
                                accent = false,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(28.dp)
                                    .background(BorderSubtle),
                            )
                            DriverMiniStat(
                                label = "En línea",
                                value = onlineTimeLabel,
                                accent = false,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        // Anuncios institucionales / locales solo cuando el conductor está desconectado
                        if (!uiState.isOnline && uiState.ads.isNotEmpty()) {
                            com.rideapp.core.ui.components.AdBannerCarousel(
                                campaigns = uiState.ads,
                                onImpression = { viewModel.trackAdImpression(it) },
                                onClick = { viewModel.trackAdClick(it.id) },
                            )
                        }
                    }
                }
            }

            uiState.error?.let { error ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 72.dp, start = 16.dp, end = 16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("Cerrar")
                        }
                    },
                ) { Text(error) }
            }
        }

        // Barra inferior minimalista estilo Uber Driver
        DriverBottomBar(
            selectedTab = DriverTab.HOME,
            onSelectTab = { tab ->
                when (tab) {
                    DriverTab.HOME -> {}
                    DriverTab.EARNINGS -> onNavigateToEarnings()
                    DriverTab.ACTIVITY -> onNavigateToHistory()
                    DriverTab.PROFILE -> onNavigateToProfile()
                }
            },
        )
    }
}

@Composable
private fun DriverMiniStat(
    label: String,
    value: String,
    accent: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (accent) Color(0xFF018A26) else OnBackgroundLight,
            maxLines = 1,
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary,
            maxLines = 1,
        )
    }
}
