package com.rideapp.passenger.feature.auth.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rideapp.core.ui.components.ErrorMessage
import com.rideapp.core.ui.components.LoadingOverlay
import com.rideapp.core.ui.validateEmail
import com.rideapp.core.ui.validatePassword

private val JagooGreen = Color(0xFF0B5D2E)
private val JagooGreenLight = Color(0xFF13723C)
private val JagooYellow = Color(0xFFFFD600)
private val AuthInk = Color(0xFF111C18)
private val AuthMuted = Color(0xFF5C6E64)
private val AuthBorder = Color(0xFFD6DDD9)
private val AuthSoftBg = Color(0xFFF2F4F3)

@Composable
fun LoginScreen(
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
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

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = AuthInk,
        unfocusedTextColor = AuthInk,
        focusedBorderColor = JagooGreen,
        unfocusedBorderColor = AuthBorder,
        focusedContainerColor = Color(0xFFF4FAF6),
        unfocusedContainerColor = Color.White,
        cursorColor = JagooGreen,
        errorBorderColor = Color(0xFFDC2626),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding(),
        ) {
            // ── Hero verde curvo estilo mockup con ruta punteada + taxi & moto ─
            Surface(
                shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
                color = JagooGreen,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(230.dp),
                ) {
                    // Fondo decorativo de calles y ruta punteada
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Avenidas geométricas sutiles
                        drawLine(
                            color = JagooGreenLight.copy(alpha = 0.45f),
                            start = Offset(w * 0.48f, 0f),
                            end = Offset(w * 0.85f, h * 0.92f),
                            strokeWidth = 28f,
                        )
                        drawLine(
                            color = JagooGreenLight.copy(alpha = 0.45f),
                            start = Offset(w * 0.65f, h * 0.36f),
                            end = Offset(w * 1.02f, h * 0.18f),
                            strokeWidth = 22f,
                        )

                        // Ruta curva punteada blanca
                        val routePath = Path().apply {
                            moveTo(w * 0.56f, h * 0.56f)
                            quadraticBezierTo(w * 0.78f, h * 0.34f, w * 0.90f, h * 0.16f)
                        }
                        drawPath(
                            path = routePath,
                            color = Color.White.copy(alpha = 0.9f),
                            style = Stroke(
                                width = 5f,
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 14f), 0f),
                            ),
                        )
                    }

                    // Punto destino en esquina superior derecha
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 26.dp, end = 24.dp)
                            .size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = JagooYellow,
                                modifier = Modifier.size(12.dp),
                            ) {}
                        }
                    }

                    // Icono flotante Moto
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 62.dp, end = 64.dp)
                            .size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.TwoWheeler,
                                contentDescription = null,
                                tint = JagooGreen,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    // Icono flotante Taxi
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 104.dp, end = 136.dp)
                            .size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = JagooGreen,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    // Logo Jagoo Ride + Título de bienvenida
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.DirectionsCar,
                                        contentDescription = "Jagoo Ride",
                                        tint = JagooGreen,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Jagoo Ride",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Bienvenido de vuelta",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                            Text(
                                text = "Ingresa para pedir tu taxi o moto.",
                                fontSize = 15.sp,
                                color = Color.White.copy(alpha = 0.88f),
                            )
                        }
                    }
                }
            }

            // ── Cuerpo blanco con selector segmentado y formulario ────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
                // Switcher segmentado: Iniciar sesión | Crear cuenta
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AuthSoftBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Iniciar sesión",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AuthInk,
                                )
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onNavigateToRegister),
                        ) {
                            Text(
                                text = "Crear cuenta",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AuthMuted,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Campo Correo
                Text(
                    text = "Correo electrónico",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AuthInk,
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; emailError = null; globalError = null },
                    placeholder = { Text("tu@correo.com", color = AuthMuted.copy(alpha = 0.7f)) },
                    singleLine = true,
                    isError = emailError != null,
                    supportingText = emailError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(14.dp))

                // Campo Contraseña
                Text(
                    text = "Contraseña",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AuthInk,
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; passwordError = null; globalError = null },
                    placeholder = { Text("Tu contraseña", color = AuthMuted.copy(alpha = 0.7f)) },
                    singleLine = true,
                    isError = passwordError != null,
                    supportingText = passwordError?.let { err -> { Text(err) } },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Mostrar contraseña",
                                tint = AuthMuted,
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Link ¿Olvidaste tu contraseña?
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = "¿Olvidaste tu contraseña?",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = JagooGreen,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onNavigateToForgotPassword)
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                    )
                }

                if (globalError != null) {
                    Spacer(Modifier.height(10.dp))
                    ErrorMessage(message = globalError!!)
                }

                Spacer(Modifier.height(18.dp))

                // Botón principal verde Jagoo
                Button(
                    onClick = {
                        emailError = validateEmail(email)
                        passwordError = validatePassword(password)
                        globalError = null
                        if (emailError == null && passwordError == null) {
                            viewModel.signIn(email.trim(), password)
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JagooGreen,
                        contentColor = Color.White,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 54.dp),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = "Iniciar sesión",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(Modifier.height(42.dp))

                // Pie: ¿No tienes cuenta? Crear cuenta
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "¿No tienes cuenta? ",
                        fontSize = 14.sp,
                        color = AuthMuted,
                    )
                    Text(
                        text = "Crear cuenta",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = JagooGreen,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onNavigateToRegister)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }
            }
        }

        LoadingOverlay(visible = isLoading)
    }
}
