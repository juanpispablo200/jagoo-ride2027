package com.rideapp.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.GoogleMapComposable
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings

private const val DARK_MAP_STYLE_JSON = """
[
  {"elementType":"geometry","stylers":[{"color":"#1d2026"}]},
  {"elementType":"labels.icon","stylers":[{"visibility":"off"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#8b95a5"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#1d2026"}]},
  {"featureType":"administrative","elementType":"geometry","stylers":[{"color":"#2e3440"}]},
  {"featureType":"administrative.locality","elementType":"labels.text.fill","stylers":[{"color":"#b8c1cf"}]},
  {"featureType":"poi","elementType":"geometry","stylers":[{"color":"#232830"}]},
  {"featureType":"poi.park","elementType":"geometry","stylers":[{"color":"#1c2826"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#2c323d"}]},
  {"featureType":"road","elementType":"geometry.stroke","stylers":[{"color":"#1f242c"}]},
  {"featureType":"road.arterial","elementType":"geometry","stylers":[{"color":"#353d4a"}]},
  {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#3e4858"}]},
  {"featureType":"road.highway","elementType":"labels.text.fill","stylers":[{"color":"#d0d7e2"}]},
  {"featureType":"transit","elementType":"geometry","stylers":[{"color":"#262b34"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#12161c"}]},
  {"featureType":"water","elementType":"labels.text.fill","stylers":[{"color":"#5c6773"}]}
]
"""

/**
 * Envuelve [GoogleMap] con configuración base para RideApp.
 * Soporta estilo oscuro elegante para pantallas de tema oscuro.
 */
@Composable
fun RideAppMap(
    modifier: Modifier = Modifier,
    cameraPositionState: CameraPositionState,
    darkStyle: Boolean = false,
    onMapClick: ((LatLng) -> Unit)? = null,
    content: @Composable @GoogleMapComposable () -> Unit = {},
) {
    val mapStyle = remember(darkStyle) {
        if (darkStyle) MapStyleOptions(DARK_MAP_STYLE_JSON) else null
    }
    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            isMyLocationEnabled = false,
            mapStyleOptions = mapStyle,
        ),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false,
        ),
        onMapClick = { latLng -> onMapClick?.invoke(latLng) },
        content = content,
    )
}
