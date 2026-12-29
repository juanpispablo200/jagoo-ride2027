package com.rideapp.driver.feature.earnings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.ErrorColor
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TextSecondary

private val SoftSurface = Color(0xFFF5F8F6)
private val JagooYellow = Color(0xFF00783A)
private val JagooOnYellow = Color(0xFFFFFFFF)

@Composable
fun WithdrawScreen(
    onNavigateBack: () -> Unit,
    viewModel: EarningsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    var step by remember { mutableStateOf(1) } // 1 = Monto, 2 = Datos bancarios, 3 = Confirmar
    var amountText by remember { mutableStateOf("") }
    var bank by remember(uiState.savedBank.bankName) { mutableStateOf(uiState.savedBank.bankName) }
    var accountType by remember(uiState.savedBank.accountType) {
        mutableStateOf(uiState.savedBank.accountType.ifBlank { "ahorros" })
    }
    var accountNumber by remember(uiState.savedBank.accountNumber) { mutableStateOf(uiState.savedBank.accountNumber) }
    var holderId by remember(uiState.savedBank.holderIdNumber) { mutableStateOf(uiState.savedBank.holderIdNumber) }
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.resetWithdrawalSubmitted()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = OnBackgroundLight,
        unfocusedTextColor = OnBackgroundLight,
        focusedBorderColor = Primary,
        unfocusedBorderColor = BorderSubtle,
        focusedLabelColor = Primary,
        unfocusedLabelColor = TextSecondary,
        cursorColor = Primary,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Cabecera
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                onClick = {
                    if (step > 1 && !uiState.withdrawalSubmitted) step--
                    else onNavigateBack()
                },
                shape = RoundedCornerShape(14.dp),
                color = SoftSurface,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = OnBackgroundLight)
                }
            }
            Column {
                Text("Retirar ganancias", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = OnBackgroundLight)
                Text(
                    text = if (uiState.withdrawalSubmitted) "Solicitud registrada" else "Paso $step de 3",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
            }
        }

        if (uiState.withdrawalSubmitted) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SoftSurface,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Primary, modifier = Modifier.size(64.dp))
                    Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFE9F5EE)) {
                        Text(
                            text = "Estado: Pendiente",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF005A2B),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Text(
                        text = "¡Retiro solicitado!",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OnBackgroundLight,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Tu saldo fue reservado y tus datos bancarios quedaron guardados para el próximo retiro. Te notificaremos cuando la transferencia sea pagada.",
                        fontSize = 14.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = onNavigateBack,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp),
                    ) {
                        Text("Volver a mis ganancias", fontWeight = FontWeight.Bold)
                    }
                }
            }
            return
        }

        // Tarjeta informativa de saldo disponible
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PrimaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Saldo disponible para retiro", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Primary)
                Text("\$%.2f".format(uiState.balance), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Primary)
            }
        }

        when (step) {
            1 -> {
                Text("¿Cuánto deseas retirar?", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = OnBackgroundLight)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; localError = null },
                    label = { Text("Monto a retirar (USD)") },
                    prefix = { Text("\$") },
                    supportingText = {
                        Text("Mínimo \$%.2f · Disponible \$%.2f".format(uiState.minWithdrawal, uiState.balance))
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(5.0, 10.0, 20.0, uiState.balance).distinct().filter { it >= uiState.minWithdrawal && it <= uiState.balance }.take(4).forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftSurface,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    amountText = "%.2f".format(preset)
                                    localError = null
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (preset == uiState.balance) "Todo" else "\$${preset.toInt()}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Primary,
                                )
                            }
                        }
                    }
                }

                localError?.let { Text(it, color = ErrorColor, fontSize = 13.sp, fontWeight = FontWeight.Medium) }

                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull()
                        when {
                            amt == null || amt <= 0 -> localError = "Ingresa un monto válido"
                            amt < uiState.minWithdrawal -> localError = "El monto mínimo de retiro es \$%.2f".format(uiState.minWithdrawal)
                            amt > uiState.balance -> localError = "Supera tu saldo disponible"
                            uiState.hasPendingWithdrawal -> localError = "Ya tienes un retiro pendiente"
                            else -> step = 2
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = JagooYellow, contentColor = JagooOnYellow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp),
                ) {
                    Text("Continuar a datos bancarios", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }

            2 -> {
                Text("Cuenta bancaria receptora", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = OnBackgroundLight)
                Text(
                    text = "Se guardarán en tu perfil para tu próximo retiro.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                )

                OutlinedTextField(
                    value = bank,
                    onValueChange = { bank = it; localError = null },
                    label = { Text("Banco (ej. Banco Pichincha, Produbanco)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Tipo de cuenta", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = OnBackgroundLight)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("ahorros" to "Ahorros", "corriente" to "Corriente").forEach { (value, label) ->
                        val selected = accountType == value
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) PrimaryContainer else SoftSurface,
                            border = BorderStroke(1.dp, if (selected) Primary else BorderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { accountType = value },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Primary else OnBackgroundLight,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it.filter(Char::isDigit); localError = null },
                    label = { Text("Número de cuenta") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = holderId,
                    onValueChange = { holderId = it.filter(Char::isDigit).take(13); localError = null },
                    label = { Text("Cédula o RUC del titular") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                localError?.let { Text(it, color = ErrorColor, fontSize = 13.sp, fontWeight = FontWeight.Medium) }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { step = 1 },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp),
                    ) {
                        Text("Atrás", color = OnBackgroundLight, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            when {
                                bank.trim().length < 3 -> localError = "Ingresa el nombre del banco"
                                accountNumber.trim().length < 5 -> localError = "Ingresa un número de cuenta válido"
                                holderId.trim().length < 10 -> localError = "Ingresa una cédula o RUC válido"
                                else -> step = 3
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = JagooYellow, contentColor = JagooOnYellow),
                        modifier = Modifier
                            .weight(1.4f)
                            .defaultMinSize(minHeight = 52.dp),
                    ) {
                        Text("Revisar retiro", fontWeight = FontWeight.Bold)
                    }
                }
            }

            3 -> {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                Text("Confirma tu solicitud", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = OnBackgroundLight)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SoftSurface,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SummaryRow("Monto a retirar", "\$%.2f".format(amt))
                        SummaryRow("Banco", bank.trim())
                        SummaryRow("Tipo de cuenta", accountType.replaceFirstChar { it.uppercase() })
                        SummaryRow("Número de cuenta", accountNumber.trim())
                        SummaryRow("Cédula / RUC", holderId.trim())
                        SummaryRow("Saldo restante tras retiro", "\$%.2f".format((uiState.balance - amt).coerceAtLeast(0.0)))
                    }
                }

                uiState.error?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFEE2E2),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(err, color = ErrorColor, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { step = 2 },
                        enabled = !uiState.isSubmittingWithdrawal,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp),
                    ) {
                        Text("Editar", color = OnBackgroundLight, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            viewModel.requestWithdrawal(
                                amount = amt,
                                bank = bank,
                                accountType = accountType,
                                accountNumber = accountNumber,
                                holderIdNumber = holderId,
                            )
                        },
                        enabled = !uiState.isSubmittingWithdrawal,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1.4f)
                            .defaultMinSize(minHeight = 52.dp),
                    ) {
                        if (uiState.isSubmittingWithdrawal) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Confirmar retiro", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 13.sp, color = TextSecondary)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = OnBackgroundLight)
    }
}
