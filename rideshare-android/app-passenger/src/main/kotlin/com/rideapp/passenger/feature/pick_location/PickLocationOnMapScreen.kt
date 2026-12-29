package com.rideapp.passenger.feature.pick_location

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.ui.components.RideAppMap
import com.rideapp.passenger.ui.PassengerDarkColors
import com.rideapp.passenger.ui.responsiveMaxWidth

@Composable
fun PickLocationOnMapScreen(
    onNavigateBack: () -> Unit,
    onLocationConfirmed: (name: String, lat: Double, lng: Double) -> Unit,
    viewModel: PickLocationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(uiState.selectedLat, uiState.selectedLng),
            15.5f,
        )
    }

    LaunchedEffect(uiState.userLat, uiState.userLng) {
        val lat = uiState.userLat
        val lng = uiState.userLng
        if (lat != null && lng != null) {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(lat, lng), 16f)
        }
    }

    LaunchedEffect(cameraPositionState) {
        snapshotFlow { cameraPositionState.isMoving }
            .collect { moving ->
                if (!moving) {
                    viewModel.onMapMoved(cameraPositionState.position.target)
                }
            }
    }

    val pinLift by animateDpAsState(
        targetValue = if (cameraPositionState.isMoving) (-14).dp else 0.dp,
        label = "pinLift",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PassengerDarkColors.Background),
    ) {
        // Mapa instanciado SOLO en esta pantalla y liberado al salir (estilo oscuro)
        RideAppMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            darkStyle = false,
        )

        // Pin central fijo con sombra
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-24).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = "Ubicación seleccionada",
                tint = PassengerDarkColors.BrandYellow,
                modifier = Modifier
                    .size(48.dp)
                    .offset(y = pinLift),
            )
            Box(
                modifier = Modifier
                    .size(width = 12.dp, height = 5.dp)
                    .background(Color(0x99000000), CircleShape),
            )
        }

        // Cabecera flotante con botón volver (48 dp táctil)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = onNavigateBack,
                shape = CircleShape,
                color = PassengerDarkColors.Sheet,
                border = BorderStroke(1.dp, PassengerDarkColors.Border),
                shadowElevation = 6.dp,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = PassengerDarkColors.TextPrimary,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PassengerDarkColors.Sheet,
                border = BorderStroke(1.dp, PassengerDarkColors.Border),
                shadowElevation = 6.dp,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "Mueve el mapa para fijar el destino",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PassengerDarkColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }

        // Botón flotante para recentrar en GPS (48 dp táctil)
        Surface(
            onClick = { viewModel.fetchUserLocation() },
            shape = CircleShape,
            color = PassengerDarkColors.Sheet,
            border = BorderStroke(1.dp, PassengerDarkColors.Border),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 196.dp)
                .size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Ir a mi ubicación",
                    tint = PassengerDarkColors.TextPrimary,
                )
            }
        }

        // Hoja inferior oscura con dirección + Confirmar ubicación
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier.responsiveMaxWidth(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = PassengerDarkColors.Sheet,
                border = BorderStroke(1.dp, PassengerDarkColors.Border),
                shadowElevation = 14.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .background(PassengerDarkColors.Border, RoundedCornerShape(2.dp))
                            .align(Alignment.CenterHorizontally),
                    )

                    Text(
                        text = "Destino seleccionado",
                        fontSize = 13.sp,
                        color = PassengerDarkColors.TextMuted,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (uiState.isLoadingAddress) {
                            CircularProgressIndicator(
                                color = PassengerDarkColors.TextPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = uiState.address,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = PassengerDarkColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Button(
                        onClick = {
                            onLocationConfirmed(
                                uiState.address,
                                uiState.selectedLat,
                                uiState.selectedLng,
                            )
                        },
                        enabled = !uiState.isLoadingAddress,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PassengerDarkColors.BrandYellow,
                            contentColor = PassengerDarkColors.OnBrandYellow,
                            disabledContainerColor = PassengerDarkColors.CardAlt,
                            disabledContentColor = PassengerDarkColors.TextMuted,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .heightIn(min = 52.dp),
                    ) {
                        Text(
                            text = "Confirmar ubicación",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
