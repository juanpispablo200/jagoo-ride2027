package com.rideapp.core.domain.model

enum class UserRole {
    PASSENGER,
    DRIVER,
    ADMIN
}

data class User(
    val id: String,
    val email: String,
    val fullName: String,
    val phone: String?,
    val avatarUrl: String?,
    val role: UserRole,
    val isActive: Boolean
)
