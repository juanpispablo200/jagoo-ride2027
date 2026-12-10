package com.rideapp.passenger.feature.search_destination

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.rideapp.core.data.local.preferences.RecentDestinationsPreferences
import com.rideapp.core.domain.model.RecentDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.resume

data class SelectedDestination(
    val pickupLat: Double,
    val pickupLng: Double,
    val pickupAddress: String,
    val name: String,
    val lat: Double,
    val lng: Double,
)

@HiltViewModel
class SearchDestinationViewModel @Inject constructor(
    private val recentDestinationsPreferences: RecentDestinationsPreferences,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchDestinationUiState())
    val uiState: StateFlow<SearchDestinationUiState> = _uiState.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<SelectedDestination>()
    val navigationEvent: SharedFlow<SelectedDestination> = _navigationEvent.asSharedFlow()

    private var debounceJob: Job? = null

    init {
        loadRecentDestinations()
        fetchPickupLocation()
    }

    private fun loadRecentDestinations() {
        viewModelScope.launch {
            recentDestinationsPreferences.destinationsFlow.collect { destinations ->
                _uiState.update { it.copy(recentDestinations = destinations) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchPickupLocation() {
        viewModelScope.launch {
            runCatching {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val token = CancellationTokenSource()
                val loc = client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, token.token).await()
                    ?: client.lastLocation.await()
                if (loc != null) {
                    val address = reverseGeocode(loc.latitude, loc.longitude)
                    _uiState.update {
                        it.copy(
                            pickupLat = loc.latitude,
                            pickupLng = loc.longitude,
                            pickupAddress = address ?: "Ubicación actual · Loja",
                        )
                    }
                }
            }
        }
    }

    private suspend fun reverseGeocode(lat: Double, lng: Double): String? = withContext(Dispatchers.IO) {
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

    fun toggleFavorite(name: String) {
        _uiState.update { state ->
            val next = if (name in state.favoriteNames) state.favoriteNames - name else state.favoriteNames + name
            state.copy(favoriteNames = next)
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query, error = null) }
        debounceJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(suggestions = emptyList(), isLoading = false) }
            return
        }
        debounceJob = viewModelScope.launch {
            delay(280)
            _uiState.update { it.copy(isLoading = true) }
            runCatching {
                val client = Places.createClient(context)
                val request = FindAutocompletePredictionsRequest.builder()
                    .setQuery(query)
                    .setCountries(listOf("EC"))
                    .build()
                val response = client.findAutocompletePredictions(request).await()
                _uiState.update {
                    it.copy(suggestions = response.autocompletePredictions, isLoading = false)
                }
            }.onFailure {
                _uiState.update {
                    it.copy(isLoading = false, suggestions = emptyList(), error = null)
                }
            }
        }
    }

    fun onDestinationSelected(prediction: AutocompletePrediction) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val client = Places.createClient(context)
                val fields = listOf(Place.Field.LAT_LNG, Place.Field.NAME)
                val request = FetchPlaceRequest.newInstance(prediction.placeId, fields)
                val response = client.fetchPlace(request).await()
                val place = response.place
                val latLng = place.latLng ?: error("Sin coordenadas")
                val name = place.name ?: prediction.getPrimaryText(null).toString()

                recentDestinationsPreferences.addDestination(
                    RecentDestination(
                        name = name,
                        lat = latLng.latitude,
                        lng = latLng.longitude,
                        address = prediction.getSecondaryText(null).toString(),
                    )
                )

                val state = _uiState.value
                _uiState.update { it.copy(isLoading = false) }
                _navigationEvent.emit(
                    SelectedDestination(
                        pickupLat = state.pickupLat,
                        pickupLng = state.pickupLng,
                        pickupAddress = state.pickupAddress,
                        name = name,
                        lat = latLng.latitude,
                        lng = latLng.longitude,
                    )
                )
            }.onFailure {
                _uiState.update { it.copy(isLoading = false, error = "No se pudo obtener las coordenadas del destino") }
            }
        }
    }

    fun onLocalDestinationSelected(name: String, address: String, lat: Double, lng: Double) {
        viewModelScope.launch {
            runCatching {
                recentDestinationsPreferences.addDestination(
                    RecentDestination(name = name, lat = lat, lng = lng, address = address)
                )
            }
            val state = _uiState.value
            _navigationEvent.emit(
                SelectedDestination(
                    pickupLat = state.pickupLat,
                    pickupLng = state.pickupLng,
                    pickupAddress = state.pickupAddress,
                    name = name,
                    lat = lat,
                    lng = lng,
                )
            )
        }
    }

    fun onRecentDestinationSelected(dest: RecentDestination) {
        onLocalDestinationSelected(dest.name, dest.address, dest.lat, dest.lng)
    }
}
