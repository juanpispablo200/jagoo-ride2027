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
 * Tokens de Modo Oscuro Jagoo Ride (derivados de JagooGreen #0B5D2E / #063D1E + JagooYellow #FFD600).
 */
object PassengerDarkColors {
    val Background = Color(0xFF06180E)      // Verde noche profundo (en vez de negro puro)
    val BannerBg = Color(0xFF04120A)        // Base ultra profunda para cabeceras
    val Sheet = Color(0xFF0A2416)           // Hojas modales y bottom sheets
    val Card = Color(0xFF0E321F)            // Tarjetas principales
    val CardAlt = Color(0xFF14422A)         // Contenedores elevados, chips e íconos
    val Border = Color(0xFF1F5438)          // Bordes sutiles verde institucional

    val TextPrimary = Color(0xFFF2FBF5)     // Blanco menta ultra legible
    val TextMuted = Color(0xFF9FC0AD)       // Secundario armónico sobre verde bosque

    val BrandYellow = Color(0xFFFFD600)     // JagooYellow — CTA principal y acento de marca
    val OnBrandYellow = Color(0xFF1C211E)   // JagooTextPrimary sobre amarillo
    val BrandGreen = Color(0xFF0B5D2E)      // JagooGreen institucional

    val Emerald = Color(0xFF0B5D2E)         // JagooGreen
    val EmeraldBright = Color(0xFF00C853)   // JagooOnline
    val EmeraldTint = Color(0xFF0D3B22)     // Superficie positiva oscura
    val BlueDot = Color(0xFFFFD600)         // Acento amarillo Jagoo para punto/barra activa

    val ErrorText = Color(0xFFFFB4AB)
    val ErrorBg = Color(0xFF3E1414)
    val Danger = Color(0xFFD32F2F)          // JagooRed
    val CashBadgeBg = Color(0xFFFFE082)     // JagooYellowBadge
    val CashBadgeTint = Color(0xFF063D1E)   // JagooGreenDark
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
