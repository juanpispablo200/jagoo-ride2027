package com.rideapp.passenger.feature.home

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.rideapp.passenger.R
import com.rideapp.passenger.ui.FloatingBottomBarClearance
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth
import com.rideapp.core.R as CoreR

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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(bottom = FloatingBottomBarClearance + 24.dp),
        ) {
            // ── Cabecera institucional · GAD Municipal de Tena ──────────────
            item(key = "home_location_and_tabs") {
                Row(
                    modifier = Modifier
                        .responsiveMaxWidth()
                        .padding(top = 18.dp, bottom = 14.dp, start = horizontalMargin, end = horizontalMargin),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.tena_se_mueve_mark),
                            contentDescription = "Logo Tena Se Mueve",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(38.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Tena Se Mueve",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PassengerDarkColors.TextPrimary,
                                maxLines = 1,
                            )
                            Text(
                                text = "TENA · TAXI OFICIAL",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                color = PassengerDarkColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (uiState.userName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = PassengerDarkColors.CardAlt,
                            border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        ) {
                            Text(
                                text = "Hola, ${uiState.userName.substringBefore(" ")}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PassengerDarkColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            item(key = "home_divider") {
                HorizontalDivider(color = PassengerDarkColors.Border)
            }

            // ── Banner de permisos/GPS + Buscador "¿A dónde vas?" estilo Uber ─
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
                        color = Color(0xFFF2F4F7),
                        border = BorderStroke(1.dp, Color(0xFFE3E7EE)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 58.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .clickable { onNavigateToSearch("taxi") },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Buscar destino",
                                tint = Color(0xFF181B2A),
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "¿A dónde vas?",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF181B2A),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF141824),
                            ) {
                                Text(
                                    text = "Ahora",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFD000),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    // Tarjeta principal institucional Taxi Oficial
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF141824),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onNavigateToSearch("taxi") },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "TAXI REGULADO · GAD TENA",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = Color(0xFFFFD000),
                                )
                                Text(
                                    text = "Viaja seguro por Tena",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                                Text(
                                    text = "Conductores verificados · GPS y código PIN",
                                    fontSize = 12.sp,
                                    color = Color(0xFFB5BDC9),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFFFD000),
                            ) {
                                Text(
                                    text = "Pedir",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF141824),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.ads.isNotEmpty()) {
                item(key = "home_ads_carousel") {
                    com.rideapp.core.ui.components.AdBannerCarousel(
                        campaigns = uiState.ads,
                        onImpression = { viewModel.trackAdImpression(it) },
                        onClick = { viewModel.trackAdClick(it.id) },
                        modifier = Modifier
                            .responsiveMaxWidth()
                            .padding(horizontal = horizontalMargin, vertical = 6.dp),
                    )
                }
            }

            // ── Solo muestra destinos recientes REALES (nunca historial falso) ─
            if (uiState.recentDestinations.isNotEmpty()) {
                item(key = "home_real_recents") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PassengerDarkColors.Card,
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        modifier = Modifier
                            .responsiveMaxWidth()
                            .padding(horizontal = horizontalMargin),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val recents = uiState.recentDestinations.take(3)
                            recents.forEachIndexed { index, dest ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 60.dp)
                                        .clickable { onNavigateToSearchWithPreset(dest.name, "taxi") }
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
                                                painter = painterResource(id = CoreR.drawable.ic_tena_historial),
                                                contentDescription = null,
                                                tint = PassengerDarkColors.TextPrimary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dest.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PassengerDarkColors.TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = dest.address.ifBlank { "Tena, Napo" },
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
                                if (index < recents.lastIndex) {
                                    HorizontalDivider(
                                        color = PassengerDarkColors.Border,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }

            // ── Sección "Servicios" ──────────────────────────────────────────
            item(key = "home_for_you") {
                Column(
                    modifier = Modifier
                        .responsiveMaxWidth()
                        .padding(horizontal = horizontalMargin),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectTab(PassengerTab.OPTIONS) }
                            .padding(vertical = 4.dp),
                    ) {
                        Text(
                            text = "Servicios",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PassengerDarkColors.TextPrimary,
                        )
                        Surface(
                            shape = CircleShape,
                            color = PassengerDarkColors.CardAlt,
                            modifier = Modifier.size(24.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Ver opciones",
                                    tint = PassengerDarkColors.TextPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ForYouVehicleCircle(
                            label = "Taxi",
                            drawableRes = R.drawable.ic_ride_taxi,
                            onClick = { onNavigateToSearch("taxi") },
                            modifier = Modifier.weight(1f),
                        )
                        ForYouIconCircle(
                            label = "Billetera",
                            iconRes = CoreR.drawable.ic_driver_ganancias,
                            onClick = onNavigateToWallet,
                            modifier = Modifier.weight(1f),
                        )
                        ForYouIconCircle(
                            label = "Seguridad",
                            iconRes = CoreR.drawable.ic_tena_emergencia,
                            onClick = onNavigateToSafety,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        RideAppBottomBar(
            selectedTab = PassengerTab.HOME,
            onSelectTab = onSelectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ForYouVehicleCircle(
    label: String,
    @DrawableRes drawableRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = PassengerDarkColors.Card,
            border = BorderStroke(1.dp, PassengerDarkColors.Border),
            modifier = Modifier.size(72.dp),
        ) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clip(CircleShape),
            )
        }
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = PassengerDarkColors.TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ForYouIconCircle(
    label: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = PassengerDarkColors.Card,
            border = BorderStroke(1.dp, PassengerDarkColors.Border),
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = label,
                    tint = if (iconRes == CoreR.drawable.ic_driver_ganancias) Color.Unspecified else Color(0xFF0B6B4F),
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = PassengerDarkColors.TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DarkServiceTab(
    label: String,
    @DrawableRes drawableRes: Int,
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp)),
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
                    color = if (selected) PassengerDarkColors.BrandYellow else Color.Transparent,
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                ),
        )
    }
}
