package com.rideapp.passenger.feature.select_service

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.rideapp.core.domain.model.PaymentMethod
import com.rideapp.core.domain.model.VehicleType
import com.rideapp.core.ui.components.RideAppButton
import com.rideapp.core.ui.components.RideAppMap
import com.rideapp.core.ui.components.RoutePolyline
import com.rideapp.core.ui.components.ServiceCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectServiceScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSearchingDriver: (tripId: String) -> Unit,
    viewModel: SelectServiceViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.navEvent.collect { event ->
            when (event) {
                is SelectServiceNavEvent.GoToSearchingDriver ->
                    onNavigateToSearchingDriver(event.tripId)
            }
        }
    }

    val pickupLatLng = LatLng(viewModel.pickupLat, viewModel.pickupLng)
    val destLatLng = LatLng(viewModel.destLat, viewModel.destLng)

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(pickupLatLng, 13f)
    }

    // Ajustar cámara para encuadrar origen y destino cuando llegue la ruta
    LaunchedEffect(uiState.routePoints) {
        if (uiState.routePoints.isNotEmpty()) {
            // Centrar en el punto medio entre origen y destino
            val midLat = (viewModel.pickupLat + viewModel.destLat) / 2
            val midLng = (viewModel.pickupLng + viewModel.destLng) / 2
            cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(midLat, midLng), 13f)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Mapa con ruta
        RideAppMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        ) {
            RoutePolyline(points = uiState.routePoints)
            Marker(state = MarkerState(position = pickupLatLng), title = "Inicio")
            Marker(
                state = MarkerState(position = destLatLng),
                title = "Destino",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)
            )
        }

        // TopAppBar transparente
        TopAppBar(
            title = { Text("Elige tu servicio") },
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

        // Panel inferior con tarjetas y botón
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            tonalElevation = 4.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.error != null) {
                    Text(
                        text = uiState.error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    // Tarjeta Taxi
                    uiState.taxiFare?.let { taxiFare ->
                        ServiceCard(
                            vehicleType = VehicleType.TAXI,
                            estimatedArrivalMin = 5,
                            fare = taxiFare,
                            isSelected = uiState.selectedVehicleType == VehicleType.TAXI,
                            walletBalance = uiState.walletBalance,
                            selectedPaymentMethod = uiState.selectedPaymentMethod,
                            onSelect = { viewModel.onServiceSelected(VehicleType.TAXI) },
                            onPaymentMethodChange = { viewModel.onPaymentMethodSelected(it) }
                        )
                    }

                    // Tarjeta Moto
                    uiState.motoFare?.let { motoFare ->
                        ServiceCard(
                            vehicleType = VehicleType.MOTO,
                            estimatedArrivalMin = 3,
                            fare = motoFare,
                            isSelected = uiState.selectedVehicleType == VehicleType.MOTO,
                            walletBalance = uiState.walletBalance,
                            selectedPaymentMethod = uiState.selectedPaymentMethod,
                            onSelect = { viewModel.onServiceSelected(VehicleType.MOTO) },
                            onPaymentMethodChange = { viewModel.onPaymentMethodSelected(it) }
                        )
                    }

                    // Verificar si el método de pago es válido
                    val selectedFare = when (uiState.selectedVehicleType) {
                        VehicleType.TAXI -> uiState.taxiFare
                        VehicleType.MOTO -> uiState.motoFare
                        null -> null
                    }
                    val balanceInvalid = uiState.selectedPaymentMethod == PaymentMethod.BALANCE &&
                            selectedFare != null && uiState.walletBalance < selectedFare
                    val canConfirm = uiState.selectedVehicleType != null && !balanceInvalid && !uiState.isCreatingTrip

                    val buttonLabel = when (uiState.selectedVehicleType) {
                        VehicleType.TAXI -> "Solicitar Taxi"
                        VehicleType.MOTO -> "Solicitar Moto"
                        null -> "Selecciona un servicio"
                    }

                    RideAppButton(
                        text = buttonLabel,
                        onClick = { viewModel.onConfirm() },
                        enabled = canConfirm,
                        isLoading = uiState.isCreatingTrip
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
