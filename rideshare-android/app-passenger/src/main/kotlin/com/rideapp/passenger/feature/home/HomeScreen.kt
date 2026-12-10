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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.rideapp.core.ui.components.LocationBannerState
import com.rideapp.core.ui.components.LocationStateBanner
import com.rideapp.core.ui.components.isGpsEnabled
import com.rideapp.core.ui.components.isNetworkAvailable
import com.rideapp.passenger.ui.FloatingBottomBarClearance
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth

private val LOJA_POPULAR_DESTINATIONS = listOf(
    Pair("Parque Lineal La Tebaida", "Gardenias, Loja"),
    Pair("Universidad Internacional (UIDE)", "C. Agustín Carrión Palacios, Loja"),
    Pair("Supermaxi La Pradera", "18 de Noviembre, Loja"),
    Pair("Parque Central de Loja", "Bolívar y Eguiguren, Loja"),
)

@Composable
fun HomeScreen(
    onNavigateToSearch: (preferredVehicle: String) -> Unit,
    onNavigateToSearchWithPreset: (preset: String, preferredVehicle: String) -> Unit,
    onSelectTab: (PassengerTab) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val horizontalMargin = rememberHorizontalMargin()

    var selectedService by rememberSaveable { mutableStateOf("taxi") }
    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    val bannerState = remember { mutableStateOf(LocationBannerState.OK) }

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

    LaunchedEffect(Unit) {
        val alreadyGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        refreshBannerState(wasRequested = false)
        if (!alreadyGranted) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    // Actualiza el estado de GPS y permisos al regresar de Ajustes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshBannerState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val displayedDestinations: List<Pair<String, String>> =
        if (uiState.recentDestinations.isNotEmpty()) {
            uiState.recentDestinations.take(4).map { it.name to it.address.ifBlank { "Loja" } }
        } else {
            LOJA_POPULAR_DESTINATIONS
        }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PassengerDarkColors.Background),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(bottom = FloatingBottomBarClearance + 24.dp),
        ) {
            // ── Banner superior RideApp 2026 (sin mapa en Inicio) ─────────────
            item(key = "home_banner") {
                Surface(
                    color = PassengerDarkColors.BannerBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Row(
                            modifier = Modifier
                                .responsiveMaxWidth()
                                .padding(horizontal = horizontalMargin, vertical = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Viaja por Loja",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Taxi y Moto al instante con tarifa clara.",
                                    fontSize = 13.sp,
                                    color = PassengerDarkColors.TextMuted,
                                )
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    onClick = { onNavigateToSearch(selectedService) },
                                    shape = RoundedCornerShape(24.dp),
                                    color = Color(0xFFE5E5E5),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = "Pedir ahora",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PassengerDarkColors.Background,
                                        )
                                    }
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
                                    color = PassengerDarkColors.Emerald,
                                )
                            }
                        }
                    }
                }
            }

            // ── Ubicación actual + Pestañas Taxi / Moto ──────────────────────
            item(key = "home_location_and_tabs") {
                Column(
                    modifier = Modifier
                        .responsiveMaxWidth()
                        .padding(top = 14.dp, start = horizontalMargin, end = horizontalMargin),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PassengerDarkColors.BlueDot,
                                modifier = Modifier.size(9.dp),
                            ) {}
                            Text(
                                text = "Ubicación actual · Loja",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (uiState.userName.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Hola, ${uiState.userName.substringBefore(" ")}",
                                fontSize = 13.sp,
                                color = PassengerDarkColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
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
            }

            item(key = "home_divider") {
                HorizontalDivider(color = PassengerDarkColors.Border)
            }

            // ── Banner de permisos/GPS + Buscador "¿A dónde vas?" ────────────
            item(key = "home_search_section") {
                Column(
                    modifier = Modifier
                        .responsiveMaxWidth()
                        .padding(horizontal = horizontalMargin, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    LocationStateBanner(
                        state = bannerState.value,
                        onRequestPermission = {
                            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        },
                    )

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = PassengerDarkColors.Card,
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 58.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .clickable { onNavigateToSearch(selectedService) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Buscar destino",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "¿A dónde vas?",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PassengerDarkColors.TextMuted,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = PassengerDarkColors.CardAlt,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
                }
            }

            // ── Tarjeta de lugares recientes / frecuentes de Loja ────────────
            item(key = "home_recents_card") {
                Column(
                    modifier = Modifier
                        .responsiveMaxWidth()
                        .padding(horizontal = horizontalMargin),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (uiState.recentDestinations.isNotEmpty()) "Destinos recientes" else "Lugares frecuentes en Loja",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PassengerDarkColors.TextMuted,
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PassengerDarkColors.Card,
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            displayedDestinations.forEachIndexed { index, (title, subtitle) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 60.dp)
                                        .clickable { onNavigateToSearchWithPreset(title, selectedService) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = PassengerDarkColors.CardAlt,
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
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = subtitle,
                                            fontSize = 12.sp,
                                            color = PassengerDarkColors.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = PassengerDarkColors.TextMuted,
                                    )
                                }
                                if (index < displayedDestinations.lastIndex) {
                                    HorizontalDivider(
                                        color = PassengerDarkColors.Border,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Barra inferior flotante respetando navigationBars
        RideAppBottomBar(
            selectedTab = PassengerTab.HOME,
            onSelectTab = onSelectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun DarkServiceTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp, minWidth = 72.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else PassengerDarkColors.TextMuted,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else PassengerDarkColors.TextMuted,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(0.18f)
                .defaultMinSize(minWidth = 56.dp)
                .height(3.dp)
                .background(
                    color = if (selected) Color.White else Color.Transparent,
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                ),
        )
    }
}
