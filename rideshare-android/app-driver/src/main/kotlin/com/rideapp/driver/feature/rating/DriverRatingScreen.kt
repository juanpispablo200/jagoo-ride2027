package com.rideapp.driver.feature.rating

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoodBad
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.res.painterResource
import com.rideapp.core.R as CoreR

private data class DriverFeedbackCard(
    val label: String,
    val icon: ImageVector,
)

private val PASSENGER_PRAISE = listOf(
    DriverFeedbackCard("Puntual", Icons.Default.ThumbUp),
    DriverFeedbackCard("Respetuoso", Icons.Default.ThumbUp),
    DriverFeedbackCard("Buen trato", Icons.Default.ThumbUp),
    DriverFeedbackCard("Excelente pasajero", Icons.Default.ThumbUp),
)

private val PASSENGER_ISSUES = listOf(
    DriverFeedbackCard("Malcriado / irrespetuoso", Icons.Default.MoodBad),
    DriverFeedbackCard("Ensució el vehículo", Icons.Default.CleaningServices),
    DriverFeedbackCard("Demoró en salir", Icons.Default.Schedule),
    DriverFeedbackCard("No respetó normas", Icons.Default.ReportProblem),
)

// Paleta Oficial — GAD Municipal de Tena (exactos de tena.gob.ec)
private val JagooBg = Color(0xFFFFFFFF)
private val JagooCard = Color(0xFFF5F8F6)
private val JagooCardAlt = Color(0xFFE9F5EE)
private val JagooBorder = Color(0xFFEAEAEA)
private val JagooGreen = Color(0xFF00783A)
private val JagooYellow = Color(0xFF00783A)
private val JagooOnYellow = Color(0xFFFFFFFF)
private val JagooWhite = Color(0xFF1C1B1F)
private val JagooMuted = Color(0xFF7A7A7A)
private val JagooErrorBg = Color(0xFFFCEEEE)
private val JagooErrorText = Color(0xFFB3261E)

@Composable
fun DriverRatingScreen(
    tripId: String,
    passengerProfileId: String,
    passengerName: String,
    onNavigateToDriverStatus: () -> Unit,
    viewModel: DriverRatingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.isSubmitted) {
        if (uiState.isSubmitted) {
            onNavigateToDriverStatus()
        }
    }

    val isLowRating = uiState.stars in 1..7

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JagooBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = JagooCard,
                border = BorderStroke(1.dp, JagooBorder),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onNavigateToDriverStatus),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                    Text("Omitir", color = JagooWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = CircleShape,
            color = JagooCardAlt,
            border = BorderStroke(2.dp, JagooYellow.copy(alpha = 0.55f)),
            modifier = Modifier.size(80.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painter = painterResource(id = CoreR.drawable.ic_drv_cuenta), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(40.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Califica al pasajero",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = JagooWhite,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = passengerName.ifBlank { "Pasajero" },
            fontSize = 15.sp,
            color = JagooMuted,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = JagooCard,
            border = BorderStroke(1.dp, JagooBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF00C853), modifier = Modifier.size(15.dp))
                Text(
                    text = "Calificación anónima sobre 10 estrellas.",
                    fontSize = 12.sp,
                    color = JagooMuted,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Selector de 1 a 10 estrellas (2 filas de 5)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(1..5, 6..10).forEach { range ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (star in range) {
                        val active = star <= uiState.stars
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.setStars(star) },
                        ) {
                            Text(
                                text = if (active) "★" else "☆",
                                fontSize = 36.sp,
                                color = if (active) JagooYellow else JagooBorder,
                            )
                        }
                    }
                }
            }
        }

        if (uiState.stars > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            val ratingLabel = when (uiState.stars) {
                in 9..10 -> "${uiState.stars} / 10 ★ · Excelente pasajero"
                8 -> "8 / 10 ★ · Buen pasajero"
                in 5..7 -> "${uiState.stars} / 10 ★ · Comportamiento regular"
                else -> "${uiState.stars} / 10 ★ · Mala conducta"
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isLowRating) JagooErrorBg else Color(0xFFE8F5EE),
            ) {
                Text(
                    text = ratingLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isLowRating) JagooErrorText else JagooGreen,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val cardsToShow = if (isLowRating) PASSENGER_ISSUES else PASSENGER_PRAISE
        Text(
            text = if (isLowRating) "¿Qué problema hubo con el pasajero?" else "¿Cómo fue el pasajero?",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = JagooWhite,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            cardsToShow.chunked(2).forEach { rowCards ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowCards.forEach { card ->
                        val selected = uiState.comment.contains(card.label, ignoreCase = true)
                        val activeBg = if (isLowRating) JagooYellow else JagooGreen
                        val activeContent = if (isLowRating) JagooOnYellow else Color.White
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) activeBg else JagooCard,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) JagooYellow else JagooBorder,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    viewModel.setComment(toggleDriverFeedbackTag(uiState.comment, card.label))
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = card.icon,
                                    contentDescription = null,
                                    tint = if (selected) activeContent else JagooYellow,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = card.label,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) activeContent else JagooWhite,
                                )
                            }
                        }
                    }
                    if (rowCards.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = uiState.comment,
            onValueChange = { viewModel.setComment(it) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Comentario anónimo opcional") },
            minLines = 3,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = JagooWhite,
                unfocusedTextColor = JagooWhite,
                focusedBorderColor = JagooYellow,
                unfocusedBorderColor = JagooBorder,
                focusedLabelColor = JagooYellow,
                unfocusedLabelColor = JagooMuted,
                cursorColor = JagooYellow,
            ),
        )

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = { viewModel.submitRating(tripId, passengerProfileId) },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = JagooYellow,
                contentColor = JagooOnYellow,
                disabledContainerColor = JagooCardAlt,
                disabledContentColor = JagooMuted,
            ),
            enabled = uiState.stars > 0 && !uiState.isLoading,
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = JagooOnYellow,
                    strokeWidth = 2.dp,
                )
            } else {
                Text("Enviar calificación", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }

        uiState.error?.let { error ->
            Spacer(modifier = Modifier.height(12.dp))
            Snackbar(
                action = {
                    TextButton(onClick = { viewModel.clearError() }) {
                        Text("Cerrar")
                    }
                }
            ) { Text(error) }
        }
    }
}

private fun toggleDriverFeedbackTag(current: String, tag: String): String {
    val parts = current.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toMutableList()
    val existingIndex = parts.indexOfFirst { it.equals(tag, ignoreCase = true) }
    if (existingIndex >= 0) {
        parts.removeAt(existingIndex)
    } else {
        parts.add(tag)
    }
    return parts.joinToString(", ")
}
