package com.rideapp.passenger.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Tokens visuales unificados — Tena Se Mueve · GAD Municipal de Tena.
 * Paleta oficial del portal administrativo: verde esmeralda (#00783A) + verde profundo (#005A2B) + blanco puro.
 */
object PassengerDarkColors {
    val Background = Color(0xFFFFFFFF)      // Blanco puro institucional
    val BannerBg = Color(0xFF00783A)        // Verde Esmeralda Institucional (#00783A)
    val Sheet = Color(0xFFFFFFFF)           // Hojas modales y bottom sheets blancos
    val Card = Color(0xFFF5F8F6)            // Superficie suave verde-gris (#F5F8F6)
    val CardAlt = Color(0xFFE9F5EE)         // Superficie verde suave (#E9F5EE)
    val Border = Color(0xFFE0E9E3)          // Borde sutil armonizado (#E0E9E3)

    val TextPrimary = Color(0xFF13261B)     // Tinta principal verde-carbón (#13261B)
    val TextMuted = Color(0xFF55685E)       // Texto secundario armonizado (#55685E)

    val BrandYellow = Color(0xFF00783A)     // Unificado al Verde Institucional del portal admin (sin amarillo)
    val OnBrandYellow = Color(0xFFFFFFFF)   // Blanco de alto contraste sobre verde
    val BrandGreen = Color(0xFF00783A)      // Verde Esmeralda Municipal (#00783A)

    val Emerald = Color(0xFF00783A)         // Verde Esmeralda Municipal
    val EmeraldBright = Color(0xFF00783A)   // Verde institucional accesible
    val EmeraldTint = Color(0xFFE9F5EE)     // Superficie verde suave
    val BlueDot = Color(0xFF009E52)         // Verde en vivo armonizado

    val ErrorText = Color(0xFFB3261E)       // Rojo institucional SOS
    val ErrorBg = Color(0xFFFCEEEE)         // Superficie suave de error
    val Danger = Color(0xFFB3261E)          // Rojo institucional SOS
    val CashBadgeBg = Color(0xFFE9F5EE)     // Verde suave institucional (sin amarillo)
    val CashBadgeTint = Color(0xFF005A2B)   // Verde profundo legible sobre verde suave
}

enum class PassengerWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

@Composable
fun rememberPassengerWidthClass(): PassengerWidthClass {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp < 600 -> PassengerWidthClass.COMPACT
        widthDp < 840 -> PassengerWidthClass.MEDIUM
        else -> PassengerWidthClass.EXPANDED
    }
}

@Composable
fun rememberHorizontalMargin(): Dp {
    return when (rememberPassengerWidthClass()) {
        PassengerWidthClass.COMPACT -> 16.dp
        PassengerWidthClass.MEDIUM -> 28.dp
        PassengerWidthClass.EXPANDED -> 40.dp
    }
}

fun Modifier.responsiveMaxWidth(maxWidth: Dp = 640.dp): Modifier =
    this.fillMaxWidth().widthIn(max = maxWidth)

val FloatingBottomBarClearance: Dp = 104.dp
