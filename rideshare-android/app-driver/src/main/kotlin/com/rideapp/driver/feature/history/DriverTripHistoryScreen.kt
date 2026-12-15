package com.rideapp.driver.feature.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.ErrorColor
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TextSecondary
import com.rideapp.driver.ui.DriverBottomBar
import com.rideapp.driver.ui.DriverTab

@Composable
fun DriverTripHistoryScreen(
    onNavigateToHome: () -> Unit,
    onNavigateToEarnings: () -> Unit,
    onNavigateToProfile: () -> Unit,
    viewModel: DriverTripHistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAF9)),
    ) {
        Surface(color = Color.White, shadowElevation = 1.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Text(
                    text = "Mis Viajes",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnBackgroundLight,
                )
                Text(
                    text = "Historial reciente de carreras realizadas",
                    fontSize = 13.sp,
                    color = TextSecondary,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        color = Primary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                uiState.error != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(uiState.error ?: "Error al cargar viajes", color = ErrorColor, fontSize = 14.sp)
                        Button(
                            onClick = { viewModel.loadHistory() },
                            colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        ) {
                            Text("Reintentar", color = Color.White)
                        }
                    }
                }
                uiState.trips.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Aún no tienes viajes registrados",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnBackgroundLight,
                        )
                        Text(
                            text = "Cuando completes carreras aparecerán aquí con su detalle y tarifa.",
                            fontSize = 13.sp,
                            color = TextSecondary,
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(uiState.trips, key = { it.id }) { trip ->
                            DriverTripHistoryCard(trip)
                        }
                    }
                }
            }
        }

        DriverBottomBar(
            selectedTab = DriverTab.ACTIVITY,
            onSelectTab = { tab ->
                when (tab) {
                    DriverTab.HOME -> onNavigateToHome()
                    DriverTab.EARNINGS -> onNavigateToEarnings()
                    DriverTab.ACTIVITY -> {}
                    DriverTab.PROFILE -> onNavigateToProfile()
                }
            },
        )
    }
}

@Composable
private fun DriverTripHistoryCard(trip: DriverTripItem) {
    val (statusLabel, badgeBg, badgeText) = when (trip.status) {
        "completed" -> Triple("Completado", PrimaryContainer, Primary)
        "cancelled" -> Triple("Cancelado", Color(0xFFFEE2E2), ErrorColor)
        "in_progress" -> Triple("En curso", Color(0xFFFFF8D6), Color(0xFF854D0E))
        else -> Triple("En proceso", Color(0xFFF1F5F9), TextSecondary)
    }
    val paymentLabel = if (trip.paymentMethod.equals("balance", ignoreCase = true)) "Billetera" else "Efectivo"
    val shortDate = trip.requestedAt.take(16).replace("T", " ")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Text(
                        text = statusLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "\$%.2f · $paymentLabel".format(trip.fare),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnBackgroundLight,
                )
            }

            Text(
                text = "Origen: ${trip.originAddress}",
                fontSize = 13.sp,
                color = OnBackgroundLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Destino: ${trip.destinationAddress}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = OnBackgroundLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (shortDate.isNotBlank()) {
                Text(
                    text = shortDate,
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
        }
    }
}
