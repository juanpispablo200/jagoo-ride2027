package com.rideapp.core.domain.usecase.auth

import com.rideapp.core.domain.model.User
import com.rideapp.core.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetCurrentUserUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    operator fun invoke(): Flow<User?> = repository.getCurrentUser()
}
