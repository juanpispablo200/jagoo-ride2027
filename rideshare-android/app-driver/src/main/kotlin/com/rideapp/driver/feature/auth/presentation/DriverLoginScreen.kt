package com.rideapp.driver.feature.auth.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rideapp.core.ui.components.ErrorMessage
import com.rideapp.core.ui.components.LoadingOverlay
import com.rideapp.core.ui.components.RideAppButton
import com.rideapp.core.ui.components.RideAppTextField
import com.rideapp.core.ui.theme.OnBackgroundLight
import com.rideapp.core.ui.theme.Primary
import com.rideapp.core.ui.theme.PrimaryContainer
import com.rideapp.core.ui.theme.TextSecondary
import com.rideapp.core.ui.validateEmail
import com.rideapp.core.ui.validatePassword
import com.rideapp.driver.R

@Composable
fun DriverLoginScreen(
    onNavigateToRegister: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToPendingApproval: () -> Unit,
    viewModel: DriverAuthViewModel = hiltViewModel(),
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
    var globalError by rememberSaveable { mutableStateOf<String?>(null) }
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }
    var forgotEmail by rememberSaveable { mutableStateOf("") }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .imePadding(),
        ) {
            // Cabecera institucional limpia (GAD Municipal de Tena)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF005A2B))
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.tena_se_mueve_mark),
                            contentDescription = "Logo Tena Se Mueve",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.padding(6.dp),
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.tena_escudo),
                        contentDescription = "Escudo GAD Municipal de Tena",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(46.dp),
                    )
                }
                Text(
                    text = "TENA SE MUEVE · CONDUCTOR",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF2B705),
                    letterSpacing = 1.2.sp,
                )
                Text(
                    text = "Bienvenido, conductor",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Text(
                    text = "Acceso exclusivo para taxistas habilitados · GAD Municipal de Tena",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {

            RideAppTextField(
                value = email,
                onValueChange = { email = it; emailError = null; globalError = null },
                label = "Correo electrónico",
                errorMessage = emailError,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
            )

            Spacer(Modifier.height(14.dp))

            RideAppTextField(
                value = password,
                onValueChange = { password = it; passwordError = null; globalError = null },
                label = "Contraseña",
                errorMessage = passwordError,
                isPassword = true,
                imeAction = ImeAction.Done,
            )

            if (globalError != null) {
                Spacer(Modifier.height(12.dp))
                ErrorMessage(message = globalError!!)
            }

            Spacer(Modifier.height(22.dp))

            RideAppButton(
                text = "Iniciar sesión",
                isLoading = isLoading,
                onClick = {
                    emailError = validateEmail(email)
                    passwordError = validatePassword(password)
                    globalError = null
                    if (emailError == null && passwordError == null) {
                        viewModel.signIn(email.trim(), password)
                    }
                },
            )

            Spacer(Modifier.height(10.dp))

            TextButton(
                onClick = {
                    forgotEmail = email
                    showForgotDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "¿Olvidaste tu contraseña?",
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium,
                )
            }

            TextButton(
                onClick = onNavigateToRegister,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "¿No tienes cuenta? Regístrate como conductor",
                    color = Primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            }
        }

        if (showForgotDialog) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showForgotDialog = false },
                title = { Text("Restablecer contraseña") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Ingresa tu correo y te enviaremos un enlace de recuperación.",
                            fontSize = 13.sp,
                            color = TextSecondary,
                        )
                        RideAppTextField(
                            value = forgotEmail,
                            onValueChange = { forgotEmail = it },
                            label = "Correo electrónico",
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done,
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (validateEmail(forgotEmail) == null) {
                                showForgotDialog = false
                                viewModel.resetPassword(forgotEmail)
                            }
                        }
                    ) {
                        Text("Enviar", color = Primary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showForgotDialog = false }) {
                        Text("Cancelar")
                    }
                },
            )
        }

        LoadingOverlay(visible = isLoading)
    }
}
