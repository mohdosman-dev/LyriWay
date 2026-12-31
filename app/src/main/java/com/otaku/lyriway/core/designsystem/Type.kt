package com.otaku.lyriway.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

private fun type(size: Int, height: Int, weight: FontWeight) = TextStyle(
    fontSize = size.sp, lineHeight = height.sp, fontWeight = weight,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    letterSpacing = 0.sp, textDirection = TextDirection.Content
)

internal val Typography = Typography(
    labelMedium = type(14, 20, FontWeight.Medium),
    bodyMedium = type(17, 25, FontWeight.Normal),
    labelLarge = type(16, 24, FontWeight.Bold),
    titleLarge = type(21, 27, FontWeight.Bold),
    headlineMedium = type(26, 34, FontWeight.Bold),
    headlineLarge = type(32, 39, FontWeight.Bold),
    bodyLarge = type(22, 32, FontWeight.Normal)
)
