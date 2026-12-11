package com.rideapp.driver.feature.earnings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.core.domain.model.WalletTransaction
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Locale

private val SoftSurface = Color(0xFFF6F8F7)
private val JagooYellow = Color(0xFFFFD600)
private val JagooYellowSoft = Color(0xFFFFF8D6)
private val JagooOnYellow = Color(0xFF141C18)

@Composable
fun EarningsScreen(
    onNavigateBack: () -> Unit,
    viewModel: EarningsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Cabecera limpia con botón atrás redondeado
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                onClick = onNavigateBack,
                shape = RoundedCornerShape(14.dp),
                color = SoftSurface,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = OnBackgroundLight,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column {
                Text(
                    text = "Mis ganancias",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnBackgroundLight,
                )
                Text(
                    text = "Resumen financiero Jagoo Ride",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
            }
        }

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Primary)
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero Balance Card en Verde Jagoo + badge Amarillo
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = Primary,
                    shadowElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Saldo disponible",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = JagooYellow,
                            ) {
                                Text(
                                    text = "Conductor",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = JagooOnYellow,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(
                            text = "\$%.2f".format(uiState.balance),
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Text(
                            text = "Ingresos acumulados por tus viajes completados",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                    }
                }
            }

            // 3 KPI cards limpias (Hoy, Semana, Mes)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EarningsKpiTile("Hoy", uiState.earningsToday, highlight = true, modifier = Modifier.weight(1f))
                    EarningsKpiTile("Semana", uiState.earningsWeek, highlight = false, modifier = Modifier.weight(1f))
                    EarningsKpiTile("Mes", uiState.earningsMonth, highlight = false, modifier = Modifier.weight(1f))
                }
            }

            // Título movimientos
            item {
                Text(
                    text = "Movimientos recientes",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnBackgroundLight,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (uiState.transactions.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SoftSurface,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = JagooYellowSoft,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = Primary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Aún no tienes ganancias registradas",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OnBackgroundLight,
                            )
                            Text(
                                text = "Cuando completes viajes aparecerán aquí automáticamente.",
                                fontSize = 13.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            } else {
                items(uiState.transactions) { tx ->
                    EarningTransactionItem(tx)
                }
            }

            if (uiState.hasMore) {
                item {
                    if (uiState.isLoadingMore) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Primary)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { viewModel.loadMore() },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Ver más movimientos", color = Primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun EarningsKpiTile(
    label: String,
    amount: Double,
    highlight: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) JagooYellowSoft else SoftSurface,
        border = BorderStroke(1.dp, if (highlight) JagooYellow.copy(alpha = 0.6f) else BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary,
            )
            Text(
                text = "\$%.2f".format(amount),
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Primary,
            )
        }
    }
}

@Composable
private fun EarningTransactionItem(tx: WalletTransaction) {
    val dateFormatted = try {
        val sdf = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("es", "EC"))
        val parsed = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            .parse(tx.createdAt.take(19))
        if (parsed != null) sdf.format(parsed) else tx.createdAt.take(16)
    } catch (_: Exception) {
        tx.createdAt.take(16)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SoftSurface,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = PrimaryContainer,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = tx.description ?: "Ganancia de viaje",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnBackgroundLight,
                    )
                    Text(
                        text = dateFormatted,
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
            }
            Text(
                text = "+\$%.2f".format(tx.amount),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Primary,
            )
        }
    }
}
