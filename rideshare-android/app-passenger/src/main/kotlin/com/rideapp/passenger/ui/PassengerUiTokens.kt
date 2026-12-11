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
 * Tokens visuales Jagoo Ride — Tema Claro Luminoso (Blanco + Amarillo Jagoo #FFD600 + Verde Jagoo #0B5D2E).
 */
object PassengerDarkColors {
    val Background = Color(0xFFFFFFFF)      // Blanco puro luminoso y limpio
    val BannerBg = Color(0xFF0B5D2E)        // Verde Jagoo institucional para cabeceras destacadas
    val Sheet = Color(0xFFFFFFFF)           // Hojas modales y bottom sheets blancos
    val Card = Color(0xFFF6F8F7)            // Tarjetas suaves sobre fondo blanco
    val CardAlt = Color(0xFFFFF8D6)         // Superficie amarilla suave para chips e íconos activos
    val Border = Color(0xFFE2E8E4)          // Bordes sutiles gris-verde

    val TextPrimary = Color(0xFF141C18)     // Texto principal oscuro de alto contraste
    val TextMuted = Color(0xFF5C6E64)       // Texto secundario legible y suave

    val BrandYellow = Color(0xFFFFD600)     // JagooYellow — CTA principal y acento de marca
    val OnBrandYellow = Color(0xFF141C18)   // Texto oscuro sobre amarillo Jagoo
    val BrandGreen = Color(0xFF0B5D2E)      // JagooGreen institucional

    val Emerald = Color(0xFF0B5D2E)         // JagooGreen
    val EmeraldBright = Color(0xFF0B5D2E)   // Verde institucional legible sobre blanco
    val EmeraldTint = Color(0xFFE8F5EE)     // Superficie verde menta suave
    val BlueDot = Color(0xFFFFD600)         // Acento amarillo Jagoo para indicadores activos

    val ErrorText = Color(0xFFB91C1C)       // Rojo oscuro legible sobre fondo claro
    val ErrorBg = Color(0xFFFEE2E2)         // Superficie suave de error
    val Danger = Color(0xFFD32F2F)          // JagooRed
    val CashBadgeBg = Color(0xFFFFF3B0)     // Amarillo pastel para badges de efectivo
    val CashBadgeTint = Color(0xFF0B5D2E)   // Verde Jagoo sobre badge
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
