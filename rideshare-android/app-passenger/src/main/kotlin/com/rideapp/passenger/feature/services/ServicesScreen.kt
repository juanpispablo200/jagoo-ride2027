package com.rideapp.passenger.feature.services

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rideapp.passenger.R
import com.rideapp.passenger.ui.FloatingBottomBarClearance
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth

@Composable
fun ServicesScreen(
    onRequestTaxi: () -> Unit,
    onRequestMoto: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onSelectTab: (PassengerTab) -> Unit,
) {
    val horizontalMargin = rememberHorizontalMargin()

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "options_title") {
                Column(modifier = Modifier.responsiveMaxWidth()) {
                    Text(
                        text = "Opciones",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = PassengerDarkColors.TextPrimary,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Viaja a cualquier lugar",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PassengerDarkColors.TextPrimary,
                    )
                }
            }

            item(key = "options_primary_cards") {
                Row(
                    modifier = Modifier.responsiveMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LargeDarkServiceCard(
                        title = "Viaje (Taxi)",
                        subtitle = "Desde \$3.00",
                        drawableRes = R.drawable.ic_ride_taxi,
                        onClick = onRequestTaxi,
                        modifier = Modifier.weight(1f),
                    )
                    LargeDarkServiceCard(
                        title = "Moto",
                        subtitle = "Desde \$2.00",
                        drawableRes = R.drawable.ic_ride_moto,
                        onClick = onRequestMoto,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "options_secondary_cards") {
                Row(
                    modifier = Modifier.responsiveMaxWidth(),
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
            }

            item(key = "options_footer") {
                Column(modifier = Modifier.responsiveMaxWidth()) {
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = PassengerDarkColors.Border)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Servicio de Taxi y Moto en Loja",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = PassengerDarkColors.TextPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Conductores verificados con seguimiento GPS en tiempo real y verificación con código PIN.",
                        fontSize = 13.sp,
                        color = PassengerDarkColors.TextMuted,
                    )
                }
            }
        }

        RideAppBottomBar(
            selectedTab = PassengerTab.OPTIONS,
            onSelectTab = onSelectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun LargeDarkServiceCard(
    title: String,
    subtitle: String,
    @DrawableRes drawableRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 128.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = PassengerDarkColors.Card,
        border = BorderStroke(1.dp, PassengerDarkColors.Border),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            }
            Column {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PassengerDarkColors.TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = 12.sp, color = PassengerDarkColors.TextMuted)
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
            .defaultMinSize(minHeight = 88.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = PassengerDarkColors.Card,
        border = BorderStroke(1.dp, PassengerDarkColors.Border),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = title, tint = PassengerDarkColors.TextPrimary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = PassengerDarkColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
