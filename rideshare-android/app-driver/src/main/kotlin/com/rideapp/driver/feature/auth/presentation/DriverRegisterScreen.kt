package com.rideapp.driver.feature.auth.presentation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rideapp.core.domain.model.VehicleType
import com.rideapp.core.ui.components.ErrorMessage
import com.rideapp.core.ui.components.LoadingOverlay
import com.rideapp.core.ui.components.RideAppButton
import com.rideapp.core.ui.components.RideAppTextField
import com.rideapp.core.ui.components.RideAppTopBar
import com.rideapp.core.ui.validateEmail
import com.rideapp.core.ui.validateFullName
import com.rideapp.core.ui.validatePassword
import com.rideapp.core.ui.validatePasswordConfirmation
import com.rideapp.core.ui.validatePhone
import com.rideapp.core.ui.validatePlate
import com.rideapp.core.ui.validateRequired

@Composable
fun DriverRegisterScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToPendingApproval: () -> Unit,
    viewModel: DriverAuthViewModel = hiltViewModel()
) {
    // Step management
    var currentStep by rememberSaveable { mutableStateOf(1) }

    // ── Step 1 fields
    var fullName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    // Step 1 errors
    var fullNameError by rememberSaveable { mutableStateOf<String?>(null) }
    var phoneError by rememberSaveable { mutableStateOf<String?>(null) }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmPasswordError by rememberSaveable { mutableStateOf<String?>(null) }

    // ── Step 2 fields
    var vehicleType by rememberSaveable { mutableStateOf(VehicleType.TAXI) }
    var licensePlate by rememberSaveable { mutableStateOf("") }
    var vehicleBrand by rememberSaveable { mutableStateOf("") }
    var vehicleModel by rememberSaveable { mutableStateOf("") }
    var vehicleYear by rememberSaveable { mutableStateOf("") }
    var vehicleColor by rememberSaveable { mutableStateOf("") }

    // Step 2 errors
    var licensePlateError by rememberSaveable { mutableStateOf<String?>(null) }
    var vehicleBrandError by rememberSaveable { mutableStateOf<String?>(null) }
    var vehicleModelError by rememberSaveable { mutableStateOf<String?>(null) }

    // Document URIs
    var cedulaUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var licenseUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var vehiclePhotoUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    var globalError by rememberSaveable { mutableStateOf<String?>(null) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isLoading = uiState is DriverAuthUiState.Loading

    // Document pickers
    val cedulaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> cedulaUri = uri }

    val licensePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> licenseUri = uri }

    val vehiclePhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> vehiclePhotoUri = uri }

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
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

    Scaffold(
        topBar = {
            RideAppTopBar(
                title = if (currentStep == 1) "Registro de conductor — Paso 1 de 2"
                        else "Registro de conductor — Paso 2 de 2",
                onNavigateBack = if (currentStep == 2) {
                    { currentStep = 1 }
                } else null
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
        ) {
            Spacer(Modifier.height(16.dp))

            if (currentStep == 1) {
                Step1Content(
                    fullName = fullName, onFullNameChange = { fullName = it; fullNameError = null; globalError = null },
                    fullNameError = fullNameError,
                    phone = phone, onPhoneChange = { phone = it; phoneError = null; globalError = null },
                    phoneError = phoneError,
                    email = email, onEmailChange = { email = it; emailError = null; globalError = null },
                    emailError = emailError,
                    password = password, onPasswordChange = { password = it; passwordError = null; globalError = null },
                    passwordError = passwordError,
                    confirmPassword = confirmPassword,
                    onConfirmPasswordChange = { confirmPassword = it; confirmPasswordError = null; globalError = null },
                    confirmPasswordError = confirmPasswordError,
                    globalError = globalError,
                    onNext = {
                        fullNameError = validateFullName(fullName)
                        phoneError = validatePhone(phone)
                        emailError = validateEmail(email)
                        passwordError = validatePassword(password)
                        confirmPasswordError = validatePasswordConfirmation(password, confirmPassword)
                        if (listOf(fullNameError, phoneError, emailError, passwordError, confirmPasswordError)
                                .all { it == null }
                        ) {
                            globalError = null
                            currentStep = 2
                        }
                    }
                )
            } else {
                Step2Content(
                    vehicleType = vehicleType, onVehicleTypeChange = { vehicleType = it },
                    licensePlate = licensePlate,
                    onLicensePlateChange = { licensePlate = it; licensePlateError = null; globalError = null },
                    licensePlateError = licensePlateError,
                    vehicleBrand = vehicleBrand,
                    onVehicleBrandChange = { vehicleBrand = it; vehicleBrandError = null; globalError = null },
                    vehicleBrandError = vehicleBrandError,
                    vehicleModel = vehicleModel,
                    onVehicleModelChange = { vehicleModel = it; vehicleModelError = null; globalError = null },
                    vehicleModelError = vehicleModelError,
                    vehicleYear = vehicleYear, onVehicleYearChange = { vehicleYear = it },
                    vehicleColor = vehicleColor, onVehicleColorChange = { vehicleColor = it },
                    cedulaUri = cedulaUri, onPickCedula = { cedulaPicker.launch("*/*") },
                    licenseUri = licenseUri, onPickLicense = { licensePicker.launch("*/*") },
                    vehiclePhotoUri = vehiclePhotoUri, onPickVehiclePhoto = { vehiclePhotoPicker.launch("image/*") },
                    globalError = globalError,
                    isLoading = isLoading,
                    onBack = { currentStep = 1 },
                    onRegister = {
                        licensePlateError = validatePlate(licensePlate)
                        vehicleBrandError = validateRequired(vehicleBrand, "La marca del vehículo")
                        vehicleModelError = validateRequired(vehicleModel, "El modelo")
                        globalError = null
                        if (listOf(licensePlateError, vehicleBrandError, vehicleModelError).all { it == null }) {
                            viewModel.registerDriver(
                                email = email,
                                password = password,
                                fullName = fullName,
                                phone = phone,
                                vehicleType = vehicleType,
                                licensePlate = licensePlate,
                                vehicleBrand = vehicleBrand,
                                vehicleModel = vehicleModel,
                                vehicleYear = vehicleYear.toIntOrNull(),
                                vehicleColor = vehicleColor.ifBlank { null },
                                cedulaUri = cedulaUri,
                                licenseUri = licenseUri,
                                vehiclePhotoUri = vehiclePhotoUri
                            )
                        }
                    }
                )
            }

            Spacer(Modifier.height(32.dp))
        }

        LoadingOverlay(visible = isLoading)
    }
}

