package com.rideapp.core.domain.usecase.auth

import com.rideapp.core.data.remote.dto.DriverRegistrationData
import com.rideapp.core.domain.model.AuthResult
import com.rideapp.core.domain.model.User
import com.rideapp.core.domain.repository.AuthRepository
import javax.inject.Inject

class SignUpDriverUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(data: DriverRegistrationData): AuthResult<User> =
        repository.signUpDriver(data)
}
