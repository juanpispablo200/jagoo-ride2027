package com.rideapp.passenger.feature.pick_location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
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

data class PickLocationUiState(
    val selectedLat: Double = -0.9938,
    val selectedLng: Double = -77.8129,
    val address: String = "Parque Central, Tena",
    val isLoadingAddress: Boolean = false,
    val userLat: Double? = null,
    val userLng: Double? = null,
)

@HiltViewModel
class PickLocationViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PickLocationUiState())
    val uiState: StateFlow<PickLocationUiState> = _uiState.asStateFlow()

    private var geocodeJob: Job? = null

    init {
        fetchUserLocation()
    }

    @SuppressLint("MissingPermission")
    fun fetchUserLocation() {
        viewModelScope.launch {
            runCatching {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val token = CancellationTokenSource()
                val loc = client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token).await()
                if (loc != null) {
                    _uiState.update {
                        it.copy(
                            selectedLat = loc.latitude,
                            selectedLng = loc.longitude,
                            userLat = loc.latitude,
                            userLng = loc.longitude,
                        )
                    }
                    reverseGeocode(loc.latitude, loc.longitude)
                }
            }
        }
    }

    fun onMapMoved(target: LatLng) {
        _uiState.update {
            it.copy(
                selectedLat = target.latitude,
                selectedLng = target.longitude,
                isLoadingAddress = true,
            )
        }
        geocodeJob?.cancel()
        geocodeJob = viewModelScope.launch {
            delay(350)
            reverseGeocode(target.latitude, target.longitude)
        }
    }

    private suspend fun reverseGeocode(lat: Double, lng: Double) {
        val resolved = withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale("es", "EC"))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lng, 1) { list ->
                            cont.resume(list.firstOrNull()?.getAddressLine(0))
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
                address = resolved?.takeIf { s -> s.isNotBlank() }
                    ?: String.format(Locale.US, "Punto en Tena (%.4f, %.4f)", lat, lng),
                isLoadingAddress = false,
            )
        }
    }
}
