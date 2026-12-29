package com.rideapp.passenger.feature.help

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rideapp.core.domain.model.Trip
import com.rideapp.core.domain.model.VehicleType
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.ui.res.painterResource
import com.rideapp.core.R as CoreR
import com.rideapp.passenger.ui.PassengerTab
import com.rideapp.passenger.ui.RideAppBottomBar

private data class HelpTopic(
    val id: String,
    val title: String,
    val reportType: String,
    val guidance: String,
)

private val HELP_TOPICS = listOf(
    HelpTopic(
        id = "account",
        title = "Mi cuenta",
        reportType = "account",
        guidance = "Puedes actualizar tu nombre y teléfono desde Cuenta → Editar datos. Si tienes problemas para iniciar sesión, envíanos un reporte aquí.",
    ),
    HelpTopic(
        id = "payments",
        title = "Pagos y saldo",
        reportType = "payment",
        guidance = "Aceptamos efectivo y Saldo RideApp. Las recargas se acreditan una vez aprobadas por el administrador en Tena.",
    ),
    HelpTopic(
        id = "map",
        title = "Problemas con el mapa",
        reportType = "other",
        guidance = "Si tu dirección no aparece en el buscador, usa 'Establecer la ubicación en el mapa' y mueve el pin al punto exacto.",
    ),
    HelpTopic(
        id = "safety",
        title = "Seguridad",
        reportType = "safety",
        guidance = "Activa tu PIN de 4 dígitos y guarda tus contactos de emergencia en Cuenta → Seguridad. Ante cualquier urgencia llama al ECU 911.",
    ),
)

