package com.rideapp.passenger.feature.trip_history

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
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.model.TripStatus
import com.rideapp.core.domain.model.VehicleType
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar
import java.text.SimpleDateFormat
import java.util.Locale

private val DarkBg = Color(0xFF111111)
private val DarkCard = Color(0xFF1A1A1A)
private val DarkCardAlt = Color(0xFF262626)
private val DarkBorder = Color(0xFF2E2E2E)
private val DarkMuted = Color(0xFFA0A0A0)

@Composable
fun TripHistoryScreen(
    onNavigateBack: () -> Unit,
    onRepeatTrip: (destinationAddress: String) -> Unit,
    onSelectTab: (PassengerTab) -> Unit = {},
    viewModel: TripHistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var filterVehicle by rememberSaveable { mutableStateOf("all") }

    val filteredTrips = when (filterVehicle) {
        "taxi" -> uiState.trips.filter { it.vehicleType == VehicleType.TAXI }
        "moto" -> uiState.trips.filter { it.vehicleType == VehicleType.MOTO }
        else -> uiState.trips
    }

    Scaffold(
        containerColor = DarkBg,
        bottomBar = {
            RideAppBottomBar(
                selectedTab = PassengerTab.ACTIVITY,
                onSelectTab = onSelectTab,
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(padding)
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(20.dp))

            Text(
                text = "Actividad",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DarkFilterPill("Todos", filterVehicle == "all") { filterVehicle = "all" }
                DarkFilterPill("Taxi", filterVehicle == "taxi") { filterVehicle = "taxi" }
                DarkFilterPill("Moto", filterVehicle == "moto") { filterVehicle = "moto" }
            }

            Spacer(Modifier.height(16.dp))

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
                return@Scaffold
            }

            if (filteredTrips.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Aún no tienes viajes aquí",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Cuando pidas un Taxi o una Moto aparecerá tu historial con opción de reagendar.",
                            fontSize = 13.sp,
                            color = DarkMuted,
                        )
                    }
                }
                return@Scaffold
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredTrips) { trip ->
                    DarkActivityItem(
                        trip = trip,
                        onRepeatTrip = { onRepeatTrip(trip.destinationAddress) },
                    )
                }

                if (uiState.hasMore) {
                    item {
                        if (uiState.isLoadingMore) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                            }
                        } else {
                            OutlinedButton(
                                onClick = { viewModel.loadMore() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, DarkBorder),
                            ) { Text("Ver más viajes", color = Color.White) }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun DarkFilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) Color.White else DarkCard,
        border = BorderStroke(1.dp, if (selected) Color.White else DarkBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color(0xFF111111) else Color.White,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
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
            color = DarkCard,
            border = BorderStroke(1.dp, DarkBorder),
            modifier = Modifier.width(50.dp),
        ) {
            Column(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(monthText, fontSize = 11.sp, color = DarkMuted)
                Text(dayText, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = DarkCard,
            border = BorderStroke(1.dp, DarkBorder),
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
                        color = DarkCardAlt,
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isTaxi) Icons.Default.DirectionsCar else Icons.Default.TwoWheeler,
                                contentDescription = vehicleLabel,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (timeText.isNotBlank()) "$vehicleLabel · $timeText" else vehicleLabel,
                            fontSize = 12.sp,
                            color = DarkMuted,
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
                            Text(text = fareText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = DarkMuted)
                            if (statusText != null) {
                                Text(
                                    text = "· $statusText",
                                    fontSize = 12.sp,
                                    color = if (trip.status == TripStatus.CANCELLED) Color(0xFFEF4444) else Color(0xFF22C55E),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                if (trip.destinationAddress.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = DarkCardAlt,
                        border = BorderStroke(1.dp, DarkBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onRepeatTrip),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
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
