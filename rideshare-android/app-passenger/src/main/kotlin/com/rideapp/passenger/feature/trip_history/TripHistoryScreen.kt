package com.rideapp.passenger.feature.trip_history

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.model.TripStatus
import com.rideapp.core.domain.model.VehicleType
import com.rideapp.passenger.ui.FloatingBottomBarClearance
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun TripHistoryScreen(
    onNavigateBack: () -> Unit,
    onRepeatTrip: (destinationAddress: String) -> Unit,
    onSelectTab: (PassengerTab) -> Unit = {},
    viewModel: TripHistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var filterVehicle by rememberSaveable { mutableStateOf("all") }
    val horizontalMargin = rememberHorizontalMargin()

    val filteredTrips = when (filterVehicle) {
        "taxi" -> uiState.trips.filter { it.vehicleType == VehicleType.TAXI }
        "moto" -> uiState.trips.filter { it.vehicleType == VehicleType.MOTO }
        else -> uiState.trips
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
            contentPadding = PaddingValues(
                start = horizontalMargin,
                end = horizontalMargin,
                top = 20.dp,
                bottom = FloatingBottomBarClearance + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "activity_header") {
                Column(modifier = Modifier.responsiveMaxWidth()) {
                    Text(
                        text = "Actividad",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DarkFilterPill("Todos", filterVehicle == "all") { filterVehicle = "all" }
                        DarkFilterPill("Taxi", filterVehicle == "taxi") { filterVehicle = "taxi" }
                        DarkFilterPill("Moto", filterVehicle == "moto") { filterVehicle = "moto" }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }

            if (uiState.isLoading) {
                item(key = "activity_loading") {
                    Box(
                        modifier = Modifier
                            .responsiveMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            } else if (filteredTrips.isEmpty()) {
                item(key = "activity_empty") {
                    Column(
                        modifier = Modifier
                            .responsiveMaxWidth()
                            .padding(vertical = 64.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Aún no tienes viajes aquí",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Cuando pidas un Taxi o una Moto aparecerá tu historial con opción de reagendar.",
                            fontSize = 14.sp,
                            color = PassengerDarkColors.TextMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                items(
                    items = filteredTrips,
                    key = { it.id },
                ) { trip ->
                    Box(modifier = Modifier.responsiveMaxWidth()) {
                        DarkActivityItem(
                            trip = trip,
                            onRepeatTrip = { onRepeatTrip(trip.destinationAddress) },
                        )
                    }
                }

                if (uiState.hasMore) {
                    item(key = "activity_load_more") {
                        Box(modifier = Modifier.responsiveMaxWidth()) {
                            if (uiState.isLoadingMore) {
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { viewModel.loadMore() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                                ) {
                                    Text("Ver más viajes", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        RideAppBottomBar(
            selectedTab = PassengerTab.ACTIVITY,
            onSelectTab = onSelectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun DarkFilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (selected) Color.White else PassengerDarkColors.Card,
        border = BorderStroke(1.dp, if (selected) Color.White else PassengerDarkColors.Border),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) PassengerDarkColors.Background else Color.White,
            )
        }
    }
}

@Composable
private fun DarkActivityItem(trip: Trip, onRepeatTrip: () -> Unit) {
    val isTaxi = trip.vehicleType == VehicleType.TAXI
    val vehicleLabel = if (isTaxi) "Taxi" else "Moto"
    val fareText = trip.calculatedFare?.let { "\$%.2f".format(it) } ?: "—"

    val parsedDate = parseDate(trip.requestedAt)
    val monthText = parsedDate.first
    val dayText = parsedDate.second
    val timeText = parsedDate.third

    val statusText = when (trip.status) {
        TripStatus.COMPLETED -> null
        TripStatus.CANCELLED -> "Cancelado"
        TripStatus.IN_PROGRESS -> "En curso"
        TripStatus.ACCEPTED, TripStatus.DRIVER_ARRIVED -> "En proceso"
        else -> "Solicitado"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = PassengerDarkColors.Card,
            border = BorderStroke(1.dp, PassengerDarkColors.Border),
            modifier = Modifier.defaultMinSize(minWidth = 52.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(monthText, fontSize = 11.sp, color = PassengerDarkColors.TextMuted)
                Text(dayText, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = PassengerDarkColors.Card,
            border = BorderStroke(1.dp, PassengerDarkColors.Border),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PassengerDarkColors.CardAlt,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isTaxi) Icons.Default.DirectionsCar else Icons.Default.TwoWheeler,
                                contentDescription = vehicleLabel,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (timeText.isNotBlank()) "$vehicleLabel · $timeText" else vehicleLabel,
                            fontSize = 12.sp,
                            color = PassengerDarkColors.TextMuted,
                        )
                        Text(
                            text = trip.destinationAddress.ifBlank { trip.originAddress.ifBlank { "Viaje en Loja" } },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = fareText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PassengerDarkColors.TextMuted,
                            )
                            if (statusText != null) {
                                Text(
                                    text = "· $statusText",
                                    fontSize = 12.sp,
                                    color = if (trip.status == TripStatus.CANCELLED) PassengerDarkColors.Danger else PassengerDarkColors.EmeraldBright,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                if (trip.destinationAddress.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = PassengerDarkColors.CardAlt,
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onRepeatTrip),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reagendar", tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("Reagendar", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

private fun parseDate(iso: String?): Triple<String, String, String> {
    if (iso.isNullOrBlank()) return Triple("hoy", "—", "")
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(iso.take(19))
        if (parsed != null) {
            val es = Locale("es", "EC")
            val month = SimpleDateFormat("MMM", es).format(parsed).replace(".", "").lowercase()
            val day = SimpleDateFormat("d", es).format(parsed)
            val time = SimpleDateFormat("h:mm a", es).format(parsed)
            Triple(month, day, time)
        } else {
            Triple("—", "—", "")
        }
    } catch (_: Exception) {
        Triple("—", "—", "")
    }
}
