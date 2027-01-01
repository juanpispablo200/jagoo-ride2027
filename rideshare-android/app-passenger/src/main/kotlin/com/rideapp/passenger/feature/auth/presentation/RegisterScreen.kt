package com.rideapp.passenger.feature.auth.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rideapp.core.ui.components.ErrorMessage
import com.rideapp.core.ui.components.LoadingOverlay
import com.rideapp.core.ui.validateEmail
import com.rideapp.core.ui.validateFullName
import com.rideapp.core.ui.validatePassword
import com.rideapp.core.ui.validatePhone
import com.rideapp.passenger.R

private val RegGreen = Color(0xFF0B5D2E)
private val RegYellow = Color(0xFF00783A)
private val RegInk = Color(0xFF111C18)
private val RegMuted = Color(0xFF5C6E64)
private val RegBorder = Color(0xFFD6DDD9)

@Composable
fun RegisterScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit,
    presetPhone: String = "",
    viewModel: AuthViewModel = hiltViewModel(),
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable(presetPhone) { mutableStateOf(presetPhone.removePrefix("+593")) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var acceptedTerms by rememberSaveable { mutableStateOf(true) }

    var fullNameError by rememberSaveable { mutableStateOf<String?>(null) }
    var phoneError by rememberSaveable { mutableStateOf<String?>(null) }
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
        focusedTextColor = RegInk,
        unfocusedTextColor = RegInk,
        focusedBorderColor = RegGreen,
        unfocusedBorderColor = RegBorder,
        focusedContainerColor = Color(0xFFF4FAF6),
        unfocusedContainerColor = Color.White,
        cursorColor = RegGreen,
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
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            // Cabecera superior: Botón atrás redondeado + Logo Jagoo Ride
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onNavigateToLogin,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, RegBorder),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Volver",
                            tint = RegInk,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, RegBorder),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.tena_se_mueve_mark),
                            contentDescription = "Tena Se Mueve",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.padding(5.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Tena Se Mueve",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RegInk,
                        )
                        Text(
                            text = "App Pasajero",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00783A),
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "Crea tu cuenta",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = RegInk,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Solo toma un minuto. Ya casi viajas.",
                fontSize = 15.sp,
                color = RegMuted,
            )

            Spacer(Modifier.height(22.dp))

            // Nombre completo
            Text("Nombre completo", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RegInk)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; fullNameError = null; globalError = null },
                placeholder = { Text("Juan Pérez", color = RegMuted.copy(alpha = 0.7f)) },
                singleLine = true,
                isError = fullNameError != null,
                supportingText = fullNameError?.let { err -> { Text(err) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(10.dp))

            // Teléfono con bandera Ecuador +593
            Text("Teléfono", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RegInk)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() || c == ' ' }; phoneError = null; globalError = null },
                placeholder = { Text("99 123 4567", color = RegMuted.copy(alpha = 0.7f)) },
                singleLine = true,
                isError = phoneError != null,
                supportingText = phoneError?.let { err -> { Text(err) } },
                leadingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp),
                    ) {
                        Text("🇪🇨", fontSize = 18.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "+593",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = RegInk,
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(22.dp)
                                .background(RegBorder),
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next,
                ),
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(10.dp))

            // Correo electrónico
            Text("Correo electrónico", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RegInk)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; emailError = null; globalError = null },
                placeholder = { Text("tu@correo.com", color = RegMuted.copy(alpha = 0.7f)) },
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

            Spacer(Modifier.height(10.dp))

            // Contraseña
            Text("Contraseña", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RegInk)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; passwordError = null; globalError = null },
                placeholder = { Text("Crea una contraseña", color = RegMuted.copy(alpha = 0.7f)) },
                singleLine = true,
                isError = passwordError != null,
                supportingText = {
                    Text(
                        text = passwordError ?: "Mínimo 8 caracteres, con una letra y un número.",
                        fontSize = 12.sp,
                        color = if (passwordError != null) Color(0xFFDC2626) else RegMuted,
                    )
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Mostrar contraseña",
                            tint = RegMuted,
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

            Spacer(Modifier.height(6.dp))

            // Checkbox Términos y privacidad (con diálogo legal clicable)
            var legalDialogTitle by rememberSaveable { mutableStateOf<String?>(null) }
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Checkbox(
                        checked = acceptedTerms,
                        onCheckedChange = { acceptedTerms = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = RegGreen,
                            uncheckedColor = RegBorder,
                            checkmarkColor = Color.White,
                        ),
                    )
                    Text(
                        text = "Acepto los documentos legales de Tena Se Mueve:",
                        fontSize = 13.sp,
                        color = RegMuted,
                        modifier = Modifier.clickable { acceptedTerms = !acceptedTerms },
                    )
                }
                Row(
                    modifier = Modifier.padding(start = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Términos y Condiciones",
                        fontSize = 13.sp,
                        color = RegGreen,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable { legalDialogTitle = "Términos y Condiciones" },
                    )
                    Text(
                        text = "Política de Privacidad",
                        fontSize = 13.sp,
                        color = RegGreen,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable { legalDialogTitle = "Política de Privacidad" },
                    )
                }
            }

            if (legalDialogTitle != null) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { legalDialogTitle = null },
                    title = { Text(legalDialogTitle ?: "") },
                    text = {
                        Text(
                            text = if (legalDialogTitle == "Términos y Condiciones") {
                                "Al registrarte en Tena Se Mueve aceptas proporcionar datos verídicos, respetar las normas de seguridad vial, verificar el PIN de 4 dígitos al abordar y abonar la tarifa correspondiente al finalizar cada viaje en efectivo o con saldo de billetera."
                            } else {
                                "Tena Se Mueve recopila tu nombre, correo, teléfono y ubicación GPS únicamente durante el uso del servicio para conectarte con conductores cercanos, mostrar tu ruta en tiempo real y brindarte soporte de seguridad. Tus datos nunca se venden a terceros."
                            },
                            fontSize = 13.sp,
                            color = RegMuted,
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                acceptedTerms = true
                                legalDialogTitle = null
                            }
                        ) {
                            Text("Aceptar", color = RegGreen, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(onClick = { legalDialogTitle = null }) {
                            Text("Cerrar")
                        }
                    },
                )
            }

            if (globalError != null) {
                Spacer(Modifier.height(10.dp))
                ErrorMessage(message = globalError!!)
            }

            Spacer(Modifier.height(16.dp))

            // Botón principal Crear cuenta
            Button(
                onClick = {
                    if (!acceptedTerms) {
                        globalError = "Debes aceptar los Términos y la Política de privacidad."
                        return@Button
                    }
                    val digits = phone.filter(Char::isDigit)
                    val normalizedPhone = when {
                        digits.startsWith("593") -> "+$digits"
                        digits.startsWith("0") && digits.length == 10 -> "+593${digits.drop(1)}"
                        digits.length == 9 -> "+593$digits"
                        else -> "+593$digits"
                    }
                    fullNameError = validateFullName(fullName)
                    phoneError = validatePhone(normalizedPhone)
                    emailError = validateEmail(email)
                    passwordError = validatePassword(password)
                    globalError = null
                    if (listOf(fullNameError, phoneError, emailError, passwordError).all { it == null }) {
                        viewModel.signUpPassenger(
                            email = email.trim(),
                            password = password,
                            fullName = fullName.trim(),
                            phone = normalizedPhone,
                        )
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RegGreen,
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
                    Text("Crear cuenta", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(28.dp))

            // Pie: ¿Ya tienes cuenta? Iniciar sesión
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("¿Ya tienes cuenta? ", fontSize = 14.sp, color = RegMuted)
                Text(
                    text = "Iniciar sesión",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = RegGreen,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onNavigateToLogin)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
        }

        LoadingOverlay(visible = isLoading)
    }
}
