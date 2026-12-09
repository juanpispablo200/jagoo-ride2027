package com.rideapp.passenger.feature.confirm_pickup

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.resume

@HiltViewModel
class ConfirmPickupViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfirmPickupUiState())
    val uiState: StateFlow<ConfirmPickupUiState> = _uiState.asStateFlow()

    private var geocodeJob: Job? = null

    init {
        val destLat = savedStateHandle.get<Float>("destinationLat")?.toDouble() ?: 0.0
        val destLng = savedStateHandle.get<Float>("destinationLng")?.toDouble() ?: 0.0
        val destName = savedStateHandle.get<String>("destinationName") ?: ""

        _uiState.update {
            it.copy(
                destinationLat = destLat,
                destinationLng = destLng,
                destinationName = destName
            )
        }

        fetchCurrentLocation()
    }

    @SuppressLint("MissingPermission")
    private fun fetchCurrentLocation() {
        viewModelScope.launch {
            runCatching {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cancellationSource = CancellationTokenSource()
                val location = client.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationSource.token
                ).await()
                if (location != null) {
                    _uiState.update {
                        it.copy(pickupLat = location.latitude, pickupLng = location.longitude)
                    }
                    reverseGeocode(location.latitude, location.longitude)
                }
            }
        }
    }

    fun onPickupMoved(latLng: LatLng) {
        _uiState.update { it.copy(pickupLat = latLng.latitude, pickupLng = latLng.longitude) }
        geocodeJob?.cancel()
        geocodeJob = viewModelScope.launch {
            delay(400)
            reverseGeocode(latLng.latitude, latLng.longitude)
        }
    }

    private suspend fun reverseGeocode(lat: Double, lng: Double) {
        _uiState.update { it.copy(isLoadingAddress = true) }
        val address: String? = withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale("es", "EC"))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // API 33+: usar la variante con listener, envuelta en suspendCancellableCoroutine
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lng, 1) { addresses ->
                            cont.resume(addresses.firstOrNull()?.getAddressLine(0))
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()?.getAddressLine(0)
                }
            }.getOrNull()
        }
        _uiState.update {
            it.copy(
                pickupAddress = address ?: String.format(Locale.US, "%.5f, %.5f", lat, lng),
                isLoadingAddress = false
            )
        }
    }
}
