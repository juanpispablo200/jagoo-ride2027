package com.rideapp.passenger.feature.profile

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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.passenger.ui.FloatingBottomBarClearance
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import com.rideapp.core.R as CoreR

@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSafety: () -> Unit,
    onNavigateToHelp: () -> Unit,
    onSignedOut: () -> Unit,
    onSelectTab: (PassengerTab) -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val horizontalMargin = rememberHorizontalMargin()

    var showEditDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.signedOut) {
        if (uiState.signedOut) onSignedOut()
    }

    val isVerified = uiState.phone.trim().length >= 7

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
                top = 22.dp,
                bottom = FloatingBottomBarClearance + 28.dp,
            ),
        ) {
            // Cabecera estilo Uber con paleta Jagoo (Verde, Amarillo y Blanco)
            item(key = "profile_header") {
                Row(
                    modifier = Modifier
                        .responsiveMaxWidth()
                        .padding(horizontal = horizontalMargin),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.fullName.ifBlank { "Mi cuenta" },
                            fontSize = 32.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PassengerDarkColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Chip de calificación
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PassengerDarkColors.Card,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(id = CoreR.drawable.ic_tena_calificar),
                                        contentDescription = null,
                                        tint = PassengerDarkColors.BrandYellow,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "%.1f".format(uiState.avgRating).replace('.', ','),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PassengerDarkColors.TextPrimary,
                                    )
                                }
                            }

                            // Chip de estado de verificación
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isVerified) PassengerDarkColors.EmeraldTint else PassengerDarkColors.Card,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (isVerified) {
                                        Icon(
                                            imageVector = Icons.Default.VerifiedUser,
                                            contentDescription = null,
                                            tint = PassengerDarkColors.EmeraldBright,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                    Text(
                                        text = if (isVerified) "Verificado" else "No verificado",
                                        fontSize = 13.sp,
                                        fontWeight = if (isVerified) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isVerified) PassengerDarkColors.EmeraldBright else PassengerDarkColors.TextMuted,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(16.dp))

                    Surface(
                        shape = CircleShape,
                        color = PassengerDarkColors.CardAlt,
                        border = BorderStroke(1.5.dp, PassengerDarkColors.BrandYellow.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .clickable { showEditDialog = true },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = CoreR.drawable.ic_tena_perfil),
                                contentDescription = "Editar perfil",
                                tint = PassengerDarkColors.TextPrimary,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }
            }

            // Franja limpia de saldo Jagoo Ride
            item(key = "profile_balance_strip") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PassengerDarkColors.Card,
                    modifier = Modifier
                        .responsiveMaxWidth()
                        .padding(horizontal = horizontalMargin)
                        .padding(top = 18.dp, bottom = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onNavigateToWallet),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PassengerDarkColors.BrandGreen,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(id = CoreR.drawable.ic_tena_pago),
                                        contentDescription = null,
                                        tint = PassengerDarkColors.BrandYellow,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Saldo Tena Se Mueve",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PassengerDarkColors.TextPrimary,
                                )
                                Text(
                                    text = "Ver movimientos o recargar",
                                    fontSize = 12.sp,
                                    color = PassengerDarkColors.TextMuted,
                                )
                            }
                        }
                        Text(
                            text = "\$%.2f".format(uiState.walletBalance),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PassengerDarkColors.BrandGreen,
                        )
                    }
                }
            }

            // Feedback inline si existe
            uiState.message?.let { msg ->
                item(key = "profile_message") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PassengerDarkColors.EmeraldTint,
                        modifier = Modifier
                            .responsiveMaxWidth()
                            .padding(horizontal = horizontalMargin, vertical = 6.dp),
                    ) {
                        Text(
                            text = msg,
                            color = PassengerDarkColors.EmeraldBright,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            uiState.error?.let { err ->
                item(key = "profile_error") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PassengerDarkColors.ErrorBg,
                        modifier = Modifier
                            .responsiveMaxWidth()
                            .padding(horizontal = horizontalMargin, vertical = 6.dp),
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
            }

            // Lista directa estilo Uber (sin cajas ni bordes alrededor)
            item(key = "menu_safety") {
                UberStyleMenuRow(
                    iconRes = CoreR.drawable.ic_tena_emergencia,
                    iconTint = PassengerDarkColors.BrandYellow,
                    title = "Centro de seguridad",
                    subtitle = "PIN de viaje, ubicación en vivo y ECU 911",
                    badgeText = "NUEVO",
                    horizontalMargin = horizontalMargin,
                    onClick = onNavigateToSafety,
                )
            }

            item(key = "menu_contacts") {
                UberStyleMenuRow(
                    iconRes = CoreR.drawable.ic_tena_llamar,
                    title = "Contactos de emergencia",
                    subtitle = "Administra tus contactos de confianza en Tena Se Mueve",
                    horizontalMargin = horizontalMargin,
                    onClick = onNavigateToSafety,
                )
            }

            item(key = "menu_settings") {
                UberStyleMenuRow(
                    iconRes = CoreR.drawable.ic_tena_ajustes,
                    title = "Configuración",
                    subtitle = null,
                    horizontalMargin = horizontalMargin,
                    onClick = { showEditDialog = true },
                )
            }

            item(key = "menu_wallet") {
                UberStyleMenuRow(
                    iconRes = CoreR.drawable.ic_driver_ganancias,
                    title = "Billetera y recargas",
                    subtitle = "Consulta tu saldo y solicita recargas",
                    horizontalMargin = horizontalMargin,
                    onClick = onNavigateToWallet,
                )
            }

            item(key = "menu_history") {
                UberStyleMenuRow(
                    iconRes = CoreR.drawable.ic_driver_historial,
                    title = "Historial de viajes",
                    subtitle = "Revisa tus recorridos en Taxi Oficial",
                    horizontalMargin = horizontalMargin,
                    onClick = onNavigateToHistory,
                )
            }

            item(key = "menu_help") {
                UberStyleMenuRow(
                    iconRes = CoreR.drawable.ic_driver_ayuda,
                    title = "Centro de ayuda",
                    subtitle = "Reporta un problema con un viaje o tu cuenta",
                    horizontalMargin = horizontalMargin,
                    onClick = onNavigateToHelp,
                )
            }

            item(key = "menu_manage_account") {
                UberStyleMenuRow(
                    iconRes = CoreR.drawable.ic_tena_perfil,
                    title = "Administra la cuenta Tena Se Mueve",
                    subtitle = uiState.email.ifBlank { "Edita tu nombre y teléfono" },
                    horizontalMargin = horizontalMargin,
                    onClick = { showEditDialog = true },
                )
            }

            item(key = "menu_divider") {
                HorizontalDivider(
                    color = PassengerDarkColors.Border.copy(alpha = 0.55f),
                    modifier = Modifier
                        .responsiveMaxWidth()
                        .padding(horizontal = horizontalMargin, vertical = 10.dp),
                )
            }

            item(key = "profile_signout") {
                UberStyleMenuRow(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    iconTint = Color(0xFFF87171),
                    title = "Cerrar sesión",
                    titleColor = Color(0xFFF87171),
                    subtitle = null,
                    horizontalMargin = horizontalMargin,
                    enabled = !uiState.isLoading,
                    onClick = { viewModel.signOut() },
                )
            }
        }

        RideAppBottomBar(
            selectedTab = PassengerTab.ACCOUNT,
            onSelectTab = onSelectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    val darkFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = PassengerDarkColors.TextPrimary,
        unfocusedTextColor = PassengerDarkColors.TextPrimary,
        focusedBorderColor = PassengerDarkColors.BrandYellow,
        unfocusedBorderColor = PassengerDarkColors.Border,
        focusedLabelColor = PassengerDarkColors.BrandYellow,
        unfocusedLabelColor = PassengerDarkColors.TextMuted,
        cursorColor = PassengerDarkColors.BrandYellow,
    )

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = PassengerDarkColors.Sheet,
            titleContentColor = PassengerDarkColors.TextPrimary,
            textContentColor = PassengerDarkColors.TextPrimary,
            title = { Text("Editar mis datos", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PassengerDarkColors.BrandYellow,
                        contentColor = PassengerDarkColors.OnBrandYellow,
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
}

@Composable
private fun UberStyleMenuRow(
    icon: ImageVector? = null,
    @DrawableRes iconRes: Int? = null,
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    iconTint: Color = PassengerDarkColors.TextPrimary,
    titleColor: Color = PassengerDarkColors.TextPrimary,
    horizontalMargin: androidx.compose.ui.unit.Dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .responsiveMaxWidth()
            .defaultMinSize(minHeight = 62.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = horizontalMargin, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (iconRes != null) {
            val isDuotone = iconRes == CoreR.drawable.ic_driver_ganancias || iconRes == CoreR.drawable.ic_driver_historial || iconRes == CoreR.drawable.ic_driver_ayuda
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = if (isDuotone) Color.Unspecified else iconTint,
                modifier = Modifier.size(24.dp),
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                lineHeight = 22.sp,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = PassengerDarkColors.TextMuted,
                    lineHeight = 18.sp,
                )
            }
        }
        if (badgeText != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = PassengerDarkColors.BrandYellow,
            ) {
                Text(
                    text = badgeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PassengerDarkColors.OnBrandYellow,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}
