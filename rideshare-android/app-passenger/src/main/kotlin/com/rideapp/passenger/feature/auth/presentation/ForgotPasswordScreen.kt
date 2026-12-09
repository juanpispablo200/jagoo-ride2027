package com.rideapp.passenger.feature.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rideapp.core.ui.components.ErrorMessage
import com.rideapp.core.ui.components.LoadingOverlay
import com.rideapp.core.ui.components.RideAppButton
import com.rideapp.core.ui.components.RideAppTextField
import com.rideapp.core.ui.components.RideAppTopBar
import com.rideapp.core.ui.validateEmail

@Composable
fun ForgotPasswordScreen(
    onNavigateBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    var email by rememberSaveable { mutableStateOf("") }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var successMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var globalError by rememberSaveable { mutableStateOf<String?>(null) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isLoading = uiState is AuthUiState.Loading

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is AuthNavEvent.ShowError -> {
                    // "ShowError" is reused to deliver the success message in this screen.
                    successMessage = event.message
                    globalError = null
                }
                else -> Unit
            }
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Error) {
            globalError = (uiState as AuthUiState.Error).message
            successMessage = null
        }
    }

    Scaffold(
        topBar = { RideAppTopBar(title = "Recuperar contraseña", onNavigateBack = onNavigateBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState())
                .imePadding(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))

            Text(
                text = "Ingresa tu email y te enviaremos un enlace para restablecer tu contraseña.",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(24.dp))

            RideAppTextField(
                value = email,
                onValueChange = {
                    email = it
                    emailError = null
                    globalError = null
                    successMessage = null
                },
                label = "Email",
                errorMessage = emailError,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done
            )

            if (globalError != null) {
                Spacer(Modifier.height(12.dp))
                ErrorMessage(message = globalError!!)
            }

            if (successMessage != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = successMessage!!,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(24.dp))

            RideAppButton(
                text = "Enviar enlace",
                isLoading = isLoading,
                onClick = {
                    emailError = validateEmail(email)
                    if (emailError == null) {
                        viewModel.resetPassword(email)
                    }
                }
            )
        }

        LoadingOverlay(visible = isLoading)
    }
}
