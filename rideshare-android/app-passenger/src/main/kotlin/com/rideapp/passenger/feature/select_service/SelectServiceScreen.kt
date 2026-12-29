package com.rideapp.passenger.feature.select_service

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.domain.model.PaymentMethod
import com.rideapp.core.ui.components.RideAppMap
import com.rideapp.passenger.R
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import com.rideapp.core.R as CoreR

@Composable
fun SelectServiceScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSearchingDriver: (tripId: String) -> Unit,
    viewModel: SelectServiceViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val horizontalMargin = rememberHorizontalMargin()

    LaunchedEffect(viewModel) {
        viewModel.navEvent.collect { event ->
            when (event) {
                is SelectServiceNavEvent.GoToSearchingDriver ->
                    onNavigateToSearchingDriver(event.tripId)
            }
        }
    }

    val pickupLatLng = LatLng(viewModel.pickupLat, viewModel.pickupLng)
    val destLatLng = LatLng(viewModel.destLat, viewModel.destLng)

    val cameraPositionState = rememberCameraPositionState {
        val midLat = (viewModel.pickupLat + viewModel.destLat) / 2.0
        val midLng = (viewModel.pickupLng + viewModel.destLng) / 2.0
        position = CameraPosition.fromLatLngZoom(LatLng(midLat, midLng), 13.5f)
    }

    LaunchedEffect(uiState.routePoints) {
        if (uiState.routePoints.isNotEmpty()) {
            val midLat = (viewModel.pickupLat + viewModel.destLat) / 2.0
            val midLng = (viewModel.pickupLng + viewModel.destLng) / 2.0
            cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(midLat, midLng), 13.5f)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PassengerDarkColors.Background),
    ) {
        // ── Mapa superior en modo oscuro con ruta blanca ─────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.40f),
        ) {
            RideAppMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                darkStyle = true,
            ) {
                if (uiState.routePoints.size >= 2) {
                    Polyline(
                        points = uiState.routePoints,
                        color = PassengerDarkColors.TextPrimary,
                        width = 10f,
                    )
                }
                Marker(state = MarkerState(position = pickupLatLng), title = "Inicio")
                Marker(
                    state = MarkerState(position = destLatLng),
                    title = viewModel.destName.ifBlank { "Destino" },
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                )
                uiState.nearbyTaxis.forEach { taxi ->
                    Marker(
                        state = MarkerState(position = LatLng(taxi.lat, taxi.lng)),
                        title = "Taxi Oficial · ${taxi.licensePlate}",
                        snippet = "${String.format(Locale.US, "%.1f", taxi.distanceKm)} km de ti",
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_YELLOW),
                    )
                }
            }

            // Cápsula flotante de flota disponible cercana (rango 10 km)
            val nearestTaxi = uiState.nearbyTaxis.firstOrNull()
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xEE141824),
                border = BorderStroke(1.dp, Color(0x33FFD000)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = horizontalMargin, bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = if (nearestTaxi != null) Color(0xFF2ED573) else Color(0xFFF2B705),
                                shape = CircleShape,
                            ),
                    )
                    Text(
                        text = if (nearestTaxi != null) {
                            val count = uiState.nearbyTaxis.size
                            val unit = if (count == 1) "taxi cerca" else "taxis cerca"
                            val etaMin = (nearestTaxi.distanceKm * 2.5).toInt().coerceAtLeast(1)
                            "$count $unit · más cercano a $etaMin min (${String.format(Locale.US, "%.1f", nearestTaxi.distanceKm)} km)"
                        } else {
                            "Flota oficial disponible en radio de 10 km"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }

            // Cabecera flotante oscura respetando statusBars
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = horizontalMargin, vertical = 10.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onNavigateBack,
                    shape = CircleShape,
                    color = PassengerDarkColors.Sheet,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = CoreR.drawable.ic_drv_volver),
                            contentDescription = "Volver",
                            tint = Color.Unspecified,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PassengerDarkColors.Sheet,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    shadowElevation = 6.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = viewModel.pickupAddress.ifBlank { "Tu ubicación actual" },
                            fontSize = 11.sp,
                            color = PassengerDarkColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = viewModel.destName.ifBlank { "Destino en Tena" },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PassengerDarkColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // ── Hoja inferior responsive "Elige un viaje" ────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.60f),
            contentAlignment = Alignment.TopCenter,
        ) {
            Surface(
                modifier = Modifier
                    .responsiveMaxWidth()
                    .fillMaxSize(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = PassengerDarkColors.Sheet,
                border = BorderStroke(1.dp, PassengerDarkColors.Border),
                shadowElevation = 14.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .background(PassengerDarkColors.Border, RoundedCornerShape(2.dp)),
                        )
                        Text(
                            text = "Elige un viaje",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = PassengerDarkColors.TextPrimary,
                        )
                    }

                    HorizontalDivider(color = PassengerDarkColors.Border)

                    if (uiState.isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = PassengerDarkColors.TextPrimary)
                        }
                    } else {
                        val tripMinutes = uiState.durationMin.roundToInt().coerceAtLeast(3)
                        val taxiEta = formatArrivalClock(tripMinutes + 2)
                        val motoEta = formatArrivalClock((tripMinutes + 1).coerceAtLeast(2))

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(horizontal = horizontalMargin, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            uiState.error?.let { err ->
                                item(key = "error_box") {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = PassengerDarkColors.ErrorBg,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = err,
                                            color = PassengerDarkColors.ErrorText,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                }
                            }

                            uiState.taxiFare?.let { fare ->
                                item(key = "tier_taxi") {
                                    DarkRideOptionRow(
                                        title = "Taxi Oficial",
                                        capacity = 4,
                                        etaText = taxiEta,
                                        badge = "Disponible",
                                        badgeColor = PassengerDarkColors.BrandGreen,
                                        fare = fare,
                                        drawableRes = R.drawable.ic_ride_taxi,
                                        selected = uiState.selectedTier == RideTier.TAXI,
                                        onClick = { viewModel.onTierSelected(RideTier.TAXI) },
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = PassengerDarkColors.Border)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalMargin, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val isCash = uiState.selectedPaymentMethod == PaymentMethod.CASH
                            val selectedFare = uiState.selectedFare
                            val balanceInvalid = !isCash && selectedFare != null && uiState.walletBalance < selectedFare

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val next = if (isCash) PaymentMethod.BALANCE else PaymentMethod.CASH
                                        viewModel.onPaymentMethodSelected(next)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = PassengerDarkColors.CashBadgeBg,
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                painter = painterResource(id = if (isCash) CoreR.drawable.ic_pax_saldo else CoreR.drawable.ic_pax_billetera),
                                                contentDescription = null,
                                                tint = Color.Unspecified,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isCash) "Efectivo" else "Saldo Tena Se Mueve (\$%.2f)".format(uiState.walletBalance),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PassengerDarkColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (balanceInvalid) "Saldo insuficiente — toca para cambiar a Efectivo"
                                            else "Toca para cambiar entre Efectivo y Saldo",
                                            fontSize = 11.sp,
                                            color = if (balanceInvalid) PassengerDarkColors.ErrorText else PassengerDarkColors.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = PassengerDarkColors.TextMuted)
                            }

                            val canConfirm = selectedFare != null && !balanceInvalid && !uiState.isCreatingTrip
                            Button(
                                onClick = { viewModel.onConfirm() },
                                enabled = canConfirm,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PassengerDarkColors.BrandYellow,
                                    contentColor = PassengerDarkColors.OnBrandYellow,
                                    disabledContainerColor = PassengerDarkColors.CardAlt,
                                    disabledContentColor = PassengerDarkColors.TextMuted,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .heightIn(min = 52.dp),
                            ) {
                                if (uiState.isCreatingTrip) {
                                    CircularProgressIndicator(
                                        color = PassengerDarkColors.Background,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(22.dp),
                                    )
                                } else {
                                    Text(
                                        text = "Elegir viaje ${uiState.selectedTier.displayName}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DarkRideOptionRow(
    title: String,
    capacity: Int,
    etaText: String,
    badge: String?,
    badgeColor: Color,
    fare: Double,
    @DrawableRes drawableRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 76.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) PassengerDarkColors.Card else Color.Transparent,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) PassengerDarkColors.BrandYellow else Color.Transparent,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = PassengerDarkColors.TextPrimary,
                    )
                    Icon(
                        painter = painterResource(id = CoreR.drawable.ic_pax_cuenta),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "$capacity",
                        fontSize = 12.sp,
                        color = PassengerDarkColors.TextMuted,
                    )
                }
                Text(
                    text = etaText,
                    fontSize = 12.sp,
                    color = PassengerDarkColors.TextMuted,
                )
                if (badge != null) {
                    Surface(shape = RoundedCornerShape(6.dp), color = badgeColor) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = PassengerDarkColors.TextPrimary, modifier = Modifier.size(12.dp))
                            Text(badge, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = PassengerDarkColors.TextPrimary)
                        }
                    }
                }
            }

            Text(
                text = "\$%.2f".format(fare),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = PassengerDarkColors.TextPrimary,
            )
        }
    }
}

private fun formatArrivalClock(minutesFromNow: Int): String {
    val target = Date(System.currentTimeMillis() + minutesFromNow * 60_000L)
    return SimpleDateFormat("h:mm a", Locale("es", "EC")).format(target)
}
