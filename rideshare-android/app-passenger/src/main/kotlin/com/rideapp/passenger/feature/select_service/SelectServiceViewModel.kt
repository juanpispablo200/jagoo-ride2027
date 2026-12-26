package com.rideapp.passenger.feature.select_service

import com.rideapp.core.util.toUserFriendlyMessage

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import com.rideapp.core.domain.model.PaymentMethod
import com.rideapp.core.domain.model.TripCreationData
import com.rideapp.core.domain.model.VehicleType
import com.rideapp.core.domain.usecase.fare.CalculateFareUseCase
import com.rideapp.core.domain.usecase.fare.GetFareConfigUseCase
import com.rideapp.core.domain.usecase.trip.CreateTripUseCase
import com.rideapp.core.domain.usecase.wallet.GetWalletBalanceUseCase
import com.rideapp.passenger.data.remote.directions.DirectionsApiService
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

sealed class SelectServiceNavEvent {
    data class GoToSearchingDriver(val tripId: String) : SelectServiceNavEvent()
}

@HiltViewModel
class SelectServiceViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getFareConfigUseCase: GetFareConfigUseCase,
    private val calculateFareUseCase: CalculateFareUseCase,
    private val getWalletBalanceUseCase: GetWalletBalanceUseCase,
    private val createTripUseCase: CreateTripUseCase,
    private val directionsApiService: DirectionsApiService,
    private val supabase: SupabaseClient,
) : ViewModel() {

    val pickupLat: Double = savedStateHandle.get<Float>("pickupLat")?.toDouble() ?: -0.9938
    val pickupLng: Double = savedStateHandle.get<Float>("pickupLng")?.toDouble() ?: -77.8129
    val pickupAddress: String = Uri.decode(savedStateHandle.get<String>("pickupAddress") ?: "")
    val destLat: Double = savedStateHandle.get<Float>("destinationLat")?.toDouble() ?: -0.9862
    val destLng: Double = savedStateHandle.get<Float>("destinationLng")?.toDouble() ?: -77.8186
    val destName: String = Uri.decode(savedStateHandle.get<String>("destinationName") ?: "")
    private val preferredVehicle: String = savedStateHandle.get<String>("preferredVehicle") ?: "taxi"

    private val _uiState = MutableStateFlow(
        SelectServiceUiState(
            selectedTier = RideTier.TAXI,
        )
    )
    val uiState: StateFlow<SelectServiceUiState> = _uiState.asStateFlow()

    private val _navEvent = MutableSharedFlow<SelectServiceNavEvent>()
    val navEvent: SharedFlow<SelectServiceNavEvent> = _navEvent.asSharedFlow()

    init {
        loadData()
    }

    fun retryLoad() {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val directionsDeferred = async {
                runCatching {
                    directionsApiService.getDirections(pickupLat, pickupLng, destLat, destLng)
                }.getOrElse { Result.failure(it) }
            }
            val fareConfigDeferred = async { runCatching { getFareConfigUseCase() }.getOrElse { Result.failure(it) } }
            val walletDeferred = async { runCatching { getWalletBalanceUseCase() }.getOrElse { Result.failure(it) } }
            val nearbyTaxisDeferred = async {
                runCatching {
                    supabase.postgrest.rpc(
                        function = "get_nearby_available_taxis",
                        parameters = buildJsonObject {
                            put("p_lat", pickupLat)
                            put("p_lng", pickupLng)
                            put("p_radius_km", 10.0)
                            put("p_limit", 12)
                        },
                    ).decodeList<JsonObject>().mapNotNull { row ->
                        val id = row["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                        val lat = row["current_lat"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                        val lng = row["current_lng"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                        val distKm = row["distance_km"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                        val plate = row["license_plate"]?.jsonPrimitive?.contentOrNull ?: "Taxi"
                        NearbyTaxiMarker(id = id, lat = lat, lng = lng, distanceKm = distKm, licensePlate = plate)
                    }
                }.getOrDefault(emptyList())
            }

            val directionsResult = directionsDeferred.await()
            fareConfigDeferred.await()
            val walletBalance = walletDeferred.await().getOrElse { 0.0 }
            val nearbyTaxis = nearbyTaxisDeferred.await()

            val fallbackDistKm = max(0.8, haversineKm(pickupLat, pickupLng, destLat, destLng) * 1.25)
            val fallbackDurationMin = max(3.0, fallbackDistKm * 2.8)

            val (routePoints, distanceKm, durationMin) = directionsResult.fold(
                onSuccess = { dir ->
                    val decoded = runCatching { PolyUtil.decode(dir.encodedPolyline) }
                        .getOrElse { emptyList() }
                        .ifEmpty { listOf(LatLng(pickupLat, pickupLng), LatLng(destLat, destLng)) }
                    Triple(
                        decoded,
                        dir.distanceKm.takeIf { it > 0.0 } ?: fallbackDistKm,
                        dir.durationMin.takeIf { it > 0.0 } ?: fallbackDurationMin,
                    )
                },
                onFailure = {
                    Triple(
                        listOf(LatLng(pickupLat, pickupLng), LatLng(destLat, destLng)),
                        fallbackDistKm,
                        fallbackDurationMin,
                    )
                },
            )

            val taxiFare = calculateFareUseCase(VehicleType.TAXI, distanceKm, durationMin)
                .getOrNull()
                ?: roundCurrency(max(3.00, 1.50 + distanceKm * 0.70 + durationMin * 0.12))

            val motoFare = calculateFareUseCase(VehicleType.MOTO, distanceKm, durationMin)
                .getOrNull()
                ?: roundCurrency(max(2.00, 1.00 + distanceKm * 0.50 + durationMin * 0.08))

            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = null,
                    routePoints = routePoints,
                    nearbyTaxis = nearbyTaxis,
                    distanceKm = distanceKm,
                    durationMin = durationMin,
                    taxiFare = taxiFare,
                    motoFare = motoFare,
                    walletBalance = walletBalance,
                )
            }
        }
    }

    fun onTierSelected(tier: RideTier) {
        _uiState.update { it.copy(selectedTier = tier, error = null) }
    }

    fun onPaymentMethodSelected(method: PaymentMethod) {
        _uiState.update { it.copy(selectedPaymentMethod = method, error = null) }
    }

    fun onConfirm() {
        val state = _uiState.value
        val fare = state.selectedFare ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingTrip = true, error = null) }
            val data = TripCreationData(
                vehicleType = state.selectedVehicleType,
                originLat = pickupLat,
                originLng = pickupLng,
                originAddress = pickupAddress.ifBlank { "Ubicación actual · Tena" },
                destinationLat = destLat,
                destinationLng = destLng,
                destinationAddress = destName.ifBlank { "Destino en Tena" },
                estimatedDistanceKm = state.distanceKm,
                estimatedDurationMin = state.durationMin,
                calculatedFare = fare,
                paymentMethod = state.selectedPaymentMethod,
            )
            createTripUseCase(data)
                .onSuccess { trip ->
                    _uiState.update { it.copy(isCreatingTrip = false) }
                    _navEvent.emit(SelectServiceNavEvent.GoToSearchingDriver(trip.id))
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isCreatingTrip = false,
                            error = "No se pudo solicitar el viaje: ${e.toUserFriendlyMessage("intenta nuevamente")}",
                        )
                    }
                }
        }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    private fun roundCurrency(value: Double): Double = round(value * 100.0) / 100.0
}
