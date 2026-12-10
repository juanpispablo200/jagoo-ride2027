package com.rideapp.passenger.feature.home

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.ui.components.LocationBannerState
import com.rideapp.core.ui.components.LocationStateBanner
import com.rideapp.core.ui.components.RideAppMap
import com.rideapp.core.ui.components.isGpsEnabled
import com.rideapp.core.ui.components.isNetworkAvailable
import com.rideapp.core.ui.theme.BackgroundLight
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.MotoBlue
import com.rideapp.core.ui.theme.MotoBlueSoft
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TaxiAmberDark
import com.rideapp.core.ui.theme.TaxiAmberSoft
import com.rideapp.core.ui.theme.TextSecondary
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar

// Centro de Loja, Ecuador
private val LOJA_CENTER = LatLng(-3.9985, -79.2047)

@Composable
fun HomeScreen(
    onNavigateToSearch: () -> Unit,
    onNavigateToSearchWithPreset: (String) -> Unit = { onNavigateToSearch() },
    onNavigateToProfile: () -> Unit,
    onNavigateToWallet: () -> Unit = {},
    onNavigateToTripHistory: () -> Unit = {},
    onSelectTab: (PassengerTab) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var selectedService by rememberSaveable { mutableStateOf("taxi") }
    val bannerState = remember { mutableStateOf(LocationBannerState.OK) }

    fun refreshBannerState(permissionGranted: Boolean, wasRequested: Boolean) {
        bannerState.value = when {
            !isNetworkAvailable(context) -> LocationBannerState.OFFLINE
            !permissionGranted -> {
                val activity = context as? Activity
                val showRationale = activity != null &&
                    ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.ACCESS_FINE_LOCATION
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
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshBannerState(permissionGranted = granted, wasRequested = true)
        if (granted && isGpsEnabled(context)) viewModel.fetchCurrentLocation()
    }

    LaunchedEffect(Unit) {
        val alreadyGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        refreshBannerState(permissionGranted = alreadyGranted, wasRequested = false)
        if (alreadyGranted) {
            if (isGpsEnabled(context)) viewModel.fetchCurrentLocation()
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    val passengerPosition = if (uiState.passengerLat != null && uiState.passengerLng != null)
        LatLng(uiState.passengerLat!!, uiState.passengerLng!!)
    else null

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LOJA_CENTER, 14f)
    }

    LaunchedEffect(passengerPosition) {
        if (passengerPosition != null) {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(passengerPosition, 15f)
        }
    }

    Scaffold(
        containerColor = BackgroundLight,
        bottomBar = {
            RideAppBottomBar(
                selectedTab = PassengerTab.HOME,
                onSelectTab = onSelectTab,
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundLight)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            // ── Cabecera superior: ubicación + tabs Taxi / Moto ───────────────
            Surface(
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, start = 20.dp, end = 20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Primary,
                                modifier = Modifier.size(10.dp),
                            ) {}
                            Text(
                                text = "Ubicación actual · Loja",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = OnBackgroundLight,
                            )
                        }
                        if (uiState.userName.isNotBlank()) {
                            Text(
                                text = "Hola, ${uiState.userName.substringBefore(" ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Tabs de servicio: Taxi y Moto (estilo captura Inicio)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        ServiceTabItem(
                            label = "Taxi",
                            icon = Icons.Default.DirectionsCar,
                            selected = selectedService == "taxi",
                            accentColor = TaxiAmberDark,
                            onClick = { selectedService = "taxi" },
                        )
                        ServiceTabItem(
                            label = "Moto",
                            icon = Icons.Default.TwoWheeler,
                            selected = selectedService == "moto",
                            accentColor = MotoBlue,
                            onClick = { selectedService = "moto" },
                        )
                    }
                }
            }

            HorizontalDivider(color = BorderSubtle)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Banner de GPS / permisos / sin internet
                LocationStateBanner(
                    state = bannerState.value,
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                )

                // ── Buscador principal "¿A dónde vas?" + pill "Ahora" ─────────
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderSubtle),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .clickable(onClick = onNavigateToSearch),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 18.dp, end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar destino",
                            tint = OnBackgroundLight,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "¿A dónde vas?",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = PrimaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = Primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Ahora",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Primary,
                                )
                            }
                        }
                    }
                }

                // ── Destinos recientes (estilo tarjeta de la captura 1) ───────
                if (uiState.recentDestinations.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            uiState.recentDestinations.take(3).forEachIndexed { index, dest ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigateToSearchWithPreset(dest.name) }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = BackgroundLight,
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.AccessTime,
                                                contentDescription = null,
                                                tint = OnBackgroundLight,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dest.name,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = OnBackgroundLight,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = dest.address.ifBlank { "Loja" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                    )
                                }
                                if (index < uiState.recentDestinations.take(3).lastIndex) {
                                    HorizontalDivider(
                                        color = BorderSubtle,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Accesos rápidos: Pedir Taxi / Pedir Moto ──────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickServicePill(
                        title = "Pedir Taxi",
                        subtitle = "Desde \$3.00",
                        icon = Icons.Default.DirectionsCar,
                        tint = TaxiAmberDark,
                        bg = TaxiAmberSoft,
                        onClick = onNavigateToSearch,
                        modifier = Modifier.weight(1f),
                    )
                    QuickServicePill(
                        title = "Pedir Moto",
                        subtitle = "Desde \$2.00",
                        icon = Icons.Default.TwoWheeler,
                        tint = MotoBlue,
                        bg = MotoBlueSoft,
                        onClick = onNavigateToSearch,
                        modifier = Modifier.weight(1f),
                    )
                }

                // ── Mapa interactivo de Loja ──────────────────────────────────
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        RideAppMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = cameraPositionState,
                        ) {
                            passengerPosition?.let {
                                Marker(
                                    state = MarkerState(position = it),
                                    title = "Tu ubicación",
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                        ) {
                            Text(
                                text = "Mapa en vivo · Loja",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ServiceTabItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accentColor else TextSecondary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) OnBackgroundLight else TextSecondary,
            )
        }
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(3.dp)
                .background(
                    color = if (selected) Primary else Color.Transparent,
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                )
        )
    }
}

@Composable
private fun QuickServicePill(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bg,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(24.dp))
                }
            }
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = OnBackgroundLight)
                Text(subtitle, fontSize = 12.sp, color = TextSecondary)
            }
        }
    }
}
