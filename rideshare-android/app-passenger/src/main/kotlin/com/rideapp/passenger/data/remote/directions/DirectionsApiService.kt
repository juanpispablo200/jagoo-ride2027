package com.rideapp.passenger.data.remote.directions

import com.rideapp.passenger.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

/**
 * Llama a la Directions API de Google Maps vía HTTP REST para obtener
 * distancia (km), duración (min) y polilínea encodificada de la ruta.
 * La API key se lee exclusivamente de [BuildConfig.GOOGLE_MAPS_API_KEY].
 */
class DirectionsApiService @Inject constructor(
    private val httpClient: HttpClient
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getDirections(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double
    ): Result<DirectionsResult> = withContext(Dispatchers.IO) {
        runCatching {
            val responseText: String = httpClient.get(
                "https://maps.googleapis.com/maps/api/directions/json"
            ) {
                parameter("origin", "$originLat,$originLng")
                parameter("destination", "$destLat,$destLng")
                parameter("key", BuildConfig.GOOGLE_MAPS_API_KEY)
            }.bodyAsText()

            val root = json.parseToJsonElement(responseText).jsonObject
            val status = root["status"]?.jsonPrimitive?.content ?: "UNKNOWN"
            check(status == "OK") { "Directions API error: $status" }

            val leg = root["routes"]!!
                .jsonArray[0]
                .jsonObject["legs"]!!
                .jsonArray[0]
                .jsonObject

            val distanceMeters = leg["distance"]!!.jsonObject["value"]!!.jsonPrimitive.double
            val durationSeconds = leg["duration"]!!.jsonObject["value"]!!.jsonPrimitive.double

            val encodedPolyline = root["routes"]!!
                .jsonArray[0]
                .jsonObject["overview_polyline"]!!
                .jsonObject["points"]!!
                .jsonPrimitive.content

            DirectionsResult(
                distanceKm = distanceMeters / 1000.0,
                durationMin = durationSeconds / 60.0,
                encodedPolyline = encodedPolyline
            )
        }
    }
}
