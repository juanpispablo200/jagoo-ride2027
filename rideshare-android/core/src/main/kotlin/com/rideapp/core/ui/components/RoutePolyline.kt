package com.rideapp.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMapComposable
import com.google.maps.android.compose.Polyline

// Color primario de la paleta RideApp
private val RouteColor = Color(0xFF1A56DB)

/**
 * Dibuja una polilínea de ruta sobre el mapa con el estilo RideApp.
 * Debe llamarse dentro del bloque content de [RideAppMap].
 */
@Composable
@GoogleMapComposable
fun RoutePolyline(points: List<LatLng>) {
    if (points.size >= 2) {
        Polyline(
            points = points,
            color = RouteColor,
            width = 12f,
            geodesic = true
        )
    }
}
