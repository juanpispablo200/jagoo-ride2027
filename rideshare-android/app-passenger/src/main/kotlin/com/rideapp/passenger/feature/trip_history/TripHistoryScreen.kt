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
import androidx.compose.material3.MaterialTheme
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
import com.rideapp.core.ui.theme.BackgroundLight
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
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar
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

    val filteredTrips = when (filterVehicle) {
        "taxi" -> uiState.trips.filter { it.vehicleType == VehicleType.TAXI }
        "moto" -> uiState.trips.filter { it.vehicleType == VehicleType.MOTO }
        else -> uiState.trips
    }

    Scaffold(
        containerColor = BackgroundLight,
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
                .background(BackgroundLight)
                .padding(padding)
                .padding(horizontal = 20.dp),
        ) {
            Spacer(Modifier.height(20.dp))

            Text(
                text = "Actividad",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                ),
                color = OnBackgroundLight,
            )

            Spacer(Modifier.height(12.dp))

            // Filtros tipo pill (como Categoría / Opciones en la captura)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterPill("Todos", filterVehicle == "all") { filterVehicle = "all" }
                FilterPill("Taxi", filterVehicle == "taxi") { filterVehicle = "taxi" }
                FilterPill("Moto", filterVehicle == "moto") { filterVehicle = "moto" }
            }

            Spacer(Modifier.height(16.dp))

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Primary)
                }
                return@Scaffold
            }

            if (filteredTrips.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Aún no tienes viajes aquí",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = OnBackgroundLight,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Cuando pidas un Taxi o una Moto aparecerá tu historial con opción de reagendar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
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
                    ActivityTimelineItem(
                        trip = trip,
                        onRepeatTrip = { onRepeatTrip(trip.destinationAddress) },
                    )
                }

                if (uiState.hasMore) {
                    item {
                        if (uiState.isLoadingMore) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Primary, modifier = Modifier.size(24.dp))
                            }
                        } else {
                            OutlinedButton(
                                onClick = { viewModel.loadMore() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) { Text("Ver más viajes") }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) Primary else Color.White,
        border = BorderStroke(1.dp, if (selected) Primary else BorderSubtle),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else OnBackgroundLight,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ActivityTimelineItem(
    trip: Trip,
    onRepeatTrip: () -> Unit,
) {
    val isTaxi = trip.vehicleType == VehicleType.TAXI
    val vehicleLabel = if (isTaxi) "RideApp Taxi" else "RideApp Moto"
    val fareText = trip.calculatedFare?.let { "\$%.2f".format(it) } ?: "—"

    val parsedDate = rememberParsedDate(trip.requestedAt)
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
        // Columna de fecha izquierda (estilo captura Actividad: dic / 5)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.width(50.dp),
        ) {
            Column(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(monthText, fontSize = 11.sp, color = TextSecondary)
                Text(dayText, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = OnBackgroundLight)
            }
        }

        // Tarjeta del viaje
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, BorderSubtle),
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
                        color = if (isTaxi) TaxiAmberSoft else MotoBlueSoft,
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isTaxi) Icons.Default.DirectionsCar else Icons.Default.TwoWheeler,
                                contentDescription = vehicleLabel,
                                tint = if (isTaxi) TaxiAmberDark else MotoBlue,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (timeText.isNotBlank()) "$vehicleLabel · $timeText" else vehicleLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Text(
                            text = trip.destinationAddress.ifBlank { trip.originAddress.ifBlank { "Viaje en Loja" } },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = OnBackgroundLight,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = fareText,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = OnBackgroundLight,
                            )
                            if (statusText != null) {
                                Text(
                                    text = "· $statusText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (trip.status == TripStatus.CANCELLED) ErrorColor else Primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                // Botón pill "↻ Reagendar" (como en la captura)
                if (trip.destinationAddress.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = PrimaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onRepeatTrip),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reagendar",
                                tint = Primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Reagendar",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun rememberParsedDate(iso: String?): Triple<String, String, String> {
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
