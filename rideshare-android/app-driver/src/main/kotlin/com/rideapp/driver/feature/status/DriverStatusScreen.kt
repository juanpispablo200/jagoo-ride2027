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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.rideapp.driver.ui.DriverBottomBar
import com.rideapp.driver.ui.DriverTab
import java.util.Locale

private val SoftCardBg = Color(0xFFF5F6F3)

@Composable
fun DriverStatusScreen(
    viewModel: DriverStatusViewModel = hiltViewModel(),
    onTripRequestReceived: (String) -> Unit,
    onNavigateToEarnings: () -> Unit = {},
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
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        refreshBanner(granted, requested = false)
        if (!granted) permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                refreshBanner(granted, requested = false)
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
    val initials = cleanName
        .split(" ")
        .filter { it.isNotBlank() && !it.startsWith("(") }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "RA" }
    val vehicleLabel = if (uiState.vehicleType.equals("moto", ignoreCase = true)) "Moto" else "Taxi"
    val progress = (uiState.earningsToday / uiState.dailyGoal).toFloat().coerceIn(0.03f, 1f)
    val onlineHours = uiState.onlineMinutes / 60
    val onlineMins = uiState.onlineMinutes % 60
    val onlineTimeLabel = String.format(Locale.US, "%d:%02d h", onlineHours, onlineMins)
    val distanceLabel = if (uiState.distanceKmToday < 0.1) "0 km"
    else String.format(Locale.US, "%.1f km", uiState.distanceKmToday)

    Column(modifier = Modifier.fillMaxSize()) {
        // ── Mapa en vivo + tarjeta flotante superior + hoja inferior ─────────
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
                Circle(
                    center = driverLatLng,
                    radius = 280.0,
                    fillColor = Primary.copy(alpha = 0.12f),
                    strokeColor = Primary.copy(alpha = 0.35f),
                    strokeWidth = 3f,
                )
                Marker(
                    state = MarkerState(position = driverLatLng),
                    title = cleanName,
                )
            }

            // Tarjeta superior flotante: avatar + nombre + Conductor · Moto/Taxi + campana
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderSubtle),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = PrimaryContainer,
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initials,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Primary,
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cleanName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnBackgroundLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Conductor · $vehicleLabel",
                                fontSize = 13.sp,
                                color = TextSecondary,
                                maxLines = 1,
                            )
                        }

                        Surface(
                            onClick = { viewModel.refresh() },
                            shape = RoundedCornerShape(14.dp),
                            color = SoftCardBg,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsNone,
                                    contentDescription = "Actualizar estado",
                                    tint = OnBackgroundLight,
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

            // Hoja inferior blanca redondeada (Estado + Ganancias + 3 métricas)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = Color.White,
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .background(BorderSubtle, RoundedCornerShape(2.dp))
                            .align(Alignment.CenterHorizontally),
                    )

                    // Banner de estado con interruptor grande
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (uiState.isOnline) PrimaryContainer else SoftCardBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (uiState.isOnline) Primary.copy(alpha = 0.2f) else BorderSubtle,
                                modifier = Modifier.size(22.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (uiState.isOnline) Primary else TextSecondary,
                                        modifier = Modifier.size(10.dp),
                                    ) {}
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.isOnline) "Estás en línea" else "Estás desconectado",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.isOnline) Primary else OnBackgroundLight,
                                )
                                Text(
                                    text = if (uiState.isOnline) "Recibiendo solicitudes" else "Activa para recibir viajes",
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                )
                            }

                            Switch(
                                checked = uiState.isOnline,
                                onCheckedChange = { viewModel.toggleOnlineStatus() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Primary,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color(0xFFCBD2CE),
                                ),
                            )
                        }
                    }

                    // Ganancias de hoy + Meta diaria + barra de progreso
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Ganancias de hoy",
                            fontSize = 13.sp,
                            color = TextSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "\$%.2f".format(uiState.earningsToday),
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Primary,
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = PrimaryContainer,
                            ) {
                                Text(
                                    text = "Meta diaria \$${uiState.dailyGoal.toInt()}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Primary,
                            trackColor = SoftCardBg,
                            strokeCap = StrokeCap.Round,
                        )
                    }

                    // 3 tarjetas métricas compactas
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DriverMetricTile(
                            value = "${uiState.tripsToday}",
                            label = "Viajes",
                            modifier = Modifier.weight(1f),
                        )
                        DriverMetricTile(
                            value = onlineTimeLabel,
                            label = "En línea",
                            modifier = Modifier.weight(1f),
                        )
                        DriverMetricTile(
                            value = distanceLabel,
                            label = "Recorrido",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (uiState.isLoading) {
                CircularProgressIndicator(
                    color = Primary,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            uiState.error?.let { error ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("Cerrar")
                        }
                    },
                ) { Text(error) }
            }
        }

        // Barra inferior de 4 pestañas (Inicio, Ganancias, Actividad, Perfil)
        DriverBottomBar(
            selectedTab = DriverTab.HOME,
            onSelectTab = { tab ->
                when (tab) {
                    DriverTab.HOME -> {}
                    DriverTab.EARNINGS, DriverTab.ACTIVITY -> onNavigateToEarnings()
                    DriverTab.PROFILE -> onNavigateToProfile()
                }
            },
        )
    }
}

@Composable
private fun DriverMetricTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.defaultMinSize(minHeight = 64.dp),
        shape = RoundedCornerShape(14.dp),
        color = SoftCardBg,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = OnBackgroundLight,
                maxLines = 1,
            )
            Text(
                text = label,
                fontSize = 12.sp,
                color = TextSecondary,
                maxLines = 1,
            )
        }
    }
}
