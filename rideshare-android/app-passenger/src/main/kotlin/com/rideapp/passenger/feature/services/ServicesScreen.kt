package com.rideapp.passenger.feature.services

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar

private val DarkBg = Color(0xFF111111)
private val DarkCard = Color(0xFF1E1E1E)
private val DarkBorder = Color(0xFF2D2D2D)
private val DarkMuted = Color(0xFFA0A0A0)

@Composable
fun ServicesScreen(
    onRequestTaxi: () -> Unit,
    onRequestMoto: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onSelectTab: (PassengerTab) -> Unit,
) {
    Scaffold(
        containerColor = DarkBg,
        bottomBar = {
            RideAppBottomBar(
                selectedTab = PassengerTab.OPTIONS,
                onSelectTab = onSelectTab,
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(20.dp))

            Text(
                text = "Opciones",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = "Viaja a cualquier lugar",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )

            Spacer(Modifier.height(14.dp))

            // Fila principal: Viaje (Taxi) y Moto
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LargeDarkServiceCard(
                    title = "Viaje (Taxi)",
                    subtitle = "Desde \$3.00",
                    icon = Icons.Default.DirectionsCar,
                    onClick = onRequestTaxi,
                    modifier = Modifier.weight(1f),
                )
                LargeDarkServiceCard(
                    title = "Moto",
                    subtitle = "Desde \$2.00",
                    icon = Icons.Default.TwoWheeler,
                    onClick = onRequestMoto,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))

            // Fila secundaria de 3 tarjetas compactas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SmallDarkServiceCard(
                    title = "Reserva",
                    icon = Icons.Default.Schedule,
                    onClick = onRequestTaxi,
                    modifier = Modifier.weight(1f),
                )
                SmallDarkServiceCard(
                    title = "Billetera",
                    icon = Icons.Default.AccountBalanceWallet,
                    onClick = onNavigateToWallet,
                    modifier = Modifier.weight(1f),
                )
                SmallDarkServiceCard(
                    title = "Historial",
                    icon = Icons.Default.History,
                    onClick = onNavigateToHistory,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(24.dp))
            HorizontalDivider(color = DarkBorder)
            Spacer(Modifier.height(20.dp))

            Text(
                text = "Servicio disponible en Loja",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Conductores verificados con seguimiento GPS en tiempo real y botón SOS.",
                fontSize = 13.sp,
                color = DarkMuted,
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LargeDarkServiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(124.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = DarkCard,
        border = BorderStroke(1.dp, DarkBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Column {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(subtitle, fontSize = 12.sp, color = DarkMuted)
            }
        }
    }
}

@Composable
private fun SmallDarkServiceCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(98.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = DarkCard,
        border = BorderStroke(1.dp, DarkBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }
    }
}
