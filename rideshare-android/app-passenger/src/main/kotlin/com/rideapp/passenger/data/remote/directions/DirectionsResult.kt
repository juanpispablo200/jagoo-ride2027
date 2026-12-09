package com.rideapp.passenger.data.remote.directions

/**
 * Resultado de la llamada a la Directions API de Google Maps.
 * [routePoints] contiene los puntos decodificados de la polilínea overview.
 */
data class DirectionsResult(
    val distanceKm: Double,
    val durationMin: Double,
    val encodedPolyline: String
)
