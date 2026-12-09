package com.rideapp.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.GoogleMapComposable
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings

/**
 * Envuelve [GoogleMap] con configuración base para RideApp.
 * La ubicación del usuario se muestra via marcadores manuales,
 * por lo que [MapProperties.isMyLocationEnabled] queda en false.
 */
@Composable
fun RideAppMap(
    modifier: Modifier = Modifier,
    cameraPositionState: CameraPositionState,
    onMapClick: ((LatLng) -> Unit)? = null,
    content: @Composable @GoogleMapComposable () -> Unit = {}
) {
    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        properties = MapProperties(isMyLocationEnabled = false),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false
        ),
        onMapClick = { latLng -> onMapClick?.invoke(latLng) },
        content = content
    )
}
