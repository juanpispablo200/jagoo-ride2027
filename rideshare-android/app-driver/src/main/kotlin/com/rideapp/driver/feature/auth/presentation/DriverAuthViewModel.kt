package com.rideapp.driver.feature.auth.presentation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.data.remote.dto.DriverRegistrationData
import com.rideapp.core.domain.model.AuthResult
import com.rideapp.core.data.remote.dto.DriverDto
import com.rideapp.core.domain.model.DriverStatus
import com.rideapp.core.domain.model.User
import com.rideapp.core.domain.model.UserRole
import com.rideapp.core.domain.model.VehicleType
import com.rideapp.core.domain.repository.AuthRepository
import com.rideapp.core.domain.usecase.auth.ResetPasswordUseCase
import com.rideapp.core.domain.usecase.auth.SignInUseCase
import com.rideapp.core.domain.usecase.auth.SignOutUseCase
import com.rideapp.core.domain.usecase.auth.SignUpDriverUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class DriverAuthUiState {
    object Idle : DriverAuthUiState()
    object Loading : DriverAuthUiState()
    data class Success(val user: User) : DriverAuthUiState()
    data class Error(val message: String) : DriverAuthUiState()
}

sealed class DriverNavEvent {
    object NavigateToHome : DriverNavEvent()
    object NavigateToPendingApproval : DriverNavEvent()
    object NavigateToLogin : DriverNavEvent()
    data class ShowError(val message: String) : DriverNavEvent()
}

@HiltViewModel
class DriverAuthViewModel @Inject constructor(
    private val signInUseCase: SignInUseCase,
    private val signUpDriverUseCase: SignUpDriverUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val resetPasswordUseCase: ResetPasswordUseCase,
    private val supabase: SupabaseClient,
    authRepository: AuthRepository,
) : ViewModel() {

    val activeSessionUser: StateFlow<User?> = authRepository.getCurrentUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun restoreSessionIfDriver(user: User) {
        if (user.role != UserRole.DRIVER) return
        viewModelScope.launch {
            checkDriverStatus(user)
        }
    }

    private val _uiState = MutableStateFlow<DriverAuthUiState>(DriverAuthUiState.Idle)
    val uiState: StateFlow<DriverAuthUiState> = _uiState.asStateFlow()

    private val _navEvents = Channel<DriverNavEvent>(Channel.BUFFERED)
    val navEvents = _navEvents.receiveAsFlow()

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _uiState.value = DriverAuthUiState.Loading
            when (val result = signInUseCase(email, password)) {
                is AuthResult.Success -> {
                    val user = result.data
                    _uiState.value = DriverAuthUiState.Success(user)
                    when (user.role) {
                        UserRole.DRIVER -> checkDriverStatus(user)
                        UserRole.PASSENGER -> _navEvents.send(DriverNavEvent.ShowError("Usa la app de pasajeros"))
                        UserRole.ADMIN -> _navEvents.send(DriverNavEvent.ShowError("Panel de administración en web"))
                    }
                }
                is AuthResult.Error -> _uiState.value = DriverAuthUiState.Error(result.message)
                is AuthResult.Loading -> Unit
            }
        }
    }

    private suspend fun checkDriverStatus(user: User) {
        runCatching {
            val drivers = supabase.postgrest
                .from("drivers")
                .select { filter { eq("profile_id", user.id) } }
                .decodeList<DriverDto>()

            val driver = drivers.firstOrNull()?.toDomain()
            when {
                driver == null -> _navEvents.send(DriverNavEvent.ShowError("No se encontró el perfil de conductor"))
                driver.status == DriverStatus.APPROVED -> _navEvents.send(DriverNavEvent.NavigateToHome)
                driver.status == DriverStatus.PENDING -> _navEvents.send(DriverNavEvent.NavigateToPendingApproval)
                driver.status == DriverStatus.BLOCKED -> _navEvents.send(
                    DriverNavEvent.ShowError("Tu cuenta ha sido bloqueada. Contacta soporte")
                )
            }
        }.onFailure {
            _navEvents.send(DriverNavEvent.ShowError("Error al verificar el estado de tu cuenta"))
        }
    }

    fun registerDriver(
        email: String,
        password: String,
        fullName: String,
        phone: String,
        vehicleType: VehicleType,
        licensePlate: String,
        vehicleBrand: String,
        vehicleModel: String,
        vehicleYear: Int?,
        vehicleColor: String?,
        cedulaUri: Uri?,
        licenseUri: Uri?,
        vehiclePhotoUri: Uri?
    ) {
        viewModelScope.launch {
            _uiState.value = DriverAuthUiState.Loading
            val data = DriverRegistrationData(
                email = email,
                password = password,
                fullName = fullName,
                phone = phone,
                vehicleType = vehicleType,
                licensePlate = licensePlate,
                vehicleBrand = vehicleBrand,
                vehicleModel = vehicleModel,
                vehicleYear = vehicleYear,
                vehicleColor = vehicleColor,
                cedulaUri = cedulaUri,
                licenseUri = licenseUri,
                vehiclePhotoUri = vehiclePhotoUri
            )
            when (val result = signUpDriverUseCase(data)) {
                is AuthResult.Success -> {
                    _uiState.value = DriverAuthUiState.Success(result.data)
                    _navEvents.send(DriverNavEvent.NavigateToPendingApproval)
                }
                is AuthResult.Error -> _uiState.value = DriverAuthUiState.Error(result.message)
                is AuthResult.Loading -> Unit
            }
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            _uiState.value = DriverAuthUiState.Loading
            when (val result = resetPasswordUseCase(email.trim())) {
                is AuthResult.Success -> {
                    _uiState.value = DriverAuthUiState.Idle
                    _navEvents.send(
                        DriverNavEvent.ShowError("Te enviamos un enlace para restablecer tu contraseña.")
                    )
                }
                is AuthResult.Error -> _uiState.value = DriverAuthUiState.Error(result.message)
                is AuthResult.Loading -> Unit
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            signOutUseCase()
            _navEvents.send(DriverNavEvent.NavigateToLogin)
        }
    }

    fun clearError() {
        _uiState.value = DriverAuthUiState.Idle
    }
}
