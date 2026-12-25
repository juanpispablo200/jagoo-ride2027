package com.rideapp.core.ui.theme

import androidx.compose.ui.graphics.Color

// Brand — GAD Municipal de Tena (exactos de tena.gob.ec: #181B2A + #019E2B + #FFD000)
val JagooGreen = Color(0xFF181B2A)         // Azul Marino Institucional (tena.gob.ec theme-3)
val JagooGreenActive = Color(0xFF019E2B)   // Verde Servicios Municipales Tena
val JagooGreenDark = Color(0xFF111320)     // Marino Profundo
val JagooGreenLight = Color(0xFFE6F6EC)    // Tint Verde Servicios Tena suave
val JagooGreenSoft = Color(0xFFCDEBD7)     // Borde/Contenedor Verde suave
val JagooYellow = Color(0xFFFFD000)        // Dorado Oficial Tena (tena.gob.ec theme-1)
val JagooYellowHover = Color(0xFFFCB900)   // Ámbar Hover Oficial Tena
val JagooYellowBadge = Color(0xFFFFF7CC)
val JagooOnline = Color(0xFF00D084)        // Verde Acento en vivo (tena.gob.ec vivid-green-cyan)

/**
 * Configuración White-Label — Gobierno Autónomo Descentralizado Municipal de Tena.
 * Colores oficiales extraídos directamente de https://tena.gob.ec/
 */
object BrandConfig {
    const val APP_BRAND_NAME = "Jagoo Ride · Tena"
    const val INSTITUTIONAL_TAGLINE = "GAD Municipal de Tena · Alcaldía de la DIGNIDAD"
    val BrandPrimary: Color = JagooGreen
    val BrandPrimaryHover: Color = JagooGreenActive
    val BrandAccentGold: Color = JagooYellow
    val BrandTint: Color = JagooGreenLight
}

val Primary = JagooGreen
val OnPrimary = Color(0xFFFFFFFF)
val PrimaryContainer = JagooGreenLight
val OnPrimaryContainer = Color(0xFF016E1E)

// Service Accents (Taxi / Moto)
val TaxiAmber = JagooYellow
val TaxiAmberSoft = Color(0xFFFFF7CC)
val TaxiAmberDark = Color(0xFF181B2A)
val MotoBlue = Color(0xFF181B2A)
val MotoBlueSoft = Color(0xFFECEEF4)

// Secondary
val Secondary = JagooGreenActive
val OnSecondary = Color(0xFFFFFFFF)
val SecondaryContainer = JagooGreenSoft
val OnSecondaryContainer = Color(0xFF016E1E)

// Surfaces & Neutrals (exactos de tena.gob.ec)
val BackgroundLight = Color(0xFFF7F7F7)
val BackgroundDark = Color(0xFF181B2A)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceMuted = Color(0xFFF7F7F7)
val SurfaceDark = Color(0xFF22263A)
val BorderSubtle = Color(0xFFEAEAEA)

// Text (exactos de tena.gob.ec — WCAG AAA)
val OnBackgroundLight = Color(0xFF1C1B1F)
val OnBackgroundDark = Color(0xFFFFFFFF)
val TextInkSecondary = Color(0xFF40505D)
val TextSecondary = Color(0xFF7A7A7A)
val TextCaption = Color(0xFF7A7A7A)

// Error / SOS
val ErrorColor = Color(0xFFB3261E)
val ErrorSoft = Color(0xFFFCEEEE)
val OnErrorColor = Color(0xFFFFFFFF)
