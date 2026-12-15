package com.rideapp.passenger.feature.trip_history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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

private val SERVICE_FILTER_OPTIONS = listOf(
    "all" to "Todo",
    "taxi" to "Taxi",
    "moto" to "Moto",
)

private val STATUS_FILTER_OPTIONS = listOf(
    "all" to "Todos",
    "completed" to "Completados",
    "cancelled" to "Cancelados",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TripHistoryScreen(
    onNavigateBack: () -> Unit,
    onRepeatTrip: (destinationAddress: String) -> Unit,
    onRequestTrip: () -> Unit = {},
    onSelectTab: (PassengerTab) -> Unit = {},
    viewModel: TripHistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var filterVehicle by rememberSaveable { mutableStateOf("all") }
    var filterStatus by rememberSaveable { mutableStateOf("all") }

    var showServiceSheet by remember { mutableStateOf(false) }
    var showStatusSheet by remember { mutableStateOf(false) }
    var pendingVehicle by remember { mutableStateOf(filterVehicle) }
    var pendingStatus by remember { mutableStateOf(filterStatus) }

    val horizontalMargin = rememberHorizontalMargin()

    val filteredTrips = uiState.trips.filter { trip ->
        val matchesVehicle = when (filterVehicle) {
            "taxi" -> trip.vehicleType == VehicleType.TAXI
            "moto" -> trip.vehicleType == VehicleType.MOTO
            else -> true
        }
        val matchesStatus = when (filterStatus) {
            "completed" -> trip.status == TripStatus.COMPLETED
            "cancelled" -> trip.status == TripStatus.CANCELLED
            else -> true
        }
        matchesVehicle && matchesStatus
    }

    val serviceLabel = when (filterVehicle) {
        "taxi" -> "Taxi"
        "moto" -> "Moto"
        else -> "Servicio"
    }
    val statusLabel = when (filterStatus) {
        "completed" -> "Completados"
        "cancelled" -> "Cancelados"
        else -> "Estado"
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
                        color = PassengerDarkColors.TextPrimary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DropdownFilterPill(
                            label = serviceLabel,
                            active = filterVehicle != "all",
                            onClick = {
                                pendingVehicle = filterVehicle
                                showServiceSheet = true
                            },
                        )
                        DropdownFilterPill(
                            label = statusLabel,
                            active = filterStatus != "all",
                            onClick = {
                                pendingStatus = filterStatus
                                showStatusSheet = true
                            },
                        )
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
                        CircularProgressIndicator(color = PassengerDarkColors.TextPrimary)
                    }
                }
            } else if (filteredTrips.isEmpty()) {
                val hasActiveFilters = filterVehicle != "all" || filterStatus != "all"
                item(key = "activity_empty") {
                    Column(
                        modifier = Modifier
                            .responsiveMaxWidth()
                            .padding(vertical = 56.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (hasActiveFilters) "Sin viajes con estos filtros" else "Aún no tienes viajes aquí",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = PassengerDarkColors.TextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (hasActiveFilters) {
                                "Prueba cambiando el filtro de servicio o estado para ver tu historial."
                            } else {
                                "Cuando pidas tu primer Taxi o Moto en Loja aparecerá aquí con opción de reagendar."
                            },
                            fontSize = 14.sp,
                            color = PassengerDarkColors.TextMuted,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                if (hasActiveFilters) {
                                    filterVehicle = "all"
                                    filterStatus = "all"
                                } else {
                                    onRequestTrip()
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PassengerDarkColors.BrandYellow,
                                contentColor = PassengerDarkColors.OnBrandYellow,
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(
                                text = if (hasActiveFilters) "Limpiar filtros" else "Pedir un viaje",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            } else {
                item(key = "activity_section_label") {
                    Text(
                        text = "Anteriores",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = PassengerDarkColors.TextPrimary,
                        modifier = Modifier.responsiveMaxWidth(),
                    )
                }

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
                                    CircularProgressIndicator(color = PassengerDarkColors.TextPrimary, modifier = Modifier.size(24.dp))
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
                                    Text("Ver más viajes", color = PassengerDarkColors.TextPrimary)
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

    // Bottom Sheet: Servicio (Todo / Taxi / Moto)
    if (showServiceSheet) {
        FilterModalBottomSheet(
            title = "Servicio",
            options = SERVICE_FILTER_OPTIONS,
            selectedKey = pendingVehicle,
            onSelectKey = { pendingVehicle = it },
            onDismiss = { showServiceSheet = false },
            onSave = {
                filterVehicle = pendingVehicle
                showServiceSheet = false
            },
        )
    }

    // Bottom Sheet: Estado (Todos / Completados / Cancelados)
    if (showStatusSheet) {
        FilterModalBottomSheet(
            title = "Estado del viaje",
            options = STATUS_FILTER_OPTIONS,
            selectedKey = pendingStatus,
            onSelectKey = { pendingStatus = it },
            onDismiss = { showStatusSheet = false },
            onSave = {
                filterStatus = pendingStatus
                showStatusSheet = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterModalBottomSheet(
    title: String,
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelectKey: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PassengerDarkColors.Sheet,
        contentColor = PassengerDarkColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PassengerDarkColors.TextPrimary)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = PassengerDarkColors.TextPrimary)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                options.forEach { (key, label) ->
                    val selected = key == selectedKey
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (selected) Color.White else PassengerDarkColors.Card,
                        border = BorderStroke(1.dp, if (selected) Color.White else PassengerDarkColors.Border),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onSelectKey(key) },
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
            }

            Button(
                onClick = onSave,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PassengerDarkColors.BrandYellow,
                    contentColor = PassengerDarkColors.OnBrandYellow,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
            ) {
                Text("Guardar", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DropdownFilterPill(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (active) Color.White else PassengerDarkColors.Card,
        border = BorderStroke(1.dp, if (active) Color.White else PassengerDarkColors.Border),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) PassengerDarkColors.Background else Color.White,
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = if (active) PassengerDarkColors.Background else Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun DarkActivityItem(trip: Trip, onRepeatTrip: () -> Unit) {
    val isTaxi = trip.vehicleType != VehicleType.MOTO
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
                Text(dayText, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PassengerDarkColors.TextPrimary)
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
                                tint = PassengerDarkColors.TextPrimary,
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
                            color = PassengerDarkColors.TextPrimary,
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
                            Icon(Icons.Default.Refresh, contentDescription = "Reagendar", tint = PassengerDarkColors.TextPrimary, modifier = Modifier.size(16.dp))
                            Text("Reagendar", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PassengerDarkColors.TextPrimary)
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
