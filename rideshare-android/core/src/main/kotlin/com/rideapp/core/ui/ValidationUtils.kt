package com.rideapp.core.ui

/** Returns null if valid, or a Spanish error message if invalid. */

private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

fun validateEmail(email: String): String? {
    if (email.isBlank()) return "El email es requerido"
    if (!EMAIL_REGEX.matches(email.trim())) return "Email inválido"
    return null
}

fun validatePassword(password: String): String? {
    if (password.isBlank()) return "La contraseña es requerida"
    if (password.length < 8) return "La contraseña debe tener al menos 8 caracteres"
    return null
}

fun validatePasswordConfirmation(password: String, confirmation: String): String? {
    if (confirmation.isBlank()) return "Confirma tu contraseña"
    if (password != confirmation) return "Las contraseñas no coinciden"
    return null
}

fun validateFullName(name: String): String? {
    if (name.isBlank()) return "El nombre es requerido"
    if (name.trim().length < 3) return "El nombre debe tener al menos 3 caracteres"
    return null
}

fun validatePhone(phone: String): String? {
    if (phone.isBlank()) return "El teléfono es requerido"
    val cleaned = phone.trim()
    val tenDigits = Regex("^\\d{10}$")
    val ecuadorFormat = Regex("^\\+593\\d{9}$")
    if (!tenDigits.matches(cleaned) && !ecuadorFormat.matches(cleaned)) {
        return "Ingresa 10 dígitos o formato +593..."
    }
    return null
}

fun validatePlate(plate: String): String? {
    if (plate.isBlank()) return "La placa es requerida"
    return null
}

fun validateRequired(value: String, fieldName: String): String? {
    if (value.isBlank()) return "$fieldName es requerido"
    return null
}
