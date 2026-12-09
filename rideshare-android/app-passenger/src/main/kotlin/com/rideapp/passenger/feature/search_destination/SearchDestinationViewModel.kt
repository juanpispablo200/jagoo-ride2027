package com.rideapp.passenger.feature.search_destination

import android.content.Context
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.rideapp.core.data.local.preferences.RecentDestinationsPreferences
import com.rideapp.core.domain.model.RecentDestination
import com.rideapp.passenger.BuildConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
import kotlinx.coroutines.tasks.await
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import javax.inject.Inject

data class SelectedDestination(
    val name: String,
    val lat: Double,
    val lng: Double
)

@HiltViewModel
class SearchDestinationViewModel @Inject constructor(
    private val recentDestinationsPreferences: RecentDestinationsPreferences,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchDestinationUiState())
    val uiState: StateFlow<SearchDestinationUiState> = _uiState.asStateFlow()

    private val _navigationEvent = MutableSharedFlow<SelectedDestination>()
    val navigationEvent: SharedFlow<SelectedDestination> = _navigationEvent.asSharedFlow()

    private var debounceJob: Job? = null

    init {
        // Inicializar Places si aún no está inicializado
        if (!Places.isInitialized()) {
            Places.initialize(context, BuildConfig.GOOGLE_MAPS_API_KEY)
        }
        loadRecentDestinations()
    }

    private fun loadRecentDestinations() {
        viewModelScope.launch {
            recentDestinationsPreferences.destinationsFlow.collect { destinations ->
                _uiState.update { it.copy(recentDestinations = destinations) }
            }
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
            delay(300)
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
            }.onFailure { e ->
                _uiState.update {
                    it.copy(isLoading = false, error = "Error al buscar destino")
                }
            }
        }
    }

    fun onDestinationSelected(prediction: AutocompletePrediction) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching {
                val client = Places.createClient(context)
                val fields = listOf(Place.Field.LAT_LNG, Place.Field.NAME)
                val request = FetchPlaceRequest.newInstance(prediction.placeId, fields)
                val response = client.fetchPlace(request).await()
                val place = response.place
                val latLng = place.latLng ?: error("Sin coordenadas")
                val name = place.name ?: prediction.getPrimaryText(null).toString()

                // Guardar en recientes
                recentDestinationsPreferences.addDestination(
                    RecentDestination(name = name, lat = latLng.latitude, lng = latLng.longitude)
                )

                _uiState.update { it.copy(isLoading = false) }
                _navigationEvent.emit(
                    SelectedDestination(name = name, lat = latLng.latitude, lng = latLng.longitude)
                )
            }.onFailure {
                _uiState.update { it.copy(isLoading = false, error = "No se pudo obtener el destino") }
            }
        }
    }

    fun onRecentDestinationSelected(dest: RecentDestination) {
        viewModelScope.launch {
            _navigationEvent.emit(
                SelectedDestination(name = dest.name, lat = dest.lat, lng = dest.lng)
            )
        }
    }
}
