package com.rideapp.passenger.feature.wallet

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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.rideapp.core.domain.model.RechargeRequest
import com.rideapp.core.domain.model.WalletTransaction
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.ui.res.painterResource
import com.rideapp.core.R as CoreR
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar

@Composable
fun WalletScreen(
    onNavigateBack: () -> Unit,
    onNavigateToTopUp: () -> Unit,
    onSelectTab: (PassengerTab) -> Unit = {},
    viewModel: WalletViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val horizontalMargin = rememberHorizontalMargin()
    var selectedSection by remember { mutableStateOf(0) } // 0 = Movimientos, 1 = Solicitudes
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.loadWallet()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PassengerDarkColors.Background)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .responsiveMaxWidth()
                .weight(1f),
        ) {
            // Cabecera limpia
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalMargin, vertical = 14.dp),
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
                        color = PassengerDarkColors.Card,
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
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
                            text = "Mi billetera",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PassengerDarkColors.TextPrimary,
                        )
                        Text(
                            text = "Saldo y recargas Tena Se Mueve",
                            fontSize = 12.sp,
                            color = PassengerDarkColors.TextMuted,
                        )
                    }
                }

                IconButton(onClick = { viewModel.loadWallet() }) {
                    Icon(
                        painter = painterResource(id = CoreR.drawable.ic_drv_actualizar),
                        contentDescription = "Actualizar",
                        tint = Color.Unspecified,
                    )
                }
            }

            if (uiState.isLoading && uiState.transactions.isEmpty() && uiState.recharges.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PassengerDarkColors.BrandGreen)
                }
            } else {

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = horizontalMargin, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Notificaciones de recargas aprobadas / rechazadas
                items(uiState.notifications, key = { it.id }) { notif ->
                    val isApproved = notif.type == "recharge_approved"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isApproved) PassengerDarkColors.EmeraldTint else PassengerDarkColors.ErrorBg,
                        border = BorderStroke(
                            1.dp,
                            if (isApproved) PassengerDarkColors.BrandGreen.copy(alpha = 0.35f)
                            else PassengerDarkColors.Danger.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (isApproved) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = if (isApproved) PassengerDarkColors.BrandGreen else PassengerDarkColors.ErrorText,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = notif.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isApproved) PassengerDarkColors.BrandGreen else PassengerDarkColors.ErrorText,
                                )
                                Text(
                                    text = notif.body,
                                    fontSize = 12.sp,
                                    color = PassengerDarkColors.TextPrimary,
                                )
                            }
                            IconButton(
                                onClick = { viewModel.dismissNotification(notif.id) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cerrar",
                                    tint = PassengerDarkColors.TextMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                // Tarjeta hero de saldo disponible (Verde Jagoo + botón Recargar Amarillo)
                item(key = "wallet_balance_card") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = PassengerDarkColors.BrandGreen,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth(),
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
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(id = CoreR.drawable.ic_pax_billetera),
                                            contentDescription = null,
                                            tint = PassengerDarkColors.BrandYellow,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "\$%.2f".format(uiState.balance),
                                fontSize = 38.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )

                            Button(
                                onClick = onNavigateToTopUp,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PassengerDarkColors.BrandYellow,
                                    contentColor = PassengerDarkColors.OnBrandYellow,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 50.dp),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Recargar", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                uiState.error?.let { err ->
                    item(key = "wallet_error") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PassengerDarkColors.ErrorBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(err, color = PassengerDarkColors.ErrorText, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.clearError() }) {
                                    Text("OK", color = PassengerDarkColors.ErrorText)
                                }
                            }
                        }
                    }
                }

                // Selector Movimientos | Solicitudes de recarga
                item(key = "wallet_tabs") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PassengerDarkColors.Card,
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            val pendingCount = uiState.recharges.count { it.status == "pending" }
                            SectionPill(
                                label = "Movimientos",
                                selected = selectedSection == 0,
                                onClick = { selectedSection = 0 },
                                modifier = Modifier.weight(1f),
                            )
                            SectionPill(
                                label = if (pendingCount > 0) "Solicitudes ($pendingCount)" else "Solicitudes",
                                selected = selectedSection == 1,
                                onClick = { selectedSection = 1 },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                if (selectedSection == 0) {
                    if (uiState.transactions.isEmpty()) {
                        item(key = "empty_tx") {
                            EmptyWalletCard(
                                title = "Sin movimientos todavía",
                                subtitle = "Tus recargas aprobadas y pagos de viajes aparecerán aquí.",
                            )
                        }
                    } else {
                        items(uiState.transactions, key = { it.id }) { tx ->
                            TransactionItem(tx)
                        }
                        if (uiState.hasMore) {
                            item(key = "tx_load_more") {
                                if (uiState.isLoadingMore) {
                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = PassengerDarkColors.BrandGreen)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { viewModel.loadMore() },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Ver más movimientos", color = PassengerDarkColors.BrandGreen, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (uiState.recharges.isEmpty()) {
                        item(key = "empty_recharges") {
                            EmptyWalletCard(
                                title = "No has enviado recargas aún",
                                subtitle = "Pulsa Recargar para enviar tu comprobante de transferencia o depósito.",
                            )
                        }
                    } else {
                        items(uiState.recharges, key = { it.id }) { req ->
                            RechargeRequestItem(req)
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
            }
        }

        RideAppBottomBar(
            selectedTab = PassengerTab.OPTIONS,
            onSelectTab = onSelectTab,
        )
    }
}

@Composable
private fun SectionPill(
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
                color = if (selected) PassengerDarkColors.BrandGreen else PassengerDarkColors.TextMuted,
            )
        }
    }
}

