package com.rideapp.passenger.feature.confirm_pickup

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.ui.components.RideAppButton
import com.rideapp.core.ui.components.RideAppMap

// Color naranja de acción
private val PinColor = Color(0xFFF97316)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmPickupScreen(
    onNavigateBack: () -> Unit,
    onPickupConfirmed: (pickupLat: Double, pickupLng: Double, pickupAddress: String) -> Unit,
    viewModel: ConfirmPickupViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(uiState.pickupLat, uiState.pickupLng), 16f
        )
    }

    // Cuando el pin se suelta (la cámara dejó de moverse), actualizar la dirección
    LaunchedEffect(cameraPositionState) {
        snapshotFlow { cameraPositionState.isMoving }
            .collect { isMoving ->
                if (!isMoving) {
                    viewModel.onPickupMoved(cameraPositionState.position.target)
                }
            }
    }

    // Mover la cámara cuando llegue la ubicación GPS
    LaunchedEffect(uiState.pickupLat, uiState.pickupLng) {
        if (uiState.pickupLat != -3.9985 || uiState.pickupLng != -79.2047) {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(
                LatLng(uiState.pickupLat, uiState.pickupLng), 16f
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Mapa de fondo
        RideAppMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        )

        // Pin fijo en el centro de la pantalla
        Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = "Punto de partida",
            tint = PinColor,
            modifier = Modifier
                .size(48.dp)
                .align(Alignment.Center)
        )

        // TopAppBar transparente
        TopAppBar(
            title = { Text("Punto de partida") },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            ),
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Panel inferior con dirección y botón de confirmación
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            tonalElevation = 4.dp,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Punto de partida",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                if (uiState.isLoadingAddress) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                } else {
                    Text(
                        text = uiState.pickupAddress.ifEmpty { "Mueve el mapa para ajustar" },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.height(16.dp))
                RideAppButton(
                    text = "Confirmar punto de partida",
                    onClick = {
                        onPickupConfirmed(
                            uiState.pickupLat,
                            uiState.pickupLng,
                            uiState.pickupAddress
                        )
                    },
                    isLoading = uiState.isLoadingAddress
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
