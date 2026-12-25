package com.rideapp.passenger.feature.home

import android.annotation.SuppressLint
import android.content.Context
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val recentDestinationsPreferences: RecentDestinationsPreferences,
    private val supabase: SupabaseClient,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val adCampaignRepository = AdCampaignRepository(supabase)

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadUserName()
        loadRecentDestinations()
        loadActiveAds()
        syncFcmToken()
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

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation() {
        viewModelScope.launch {
            runCatching {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cancellationSource = CancellationTokenSource()
                val location = client.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationSource.token
                ).await()
                if (location != null) {
                    _uiState.update { it.copy(passengerLat = location.latitude, passengerLng = location.longitude) }
                }
            }
        }
    }
}
