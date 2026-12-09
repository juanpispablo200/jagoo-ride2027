package com.rideapp.core.domain.usecase.auth

import com.rideapp.core.domain.model.AuthResult
import com.rideapp.core.domain.model.User
import com.rideapp.core.domain.repository.AuthRepository
import javax.inject.Inject

class SignInUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): AuthResult<User> =
        repository.signInWithEmail(email, password)
}
