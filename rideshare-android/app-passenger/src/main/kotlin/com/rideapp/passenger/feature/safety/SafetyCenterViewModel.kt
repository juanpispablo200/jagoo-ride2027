package com.rideapp.passenger.feature.safety

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SafetyCenterUiState(
    val pinEnabled: Boolean = true,
    val pinCode: String = "4829",
    val autoShareTrip: Boolean = false,
    val contacts: List<EmergencyContact> = emptyList(),
    val feedbackMessage: String? = null,
)

@HiltViewModel
class SafetyCenterViewModel @Inject constructor(
    private val safetyPreferences: SafetyPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SafetyCenterUiState())
    val uiState: StateFlow<SafetyCenterUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            safetyPreferences.settingsFlow.collect { settings ->
                _uiState.update {
                    it.copy(
                        pinEnabled = settings.pinEnabled,
                        pinCode = settings.pinCode,
                        autoShareTrip = settings.autoShareTrip,
                        contacts = settings.contacts,
                    )
                }
            }
        }
    }

    fun togglePin(enabled: Boolean) {
        viewModelScope.launch {
            safetyPreferences.setPinEnabled(enabled)
            _uiState.update {
                it.copy(
                    feedbackMessage = if (enabled) "Verificación con PIN activada" else "Verificación con PIN desactivada",
                )
            }
        }
    }

    fun updatePin(pin: String) {
        val clean = pin.filter(Char::isDigit)
        if (clean.length != 4) return
        viewModelScope.launch {
            safetyPreferences.setPinCode(clean)
            _uiState.update { it.copy(feedbackMessage = "Nuevo PIN guardado: $clean") }
        }
    }

    fun regeneratePin() {
        viewModelScope.launch {
            val generated = safetyPreferences.regeneratePin()
            _uiState.update { it.copy(feedbackMessage = "PIN actualizado a $generated") }
        }
    }

    fun toggleAutoShare(enabled: Boolean) {
        viewModelScope.launch {
            safetyPreferences.setAutoShareTrip(enabled)
            _uiState.update {
                it.copy(
                    feedbackMessage = if (enabled) "Compartir viaje activado por defecto" else "Compartir viaje automático desactivado",
                )
            }
        }
    }

    fun addContact(name: String, phone: String) {
        if (name.trim().length < 2 || phone.trim().length < 7) return
        viewModelScope.launch {
            safetyPreferences.addContact(name, phone)
            _uiState.update { it.copy(feedbackMessage = "Contacto de emergencia guardado") }
        }
    }

    fun removeContact(id: String) {
        viewModelScope.launch {
            safetyPreferences.removeContact(id)
            _uiState.update { it.copy(feedbackMessage = "Contacto eliminado") }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }
}
