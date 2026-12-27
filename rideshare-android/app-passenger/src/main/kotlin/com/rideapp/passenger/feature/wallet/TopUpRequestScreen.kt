package com.rideapp.passenger.feature.wallet

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth

private val PRESET_AMOUNTS = listOf("5", "10", "20")
private val PAYMENT_METHODS = listOf("Transferencia bancaria", "Depósito en efectivo")

@Composable
fun TopUpRequestScreen(
    onNavigateBack: () -> Unit,
    viewModel: TopUpRequestViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val horizontalMargin = rememberHorizontalMargin()
    var customMode by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) viewModel.setReceiptUri(uri)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = PassengerDarkColors.TextPrimary,
        unfocusedTextColor = PassengerDarkColors.TextPrimary,
        focusedBorderColor = PassengerDarkColors.BrandGreen,
        unfocusedBorderColor = PassengerDarkColors.Border,
        focusedLabelColor = PassengerDarkColors.BrandGreen,
        unfocusedLabelColor = PassengerDarkColors.TextMuted,
        cursorColor = PassengerDarkColors.BrandGreen,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PassengerDarkColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .responsiveMaxWidth()
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalMargin, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Cabecera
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
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = PassengerDarkColors.TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column {
                    Text(
                        text = "Recargar billetera",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PassengerDarkColors.TextPrimary,
                    )
                    Text(
                        text = "Máximo \$%.2f por solicitud".format(uiState.maxRecharge),
                        fontSize = 12.sp,
                        color = PassengerDarkColors.TextMuted,
                    )
                }
            }

            if (uiState.isSubmitted) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PassengerDarkColors.Card,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = PassengerDarkColors.BrandGreen,
                            modifier = Modifier.size(64.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PassengerDarkColors.CashBadgeBg,
                        ) {
                            Text(
                                text = "Estado: Pendiente",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PassengerDarkColors.OnBrandYellow,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                        Text(
                            text = "¡Solicitud enviada!",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PassengerDarkColors.TextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Tu comprobante quedó registrado. Apenas el administrador lo apruebe, se acreditará el saldo y recibirás una notificación.",
                            fontSize = 14.sp,
                            color = PassengerDarkColors.TextMuted,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onNavigateBack,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PassengerDarkColors.BrandGreen,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp),
                        ) {
                            Text("Volver a mi billetera", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // 1) Elegir monto ($5, $10, $20, Otro)
                Text(
                    text = "1. Elige el monto a recargar",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = PassengerDarkColors.TextPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PRESET_AMOUNTS.forEach { preset ->
                        val selected = !customMode && uiState.amountText == preset
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) PassengerDarkColors.BrandYellow else PassengerDarkColors.Card,
                            border = BorderStroke(
                                1.dp,
                                if (selected) PassengerDarkColors.BrandYellow else PassengerDarkColors.Border,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    customMode = false
                                    viewModel.setAmount(preset)
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "\$$preset",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PassengerDarkColors.TextPrimary,
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (customMode) PassengerDarkColors.BrandYellow else PassengerDarkColors.Card,
                        border = BorderStroke(
                            1.dp,
                            if (customMode) PassengerDarkColors.BrandYellow else PassengerDarkColors.Border,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                customMode = true
                                viewModel.setAmount("")
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Otro",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PassengerDarkColors.TextPrimary,
                            )
                        }
                    }
                }

                if (customMode) {
                    OutlinedTextField(
                        value = uiState.amountText,
                        onValueChange = { viewModel.setAmount(it) },
                        label = { Text("Monto personalizado (USD)") },
                        prefix = { Text("\$") },
                        singleLine = true,
                        isError = uiState.amountError != null,
                        supportingText = uiState.amountError?.let { err -> { Text(err) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // 2) Método de pago
                Text(
                    text = "2. Método de pago",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = PassengerDarkColors.TextPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PAYMENT_METHODS.forEach { method ->
                        val selected = uiState.method == method
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) PassengerDarkColors.EmeraldTint else PassengerDarkColors.Card,
                            border = BorderStroke(
                                1.dp,
                                if (selected) PassengerDarkColors.BrandGreen else PassengerDarkColors.Border,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.setMethod(method) },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                                Text(
                                    text = if (method.startsWith("Trans")) "Transferencia" else "Depósito",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) PassengerDarkColors.BrandGreen else PassengerDarkColors.TextPrimary,
                                )
                            }
                        }
                    }
                }

                // 3) Cuentas de Jagoo Ride configuradas desde Admin
                Text(
                    text = "3. Cuenta Tena Se Mueve para transferir/depositar",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = PassengerDarkColors.TextPrimary,
                )
                if (uiState.isLoadingSettings) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = PassengerDarkColors.BrandGreen)
                } else {
                    uiState.bankAccounts.forEach { acc ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PassengerDarkColors.EmeraldTint,
                            border = BorderStroke(1.dp, PassengerDarkColors.BrandGreen.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalance,
                                        contentDescription = null,
                                        tint = PassengerDarkColors.BrandGreen,
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${acc.bank} · ${acc.accountType}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PassengerDarkColors.BrandGreen,
                                        )
                                        Text(
                                            text = "Nro: ${acc.accountNumber}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PassengerDarkColors.TextPrimary,
                                        )
                                        Text(
                                            text = "Titular: ${acc.holderName}" +
                                                if (acc.holderId.isNotBlank()) " · RUC/CI: ${acc.holderId}" else "",
                                            fontSize = 12.sp,
                                            color = PassengerDarkColors.TextMuted,
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Cuenta Tena Se Mueve", acc.accountNumber))
                                        Toast.makeText(context, "Número de cuenta copiado", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, PassengerDarkColors.BrandGreen.copy(alpha = 0.4f)),
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copiar", tint = PassengerDarkColors.BrandGreen, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // 4) Referencia y foto del comprobante
                Text(
                    text = "4. Número de referencia y comprobante",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = PassengerDarkColors.TextPrimary,
                )
                OutlinedTextField(
                    value = uiState.reference,
                    onValueChange = { viewModel.setReference(it) },
                    label = { Text("Número de referencia / comprobante") },
                    placeholder = { Text("Ej. 00482910") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Surface(
                    onClick = { imagePicker.launch("image/*") },
                    shape = RoundedCornerShape(16.dp),
                    color = PassengerDarkColors.Card,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (uiState.receiptUri != null) {
                            AsyncImage(
                                model = uiState.receiptUri,
                                contentDescription = "Comprobante",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Text(
                                text = "Toca para cambiar la foto del comprobante",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PassengerDarkColors.BrandGreen,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                tint = PassengerDarkColors.BrandGreen,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = "Subir foto del comprobante",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PassengerDarkColors.TextPrimary,
                            )
                            Text(
                                text = "Formatos JPG o PNG desde tu galería",
                                fontSize = 12.sp,
                                color = PassengerDarkColors.TextMuted,
                            )
                        }
                    }
                }

                uiState.error?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PassengerDarkColors.ErrorBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = err,
                            color = PassengerDarkColors.ErrorText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Button(
                    onClick = {
                        val uri = uiState.receiptUri
                        val bytes = uri?.let {
                            context.contentResolver.openInputStream(it)?.use { stream -> stream.readBytes() }
                        }
                        val mime = uri?.let { context.contentResolver.getType(it) }
                        val ext = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) } ?: "jpg"
                        viewModel.submitRequest(bytes, ext)
                    },
                    enabled = !uiState.isLoading && uiState.amountError == null,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PassengerDarkColors.BrandYellow,
                        contentColor = PassengerDarkColors.OnBrandYellow,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 54.dp),
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = PassengerDarkColors.OnBrandYellow,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text("Enviar solicitud de recarga", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
