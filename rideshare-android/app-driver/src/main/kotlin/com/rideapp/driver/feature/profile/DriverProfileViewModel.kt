package com.rideapp.driver.feature.profile

import com.rideapp.core.util.toUserFriendlyMessage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.model.AuthResult
import com.rideapp.core.domain.usecase.auth.GetCurrentUserUseCase
import com.rideapp.core.domain.usecase.auth.SignOutUseCase
import com.rideapp.core.domain.usecase.report.SubmitReportUseCase
import com.rideapp.driver.service.LocationBroadcastService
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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

@Serializable
private data class DriverRatingAvgDto(
    @SerialName("avg_rating") val avgRating: Double = 10.0,
)

data class DriverProfileUiState(
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val avgRating: Double = 10.0,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSubmittingReport: Boolean = false,
    val signedOut: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

@HiltViewModel
class DriverProfileViewModel @Inject constructor(
    private val getCurrentUserUseCase: GetCurrentUserUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val submitReportUseCase: SubmitReportUseCase,
    private val supabase: SupabaseClient,
    @ApplicationContext private val context: android.content.Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DriverProfileUiState(isLoading = true))
    val uiState: StateFlow<DriverProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getCurrentUserUseCase().collect { user ->
                _uiState.update {
                    it.copy(
                        fullName = user?.fullName ?: it.fullName,
                        phone = user?.phone ?: it.phone,
                        email = user?.email ?: it.email,
                        isLoading = false,
                    )
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                val uid = supabase.auth.currentUserOrNull()?.id ?: return@runCatching
                val row = supabase.postgrest["drivers"]
                    .select { filter { eq("profile_id", uid) } }
                    .decodeSingleOrNull<DriverRatingAvgDto>()
                if (row != null) {
                    _uiState.update { it.copy(avgRating = row.avgRating) }
                }
            }
        }
    }

    fun onFullNameChanged(value: String) {
        _uiState.update { it.copy(fullName = value, error = null, message = null) }
    }

    fun onPhoneChanged(value: String) {
        _uiState.update { it.copy(phone = value, error = null, message = null) }
    }

    fun saveProfile() {
        val state = _uiState.value
        val trimmedName = state.fullName.trim()
        if (trimmedName.length < 2) {
            _uiState.update { it.copy(error = "Ingresa un nombre válido") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null, message = null) }
            runCatching {
                val uid = supabase.auth.currentUserOrNull()?.id ?: error("Usuario no autenticado")
                supabase.postgrest["profiles"].update(
                    buildJsonObject {
                        put("full_name", trimmedName)
                        val trimmedPhone = state.phone.trim()
                        if (trimmedPhone.isNotEmpty()) put("phone", trimmedPhone) else put("phone", JsonNull)
                    }
                ) {
                    filter { eq("id", uid) }
                }
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, message = "Perfil actualizado") }
            }.onFailure { e ->
                _uiState.update { it.copy(isSaving = false, error = e.toUserFriendlyMessage("Error al guardar")) }
            }
        }
    }

    fun submitReport(type: String, description: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingReport = true, error = null, message = null) }
            submitReportUseCase(type = type, description = description)
                .onSuccess {
                    _uiState.update {
                        it.copy(isSubmittingReport = false, message = "Reporte enviado al administrador")
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isSubmittingReport = false, error = e.toUserFriendlyMessage("No se pudo enviar el reporte"))
                    }
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                context.stopService(android.content.Intent(context, LocationBroadcastService::class.java))
            }
            // Desconectar conductor antes de cerrar sesión
            runCatching {
                val uid = supabase.auth.currentUserOrNull()?.id
                if (uid != null) {
                    supabase.postgrest["drivers"].update(
                        buildJsonObject { put("is_online", false) }
                    ) {
                        filter { eq("profile_id", uid) }
                    }
                }
            }
            when (val res = signOutUseCase()) {
                is AuthResult.Success -> _uiState.update { it.copy(isLoading = false, signedOut = true) }
                is AuthResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.message) }
                else -> _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