@Composable
private fun Step1Content(
    fullName: String, onFullNameChange: (String) -> Unit, fullNameError: String?,
    phone: String, onPhoneChange: (String) -> Unit, phoneError: String?,
    email: String, onEmailChange: (String) -> Unit, emailError: String?,
    password: String, onPasswordChange: (String) -> Unit, passwordError: String?,
    confirmPassword: String, onConfirmPasswordChange: (String) -> Unit, confirmPasswordError: String?,
    globalError: String?,
    onNext: () -> Unit
) {
    RideAppTextField(
        value = fullName, onValueChange = onFullNameChange,
        label = "Nombre completo", errorMessage = fullNameError, imeAction = ImeAction.Next
    )
    Spacer(Modifier.height(12.dp))
    RideAppTextField(
        value = phone, onValueChange = onPhoneChange,
        label = "Teléfono (formato +593...)", errorMessage = phoneError,
        keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next
    )
    Spacer(Modifier.height(12.dp))
    RideAppTextField(
        value = email, onValueChange = onEmailChange,
        label = "Email", errorMessage = emailError,
        keyboardType = KeyboardType.Email, imeAction = ImeAction.Next
    )
    Spacer(Modifier.height(12.dp))
    RideAppTextField(
        value = password, onValueChange = onPasswordChange,
        label = "Contraseña", errorMessage = passwordError,
        isPassword = true, imeAction = ImeAction.Next
    )
    Spacer(Modifier.height(12.dp))
    RideAppTextField(
        value = confirmPassword, onValueChange = onConfirmPasswordChange,
        label = "Confirmar contraseña", errorMessage = confirmPasswordError,
        isPassword = true, imeAction = ImeAction.Done
    )
    if (globalError != null) {
        Spacer(Modifier.height(12.dp))
        ErrorMessage(message = globalError)
    }
    Spacer(Modifier.height(24.dp))
    RideAppButton(text = "Siguiente", onClick = onNext)
}

