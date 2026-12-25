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
 * Tokens visuales — GAD Municipal de Tena (exactos de tena.gob.ec: #181B2A + #019E2B + #FFD000).
 */
object PassengerDarkColors {
    val Background = Color(0xFFFFFFFF)      // Blanco puro oficial (tena.gob.ec)
    val BannerBg = Color(0xFF181B2A)        // Azul Marino Institucional Tena (#181B2A)
    val Sheet = Color(0xFFFFFFFF)           // Hojas modales y bottom sheets blancos
    val Card = Color(0xFFF7F7F7)            // Superficie gris clara oficial (#F7F7F7)
    val CardAlt = Color(0xFFE6F6EC)         // Superficie verde servicios Tena suave
    val Border = Color(0xFFEAEAEA)          // Borde estructural 1dp oficial (#EAEAEA)

    val TextPrimary = Color(0xFF1C1B1F)     // Tinta principal oficial (#1C1B1F)
    val TextMuted = Color(0xFF7A7A7A)       // Texto secundario oficial (#7A7A7A)

    val BrandYellow = Color(0xFFFFD000)     // Dorado Oficial Tena (#FFD000) — CTA oficial
    val OnBrandYellow = Color(0xFF181B2A)   // Marino Tena sobre Dorado (contraste 13.5:1 WCAG AAA)
    val BrandGreen = Color(0xFF019E2B)      // Verde Servicios Municipales Tena (#019E2B)

    val Emerald = Color(0xFF019E2B)         // Verde Servicios Municipales Tena
    val EmeraldBright = Color(0xFF00A142)   // Verde institucional accesible
    val EmeraldTint = Color(0xFFE6F6EC)     // Superficie verde suave
    val BlueDot = Color(0xFF00D084)         // Verde en vivo oficial (#00D084)

    val ErrorText = Color(0xFFB3261E)       // Rojo institucional SOS
    val ErrorBg = Color(0xFFFCEEEE)         // Superficie suave de error
    val Danger = Color(0xFFB3261E)          // Rojo institucional SOS
    val CashBadgeBg = Color(0xFFFFF7CC)     // Dorado suave oficial Tena
    val CashBadgeTint = Color(0xFF181B2A)   // Marino Tena legible sobre badge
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
