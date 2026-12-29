package com.rideapp.driver.feature.earnings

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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import com.rideapp.core.domain.model.WalletTransaction
import com.rideapp.core.domain.model.WithdrawalRequest
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.ErrorColor
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.ui.res.painterResource
import com.rideapp.core.R as CoreR
import com.rideapp.driver.R
import com.rideapp.driver.ui.DriverBottomBar
import com.rideapp.driver.ui.DriverTab

private val SoftSurface = Color(0xFFF5F8F6)
private val JagooYellow = Color(0xFFF2B705)
private val JagooYellowSoft = Color(0xFFE9F5EE)
private val JagooOnYellow = Color(0xFF13261B)

@Composable
fun EarningsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToWithdraw: () -> Unit = {},
    onSelectTab: (DriverTab) -> Unit = {},
    viewModel: EarningsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedSection by remember { mutableStateOf(0) } // 0 = Movimientos, 1 = Retiros
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.load()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding(),
    ) {
        // Cabecera limpia
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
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
                            painter = painterResource(id = CoreR.drawable.ic_drv_volver),
                            contentDescription = "Volver",
                            tint = Color.Unspecified,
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
                        text = "Billetera y retiros Tena Se Mueve",
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
            }

            IconButton(onClick = { viewModel.load() }) {
                Icon(painter = painterResource(id = CoreR.drawable.ic_drv_actualizar), contentDescription = "Actualizar", tint = Color.Unspecified)
            }
        }

        if (uiState.isLoading && uiState.transactions.isEmpty() && uiState.withdrawals.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Primary)
            }
            DriverBottomBar(
                selectedTab = DriverTab.EARNINGS,
                onSelectTab = onSelectTab,
            )
            return
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Notificaciones de pago o rechazo de retiro
            items(uiState.notifications, key = { it.id }) { notif ->
                val isPaid = notif.type == "withdrawal_paid"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isPaid) PrimaryContainer else Color(0xFFFEE2E2),
                    border = BorderStroke(
                        1.dp,
                        if (isPaid) Primary.copy(alpha = 0.3f) else ErrorColor.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (isPaid) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (isPaid) Primary else ErrorColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = notif.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPaid) Primary else ErrorColor,
                            )
                            Text(
                                text = notif.body,
                                fontSize = 12.sp,
                                color = OnBackgroundLight,
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dismissNotification(notif.id) },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Hero Balance Card + saldo en retiro pendiente + botón Retirar
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = Primary,
                    shadowElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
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

                        if (uiState.commissionOwed > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x2EF2B705),
                                border = BorderStroke(1.dp, Color(0x66F2B705)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Aporte pendiente (efectivo)",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFFFE57F),
                                        )
                                        Text(
                                            text = "-\$%.2f".format(uiState.commissionOwed),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFF2B705),
                                        )
                                    }
                                    Text(
                                        text = "Conciliación automática según disposición municipal.",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.8f),
                                    )
                                }
                            }
                        }

                        if (uiState.pendingWithdrawalAmount > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "En retiro pendiente",
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.9f),
                                    )
                                    Text(
                                        text = "\$%.2f".format(uiState.pendingWithdrawalAmount),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF2B705),
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onNavigateToWithdraw,
                            enabled = !uiState.hasPendingWithdrawal && uiState.balance >= uiState.minWithdrawal,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JagooYellow,
                                contentColor = JagooOnYellow,
                                disabledContainerColor = Color.White.copy(alpha = 0.25f),
                                disabledContentColor = Color.White.copy(alpha = 0.85f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp),
                        ) {
                            Icon(painter = painterResource(id = CoreR.drawable.ic_drv_retirar), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    uiState.hasPendingWithdrawal -> "Retiro pendiente en revisión"
                                    uiState.balance < uiState.minWithdrawal -> "Retirar (mín. \$%.2f)".format(uiState.minWithdrawal)
                                    else -> "Retirar"
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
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

            // Resumen transparente: Ganancia total acumulada + Comisión pendiente (15%)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = SoftSurface,
                        border = BorderStroke(1.dp, BorderSubtle),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Total ganado (efectivo + app)",
                                fontSize = 11.sp,
                                color = TextSecondary,
                            )
                            Text(
                                text = "\$%.2f".format(uiState.lifetimeEarned),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = OnBackgroundLight,
                            )
                        }
                    }

                    val owesCommission = uiState.commissionOwed > 0.0
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = if (owesCommission) Color(0xFFFFF7ED) else PrimaryContainer,
                        border = BorderStroke(
                            1.dp,
                            if (owesCommission) Color(0xFFFDBA74) else Primary.copy(alpha = 0.25f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Aporte de plataforma",
                                fontSize = 11.sp,
                                color = if (owesCommission) Color(0xFF9A3412) else Primary,
                            )
                            Text(
                                text = if (owesCommission) "\$%.2f".format(uiState.commissionOwed) else "\$0.00 · Al día",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (owesCommission) Color(0xFFC2410C) else Primary,
                            )
                        }
                    }
                }
            }

            // Tabs: Movimientos | Retiros
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftSurface,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        val pendingCount = uiState.withdrawals.count { it.status == "pending" }
                        DriverSectionPill(
                            label = "Historial",
                            selected = selectedSection == 0,
                            onClick = { selectedSection = 0 },
                            modifier = Modifier.weight(1f),
                        )
                        DriverSectionPill(
                            label = if (pendingCount > 0) "Retiros ($pendingCount)" else "Retiros",
                            selected = selectedSection == 1,
                            onClick = { selectedSection = 1 },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (selectedSection == 0) {
                if (uiState.transactions.isEmpty()) {
                    item {
                        EmptyDriverCard(
                            title = "Aún no tienes movimientos",
                            subtitle = "Tus ganancias por viaje y retiros aparecerán aquí.",
                        )
                    }
                } else {
                    items(uiState.transactions, key = { it.id }) { tx ->
                        EarningTransactionItem(tx)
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
                }
            } else {
                if (uiState.withdrawals.isEmpty()) {
                    item {
                        EmptyDriverCard(
                            title = "No tienes solicitudes de retiro",
                            subtitle = "Cuando solicites un retiro a tu cuenta bancaria aparecerá aquí con su estado.",
                        )
                    }
                } else {
                    items(uiState.withdrawals, key = { it.id }) { wr ->
                        WithdrawalHistoryItem(
                            withdrawal = wr,
                            onViewReceipt = { path -> viewModel.openReceipt(path) },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }

        DriverBottomBar(
            selectedTab = DriverTab.EARNINGS,
            onSelectTab = onSelectTab,
        )
    }

    // Modal visor de comprobante de pago del admin
    uiState.receiptViewerUrl?.let { url ->
        AlertDialog(
            onDismissRequest = { viewModel.closeReceipt() },
            containerColor = Color.White,
            title = { Text("Comprobante de transferencia", fontWeight = FontWeight.Bold, color = OnBackgroundLight) },
            text = {
                AsyncImage(
                    model = url,
                    contentDescription = "Comprobante de pago",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.closeReceipt() }) {
                    Text("Cerrar", color = Primary, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun DriverSectionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color.White else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Primary else TextSecondary,
            )
        }
    }
}

@Composable
private fun EmptyDriverCard(title: String, subtitle: String) {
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
                    Icon(painter = painterResource(id = CoreR.drawable.ic_drv_ganancias), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(26.dp))
                }
            }
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = OnBackgroundLight)
            Text(subtitle, fontSize = 13.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun WithdrawalHistoryItem(
    withdrawal: WithdrawalRequest,
    onViewReceipt: (String) -> Unit,
) {
    val (statusLabel, bgColor, fgColor) = when (withdrawal.status) {
        "paid" -> Triple("Pagado", PrimaryContainer, Primary)
        "rejected" -> Triple("Rechazado", Color(0xFFFEE2E2), ErrorColor)
        else -> Triple("Pendiente", JagooYellowSoft, JagooOnYellow)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SoftSurface,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "\$%.2f · %s".format(withdrawal.amount, withdrawal.bank),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnBackgroundLight,
                )
                Surface(shape = RoundedCornerShape(8.dp), color = bgColor) {
                    Text(
                        text = statusLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = fgColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = "Cuenta ${withdrawal.accountType} · ${withdrawal.accountNumber} · CI ${withdrawal.holderIdNumber}",
                fontSize = 12.sp,
                color = TextSecondary,
            )
            Text(
                text = formatDriverDate(withdrawal.createdAt),
                fontSize = 12.sp,
                color = TextSecondary,
            )
            if (withdrawal.status == "rejected" && !withdrawal.rejectReason.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFEE2E2),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Motivo: ${withdrawal.rejectReason} (saldo devuelto)",
                        fontSize = 12.sp,
                        color = ErrorColor,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            if (withdrawal.status == "paid" && !withdrawal.receiptUrl.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { onViewReceipt(withdrawal.receiptUrl!!) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Primary.copy(alpha = 0.4f)),
                ) {
                    Icon(painter = painterResource(id = CoreR.drawable.ic_drv_viajes), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ver comprobante de pago", color = Primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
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
    val isCredit = tx.type in listOf("trip_earning", "top_up", "withdrawal_reversal", "credit", "refund", "adjustment")
    val tint = if (isCredit) Primary else ErrorColor
    val prefix = if (isCredit) "+" else "-"

    val label = when (tx.type) {
        "trip_earning" -> "Ganancia de viaje"
        "withdrawal" -> "Retiro solicitado"
        "withdrawal_reversal" -> "Reverso de retiro"
        "commission" -> "Comisión"
        "adjustment" -> "Ajuste"
        "top_up" -> "Recarga"
        else -> tx.type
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
                    color = if (isCredit) PrimaryContainer else Color(0xFFFEE2E2),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = if (isCredit) CoreR.drawable.ic_drv_ingreso else CoreR.drawable.ic_drv_cobro),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = tx.description ?: label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnBackgroundLight,
                    )
                    Text(
                        text = "${formatDriverDate(tx.createdAt)} · Saldo: \$%.2f".format(tx.balanceAfter),
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
            }
            Text(
                text = "$prefix\$%.2f".format(tx.amount),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = tint,
            )
        }
    }
}

private fun formatDriverDate(raw: String): String {
    return try {
        val sdf = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("es", "EC"))
        val parsed = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(raw.take(19))
        if (parsed != null) sdf.format(parsed) else raw.take(16)
    } catch (_: Exception) {
        raw.take(16)
    }
}
