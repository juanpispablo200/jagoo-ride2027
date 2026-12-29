package com.rideapp.passenger.feature.home

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.messaging.FirebaseMessaging
import com.rideapp.core.data.local.preferences.RecentDestinationsPreferences
import com.rideapp.core.data.repository.AdCampaignRepository
import com.rideapp.core.domain.usecase.auth.GetCurrentUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val recentDestinationsPreferences: RecentDestinationsPreferences,
    private val supabase: SupabaseClient,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val adCampaignRepository = AdCampaignRepository(supabase)

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadUserName()
        loadRecentDestinations()
        loadActiveAds()
        syncFcmToken()
        loadNearbyTaxis(-0.9938, -77.8129)
    }

    private fun loadActiveAds() {
        viewModelScope.launch {
            val ads = adCampaignRepository.getActiveCampaigns(
                placement = "passenger_home",
                audience = "passenger",
            )
            _uiState.update { it.copy(ads = ads) }
        }
    }

    fun trackAdImpression(adId: String) {
        viewModelScope.launch { adCampaignRepository.trackImpression(adId) }
    }

    fun trackAdClick(adId: String) {
        viewModelScope.launch { adCampaignRepository.trackClick(adId) }
    }

    private fun syncFcmToken() {
        viewModelScope.launch {
            runCatching {
                val uid = supabase.auth.currentUserOrNull()?.id ?: return@runCatching
                val fcmToken = FirebaseMessaging.getInstance().token.await()
                supabase.postgrest["profiles"].update(mapOf("fcm_token" to fcmToken)) {
                    filter { eq("id", uid) }
                }
            }
        }
    }

    private fun loadUserName() {
        viewModelScope.launch {
            getCurrentUserUseCase().collect { user ->
                _uiState.update { it.copy(userName = user?.fullName ?: "") }
            }
        }
    }

    private fun loadRecentDestinations() {
        viewModelScope.launch {
            recentDestinationsPreferences.destinationsFlow.collect { destinations ->
                _uiState.update { it.copy(recentDestinations = destinations) }
            }
        }
    }

    fun loadNearbyTaxis(lat: Double, lng: Double) {
        viewModelScope.launch {
            val taxis = runCatching {
                supabase.postgrest.rpc(
                    function = "get_nearby_available_taxis",
                    parameters = buildJsonObject {
                        put("p_lat", lat)
                        put("p_lng", lng)
                        put("p_radius_km", 10.0)
                        put("p_limit", 12)
                    },
                ).decodeList<JsonObject>().mapNotNull { row ->
                    val id = row["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                    val tLat = row["current_lat"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                    val tLng = row["current_lng"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                    val distKm = row["distance_km"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                    val plate = row["license_plate"]?.jsonPrimitive?.contentOrNull ?: "Taxi"
                    HomeNearbyTaxi(
                        id = id,
                        lat = tLat,
                        lng = tLng,
                        distanceKm = distKm,
                        licensePlate = plate,
                    )
                }
            }.getOrDefault(emptyList())
            _uiState.update { it.copy(nearbyTaxis = taxis) }
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation() {
        viewModelScope.launch {
            runCatching {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cancellationSource = CancellationTokenSource()
                val location = client.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationSource.token,
                ).await()
                if (location != null) {
                    val lat = location.latitude
                    val lng = location.longitude
                    _uiState.update { it.copy(passengerLat = lat, passengerLng = lng) }
                    loadNearbyTaxis(lat, lng)
                    resolvePickupAddress(lat, lng)
                }
            }
        }
    }

    private fun resolvePickupAddress(lat: Double, lng: Double) {
        viewModelScope.launch {
            val label = withContext(Dispatchers.IO) {
                runCatching {
                    @Suppress("DEPRECATION")
                    val list = Geocoder(context, Locale("es", "EC")).getFromLocation(lat, lng, 1)
                    val addr = list?.firstOrNull()
                    val street = listOfNotNull(addr?.thoroughfare, addr?.subLocality)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                    street.ifBlank { addr?.locality ?: "Tena, Napo" }
                }.getOrDefault("Tu ubicación en Tena")
            }
            _uiState.update { it.copy(pickupLabel = label) }
        }
    }
}
