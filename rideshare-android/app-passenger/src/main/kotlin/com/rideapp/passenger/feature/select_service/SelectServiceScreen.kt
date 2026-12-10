package com.rideapp.passenger.feature.select_service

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.domain.model.PaymentMethod
import com.rideapp.core.domain.model.VehicleType
import com.rideapp.core.ui.components.RideAppMap
import com.rideapp.core.ui.components.RoutePolyline
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.ErrorColor
import com.rideapp.core.ui.theme.MotoBlue
import com.rideapp.core.ui.theme.MotoBlueSoft
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TaxiAmberDark
import com.rideapp.core.ui.theme.TaxiAmberSoft
import com.rideapp.core.ui.theme.TextSecondary

@Composable
fun SelectServiceScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSearchingDriver: (tripId: String) -> Unit,
    viewModel: SelectServiceViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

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
        position = CameraPosition.fromLatLngZoom(pickupLatLng, 13f)
    }

    LaunchedEffect(uiState.routePoints) {
        if (uiState.routePoints.isNotEmpty()) {
            val midLat = (viewModel.pickupLat + viewModel.destLat) / 2
            val midLng = (viewModel.pickupLng + viewModel.destLng) / 2
            cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(midLat, midLng), 13f)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // ── Mapa con ruta ─────────────────────────────────────────────────────
        RideAppMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        ) {
            RoutePolyline(points = uiState.routePoints)
            Marker(state = MarkerState(position = pickupLatLng), title = "Inicio")
            Marker(
                state = MarkerState(position = destLatLng),
                title = "Destino",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)
            )
        }

        // ── Cabecera flotante: botón volver circular + píldora de ruta ────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = onNavigateBack,
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, BorderSubtle),
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = OnBackgroundLight,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, BorderSubtle),
                shadowElevation = 4.dp,
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = viewModel.pickupAddress.ifBlank { "Tu ubicación" },
                        style = MaterialTheme.typography.labelSmall,
                        color = Primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = viewModel.destName.ifBlank { "Destino en Loja" },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = OnBackgroundLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // ── Bottom Sheet "Elige un viaje" (estilo captura 3) ──────────────────
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = Color.White,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(BorderSubtle, RoundedCornerShape(2.dp))
                        .align(Alignment.CenterHorizontally)
                )

                Text(
                    text = "Elige un viaje",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = OnBackgroundLight,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                HorizontalDivider(color = BorderSubtle)

                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Primary)
                    }
                } else if (uiState.error != null) {
                    Text(
                        text = uiState.error!!,
                        color = ErrorColor,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    // Opción Taxi
                    uiState.taxiFare?.let { taxiFare ->
                        RideOptionRow(
                            title = "RideApp Taxi",
                            capacity = 4,
                            etaText = "5 min · Cómodo",
                            badge = "Más popular",
                            fare = taxiFare,
                            icon = Icons.Default.DirectionsCar,
                            iconTint = TaxiAmberDark,
                            iconBg = TaxiAmberSoft,
                            selected = uiState.selectedVehicleType == VehicleType.TAXI,
                            onClick = { viewModel.onServiceSelected(VehicleType.TAXI) },
                        )
                    }

                    // Opción Moto
                    uiState.motoFare?.let { motoFare ->
                        RideOptionRow(
                            title = "RideApp Moto",
                            capacity = 1,
                            etaText = "3 min · Más rápido",
                            badge = "Más económico",
                            fare = motoFare,
                            icon = Icons.Default.TwoWheeler,
                            iconTint = MotoBlue,
                            iconBg = MotoBlueSoft,
                            selected = uiState.selectedVehicleType == VehicleType.MOTO,
                            onClick = { viewModel.onServiceSelected(VehicleType.MOTO) },
                        )
                    }

                    HorizontalDivider(color = BorderSubtle)

                    // Selector de método de pago (Efectivo / Saldo)
                    val isCash = uiState.selectedPaymentMethod == PaymentMethod.CASH
                    val selectedFare = when (uiState.selectedVehicleType) {
                        VehicleType.TAXI -> uiState.taxiFare
                        VehicleType.MOTO -> uiState.motoFare
                        null -> null
                    }
                    val balanceInvalid = !isCash && selectedFare != null && uiState.walletBalance < selectedFare

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val next = if (isCash) PaymentMethod.BALANCE else PaymentMethod.CASH
                                viewModel.onPaymentMethodSelected(next)
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PrimaryContainer,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isCash) Icons.Default.Payments else Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = Primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (isCash) "Efectivo" else "RideApp Saldo (\$%.2f)".format(uiState.walletBalance),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = OnBackgroundLight,
                                )
                                Text(
                                    text = if (balanceInvalid) "Saldo insuficiente — toca para cambiar a Efectivo"
                                    else "Toca para cambiar entre Efectivo y Saldo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (balanceInvalid) ErrorColor else TextSecondary,
                                )
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary)
                    }

                    val canConfirm = uiState.selectedVehicleType != null && !balanceInvalid && !uiState.isCreatingTrip
                    val buttonLabel = when (uiState.selectedVehicleType) {
                        VehicleType.TAXI -> "Elegir viaje Taxi"
                        VehicleType.MOTO -> "Elegir viaje Moto"
                        null -> "Selecciona un viaje"
                    }

                    Button(
                        onClick = { viewModel.onConfirm() },
                        enabled = canConfirm,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                    ) {
                        if (uiState.isCreatingTrip) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            Text(
                                text = buttonLabel,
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

@Composable
private fun RideOptionRow(
    title: String,
    capacity: Int,
    etaText: String,
    badge: String,
    fare: Double,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) PrimaryContainer.copy(alpha = 0.35f) else Color.White,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) Primary else BorderSubtle,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconBg,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(28.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = OnBackgroundLight,
                    )
                    Icon(Icons.Default.Person, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                    Text(text = "$capacity", fontSize = 12.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                }
                Text(text = etaText, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = PrimaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = Primary, modifier = Modifier.size(12.dp))
                        Text(badge, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Primary)
                    }
                }
            }

            Text(
                text = "\$%.2f".format(fare),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = OnBackgroundLight,
            )
        }
    }
}
