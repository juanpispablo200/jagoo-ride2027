package com.rideapp.core.ui.theme

import androidx.compose.ui.graphics.Color

// Brand — Tena Se Mueve · GAD Municipal de Tena (paleta verde institucional del portal administrativo)
val JagooGreen = Color(0xFF00783A)         // Verde Esmeralda Institucional (igual al portal admin)
val JagooGreenActive = Color(0xFF00783A)   // Verde Activo Municipal
val JagooGreenDark = Color(0xFF005A2B)     // Verde Profundo Municipal (cabeceras y contraste alto)
val JagooGreenLight = Color(0xFFE9F5EE)    // Superficie Verde suave
val JagooGreenSoft = Color(0xFFC7E5D4)     // Borde/Contenedor Verde suave
val JagooYellow = Color(0xFF00783A)        // Unificado al Verde Institucional (sin amarillo)
val JagooYellowHover = Color(0xFF005A2B)   // Verde Profundo Hover
val JagooYellowBadge = Color(0xFFE9F5EE)   // Verde suave de énfasis
val JagooOnline = Color(0xFF009E52)        // Verde en vivo armonizado

/**
 * Configuración White-Label — Gobierno Autónomo Descentralizado Municipal de Tena.
 * Paleta verde esmeralda (#00783A / #005A2B) unificada con el portal administrativo.
 */
object BrandConfig {
    const val APP_BRAND_NAME = "Tena Se Mueve"
    const val INSTITUTIONAL_TAGLINE = "GAD Municipal de Tena · Alcaldía de la DIGNIDAD"
    val BrandPrimary: Color = JagooGreen
    val BrandPrimaryHover: Color = JagooGreenDark
    val BrandAccentGold: Color = JagooGreen
    val BrandTint: Color = JagooGreenLight
}

val Primary = JagooGreen
val OnPrimary = Color(0xFFFFFFFF)
val PrimaryContainer = JagooGreenLight
val OnPrimaryContainer = Color(0xFF005A2B)

// Service Accents (100% Taxi · Verde institucional)
val TaxiAmber = JagooGreen
val TaxiAmberSoft = JagooGreenLight
val TaxiAmberDark = Color(0xFF005A2B)
val MotoBlue = Color(0xFF00783A)
val MotoBlueSoft = Color(0xFFE9F5EE)

// Secondary
val Secondary = JagooGreenDark
val OnSecondary = Color(0xFFFFFFFF)
val SecondaryContainer = JagooGreenSoft
val OnSecondaryContainer = Color(0xFF005A2B)

// Surfaces & Neutrals (limpios, blancos y armonizados con el portal administrativo)
val BackgroundLight = Color(0xFFF5F8F6)
val BackgroundDark = Color(0xFF005A2B)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceMuted = Color(0xFFF5F8F6)
val SurfaceDark = Color(0xFF0B4627)
val BorderSubtle = Color(0xFFE0E9E3)

// Text (alto contraste WCAG AAA sobre blanco y verde suave)
val OnBackgroundLight = Color(0xFF13261B)
val OnBackgroundDark = Color(0xFFFFFFFF)
val TextInkSecondary = Color(0xFF3E5247)
val TextSecondary = Color(0xFF55685E)
val TextCaption = Color(0xFF6B7E74)

// Error / SOS
val ErrorColor = Color(0xFFB3261E)
val ErrorSoft = Color(0xFFFCEEEE)
val OnErrorColor = Color(0xFFFFFFFF)
