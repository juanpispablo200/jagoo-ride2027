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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.rememberHorizontalMargin
import com.rideapp.passenger.ui.responsiveMaxWidth

private val QUICK_PRAISE = listOf("Muy amable", "Buen manejo", "Vehículo limpio")
private val QUICK_IMPROVEMENTS = listOf("Mejorar limpieza", "Mejorar asientos", "Mejorar conducción")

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
                            color = Color.White,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = CircleShape,
                color = PassengerDarkColors.CardAlt,
                border = BorderStroke(2.dp, PassengerDarkColors.Border),
                modifier = Modifier.size(84.dp),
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
                            tint = Color.White,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Califica tu viaje",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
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
                        text = "Tu calificación es anónima. Solo suma al promedio.",
                        fontSize = 12.sp,
                        color = PassengerDarkColors.TextMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (star in 1..5) {
                    Text(
                        text = if (star <= uiState.stars) "★" else "☆",
                        fontSize = 46.sp,
                        color = if (star <= uiState.stars) Color(0xFFFACC15) else PassengerDarkColors.Border,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable { viewModel.setStars(star) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val tagsToShow = if (uiState.stars in 1..4) QUICK_IMPROVEMENTS else QUICK_PRAISE
            val tagHeading = if (uiState.stars in 1..4) "¿Qué debería mejorar?" else "¿Qué te gustó del viaje?"

            Text(
                text = tagHeading,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                tagsToShow.forEach { tag ->
                    val selected = uiState.comment.contains(tag, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) Color.White else PassengerDarkColors.Card,
                        border = BorderStroke(1.dp, if (selected) Color.White else PassengerDarkColors.Border),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                val next = if (uiState.comment.isBlank()) tag else "${uiState.comment}, $tag"
                                viewModel.setComment(next)
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                            Text(
                                text = tag,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) PassengerDarkColors.Background else Color.White,
                                textAlign = TextAlign.Center,
                            )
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
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = PassengerDarkColors.Border,
                    focusedLabelColor = Color.White,
                    unfocusedLabelColor = PassengerDarkColors.TextMuted,
                    cursorColor = Color.White,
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
                        color = PassengerDarkColors.Background,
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
