package com.rideapp.driver.feature.rating

import com.rideapp.core.util.toUserFriendlyMessage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.usecase.rating.SubmitRatingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DriverRatingViewModel @Inject constructor(
    private val submitRatingUseCase: SubmitRatingUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DriverRatingUiState())
    val uiState: StateFlow<DriverRatingUiState> = _uiState

    fun setStars(stars: Int) {
        _uiState.update { it.copy(stars = stars) }
    }

    fun setComment(comment: String) {
        _uiState.update { it.copy(comment = comment) }
    }

    fun submitRating(tripId: String, passengerProfileId: String) {
        val stars = _uiState.value.stars
        if (stars == 0) return
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            submitRatingUseCase(
                tripId = tripId,
                ratedUserId = passengerProfileId,
                stars = stars,
                comment = _uiState.value.comment.takeIf { it.isNotBlank() },
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, isSubmitted = true) }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.toUserFriendlyMessage()) }
                }
            )
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
