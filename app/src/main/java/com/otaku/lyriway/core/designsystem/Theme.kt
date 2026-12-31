package com.otaku.lyriway.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun LyriWayTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = if (darkTheme) DarkReading else LightReading
    val base = if (darkTheme) darkColorScheme() else lightColorScheme()
    CompositionLocalProvider(LocalReadingColors provides palette) {
        MaterialTheme(
            colorScheme = base.copy(
                primary = palette.action, onPrimary = palette.onAction,
                secondary = palette.accent, background = palette.canvas,
                onBackground = palette.primary, surface = palette.canvas,
                surfaceVariant = palette.surface, onSurface = palette.primary,
                onSurfaceVariant = palette.secondary
            ),
            typography = Typography,
            content = content
        )
    }
}
