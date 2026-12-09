package com.rideapp.passenger.feature.rating

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.rideapp.core.ui.components.RideAppTopBar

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

    LaunchedEffect(uiState.isSubmitted) {
        if (uiState.isSubmitted) {
            onNavigateToHome()
        }
    }

    Scaffold(
        topBar = {
            RideAppTopBar(title = "¿Cómo fue tu viaje?")
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Avatar del conductor
            Card(
                shape = CircleShape,
                modifier = Modifier.size(96.dp),
            ) {
                AsyncImage(
                    model = driverAvatarUrl
                        ?: "https://ui-avatars.com/api/?name=${driverName}&background=1A56DB&color=fff",
                    contentDescription = "Foto del conductor",
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Text(
                text = driverName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 5 estrellas interactivas
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (star in 1..5) {
                    Text(
                        text = if (star <= uiState.stars) "★" else "☆",
                        fontSize = 40.sp,
                        color = if (star <= uiState.stars) Color(0xFFF59E0B) else Color(0xFFD1D5DB),
                        modifier = Modifier.clickable { viewModel.setStars(star) },
                    )
                }
            }

            // Campo de comentario opcional
            OutlinedTextField(
                value = uiState.comment,
                onValueChange = { viewModel.setComment(it) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Escribe un comentario...") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(12.dp),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Botón enviar
            Button(
                onClick = { viewModel.submitRating(tripId, driverProfileId) },
                modifier = Modifier.fillMaxWidth(),
                enabled = uiState.stars > 0 && !uiState.isLoading,
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("Enviar calificación")
                }
            }

            // Botón omitir
            TextButton(
                onClick = onNavigateToHome,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Omitir")
            }

            // Error
            uiState.error?.let { error ->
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
