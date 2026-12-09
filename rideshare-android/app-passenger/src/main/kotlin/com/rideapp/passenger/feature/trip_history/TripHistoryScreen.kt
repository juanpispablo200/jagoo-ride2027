package com.rideapp.passenger.feature.trip_history

import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.model.TripStatus
import com.rideapp.core.domain.model.VehicleType
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripHistoryScreen(
    onNavigateBack: () -> Unit,
    onRepeatTrip: (destinationAddress: String) -> Unit,
    viewModel: TripHistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Historial de viajes") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { padding ->
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        if (uiState.trips.isEmpty() && !uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No hay viajes en tu historial.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            items(uiState.trips) { trip ->
                TripHistoryItem(
                    trip = trip,
                    onRepeatTrip = { onRepeatTrip(trip.destinationAddress) },
                )
            }

            if (uiState.hasMore) {
                item {
                    if (uiState.isLoadingMore) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    } else {
                        OutlinedButton(
                            onClick = { viewModel.loadMore() },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Ver más") }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun TripHistoryItem(
    trip: Trip,
    onRepeatTrip: () -> Unit,
) {
    val (badgeColor, statusText) = when (trip.status) {
        TripStatus.COMPLETED -> Pair(Color(0xFF16A34A), "Completado")
        TripStatus.CANCELLED -> Pair(Color(0xFFDC2626), "Cancelado")
        TripStatus.IN_PROGRESS -> Pair(Color(0xFF1A56DB), "En curso")
        TripStatus.ACCEPTED, TripStatus.DRIVER_ARRIVED -> Pair(Color(0xFFF97316), "En proceso")
        else -> Pair(Color(0xFF6B7280), "Solicitado")
    }

    val vehicleLabel = if (trip.vehicleType == VehicleType.TAXI) "Taxi" else "Moto"
    val fareText = trip.calculatedFare?.let { "\$%.2f".format(it) } ?: "—"

    val dateFormatted = try {
        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("es", "EC"))
        val parsed = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            .parse((trip.requestedAt ?: "").take(19))
        if (parsed != null) sdf.format(parsed) else trip.requestedAt?.take(16) ?: ""
    } catch (e: Exception) {
        trip.requestedAt?.take(16) ?: ""
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Status badge
                Surface(
                    color = badgeColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = statusText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
                // Vehicle badge
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = vehicleLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Origin → Destination
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = trip.originAddress.ifBlank { "Origen" },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(
                    text = trip.destinationAddress.ifBlank { "Destino" },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = dateFormatted,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = fareText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Repetir viaje solo en viajes completados
            if (trip.status == TripStatus.COMPLETED && trip.destinationAddress.isNotBlank()) {
                OutlinedButton(
                    onClick = onRepeatTrip,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Repetir viaje")
                }
            }
        }
    }
}
