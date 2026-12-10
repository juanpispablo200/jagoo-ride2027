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
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.rideapp.core.ui.theme.BackgroundLight
import com.rideapp.core.ui.theme.BorderSubtle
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

@Composable
fun ServicesScreen(
    onRequestTaxi: () -> Unit,
    onRequestMoto: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onSelectTab: (PassengerTab) -> Unit,
) {
    Scaffold(
        containerColor = BackgroundLight,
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
                .background(BackgroundLight)
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(20.dp))

            Text(
                text = "Opciones",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                ),
                color = OnBackgroundLight,
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = "Viaja a cualquier lugar",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = OnBackgroundLight,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Elige Taxi o Moto en Loja con tarifa estimada al instante.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            Spacer(Modifier.height(14.dp))

            // Tarjetas principales: Taxi y Moto (estilo captura Opciones)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ServiceTileCard(
                    title = "Taxi",
                    subtitle = "Cómodo y seguro",
                    icon = Icons.Default.DirectionsCar,
                    iconTint = TaxiAmberDark,
                    iconBg = TaxiAmberSoft,
                    onClick = onRequestTaxi,
                    modifier = Modifier.weight(1f),
                )
                ServiceTileCard(
                    title = "Moto",
                    subtitle = "Rápido y económico",
                    icon = Icons.Default.TwoWheeler,
                    iconTint = MotoBlue,
                    iconBg = MotoBlueSoft,
                    onClick = onRequestMoto,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = "Accesos de tu cuenta",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = OnBackgroundLight,
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ServiceTileCard(
                    title = "Billetera",
                    subtitle = "Saldo y recargas",
                    icon = Icons.Default.AccountBalanceWallet,
                    iconTint = Primary,
                    iconBg = PrimaryContainer,
                    onClick = onNavigateToWallet,
                    modifier = Modifier.weight(1f),
                )
                ServiceTileCard(
                    title = "Actividad",
                    subtitle = "Tus viajes pasados",
                    icon = Icons.Default.History,
                    iconTint = Primary,
                    iconBg = PrimaryContainer,
                    onClick = onNavigateToHistory,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ServiceTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(136.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderSubtle),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopEnd,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = iconBg,
                    modifier = Modifier.size(52.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = iconTint,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = OnBackgroundLight,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
    }
}
