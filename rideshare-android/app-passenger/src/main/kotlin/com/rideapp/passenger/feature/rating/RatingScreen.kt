package com.rideapp.passenger.feature.rating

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
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.CarRepair
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoodBad
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Speed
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
import coil.compose.AsyncImage
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth

private data class QuickFeedbackCard(
    val label: String,
    val icon: ImageVector,
)

private val QUICK_PRAISE = listOf(
    QuickFeedbackCard("Muy amable", Icons.Default.ThumbUp),
    QuickFeedbackCard("Buen manejo", Icons.Default.ThumbUp),
    QuickFeedbackCard("Vehículo limpio", Icons.Default.CleaningServices),
    QuickFeedbackCard("Puntual y seguro", Icons.Default.ThumbUp),
)

private val QUICK_IMPROVEMENTS = listOf(
    QuickFeedbackCard("Usó el teléfono al manejar", Icons.Default.PhoneAndroid),
    QuickFeedbackCard("Condujo muy rápido", Icons.Default.Speed),
    QuickFeedbackCard("Vehículo sucio", Icons.Default.CleaningServices),
    QuickFeedbackCard("Vehículo en mal estado", Icons.Default.CarRepair),
    QuickFeedbackCard("Mal trato / grosero", Icons.Default.MoodBad),
    QuickFeedbackCard("Ruta incorrecta", Icons.Default.AltRoute),
)

@Composable
fun RatingScreen(
    tripId: String,
    driverProfileId: String,
    driverName: String,
    driverAvatarUrl: String?,
    onNavigateToHome: () -> Unit,
    viewModel: RatingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val horizontalMargin = rememberHorizontalMargin()

    LaunchedEffect(uiState.isSubmitted) {
        if (uiState.isSubmitted) {
            onNavigateToHome()
        }
    }

    val isLowRating = uiState.stars in 1..7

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
                .padding(horizontal = horizontalMargin, vertical = 14.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PassengerDarkColors.Card,
                    border = BorderStroke(1.dp, PassengerDarkColors.Border),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onNavigateToHome),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                        Text(
                            text = "Omitir",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PassengerDarkColors.TextPrimary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = CircleShape,
                color = PassengerDarkColors.CardAlt,
                border = BorderStroke(2.dp, PassengerDarkColors.BrandYellow.copy(alpha = 0.55f)),
                modifier = Modifier.size(80.dp),
            ) {
                if (!driverAvatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = driverAvatarUrl,
                        contentDescription = "Foto del conductor",
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Conductor",
                            tint = PassengerDarkColors.TextPrimary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Califica tu viaje",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = PassengerDarkColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Con ${driverName.ifBlank { "tu conductor" }}",
                fontSize = 14.sp,
                color = PassengerDarkColors.TextMuted,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Aviso claro de anonimato
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PassengerDarkColors.Card,
                border = BorderStroke(1.dp, PassengerDarkColors.Border),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = PassengerDarkColors.EmeraldBright, modifier = Modifier.size(15.dp))
                    Text(
                        text = "Calificación anónima sobre 10 estrellas.",
                        fontSize = 12.sp,
                        color = PassengerDarkColors.TextMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Selector de 1 a 10 estrellas (2 filas de 5 para toque cómodo)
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
                                    color = if (active) PassengerDarkColors.BrandYellow else PassengerDarkColors.Border,
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.stars > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                val ratingLabel = when (uiState.stars) {
                    in 9..10 -> "${uiState.stars} / 10 ★ · Excelente viaje"
                    8 -> "8 / 10 ★ · Buen viaje"
                    in 5..7 -> "${uiState.stars} / 10 ★ · Puede mejorar"
                    else -> "${uiState.stars} / 10 ★ · Mala experiencia"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isLowRating) PassengerDarkColors.ErrorBg else PassengerDarkColors.EmeraldTint,
                ) {
                    Text(
                        text = ratingLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLowRating) PassengerDarkColors.ErrorText else PassengerDarkColors.BrandGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val cardsToShow = if (isLowRating) QUICK_IMPROVEMENTS else QUICK_PRAISE
            val tagHeading = if (isLowRating) "¿Qué problema hubo en el viaje?" else "¿Qué te gustó del viaje?"

            Text(
                text = tagHeading,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = PassengerDarkColors.TextPrimary,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Tarjetitas rápidas seleccionables (2 columnas)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                cardsToShow.chunked(2).forEach { rowCards ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowCards.forEach { card ->
                            val selected = uiState.comment.contains(card.label, ignoreCase = true)
                            val activeBg = if (isLowRating) PassengerDarkColors.BrandYellow else PassengerDarkColors.BrandGreen
                            val activeContent = if (isLowRating) PassengerDarkColors.OnBrandYellow else PassengerDarkColors.TextPrimary
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) activeBg else PassengerDarkColors.Card,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) PassengerDarkColors.BrandYellow else PassengerDarkColors.Border,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        viewModel.setComment(toggleFeedbackTag(uiState.comment, card.label))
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
                                        tint = if (selected) activeContent else PassengerDarkColors.BrandYellow,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = card.label,
                                        fontSize = 12.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) activeContent else PassengerDarkColors.TextPrimary,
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
                    focusedTextColor = PassengerDarkColors.TextPrimary,
                    unfocusedTextColor = PassengerDarkColors.TextPrimary,
                    focusedBorderColor = PassengerDarkColors.BrandYellow,
                    unfocusedBorderColor = PassengerDarkColors.Border,
                    focusedLabelColor = PassengerDarkColors.BrandYellow,
                    unfocusedLabelColor = PassengerDarkColors.TextMuted,
                    cursorColor = PassengerDarkColors.BrandYellow,
                ),
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = { viewModel.submitRating(tripId, driverProfileId) },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PassengerDarkColors.BrandYellow,
                    contentColor = PassengerDarkColors.OnBrandYellow,
                    disabledContainerColor = PassengerDarkColors.CardAlt,
                    disabledContentColor = PassengerDarkColors.TextMuted,
                ),
                enabled = uiState.stars > 0 && !uiState.isLoading,
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = PassengerDarkColors.OnBrandYellow,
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
}

private fun toggleFeedbackTag(current: String, tag: String): String {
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