private val TRIP_ISSUE_OPTIONS = listOf(
    "payment" to "Cobro incorrecto",
    "lost_item" to "Objeto olvidado",
    "driver_behavior" to "Problema con conductor",
    "other" to "Otro problema",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HelpCenterScreen(
    onNavigateBack: () -> Unit,
    onViewAllTrips: () -> Unit,
    onSelectTab: (PassengerTab) -> Unit = {},
    viewModel: HelpCenterViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val horizontalMargin = rememberHorizontalMargin()

    var selectedTrip by remember { mutableStateOf<Trip?>(null) }
    var selectedTopic by remember { mutableStateOf<HelpTopic?>(null) }
    var issueType by remember { mutableStateOf("other") }
    var description by remember { mutableStateOf("") }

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
            contentPadding = PaddingValues(
                start = horizontalMargin,
                end = horizontalMargin,
                top = 10.dp,
                bottom = 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "help_topbar") {
                Column(modifier = Modifier.fillMaxWidth()) {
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
                        text = "Ayuda",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = PassengerDarkColors.TextPrimary,
                    )
                }
            }

            uiState.successMessage?.let { msg ->
                item(key = "help_success") {
                    Surface(shape = RoundedCornerShape(12.dp), color = PassengerDarkColors.EmeraldTint, modifier = Modifier.fillMaxWidth()) {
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

            uiState.errorMessage?.let { err ->
                item(key = "help_error") {
                    Surface(shape = RoundedCornerShape(12.dp), color = PassengerDarkColors.ErrorBg, modifier = Modifier.fillMaxWidth()) {
                        Text(err, color = PassengerDarkColors.ErrorText, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            // Sección "Selecciona un viaje"
            item(key = "help_trips_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Selecciona un viaje",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = PassengerDarkColors.TextPrimary,
                    )
                    TextButton(
                        onClick = onViewAllTrips,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Ver todos", color = PassengerDarkColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (uiState.isLoadingTrips) {
                item(key = "help_trips_loading") {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PassengerDarkColors.TextPrimary, modifier = Modifier.size(26.dp))
                    }
                }
            } else if (uiState.recentTrips.isEmpty()) {
                item(key = "help_trips_empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PassengerDarkColors.Card,
                        border = BorderStroke(1.dp, PassengerDarkColors.Border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Todavía no tienes viajes registrados", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = PassengerDarkColors.TextPrimary)
                            Text(
                                "Cuando completes tu primer viaje en Taxi oficial aparecerá aquí para reportar cualquier inconveniente.",
                                fontSize = 13.sp,
                                color = PassengerDarkColors.TextMuted,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.recentTrips,
                    key = { "help_trip_${it.id}" },
                ) { trip ->
                    HelpTripCard(
                        trip = trip,
                        onClick = {
                            selectedTrip = trip
                            issueType = "payment"
                            description = ""
                        },
                    )
                }
            }

            // Sección "Explora todos los temas" (grilla 2x2 real)
            item(key = "help_topics_header") {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Explora todos los temas",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = PassengerDarkColors.TextPrimary,
                )
            }

            item(key = "help_topics_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HelpTopicCard(
                            topic = HELP_TOPICS[0],
                            onClick = {
                                selectedTopic = HELP_TOPICS[0]
                                issueType = HELP_TOPICS[0].reportType
                                description = ""
                            },
                            modifier = Modifier.weight(1f),
                        )
                        HelpTopicCard(
                            topic = HELP_TOPICS[1],
                            onClick = {
                                selectedTopic = HELP_TOPICS[1]
                                issueType = HELP_TOPICS[1].reportType
                                description = ""
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HelpTopicCard(
                            topic = HELP_TOPICS[2],
                            onClick = {
                                selectedTopic = HELP_TOPICS[2]
                                issueType = HELP_TOPICS[2].reportType
                                description = ""
                            },
                            modifier = Modifier.weight(1f),
                        )
                        HelpTopicCard(
                            topic = HELP_TOPICS[3],
                            onClick = {
                                selectedTopic = HELP_TOPICS[3]
                                issueType = HELP_TOPICS[3].reportType
                                description = ""
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        RideAppBottomBar(
            selectedTab = PassengerTab.ACCOUNT,
            onSelectTab = onSelectTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    // Bottom Sheet para reportar un problema sobre un viaje real
    selectedTrip?.let { trip ->
        ModalBottomSheet(
            onDismissRequest = { selectedTrip = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PassengerDarkColors.Sheet,
            contentColor = PassengerDarkColors.TextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Ayuda con este viaje", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = PassengerDarkColors.TextPrimary)
                Text(
                    text = trip.destinationAddress.ifBlank { "Viaje en Tena" },
                    fontSize = 14.sp,
                    color = PassengerDarkColors.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TRIP_ISSUE_OPTIONS.forEach { (code, label) ->
                        val selected = issueType == code
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) Color.White else PassengerDarkColors.Card,
                            border = BorderStroke(1.dp, if (selected) Color.White else PassengerDarkColors.Border),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { issueType = code },
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) PassengerDarkColors.Background else Color.White,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Cuéntanos qué pasó (mín. 10 caracteres)") },
                    minLines = 3,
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

                Button(
                    onClick = {
                        viewModel.submitReport(type = issueType, description = description, tripId = trip.id)
                        selectedTrip = null
                    },
                    enabled = !uiState.isSubmitting && description.trim().length >= 10,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PassengerDarkColors.BrandYellow,
                        contentColor = PassengerDarkColors.OnBrandYellow,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp),
                ) {
                    Text(if (uiState.isSubmitting) "Enviando..." else "Enviar reporte", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // Bottom Sheet para un tema general de ayuda
    selectedTopic?.let { topic ->
        ModalBottomSheet(
            onDismissRequest = { selectedTopic = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PassengerDarkColors.Sheet,
            contentColor = PassengerDarkColors.TextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(topic.title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = PassengerDarkColors.TextPrimary)
                Text(topic.guidance, fontSize = 14.sp, color = PassengerDarkColors.TextMuted)

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("¿Necesitas ayuda adicional? Escríbenos") },
                    minLines = 3,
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

                Button(
                    onClick = {
                        viewModel.submitReport(type = topic.reportType, description = description)
                        selectedTopic = null
                    },
                    enabled = !uiState.isSubmitting && description.trim().length >= 10,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PassengerDarkColors.BrandYellow,
                        contentColor = PassengerDarkColors.OnBrandYellow,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp),
                ) {
                    Text(if (uiState.isSubmitting) "Enviando..." else "Enviar consulta", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HelpTripCard(
    trip: Trip,
    onClick: () -> Unit,
) {
    val isTaxi = trip.vehicleType == VehicleType.TAXI
    val fareText = trip.calculatedFare?.let { "\$%.2f".format(it) } ?: "—"
    val dateLabel = formatHelpDate(trip.requestedAt)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PassengerDarkColors.Card,
        border = BorderStroke(1.dp, PassengerDarkColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PassengerDarkColors.CardAlt,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = "Taxi",
                        tint = PassengerDarkColors.TextPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = trip.destinationAddress.ifBlank { trip.originAddress.ifBlank { "Viaje en Tena" } },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = PassengerDarkColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (dateLabel.isNotBlank()) {
                    Text(dateLabel, fontSize = 12.sp, color = PassengerDarkColors.TextMuted)
                }
                Text(fareText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PassengerDarkColors.TextPrimary)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = PassengerDarkColors.TextMuted)
        }
    }
}

@Composable
private fun HelpTopicCard(
    topic: HelpTopic,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PassengerDarkColors.Card,
        border = BorderStroke(1.dp, PassengerDarkColors.Border),
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = topic.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = PassengerDarkColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = PassengerDarkColors.TextMuted, modifier = Modifier.size(18.dp))
        }
    }
}

private fun formatHelpDate(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(iso.take(19))
        if (parsed != null) {
            SimpleDateFormat("d MMM · h:mm a", Locale("es", "EC")).format(parsed)
        } else ""
    } catch (_: Exception) {
        ""
    }
}
