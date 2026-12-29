package com.rideapp.core.ui.theme

import androidx.compose.ui.graphics.Color

// Brand — Tena Se Mueve · GAD Municipal de Tena (paleta oficial unificada verde esmeralda + dorado)
val JagooGreen = Color(0xFF00783A)         // Verde Esmeralda Institucional (unificado con logo e íconos)
val JagooGreenActive = Color(0xFF00783A)   // Verde Activo Municipal
val JagooGreenDark = Color(0xFF005A2B)     // Verde Profundo Municipal (cabeceras y contraste alto)
val JagooGreenLight = Color(0xFFE9F5EE)    // Tint Verde suave
val JagooGreenSoft = Color(0xFFC7E5D4)     // Borde/Contenedor Verde suave
val JagooYellow = Color(0xFFF2B705)        // Dorado Oficial Tena Se Mueve (taxi e íconos)
val JagooYellowHover = Color(0xFFDDA704)   // Ámbar Hover Municipal
val JagooYellowBadge = Color(0xFFFFF7DA)   // Amarillo suave de énfasis
val JagooOnline = Color(0xFF009E52)        // Verde en vivo armonizado

/**
 * Configuración White-Label — Gobierno Autónomo Descentralizado Municipal de Tena.
 * Paleta armonizada verde esmeralda (#00783A) + dorado municipal (#F2B705).
 */
object BrandConfig {
    const val APP_BRAND_NAME = "Tena Se Mueve"
    const val INSTITUTIONAL_TAGLINE = "GAD Municipal de Tena · Alcaldía de la DIGNIDAD"
    val BrandPrimary: Color = JagooGreen
    val BrandPrimaryHover: Color = JagooGreenDark
    val BrandAccentGold: Color = JagooYellow
    val BrandTint: Color = JagooGreenLight
}

val Primary = JagooGreen
val OnPrimary = Color(0xFFFFFFFF)
val PrimaryContainer = JagooGreenLight
val OnPrimaryContainer = Color(0xFF005A2B)

// Service Accents (100% Taxi)
val TaxiAmber = JagooYellow
val TaxiAmberSoft = Color(0xFFFFF7DA)
val TaxiAmberDark = Color(0xFF13261B)
val MotoBlue = Color(0xFF00783A)
val MotoBlueSoft = Color(0xFFE9F5EE)

// Secondary
val Secondary = JagooGreenDark
val OnSecondary = Color(0xFFFFFFFF)
val SecondaryContainer = JagooGreenSoft
val OnSecondaryContainer = Color(0xFF005A2B)

// Surfaces & Neutrals (limpios, cálidos y armonizados con verde esmeralda)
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
