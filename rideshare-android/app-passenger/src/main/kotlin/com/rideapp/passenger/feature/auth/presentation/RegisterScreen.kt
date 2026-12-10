package com.rideapp.passenger.feature.auth.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rideapp.core.ui.components.ErrorMessage
import com.rideapp.core.ui.components.LoadingOverlay
import com.rideapp.core.ui.components.RideAppButton
import com.rideapp.core.ui.components.RideAppTextField
import com.rideapp.core.ui.validateEmail
import com.rideapp.core.ui.validateFullName
import com.rideapp.core.ui.validatePassword
import com.rideapp.core.ui.validatePasswordConfirmation
import com.rideapp.core.ui.validatePhone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit,
    presetPhone: String = "",
    viewModel: AuthViewModel = hiltViewModel()
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable(presetPhone) { mutableStateOf(presetPhone) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    var fullNameError by rememberSaveable { mutableStateOf<String?>(null) }
    var phoneError by rememberSaveable { mutableStateOf<String?>(null) }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmPasswordError by rememberSaveable { mutableStateOf<String?>(null) }
    var globalError by rememberSaveable { mutableStateOf<String?>(null) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isLoading = uiState is AuthUiState.Loading

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is AuthNavEvent.NavigateToHome -> onNavigateToHome()
                is AuthNavEvent.ShowError -> globalError = event.message
                else -> Unit
            }
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Error) {
            globalError = (uiState as AuthUiState.Error).message
        }
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onNavigateToLogin) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color(0xFF111C18),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState())
                .imePadding(),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(Modifier.height(8.dp))

            Text(
                text = "Crear cuenta",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF111C18),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Completa tus datos para pedir taxi o moto en Loja.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF6B7280),
            )

            Spacer(Modifier.height(24.dp))

            RideAppTextField(
                value = fullName,
                onValueChange = { fullName = it; fullNameError = null; globalError = null },
                label = "Nombre completo",
                errorMessage = fullNameError,
                imeAction = ImeAction.Next
            )

            Spacer(Modifier.height(12.dp))

            RideAppTextField(
                value = phone,
                onValueChange = { phone = it; phoneError = null; globalError = null },
                label = "Teléfono (+593...)",
                errorMessage = phoneError,
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            )

            Spacer(Modifier.height(12.dp))

            RideAppTextField(
                value = email,
                onValueChange = { email = it; emailError = null; globalError = null },
                label = "Correo electrónico",
                errorMessage = emailError,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            )

            Spacer(Modifier.height(12.dp))

            RideAppTextField(
                value = password,
                onValueChange = { password = it; passwordError = null; globalError = null },
                label = "Contraseña",
                errorMessage = passwordError,
                isPassword = true,
                imeAction = ImeAction.Next
            )

            Spacer(Modifier.height(12.dp))

            RideAppTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; confirmPasswordError = null; globalError = null },
                label = "Confirmar contraseña",
                errorMessage = confirmPasswordError,
                isPassword = true,
                imeAction = ImeAction.Done
            )

            if (globalError != null) {
                Spacer(Modifier.height(12.dp))
                ErrorMessage(message = globalError!!)
            }

            Spacer(Modifier.height(24.dp))

            RideAppButton(
                text = "Crear cuenta",
                isLoading = isLoading,
                onClick = {
                    val trimmedPhone = phone.trim()
                    val normalizedPhone = when {
                        trimmedPhone.startsWith("+") -> trimmedPhone
                        trimmedPhone.startsWith("0") && trimmedPhone.length == 10 -> "+593${trimmedPhone.drop(1)}"
                        trimmedPhone.length == 9 -> "+593$trimmedPhone"
                        else -> trimmedPhone
                    }
                    fullNameError = validateFullName(fullName)
                    phoneError = validatePhone(normalizedPhone)
                    emailError = validateEmail(email)
                    passwordError = validatePassword(password)
                    confirmPasswordError = validatePasswordConfirmation(password, confirmPassword)
                    globalError = null
                    if (listOf(fullNameError, phoneError, emailError, passwordError, confirmPasswordError)
                            .all { it == null }
                    ) {
                        viewModel.signUpPassenger(
                            email = email.trim(),
                            password = password,
                            fullName = fullName.trim(),
                            phone = normalizedPhone,
                        )
                    }
                }
            )

            Spacer(Modifier.height(12.dp))

            TextButton(
                onClick = onNavigateToLogin,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("¿Ya tienes cuenta? Inicia sesión")
            }

            Spacer(Modifier.height(24.dp))
        }

        LoadingOverlay(visible = isLoading)
    }
}
