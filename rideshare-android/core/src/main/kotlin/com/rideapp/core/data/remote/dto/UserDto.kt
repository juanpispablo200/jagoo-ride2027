package com.rideapp.core.data.remote.dto

import com.rideapp.core.domain.model.User
import com.rideapp.core.domain.model.UserRole
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserDto(
    @SerialName("id") val id: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("phone") val phone: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("role") val role: String,
    @SerialName("is_active") val isActive: Boolean = true
) {
    fun toDomain(email: String): User = User(
        id = id,
        email = email,
        fullName = fullName,
        phone = phone,
        avatarUrl = avatarUrl,
        role = when (role.lowercase()) {
            "driver" -> UserRole.DRIVER
            "admin" -> UserRole.ADMIN
            else -> UserRole.PASSENGER
        },
        isActive = isActive
    )
}
