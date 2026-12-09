package com.rideapp.core.data.remote.dto

import android.net.Uri
import com.rideapp.core.domain.model.VehicleType

data class DriverRegistrationData(
    val email: String,
    val password: String,
    val fullName: String,
    val phone: String,
    val vehicleType: VehicleType,
    val licensePlate: String,
    val vehicleBrand: String,
    val vehicleModel: String,
    val vehicleYear: Int?,
    val vehicleColor: String?,
    val cedulaUri: Uri?,
    val licenseUri: Uri?,
    val vehiclePhotoUri: Uri?
)
