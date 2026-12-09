package com.rideapp.driver.feature.auth.presentation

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.rideapp.core.ui.validateEmail
import com.rideapp.core.ui.validatePassword

@Composable
fun DriverLoginScreen(
    onNavigateToRegister: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToPendingApproval: () -> Unit,
    viewModel: DriverAuthViewModel = hiltViewModel()
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
    var globalError by rememberSaveable { mutableStateOf<String?>(null) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isLoading = uiState is DriverAuthUiState.Loading

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is DriverNavEvent.NavigateToHome -> onNavigateToHome()
                is DriverNavEvent.NavigateToPendingApproval -> onNavigateToPendingApproval()
                is DriverNavEvent.ShowError -> globalError = event.message
                else -> Unit
            }
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is DriverAuthUiState.Error) {
            globalError = (uiState as DriverAuthUiState.Error).message
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState())
                .imePadding(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Iniciar sesión",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "App del conductor",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )

            Spacer(Modifier.height(32.dp))

            RideAppTextField(
                value = email,
                onValueChange = { email = it; emailError = null; globalError = null },
                label = "Email",
                errorMessage = emailError,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            )

            Spacer(Modifier.height(16.dp))

            RideAppTextField(
                value = password,
                onValueChange = { password = it; passwordError = null; globalError = null },
                label = "Contraseña",
                errorMessage = passwordError,
                isPassword = true,
                imeAction = ImeAction.Done
            )

            if (globalError != null) {
                Spacer(Modifier.height(12.dp))
                ErrorMessage(message = globalError!!)
            }

            Spacer(Modifier.height(24.dp))

            RideAppButton(
                text = "Iniciar sesión",
                isLoading = isLoading,
                onClick = {
                    emailError = validateEmail(email)
                    passwordError = validatePassword(password)
                    globalError = null
                    if (emailError == null && passwordError == null) {
                        viewModel.signIn(email, password)
                    }
                }
            )

            Spacer(Modifier.height(12.dp))

            TextButton(onClick = onNavigateToRegister) {
                Text("¿No tienes cuenta? Regístrate como conductor")
            }
        }

        LoadingOverlay(visible = isLoading)
    }
}
