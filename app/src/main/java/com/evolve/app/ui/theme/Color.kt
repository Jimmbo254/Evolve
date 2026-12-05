package com.evolve.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Colores por tema. Los nombres de marca se conservan como propiedades que siguen el tema activo. */
data class EvolvePalette(
    val background: Color,
    val surface: Color,
    val accent: Color,
    val onAccent: Color,
    val text: Color,
    val textSecondary: Color,
    val alert: Color,
)

val DarkPalette = EvolvePalette(
    background = Color(0xFF101512),
    surface = Color(0xFF1C2520),
    accent = Color(0xFFB7F34A),
    onAccent = Color(0xFF101512),
    text = Color(0xFFF3F5F2),
    textSecondary = Color(0xFF929B94),
    alert = Color(0xFFFF6B57),
)

// Acento verde oscuro: el lima no tiene contraste suficiente (>= 4.5:1) sobre fondo claro.
val LightPalette = EvolvePalette(
    background = Color(0xFFF3F5F2),
    surface = Color(0xFFFFFFFF),
    accent = Color(0xFF3F6B00),
    onAccent = Color(0xFFFFFFFF),
    text = Color(0xFF101512),
    textSecondary = Color(0xFF4E5A52),
    alert = Color(0xFFB3261E),
)

val LocalEvolvePalette = staticCompositionLocalOf { DarkPalette }

val ObsidianBlack: Color @Composable @ReadOnlyComposable get() = LocalEvolvePalette.current.background
val ForestCharcoal: Color @Composable @ReadOnlyComposable get() = LocalEvolvePalette.current.surface
val EvolutionLime: Color @Composable @ReadOnlyComposable get() = LocalEvolvePalette.current.accent
val TitaniumWhite: Color @Composable @ReadOnlyComposable get() = LocalEvolvePalette.current.text
val SteelGray: Color @Composable @ReadOnlyComposable get() = LocalEvolvePalette.current.textSecondary
val PerformanceCoral: Color @Composable @ReadOnlyComposable get() = LocalEvolvePalette.current.alert

