package com.rideapp.core.util

/**
 * Converts raw exceptions (especially supabase-kt RestException which includes
 * full URLs, Authorization headers, and apikeys in its message) into safe,
 * concise Spanish messages suitable for displaying in the UI.
 */
fun Throwable.toUserFriendlyMessage(fallback: String = "Ocurrió un error. Intenta de nuevo."): String {
    val raw = message.orEmpty()
    val lower = raw.lowercase()

    return when {
        lower.contains("permission denied") ||
            lower.contains("jwt expired") ||
            lower.contains("invalid jwt") ||
            lower.contains("usuario no autenticado") ||
            lower.contains("sesión expiró") ||
            lower.contains("not authenticated") ||
            lower.contains("401") ->
            "Tu sesión expiró o no está activa. Vuelve a iniciar sesión."

        lower.contains("unable to resolve host") ||
            lower.contains("failed to connect") ||
            lower.contains("network") ||
            lower.contains("timeout") ||
            lower.contains("connection reset") ||
            lower.contains("unresolvedaddress") ->
            "Sin conexión a internet. Verifica tu red e intenta de nuevo."

        lower.contains("saldo insuficiente") ->
            "Saldo insuficiente para completar esta operación."

        lower.contains("pin incorrecto") ->
            "PIN incorrecto. Verifica el código con el pasajero."

        lower.contains("url:") ||
            lower.contains("headers:") ||
            lower.contains("apikey=") ||
            lower.contains("bearer ") -> {
            val cleanLine = raw
                .substringBefore("URL:")
                .substringBefore("Headers:")
                .substringBefore("Http Method:")
                .lines()
                .firstOrNull { it.isNotBlank() }
                ?.trim()
                ?.take(140)
            if (cleanLine.isNullOrBlank() || cleanLine.lowercase().contains("grant ")) {
                fallback
            } else {
                cleanLine
            }
        }

        raw.isNotBlank() && raw.length <= 140 && !raw.contains("\n") -> raw
        else -> fallback
    }
}
