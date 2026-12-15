package com.rideapp.passenger.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rideapp.core.domain.model.AuthResult
import com.rideapp.core.domain.model.User
import com.rideapp.core.domain.model.UserRole
import com.rideapp.core.domain.repository.AuthRepository
import com.rideapp.core.domain.usecase.auth.ResetPasswordUseCase
import com.rideapp.core.domain.usecase.auth.SignInUseCase
import com.rideapp.core.domain.usecase.auth.SignUpPassengerUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AuthUiState {
    object Idle : AuthUiState()
    object Loading : AuthUiState()
    data class Success(val user: User) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

sealed class AuthNavEvent {
    object NavigateToHome : AuthNavEvent()
    object NavigateToRegister : AuthNavEvent()
    object NavigateToForgotPassword : AuthNavEvent()
    object NavigateToLogin : AuthNavEvent()
    data class ShowError(val message: String) : AuthNavEvent()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val signInUseCase: SignInUseCase,
    private val signUpPassengerUseCase: SignUpPassengerUseCase,
    private val resetPasswordUseCase: ResetPasswordUseCase,
    authRepository: AuthRepository,
) : ViewModel() {

    val activeSessionUser: StateFlow<User?> = authRepository.getCurrentUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    // Single-shot navigation events
    private val _navEvents = Channel<AuthNavEvent>(Channel.BUFFERED)
    val navEvents = _navEvents.receiveAsFlow()

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            when (val result = signInUseCase(email, password)) {
                is AuthResult.Success -> {
                    _uiState.value = AuthUiState.Success(result.data)
                    when (result.data.role) {
                        UserRole.PASSENGER -> _navEvents.send(AuthNavEvent.NavigateToHome)
                        UserRole.DRIVER -> _navEvents.send(
                            AuthNavEvent.ShowError("Usa la app de conductores")
                        )
                        UserRole.ADMIN -> _navEvents.send(
                            AuthNavEvent.ShowError("Panel de administración en web")
                        )
                    }
                }
                is AuthResult.Error -> {
                    _uiState.value = AuthUiState.Error(result.message)
                }
                is AuthResult.Loading -> Unit
            }
        }
    }

    fun signUpPassenger(
        email: String,
        password: String,
        fullName: String,
        phone: String
    ) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            when (val result = signUpPassengerUseCase(email, password, fullName, phone)) {
                is AuthResult.Success -> {
                    _uiState.value = AuthUiState.Success(result.data)
                    _navEvents.send(AuthNavEvent.NavigateToHome)
                }
                is AuthResult.Error -> {
                    _uiState.value = AuthUiState.Error(result.message)
                }
                is AuthResult.Loading -> Unit
            }
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            when (val result = resetPasswordUseCase(email)) {
                is AuthResult.Success -> {
                    _uiState.value = AuthUiState.Idle
                    _navEvents.send(
                        AuthNavEvent.ShowError(
                            "Revisa tu email, te enviamos un enlace para restablecer tu contraseña"
                        )
                    )
                }
                is AuthResult.Error -> {
                    _uiState.value = AuthUiState.Error(result.message)
                }
                is AuthResult.Loading -> Unit
            }
        }
    }

    fun clearError() {
        _uiState.value = AuthUiState.Idle
    }
}
