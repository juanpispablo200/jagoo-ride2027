package com.rideapp.core.domain.usecase.auth

import com.rideapp.core.domain.model.AuthResult
import com.rideapp.core.domain.model.User
import com.rideapp.core.domain.repository.AuthRepository
import javax.inject.Inject

class SignUpPassengerUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(
        email: String,
        password: String,
        fullName: String,
        phone: String
    ): AuthResult<User> = repository.signUpPassenger(email, password, fullName, phone)
}
