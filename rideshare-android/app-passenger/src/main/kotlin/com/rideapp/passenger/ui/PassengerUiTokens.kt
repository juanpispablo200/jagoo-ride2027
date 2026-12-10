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
 * Tokens visuales oscuros y utilidades responsive compartidas por app-passenger.
 */
object PassengerDarkColors {
    val Background = Color(0xFF111111)
    val BannerBg = Color(0xFF0A0A0A)
    val Sheet = Color(0xFF141414)
    val Card = Color(0xFF1C1C1C)
    val CardAlt = Color(0xFF262626)
    val Border = Color(0xFF2E2E2E)
    val TextPrimary = Color.White
    val TextMuted = Color(0xFFA3A3A3)
    val Emerald = Color(0xFF16A34A)
    val EmeraldBright = Color(0xFF22C55E)
    val EmeraldTint = Color(0xFF143521)
    val BlueDot = Color(0xFF3B82F6)
    val ErrorText = Color(0xFFFCA5A5)
    val ErrorBg = Color(0xFF3A1616)
    val Danger = Color(0xFFEF4444)
    val CashBadgeBg = Color(0xFFD9F99D)
    val CashBadgeTint = Color(0xFF14532D)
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

/**
 * Limita el ancho máximo en pantallas medianas y tablets manteniendo fillMaxWidth en teléfonos.
 */
fun Modifier.responsiveMaxWidth(maxWidth: Dp = 640.dp): Modifier =
    this.fillMaxWidth().widthIn(max = maxWidth)

/** Espacio inferior reservado para que el contenido de listas no quede tapado por la barra flotante. */
val FloatingBottomBarClearance: Dp = 104.dp
