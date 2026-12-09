package com.rideapp.core.domain.usecase.auth

import com.rideapp.core.domain.model.AuthResult
import com.rideapp.core.domain.repository.AuthRepository
import javax.inject.Inject

class SignOutUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): AuthResult<Unit> = repository.signOut()
}
