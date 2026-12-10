package com.rideapp.passenger.feature.profile

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.rideapp.core.ui.theme.BackgroundLight
import com.rideapp.core.ui.theme.BorderSubtle
import com.rideapp.core.ui.theme.ErrorColor
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TaxiAmber
import com.rideapp.core.ui.theme.TextSecondary
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar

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
    var showReportDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showSafetyDialog by remember { mutableStateOf(false) }
    var reportDescription by remember { mutableStateOf("") }

    LaunchedEffect(uiState.signedOut) {
        if (uiState.signedOut) onSignedOut()
    }

    Scaffold(
        containerColor = BackgroundLight,
        bottomBar = {
            RideAppBottomBar(
                selectedTab = PassengerTab.ACCOUNT,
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(14.dp))

            // ── Cabecera: Nombre grande + Avatar circular (estilo captura Cuenta) ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.fullName.ifBlank { "Mi cuenta" },
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            lineHeight = 34.sp,
                        ),
                        color = OnBackgroundLight,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = TaxiAmber,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text("5,0", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OnBackgroundLight)
                            }
                        }
                        if (uiState.email.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PrimaryContainer,
                            ) {
                                Text(
                                    text = "Pasajero",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(12.dp))

                Surface(
                    shape = CircleShape,
                    color = PrimaryContainer,
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier.size(68.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Perfil",
                            tint = Primary,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }

            // ── Grilla 2x2: Ayuda, Billetera, Seguridad, Editar perfil ────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AccountTile(
                    label = "Ayuda",
                    icon = Icons.Default.HelpOutline,
                    onClick = { showReportDialog = true },
                    modifier = Modifier.weight(1f),
                )
                AccountTile(
                    label = "Billetera",
                    icon = Icons.Default.AccountBalanceWallet,
                    onClick = onNavigateToWallet,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AccountTile(
                    label = "Seguridad",
                    icon = Icons.Default.Security,
                    onClick = { showSafetyDialog = true },
                    modifier = Modifier.weight(1f),
                )
                AccountTile(
                    label = "Editar datos",
                    icon = Icons.Default.Edit,
                    onClick = { showEditDialog = true },
                    modifier = Modifier.weight(1f),
                )
            }

            // ── Tarjeta "RideApp Saldo" (como Uber Saldo $6,00) ───────────────
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onNavigateToWallet),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "RideApp Saldo",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = OnBackgroundLight,
                        )
                        Text(
                            text = "Toca para ver movimientos o recargar",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Text(
                        text = "\$%.2f".format(uiState.walletBalance),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Primary,
                    )
                }
            }

            uiState.message?.let { msg ->
                Surface(shape = RoundedCornerShape(12.dp), color = PrimaryContainer) {
                    Text(
                        text = msg,
                        color = Primary,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                    )
                }
            }
            uiState.error?.let { err ->
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFDECEC)) {
                    Text(
                        text = err,
                        color = ErrorColor,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            OutlinedButton(
                onClick = { viewModel.signOut() },
                enabled = !uiState.isLoading,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ErrorColor.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Editar mis datos") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = uiState.fullName,
                        onValueChange = viewModel::onFullNameChanged,
                        label = { Text("Nombre completo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = uiState.phone,
                        onValueChange = viewModel::onPhoneChanged,
                        label = { Text("Teléfono") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !uiState.isSaving,
                    onClick = {
                        viewModel.saveProfile()
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancelar") }
            },
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Ayuda y reportes") },
            text = {
                OutlinedTextField(
                    value = reportDescription,
                    onValueChange = { reportDescription = it },
                    label = { Text("Describe tu problema (mín. 10 caracteres)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = !uiState.isSubmittingReport && reportDescription.trim().length >= 10,
                    onClick = {
                        viewModel.submitReport(type = "other", description = reportDescription)
                        reportDescription = ""
                        showReportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                ) { Text("Enviar") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancelar") }
            },
        )
    }

    if (showSafetyDialog) {
        AlertDialog(
            onDismissRequest = { showSafetyDialog = false },
            title = { Text("Centro de seguridad") },
            text = {
                Text(
                    "En caso de emergencia durante un viaje en Loja puedes llamar directo al ECU 911 o reportar un incidente al administrador."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSafetyDialog = false
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:911")))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorColor),
                ) { Text("Llamar al 911") }
            },
            dismissButton = {
                TextButton(onClick = { showSafetyDialog = false }) { Text("Cerrar") }
            },
        )
    }
}

@Composable
private fun AccountTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = label, tint = Primary, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = OnBackgroundLight,
            )
        }
    }
}