@Composable
private fun Step2Content(
    vehicleType: VehicleType, onVehicleTypeChange: (VehicleType) -> Unit,
    licensePlate: String, onLicensePlateChange: (String) -> Unit, licensePlateError: String?,
    vehicleBrand: String, onVehicleBrandChange: (String) -> Unit, vehicleBrandError: String?,
    vehicleModel: String, onVehicleModelChange: (String) -> Unit, vehicleModelError: String?,
    vehicleYear: String, onVehicleYearChange: (String) -> Unit,
    vehicleColor: String, onVehicleColorChange: (String) -> Unit,
    cedulaUri: Uri?, onPickCedula: () -> Unit,
    licenseUri: Uri?, onPickLicense: () -> Unit,
    vehiclePhotoUri: Uri?, onPickVehiclePhoto: () -> Unit,
    globalError: String?,
    isLoading: Boolean,
    onBack: () -> Unit,
    onRegister: () -> Unit
) {
    // Vehicle type selector
    Text("Tipo de vehículo", style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FilterChip(
            selected = vehicleType == VehicleType.TAXI,
            onClick = { onVehicleTypeChange(VehicleType.TAXI) },
            label = { Text("Taxi") }
        )
        FilterChip(
            selected = vehicleType == VehicleType.MOTO,
            onClick = { onVehicleTypeChange(VehicleType.MOTO) },
            label = { Text("Moto") }
        )
    }

    Spacer(Modifier.height(16.dp))

    RideAppTextField(
        value = licensePlate, onValueChange = onLicensePlateChange,
        label = "Placa", errorMessage = licensePlateError, imeAction = ImeAction.Next
    )
    Spacer(Modifier.height(12.dp))
    RideAppTextField(
        value = vehicleBrand, onValueChange = onVehicleBrandChange,
        label = "Marca del vehículo", errorMessage = vehicleBrandError, imeAction = ImeAction.Next
    )
    Spacer(Modifier.height(12.dp))
    RideAppTextField(
        value = vehicleModel, onValueChange = onVehicleModelChange,
        label = "Modelo", errorMessage = vehicleModelError, imeAction = ImeAction.Next
    )
    Spacer(Modifier.height(12.dp))
    RideAppTextField(
        value = vehicleYear, onValueChange = onVehicleYearChange,
        label = "Año (opcional)", keyboardType = KeyboardType.Number, imeAction = ImeAction.Next
    )
    Spacer(Modifier.height(12.dp))
    RideAppTextField(
        value = vehicleColor, onValueChange = onVehicleColorChange,
        label = "Color (opcional)", imeAction = ImeAction.Done
    )

    Spacer(Modifier.height(24.dp))

    // Document upload buttons
    Text("Documentos requeridos", style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(8.dp))

    DocumentUploadButton(
        label = "Subir cédula",
        isSelected = cedulaUri != null,
        onClick = onPickCedula
    )
    Spacer(Modifier.height(8.dp))
    DocumentUploadButton(
        label = "Subir licencia de conducir",
        isSelected = licenseUri != null,
        onClick = onPickLicense
    )
    Spacer(Modifier.height(8.dp))
    DocumentUploadButton(
        label = "Subir foto del vehículo",
        isSelected = vehiclePhotoUri != null,
        onClick = onPickVehiclePhoto
    )

    if (globalError != null) {
        Spacer(Modifier.height(12.dp))
        ErrorMessage(message = globalError)
    }

    Spacer(Modifier.height(24.dp))

    val allDocumentsSelected = cedulaUri != null && licenseUri != null && vehiclePhotoUri != null

    RideAppButton(
        text = "Registrarme",
        isLoading = isLoading,
        enabled = allDocumentsSelected,
        onClick = onRegister
    )

    Spacer(Modifier.height(8.dp))

    OutlinedButton(
        onClick = onBack,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Atrás")
    }
}

@Composable
private fun DocumentUploadButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (isSelected) Color(0xFF16A34A)
                           else MaterialTheme.colorScheme.primary
        )
    ) {
        Icon(
            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Upload,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}
