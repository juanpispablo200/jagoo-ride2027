package com.rideapp.passenger.feature.select_service

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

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
    private val directionsApiService: DirectionsApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(SelectServiceUiState())
    val uiState: StateFlow<SelectServiceUiState> = _uiState.asStateFlow()

    private val _navEvent = MutableSharedFlow<SelectServiceNavEvent>()
    val navEvent: SharedFlow<SelectServiceNavEvent> = _navEvent.asSharedFlow()

    val pickupLat: Double = savedStateHandle.get<Float>("pickupLat")?.toDouble() ?: 0.0
    val pickupLng: Double = savedStateHandle.get<Float>("pickupLng")?.toDouble() ?: 0.0
    val pickupAddress: String = Uri.decode(savedStateHandle.get<String>("pickupAddress") ?: "")
    val destLat: Double = savedStateHandle.get<Float>("destinationLat")?.toDouble() ?: 0.0
    val destLng: Double = savedStateHandle.get<Float>("destinationLng")?.toDouble() ?: 0.0
    val destName: String = Uri.decode(savedStateHandle.get<String>("destinationName") ?: "")

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            // Cargar en paralelo: ruta, tarifas y saldo
            val directionsDeferred = async {
                directionsApiService.getDirections(pickupLat, pickupLng, destLat, destLng)
            }
            val fareConfigDeferred = async { getFareConfigUseCase() }
            val walletDeferred = async { getWalletBalanceUseCase() }

            val directionsResult = directionsDeferred.await()
            val fareConfigResult = fareConfigDeferred.await()
            val walletResult = walletDeferred.await()

            if (directionsResult.isFailure || fareConfigResult.isFailure) {
                _uiState.update {
                    it.copy(isLoading = false, error = "No se pudo cargar la información de la ruta")
                }
                return@launch
            }

            val directions = directionsResult.getOrThrow()
            // PolyUtil.decode returns List<com.google.android.gms.maps.model.LatLng> directly
            val routePoints = PolyUtil.decode(directions.encodedPolyline)

            val distanceKm = directions.distanceKm
            val durationMin = directions.durationMin
            val walletBalance = walletResult.getOrElse { 0.0 }

            // Calcular tarifas
            val taxiFareResult = calculateFareUseCase(VehicleType.TAXI, distanceKm, durationMin)
            val motoFareResult = calculateFareUseCase(VehicleType.MOTO, distanceKm, durationMin)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    routePoints = routePoints,
                    distanceKm = distanceKm,
                    durationMin = durationMin,
                    taxiFare = taxiFareResult.getOrNull(),
                    motoFare = motoFareResult.getOrNull(),
                    walletBalance = walletBalance
                )
            }
        }
    }

    fun onServiceSelected(vehicleType: VehicleType) {
        _uiState.update { it.copy(selectedVehicleType = vehicleType) }
    }

    fun onPaymentMethodSelected(method: PaymentMethod) {
        _uiState.update { it.copy(selectedPaymentMethod = method) }
    }

    fun onConfirm() {
        val state = _uiState.value
        val vehicleType = state.selectedVehicleType ?: return
        val fare = when (vehicleType) {
            VehicleType.TAXI -> state.taxiFare
            VehicleType.MOTO -> state.motoFare
        } ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingTrip = true) }
            val data = TripCreationData(
                vehicleType = vehicleType,
                originLat = pickupLat,
                originLng = pickupLng,
                originAddress = pickupAddress,
                destinationLat = destLat,
                destinationLng = destLng,
                destinationAddress = destName,
                estimatedDistanceKm = state.distanceKm,
                estimatedDurationMin = state.durationMin,
                calculatedFare = fare,
                paymentMethod = state.selectedPaymentMethod
            )
            createTripUseCase(data)
                .onSuccess { trip ->
                    _uiState.update { it.copy(isCreatingTrip = false) }
                    _navEvent.emit(SelectServiceNavEvent.GoToSearchingDriver(trip.id))
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isCreatingTrip = false, error = "No se pudo crear el viaje: ${e.message}")
                    }
                }
        }
    }
}
