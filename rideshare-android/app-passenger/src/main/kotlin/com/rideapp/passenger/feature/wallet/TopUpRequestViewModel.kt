package com.rideapp.passenger.feature.wallet

import com.rideapp.core.util.toUserFriendlyMessage

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.model.JagooBankAccount
import com.rideapp.core.domain.repository.TopUpRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TopUpRequestUiState(
    val amountText: String = "10",
    val amountError: String? = null,
    val method: String = "Transferencia bancaria",
    val reference: String = "",
    val receiptUri: Uri? = null,
    val bankAccounts: List<JagooBankAccount> = emptyList(),
    val maxRecharge: Double = 100.0,
    val isLoadingSettings: Boolean = true,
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

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            topUpRepository.getWalletSettings()
                .onSuccess { settings ->
                    _uiState.update {
                        it.copy(
                            isLoadingSettings = false,
                            bankAccounts = settings.bankAccounts,
                            maxRecharge = settings.maxRecharge,
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isLoadingSettings = false,
                            bankAccounts = listOf(
                                JagooBankAccount(
                                    bank = "Banco Pichincha",
                                    accountType = "Corriente",
                                    accountNumber = "2200012345",
                                    holderName = "Jagoo Ride Ecuador",
                                )
                            ),
                        )
                    }
                }
        }
    }

    fun setAmount(text: String) {
        val max = _uiState.value.maxRecharge
        val parsed = text.toDoubleOrNull()
        val error = when {
            text.isBlank() -> null
            parsed == null -> "Ingresa un monto válido"
            parsed <= 0.0 -> "El monto debe ser mayor a \$0.00"
            parsed > max -> "El monto máximo por recarga es \$%.2f".format(max)
            else -> null
        }
        _uiState.update { it.copy(amountText = text, amountError = error, error = null) }
    }

    fun setMethod(method: String) {
        _uiState.update { it.copy(method = method, error = null) }
    }

    fun setReference(ref: String) {
        _uiState.update { it.copy(reference = ref, error = null) }
    }

    fun setReceiptUri(uri: Uri?) {
        _uiState.update { it.copy(receiptUri = uri, error = null) }
    }

    fun submitRequest(receiptBytes: ByteArray?, fileExtension: String = "jpg") {
        val state = _uiState.value
        val amount = state.amountText.toDoubleOrNull()
        if (amount == null || amount <= 0.0 || amount > state.maxRecharge) {
            _uiState.update { it.copy(error = "Ingresa un monto válido (máximo \$%.2f)".format(state.maxRecharge)) }
            return
        }
        if (state.reference.trim().length < 3) {
            _uiState.update { it.copy(error = "Ingresa el número de referencia o comprobante") }
            return
        }
        if (receiptBytes == null || receiptBytes.isEmpty()) {
            _uiState.update { it.copy(error = "Sube la foto del comprobante para continuar") }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val uploadResult = topUpRepository.uploadReceipt(receiptBytes, fileExtension)
            val receiptPath = uploadResult.getOrElse { e ->
                _uiState.update { it.copy(isLoading = false, error = "No se pudo subir el comprobante: ${e.toUserFriendlyMessage()}") }
                return@launch
            }

            topUpRepository.submitTopUpRequest(
                amount = amount,
                method = state.method,
                reference = state.reference.trim(),
                receiptUrl = receiptPath,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, isSubmitted = true) }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.toUserFriendlyMessage("Error al enviar solicitud")) }
                }
            )
        }
    }
}
