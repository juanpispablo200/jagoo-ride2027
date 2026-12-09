package com.rideapp.core.domain.repository

import com.rideapp.core.data.remote.dto.DriverRegistrationData
import com.rideapp.core.domain.model.AuthResult
import com.rideapp.core.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun signInWithEmail(email: String, password: String): AuthResult<User>
    suspend fun signUpPassenger(email: String, password: String, fullName: String, phone: String): AuthResult<User>
    suspend fun signUpDriver(data: DriverRegistrationData): AuthResult<User>
    suspend fun signOut(): AuthResult<Unit>
    suspend fun resetPassword(email: String): AuthResult<Unit>
    fun getCurrentUser(): Flow<User?>
}