@Composable
private fun EmptyWalletCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PassengerDarkColors.Card,
        border = BorderStroke(1.dp, PassengerDarkColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PassengerDarkColors.TextPrimary)
            Text(subtitle, fontSize = 13.sp, color = PassengerDarkColors.TextMuted)
        }
    }
}

@Composable
private fun RechargeRequestItem(req: RechargeRequest) {
    val (statusLabel, bgColor, fgColor) = when (req.status) {
        "approved" -> Triple("Aprobada", PassengerDarkColors.EmeraldTint, PassengerDarkColors.BrandGreen)
        "rejected" -> Triple("Rechazada", PassengerDarkColors.ErrorBg, PassengerDarkColors.ErrorText)
        else -> Triple("Pendiente", PassengerDarkColors.CashBadgeBg, PassengerDarkColors.CashBadgeTint)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PassengerDarkColors.Card,
        border = BorderStroke(1.dp, PassengerDarkColors.Border),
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
                    text = "\$%.2f · %s".format(req.amount, req.method),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = PassengerDarkColors.TextPrimary,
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
            if (!req.reference.isNullOrBlank()) {
                Text(
                    text = "Referencia: ${req.reference}",
                    fontSize = 12.sp,
                    color = PassengerDarkColors.TextMuted,
                )
            }
            Text(
                text = formatWalletDate(req.createdAt),
                fontSize = 12.sp,
                color = PassengerDarkColors.TextMuted,
            )
            if (req.status == "rejected" && !req.rejectReason.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PassengerDarkColors.ErrorBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Motivo: ${req.rejectReason}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = PassengerDarkColors.ErrorText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionItem(tx: WalletTransaction) {
    val isCredit = tx.type in listOf("trip_earning", "top_up", "refund", "credit", "withdrawal_reversal", "adjustment")
    val amountColor = if (isCredit) PassengerDarkColors.BrandGreen else PassengerDarkColors.Danger
    val amountPrefix = if (isCredit) "+" else "-"

    val icon = when (tx.type) {
        "trip_payment" -> Icons.Default.MoneyOff
        "trip_earning", "top_up", "withdrawal_reversal" -> Icons.Default.ArrowDownward
        "refund" -> Icons.Default.Refresh
        else -> Icons.Default.ArrowUpward
    }

    val typeLabel = when (tx.type) {
        "trip_payment" -> "Viaje"
        "trip_earning" -> "Ganancia de viaje"
        "top_up" -> "Recarga"
        "withdrawal" -> "Retiro"
        "withdrawal_reversal" -> "Reverso de retiro"
        "commission" -> "Comisión"
        "adjustment" -> "Ajuste"
        "refund" -> "Reembolso"
        "cancellation_fee" -> "Penalización"
        else -> tx.type
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PassengerDarkColors.Card,
        border = BorderStroke(1.dp, PassengerDarkColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (isCredit) PassengerDarkColors.EmeraldTint else PassengerDarkColors.ErrorBg,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = amountColor, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = tx.description ?: typeLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PassengerDarkColors.TextPrimary,
                    )
                    Text(
                        text = "${formatWalletDate(tx.createdAt)} · Saldo: \$%.2f".format(tx.balanceAfter),
                        fontSize = 12.sp,
                        color = PassengerDarkColors.TextMuted,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$amountPrefix\$%.2f".format(tx.amount),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = amountColor,
            )
        }
    }
}

private fun formatWalletDate(raw: String): String {
    return try {
        val sdf = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("es", "EC"))
        val parsed = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(raw.take(19))
        if (parsed != null) sdf.format(parsed) else raw.take(16)
    } catch (_: Exception) {
        raw.take(16)
    }
}
