package com.otaku.lyriway.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
internal data class ReadingColors(
    val canvas: Color, val surface: Color, val primary: Color, val secondary: Color,
    val accent: Color, val action: Color, val onAction: Color,
    val gradient: Brush, val artworkAlpha: Float
)

internal val Teal = Color(0xFF00CBA2)
internal val Blue = Color(0xFF0085FF)
private val Ink = Color(0xFF10182D)
private val Mint = Color(0xFF64F4D3)

internal val DarkReading = ReadingColors(
    Ink, Color(0xFF203952), Color.White, Color(0xFFB0C5DA), Mint, Mint, Ink,
    Brush.verticalGradient(listOf(Color(0xFF123F49), Color(0xFF101E36), Color(0xFF0B1226))),
    .095f
)
internal val LightReading = ReadingColors(
    Color(0xFFF5F7FF), Color(0xFFD9EBF7), Ink, Color(0xFF435B72),
    Color(0xFF006657), Color(0xFF005BC0), Color.White,
    Brush.verticalGradient(listOf(Color(0xFFD4F4F2), Color(0xFFF5F7FF), Color(0xFFDFE9FF))),
    .068f
)
internal val LocalReadingColors = staticCompositionLocalOf { LightReading }
