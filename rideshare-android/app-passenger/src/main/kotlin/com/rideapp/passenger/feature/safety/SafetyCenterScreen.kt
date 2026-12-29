package com.rideapp.passenger.feature.safety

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import com.rideapp.core.R as CoreR
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafetyCenterScreen(
    onNavigateBack: () -> Unit,
    onSelectTab: (PassengerTab) -> Unit = {},
    viewModel: SafetyCenterViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val horizontalMargin = rememberHorizontalMargin()

    var showPinSheet by remember { mutableStateOf(false) }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var showTipsDialog by remember { mutableStateOf(false) }

    var pinInput by remember(uiState.pinCode) { mutableStateOf(uiState.pinCode) }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }

    fun shareLocationMessage() {
        viewModel.fetchLastKnownLocation()
        val lat = uiState.currentLat
        val lng = uiState.currentLng
        val mapsLink = if (lat != null && lng != null) {
            "\nMi ubicación GPS actual: https://maps.google.com/?q=$lat,$lng"
        } else {
            ""
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Estoy viajando con Tena Se Mueve.$mapsLink\nSi necesitas verificar mi ruta puedes escribirme o llamarme.",
            )
        }
        context.startActivity(Intent.createChooser(shareIntent, "Compartir ubicación del viaje"))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PassengerDarkColors.Background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .responsiveMaxWidth()
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
        ) {
            // Cabecera con X (48 dp)
            item(key = "safety_topbar") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalMargin, vertical = 10.dp),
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
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Centro de seguridad",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = PassengerDarkColors.TextPrimary,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Preferencias de seguridad",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PassengerDarkColors.TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Configura cómo proteges cada viaje en Taxi oficial en Tena.",
                        fontSize = 14.sp,
                        color = PassengerDarkColors.TextMuted,
                    )
                }
            }

            uiState.feedbackMessage?.let { msg ->
                item(key = "safety_feedback") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PassengerDarkColors.EmeraldTint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalMargin, vertical = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(msg, color = PassengerDarkColors.EmeraldBright, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.clearFeedback() }) {
                                Text("OK", color = PassengerDarkColors.TextPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // 1) Verificación con código PIN
            item(key = "safety_pin") {
                SafetyPreferenceRow(
                    iconRes = CoreR.drawable.ic_pax_pin,
                    title = "Verificación con código PIN",
                    subtitle = if (uiState.pinEnabled) "Tu código PIN: ${uiState.pinCode}" else "Desactivado — toca para activar",
                    badgeText = if (uiState.pinEnabled) "Todos los viajes" else null,
                    horizontalMargin = horizontalMargin,
                    onClick = {
                        pinInput = uiState.pinCode
                        showPinSheet = true
                    },
                )
                HorizontalDivider(color = PassengerDarkColors.Border, modifier = Modifier.padding(horizontal = horizontalMargin))
            }

            // 2) Compartir ubicación del viaje
            item(key = "safety_share") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 76.dp)
                        .clickable { shareLocationMessage() }
                        .padding(horizontal = horizontalMargin, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        painter = painterResource(id = CoreR.drawable.ic_pax_ubicacion),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Compartir la ubicación del viaje",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PassengerDarkColors.TextPrimary,
                        )
                        Text(
                            text = "Toca para enviar tu estado por WhatsApp o activa el recordatorio en cada viaje.",
                            fontSize = 13.sp,
                            color = PassengerDarkColors.TextMuted,
                        )
                    }
                    Switch(
                        checked = uiState.autoShareTrip,
                        onCheckedChange = { viewModel.toggleAutoShare(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = PassengerDarkColors.Emerald,
                            uncheckedThumbColor = PassengerDarkColors.TextMuted,
                            uncheckedTrackColor = PassengerDarkColors.CardAlt,
                        ),
                    )
                }
                HorizontalDivider(color = PassengerDarkColors.Border, modifier = Modifier.padding(horizontal = horizontalMargin))
            }

            // 3) Contactos de emergencia (persistidos en DataStore)
            item(key = "safety_contacts_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalMargin, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = CoreR.drawable.ic_pax_agregar_contacto),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                text = "Contactos de emergencia",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PassengerDarkColors.TextPrimary,
                            )
                            Text(
                                text = if (uiState.contacts.isEmpty()) "Agrega hasta 3 personas de confianza"
                                else "${uiState.contacts.size} de 3 contactos guardados",
                                fontSize = 13.sp,
                                color = PassengerDarkColors.TextMuted,
                            )
                        }
                    }
                    if (uiState.contacts.size < 3) {
                        Surface(
                            onClick = { showAddContactDialog = true },
                            shape = RoundedCornerShape(20.dp),
                            color = PassengerDarkColors.CardAlt,
                            border = BorderStroke(1.dp, PassengerDarkColors.Border),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Agregar contacto", tint = PassengerDarkColors.TextPrimary, modifier = Modifier.size(16.dp))
                                Text("Agregar", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PassengerDarkColors.TextPrimary)
                            }
                        }
                    }
                }
            }

            if (uiState.contacts.isNotEmpty()) {
                items(
                    items = uiState.contacts,
                    key = { it.id },
                ) { contact ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PassengerDarkColors.Card,
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalMargin, vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = PassengerDarkColors.TextPrimary)
                                Text(contact.phone, fontSize = 13.sp, color = PassengerDarkColors.TextMuted)
                            }
                            IconButton(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}")))
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(painter = painterResource(id = CoreR.drawable.ic_pax_emergencia), contentDescription = "Llamar a ${contact.name}", tint = Color.Unspecified, modifier = Modifier.size(22.dp))
                            }
                            IconButton(
                                onClick = { viewModel.removeContact(contact.id) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar contacto", tint = PassengerDarkColors.TextMuted)
                            }
                        }
                    }
                }
            }

            // 4) Soporte adicional y botón directo ECU 911
            item(key = "safety_additional_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalMargin, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(color = PassengerDarkColors.Border)
                    Text(
                        text = "Emergencias y soporte",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = PassengerDarkColors.TextPrimary,
                    )

                    Button(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:911")))
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFDC2626),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp),
                    ) {
                        Icon(painter = painterResource(id = CoreR.drawable.ic_pax_ecu_911_white), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Llamar al ECU 911", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item(key = "safety_tips") {
                SafetyPreferenceRow(
                    iconRes = CoreR.drawable.ic_pax_consejos,
                    title = "Consejos de seguridad en Tena",
                    subtitle = "Verifica la placa, confirma tu PIN y comparte tu viaje.",
                    badgeText = null,
                    horizontalMargin = horizontalMargin,
                    onClick = { showTipsDialog = true },
                )
            }
        }

        RideAppBottomBar(
            selectedTab = PassengerTab.ACCOUNT,
            onSelectTab = onSelectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    // Bottom Sheet real para configurar PIN de 4 dígitos
    if (showPinSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPinSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PassengerDarkColors.Sheet,
            contentColor = PassengerDarkColors.TextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Verificación con código PIN", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = PassengerDarkColors.TextPrimary)
                    Switch(
                        checked = uiState.pinEnabled,
                        onCheckedChange = { viewModel.togglePin(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = PassengerDarkColors.Emerald,
                        ),
                    )
                }

                Text(
                    text = "Antes de iniciar el viaje, dicta este código de 4 dígitos al conductor para confirmar que abordas el vehículo correcto.",
                    fontSize = 13.sp,
                    color = PassengerDarkColors.TextMuted,
                )

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw -> pinInput = raw.filter(Char::isDigit).take(4) },
                    label = { Text("Código PIN (4 dígitos)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PassengerDarkColors.TextPrimary,
                        unfocusedTextColor = PassengerDarkColors.TextPrimary,
                        focusedBorderColor = PassengerDarkColors.BrandGreen,
                        unfocusedBorderColor = PassengerDarkColors.Border,
                        focusedLabelColor = PassengerDarkColors.TextPrimary,
                        unfocusedLabelColor = PassengerDarkColors.TextMuted,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { viewModel.regeneratePin() },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 50.dp),
                    ) {
                        Icon(painter = painterResource(id = CoreR.drawable.ic_drv_actualizar), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generar", color = PassengerDarkColors.TextPrimary)
                    }

                    Button(
                        onClick = {
                            viewModel.updatePin(pinInput)
                            showPinSheet = false
                        },
                        enabled = pinInput.length == 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PassengerDarkColors.BrandYellow,
                            contentColor = PassengerDarkColors.OnBrandYellow,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 50.dp),
                    ) {
                        Text("Guardar", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // Diálogo para agregar contacto de emergencia real
    if (showAddContactDialog) {
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = PassengerDarkColors.TextPrimary,
            unfocusedTextColor = PassengerDarkColors.TextPrimary,
            focusedBorderColor = PassengerDarkColors.BrandGreen,
            unfocusedBorderColor = PassengerDarkColors.Border,
            focusedLabelColor = PassengerDarkColors.TextPrimary,
            unfocusedLabelColor = PassengerDarkColors.TextMuted,
        )
        AlertDialog(
            onDismissRequest = { showAddContactDialog = false },
            containerColor = PassengerDarkColors.Card,
            titleContentColor = PassengerDarkColors.TextPrimary,
            textContentColor = PassengerDarkColors.TextPrimary,
            title = { Text("Nuevo contacto de emergencia", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = contactName,
                        onValueChange = { contactName = it },
                        label = { Text("Nombre (ej. Mamá, Hermano)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { Text("Teléfono (ej. 0991234567)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = contactName.trim().length >= 2 && contactPhone.trim().length >= 7,
                    colors = ButtonDefaults.buttonColors(containerColor = PassengerDarkColors.BrandYellow, contentColor = PassengerDarkColors.Background),
                    onClick = {
                        viewModel.addContact(contactName, contactPhone)
                        contactName = ""
                        contactPhone = ""
                        showAddContactDialog = false
                    },
                ) { Text("Guardar", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddContactDialog = false }) {
                    Text("Cancelar", color = PassengerDarkColors.TextMuted)
                }
            },
        )
    }

    if (showTipsDialog) {
        AlertDialog(
            onDismissRequest = { showTipsDialog = false },
            containerColor = PassengerDarkColors.Card,
            titleContentColor = PassengerDarkColors.TextPrimary,
            textContentColor = PassengerDarkColors.TextMuted,
            title = { Text("Consejos de seguridad", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "1. Verifica que la placa y el nombre del conductor coincidan con los de la app.\n\n" +
                        "2. Usa tu código PIN de 4 dígitos antes de iniciar el recorrido.\n\n" +
                        "3. Comparte tu viaje con un contacto de confianza cuando viajes de noche.\n\n" +
                        "4. Ante cualquier emergencia usa el botón directo al ECU 911.",
                )
            },
            confirmButton = {
                Button(
                    onClick = { showTipsDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = PassengerDarkColors.BrandYellow, contentColor = PassengerDarkColors.Background),
                ) { Text("Entendido", fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun SafetyPreferenceRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    badgeText: String?,
    horizontalMargin: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 76.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalMargin, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(painter = painterResource(id = iconRes), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(26.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = PassengerDarkColors.TextPrimary)
            Text(text = subtitle, fontSize = 13.sp, color = PassengerDarkColors.TextMuted)
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = PassengerDarkColors.BrandYellow,
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PassengerDarkColors.OnBrandYellow,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = PassengerDarkColors.TextMuted)
    }
}
