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
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar

private val LOJA_CENTER = LatLng(-3.9985, -79.2047)

private val DarkBg = Color(0xFF111111)
private val DarkCard = Color(0xFF1C1C1C)
private val DarkCardAlt = Color(0xFF252525)
private val DarkBorder = Color(0xFF2D2D2D)
private val DarkMuted = Color(0xFFA0A0A0)
private val RideEmerald = Color(0xFF16A34A)

private val LOJA_POPULAR_DESTINATIONS = listOf(
    Pair("Parque Lineal La Tebaida", "Gardenias, Loja"),
    Pair("Universidad Internacional (UIDE)", "C. Agustín Carrión Palacios, Loja"),
    Pair("Supermaxi La Pradera", "18 de Noviembre, Loja"),
)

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
        containerColor = DarkBg,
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
                .background(DarkBg)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            // ── Banner superior RideApp 2026 ──────────────────────────────────
            Surface(
                color = Color(0xFF0A0A0A),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Viaja por Loja",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Taxi y Moto al instante con tarifa clara.",
                            fontSize = 12.sp,
                            color = DarkMuted,
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            onClick = onNavigateToSearch,
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFD4D4D4),
                        ) {
                            Text(
                                text = "Pedir ahora",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111111),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "RideApp",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Text(
                            text = "2026",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = RideEmerald,
                        )
                    }
                }
            }

            // ── Cabecera Ubicación + Tabs Viajes / Moto ───────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, start = 20.dp, end = 20.dp),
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
                            color = Color(0xFF3B82F6),
                            modifier = Modifier.size(9.dp),
                        ) {}
                        Text(
                            text = "Ubicación actual · Loja",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        )
                    }
                    if (uiState.userName.isNotBlank()) {
                        Text(
                            text = "Hola, ${uiState.userName.substringBefore(" ")}",
                            fontSize = 12.sp,
                            color = DarkMuted,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    DarkServiceTab(
                        label = "Viajes",
                        icon = Icons.Default.DirectionsCar,
                        selected = selectedService == "taxi",
                        onClick = { selectedService = "taxi" },
                    )
                    DarkServiceTab(
                        label = "Moto",
                        icon = Icons.Default.TwoWheeler,
                        selected = selectedService == "moto",
                        onClick = { selectedService = "moto" },
                    )
                }
            }

            HorizontalDivider(color = DarkBorder)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LocationStateBanner(
                    state = bannerState.value,
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                )

                // ── Buscador oscuro "¿A dónde vas?" + pill "Ahora" ────────────
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = DarkCard,
                    border = BorderStroke(1.dp, DarkBorder),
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
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "¿A dónde vas?",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DarkMuted,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = DarkCardAlt,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Ahora",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // ── Tarjeta de destinos recientes o sugeridos de Loja ─────────
                val displayedDestinations: List<Pair<String, String>> =
                    if (uiState.recentDestinations.isNotEmpty()) {
                        uiState.recentDestinations.take(3).map { it.name to it.address.ifBlank { "Loja" } }
                    } else {
                        LOJA_POPULAR_DESTINATIONS
                    }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DarkCard,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        displayedDestinations.forEachIndexed { index, (title, subtitle) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToSearchWithPreset(title) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = DarkCardAlt,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.AccessTime,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = subtitle,
                                        fontSize = 12.sp,
                                        color = DarkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = DarkMuted,
                                )
                            }
                            if (index < displayedDestinations.lastIndex) {
                                HorizontalDivider(
                                    color = DarkBorder,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                }

                // ── Mapa interactivo de Loja ──────────────────────────────────
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = DarkCard,
                    border = BorderStroke(1.dp, DarkBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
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
                            color = Color(0xE6111111),
                            border = BorderStroke(1.dp, DarkBorder),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                        ) {
                            Text(
                                text = "Mapa en vivo · Loja",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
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
private fun DarkServiceTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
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
                tint = if (selected) Color.White else DarkMuted,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else DarkMuted,
            )
        }
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(3.dp)
                .background(
                    color = if (selected) Color.White else Color.Transparent,
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                )
        )
    }
}
