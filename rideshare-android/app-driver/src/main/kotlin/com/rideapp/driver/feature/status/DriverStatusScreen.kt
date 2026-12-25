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
        // ── Mapa en vivo + píldora "Buscando viajes..." + panel inferior ─────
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
                        radius = 280.0,
                        fillColor = Primary.copy(alpha = 0.14f),
                        strokeColor = Primary.copy(alpha = 0.35f),
                        strokeWidth = 3f,
                    )
                }
                Marker(
                    state = MarkerState(position = driverLatLng),
                    title = cleanName,
                )
            }

            // Píldora flotante superior "● Buscando viajes..." cuando está en servicio
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (uiState.isOnline) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(Primary, CircleShape),
                            )
                            Text(
                                text = "Buscando viajes...",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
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

            // Hoja inferior blanca minimalista (Fuera de servicio / En servicio)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = Color.White,
                shadowElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .background(BorderSubtle, RoundedCornerShape(2.dp))
                            .align(Alignment.CenterHorizontally),
                    )

                    // Banner de estado con Switch
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (uiState.isOnline) PrimaryContainer else SoftCardBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.isOnline) "En servicio" else "Fuera de servicio",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.isOnline) Primary else OnBackgroundLight,
                                )
                                Text(
                                    text = if (uiState.isOnline) "Recibiendo solicitudes" else "No recibes solicitudes",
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
                                    uncheckedTrackColor = Color(0xFFB5BCB8),
                                ),
                            )
                        }
                    }

                    // 2 tarjetas métricas lado a lado: Hoy + Viajes / Tiempo en línea
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DriverKpiCard(
                            label = "Hoy",
                            value = "\$%.2f".format(uiState.earningsToday),
                            highlight = true,
                            modifier = Modifier.weight(1f),
                        )
                        DriverKpiCard(
                            label = if (uiState.isOnline) "Tiempo en línea" else "Viajes",
                            value = if (uiState.isOnline) onlineTimeLabel else "${uiState.tripsToday}",
                            highlight = false,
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

                    // Botón principal: Conectarme / Desconectarme
                    if (uiState.isOnline) {
                        OutlinedButton(
                            onClick = { viewModel.toggleOnlineStatus() },
                            enabled = !uiState.isLoading,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                        ) {
                            Text(
                                text = "Desconectarme",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnBackgroundLight,
                            )
                        }
                    } else {
                        Button(
                            onClick = { viewModel.toggleOnlineStatus() },
                            enabled = !uiState.isLoading,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                        ) {
                            Text(
                                text = "Conectarme",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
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

        // Barra inferior de 4 pestañas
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
private fun DriverKpiCard(
    label: String,
    value: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.defaultMinSize(minHeight = 82.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) PrimaryContainer else Color(0xFFF7F7F7),
        border = BorderStroke(1.dp, if (highlight) Color(0xFFCDEBD7) else BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary,
                maxLines = 1,
            )
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (highlight) Primary else OnBackgroundLight,
                maxLines = 1,
            )
        }
    }
}
