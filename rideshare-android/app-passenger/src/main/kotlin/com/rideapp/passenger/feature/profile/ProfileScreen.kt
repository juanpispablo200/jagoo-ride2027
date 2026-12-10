package com.rideapp.passenger.feature.profile

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.passenger.ui.FloatingBottomBarClearance
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth

@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onSignedOut: () -> Unit,
    onSelectTab: (PassengerTab) -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val horizontalMargin = rememberHorizontalMargin()

    var showReportDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showSafetyDialog by remember { mutableStateOf(false) }
    var reportDescription by remember { mutableStateOf("") }

    LaunchedEffect(uiState.signedOut) {
        if (uiState.signedOut) onSignedOut()
    }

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
                top = 18.dp,
                bottom = FloatingBottomBarClearance + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Cabecera nombre grande + avatar circular
            item(key = "profile_header") {
                Row(
                    modifier = Modifier.responsiveMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.fullName.ifBlank { "Mi cuenta" },
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PassengerDarkColors.Card,
                                border = BorderStroke(1.dp, PassengerDarkColors.Border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Text("5,0", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PassengerDarkColors.Card,
                                border = BorderStroke(1.dp, PassengerDarkColors.Border),
                            ) {
                                Text(
                                    text = "Pasajero",
                                    fontSize = 12.sp,
                                    color = PassengerDarkColors.TextMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF4B4B4B),
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, contentDescription = "Perfil", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }
                }
            }

            // Grilla 2x2 adaptable
            item(key = "profile_grid") {
                Column(
                    modifier = Modifier.responsiveMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DarkAccountTile("Ayuda", Icons.Default.HelpOutline, { showReportDialog = true }, Modifier.weight(1f))
                        DarkAccountTile("Billetera", Icons.Default.AccountBalanceWallet, onNavigateToWallet, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DarkAccountTile("Seguridad", Icons.Default.Security, { showSafetyDialog = true }, Modifier.weight(1f))
                        DarkAccountTile("Editar datos", Icons.Default.Edit, { showEditDialog = true }, Modifier.weight(1f))
                    }
                }
            }

            // Tarjeta Saldo RideApp
            item(key = "profile_balance") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PassengerDarkColors.Card,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    modifier = Modifier
                        .responsiveMaxWidth()
                        .defaultMinSize(minHeight = 64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onNavigateToWallet),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Saldo RideApp",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "\$%.2f".format(uiState.walletBalance),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }

            // Tarjeta Recarga tu saldo
            item(key = "profile_topup_promo") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PassengerDarkColors.Card,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    modifier = Modifier
                        .responsiveMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onNavigateToWallet),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Recarga tu saldo",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Paga tus viajes de Taxi y Moto en Loja sin efectivo.",
                                fontSize = 12.sp,
                                color = PassengerDarkColors.TextMuted,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.Default.CardGiftcard,
                            contentDescription = null,
                            tint = PassengerDarkColors.EmeraldBright,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }

            uiState.message?.let { msg ->
                item(key = "profile_message") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PassengerDarkColors.EmeraldTint,
                        modifier = Modifier.responsiveMaxWidth(),
                    ) {
                        Text(msg, color = PassengerDarkColors.EmeraldBright, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            uiState.error?.let { err ->
                item(key = "profile_error") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PassengerDarkColors.ErrorBg,
                        modifier = Modifier.responsiveMaxWidth(),
                    ) {
                        Text(err, color = PassengerDarkColors.ErrorText, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            item(key = "profile_signout") {
                OutlinedButton(
                    onClick = { viewModel.signOut() },
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PassengerDarkColors.Danger.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF87171)),
                    modifier = Modifier
                        .responsiveMaxWidth()
                        .defaultMinSize(minHeight = 52.dp),
                ) {
                    Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Cerrar sesión", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
        }

        RideAppBottomBar(
            selectedTab = PassengerTab.ACCOUNT,
            onSelectTab = onSelectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    val darkFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = Color.White,
        unfocusedBorderColor = PassengerDarkColors.Border,
        focusedLabelColor = Color.White,
        unfocusedLabelColor = PassengerDarkColors.TextMuted,
        cursorColor = Color.White,
    )

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = PassengerDarkColors.Card,
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("Editar mis datos", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = uiState.fullName,
                        onValueChange = viewModel::onFullNameChanged,
                        label = { Text("Nombre completo") },
                        singleLine = true,
                        colors = darkFieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = uiState.phone,
                        onValueChange = viewModel::onPhoneChanged,
                        label = { Text("Teléfono") },
                        singleLine = true,
                        colors = darkFieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !uiState.isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = PassengerDarkColors.Background,
                    ),
                    onClick = {
                        viewModel.saveProfile()
                        showEditDialog = false
                    },
                ) { Text("Guardar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancelar", color = PassengerDarkColors.TextMuted)
                }
            },
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = PassengerDarkColors.Card,
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text("Ayuda y reportes", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = reportDescription,
                    onValueChange = { reportDescription = it },
                    label = { Text("Describe tu problema (mín. 10 caracteres)") },
                    minLines = 3,
                    colors = darkFieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = !uiState.isSubmittingReport && reportDescription.trim().length >= 10,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = PassengerDarkColors.Background,
                    ),
                    onClick = {
                        viewModel.submitReport(type = "other", description = reportDescription)
                        reportDescription = ""
                        showReportDialog = false
                    },
                ) { Text("Enviar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("Cancelar", color = PassengerDarkColors.TextMuted)
                }
            },
        )
    }

    if (showSafetyDialog) {
        AlertDialog(
            onDismissRequest = { showSafetyDialog = false },
            containerColor = PassengerDarkColors.Card,
            titleContentColor = Color.White,
            textContentColor = PassengerDarkColors.TextMuted,
            title = { Text("Centro de seguridad", fontWeight = FontWeight.Bold) },
            text = { Text("En caso de emergencia durante un viaje en Loja puedes llamar directo al ECU 911.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSafetyDialog = false
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:911")))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                ) { Text("Llamar al 911", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSafetyDialog = false }) {
                    Text("Cerrar", color = PassengerDarkColors.TextMuted)
                }
            },
        )
    }
}

@Composable
private fun DarkAccountTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 60.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = PassengerDarkColors.Card,
        border = BorderStroke(1.dp, PassengerDarkColors.Border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
        }
    }
}
