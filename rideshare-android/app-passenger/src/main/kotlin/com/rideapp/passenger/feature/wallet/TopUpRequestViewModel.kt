package com.rideapp.passenger.feature.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.repository.TopUpRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TopUpRequestUiState(
    val amountText: String = "",
    val amountError: String? = null,
    val method: String = "Transferencia bancaria",
    val isLoading: Boolean = false,
    val isSubmitted: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class TopUpRequestViewModel @Inject constructor(
    private val topUpRepository: TopUpRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TopUpRequestUiState())
    val uiState: StateFlow<TopUpRequestUiState> = _uiState

    fun setAmount(text: String) {
        val error = when {
            text.isBlank() -> null
            text.toDoubleOrNull() == null -> "Ingresa un monto válido"
            text.toDouble() < 1.00 -> "El monto mínimo es \$1.00"
            text.toDouble() > 100.00 -> "El monto máximo es \$100.00"
            else -> null
        }
        _uiState.update { it.copy(amountText = text, amountError = error) }
    }

    fun setMethod(method: String) {
        _uiState.update { it.copy(method = method) }
    }

    fun submitRequest() {
        val amount = _uiState.value.amountText.toDoubleOrNull() ?: return
        if (amount < 1.00 || amount > 100.00) return

        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            topUpRepository.submitTopUpRequest(amount, _uiState.value.method)
                .fold(
                    onSuccess = {
                        _uiState.update { it.copy(isLoading = false, isSubmitted = true) }
                    },
                    onFailure = { e ->
                        _uiState.update { it.copy(isLoading = false, error = e.message) }
                    }
                )
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
