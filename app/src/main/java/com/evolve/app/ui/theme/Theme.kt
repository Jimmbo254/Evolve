package com.evolve.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private fun scheme(p: EvolvePalette, dark: Boolean) =
        if (dark) darkColorScheme(
            primary = p.accent, onPrimary = p.onAccent,
            secondary = p.alert, onSecondary = p.background,
            background = p.background, onBackground = p.text,
            surface = p.surface, onSurface = p.text,
            surfaceVariant = p.surface, onSurfaceVariant = p.textSecondary,
            outline = p.textSecondary, error = p.alert
        ) else lightColorScheme(
            primary = p.accent, onPrimary = p.onAccent,
            secondary = p.alert, onSecondary = p.surface,
            background = p.background, onBackground = p.text,
            surface = p.surface, onSurface = p.text,
            surfaceVariant = p.surface, onSurfaceVariant = p.textSecondary,
            outline = p.textSecondary, error = p.alert
        )

/** Cada color pasa suavemente del tema anterior al nuevo (medio segundo). */
@Composable
private fun animatedPalette(target: EvolvePalette): EvolvePalette {
    val spec = tween<Color>(durationMillis = 500)
    return EvolvePalette(
        background = animateColorAsState(target.background, spec, label = "background").value,
        surface = animateColorAsState(target.surface, spec, label = "surface").value,
        accent = animateColorAsState(target.accent, spec, label = "accent").value,
        onAccent = animateColorAsState(target.onAccent, spec, label = "onAccent").value,
        text = animateColorAsState(target.text, spec, label = "text").value,
        textSecondary = animateColorAsState(target.textSecondary, spec, label = "textSecondary").value,
        alert = animateColorAsState(target.alert, spec, label = "alert").value
    )
}

// Oscuro (identidad de la marca) o claro. Por defecto sigue al teléfono; el botón de Perfil lo fija.
@Composable
fun EvolveTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = animatedPalette(if (darkTheme) DarkPalette else LightPalette)
    CompositionLocalProvider(LocalEvolvePalette provides palette) {
        MaterialTheme(
            colorScheme = scheme(palette, darkTheme),
            typography = EvolveTypography,
            content = content
        )
    }
}
