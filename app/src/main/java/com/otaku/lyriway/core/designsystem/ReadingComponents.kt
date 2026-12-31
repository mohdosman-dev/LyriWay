package com.otaku.lyriway.core.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.runtime.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.otaku.lyriway.R

@Composable
internal fun ReadingSurface(art: Painter? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalReadingColors.current
    Box(Modifier.fillMaxSize().background(colors.gradient)) {
        if (art != null) Image(
            art, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop,
            alpha = colors.artworkAlpha
        )
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            content = content
        )
    }
}

@Composable
internal fun SongHeader(title: String, artist: String, art: Painter?) {
    val colors = LocalReadingColors.current
    Row(Modifier.semantics(mergeDescendants = true) { heading() }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)).background(colors.surface)) {
            if (art != null) Image(art, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = colors.primary, style = MaterialTheme.typography.titleLarge)
            Text(artist, color = colors.secondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun BrandRow() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Image(painterResource(R.drawable.lyriway_symbol), null, Modifier.size(44.dp))
        Text(stringResource(R.string.app_name), color = LocalReadingColors.current.primary,
            style = MaterialTheme.typography.titleLarge)
    }
}

private val signal = listOf(6, 12, 22, 12, 32, 52, 26, 42, 64, 38, 22, 48, 32, 18, 24, 10, 6)
private val glyph = listOf(6, 14, 10, 17, 7)

@Composable
private fun Wave(compact: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        (if (compact) glyph else signal).forEachIndexed { index, height ->
            val color = when {
                compact -> LocalReadingColors.current.accent
                index < 9 -> Teal
                else -> Blue
            }
            Box(Modifier.size(if (compact) 3.dp else 5.dp, height.dp).background(color, RoundedCornerShape(50)))
        }
    }
}

@Composable
internal fun ReadingMode(label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Wave(compact = true)
        Text(label, color = LocalReadingColors.current.accent, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun SignalStatus(title: String, detail: String, permission: Boolean) {
    Column(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        if (permission) {
            Image(painterResource(R.drawable.lyriway_symbol), null, Modifier.size(96.dp))
        } else {
            Wave(compact = false)
        }
        Text(title, Modifier.semantics { heading() }, LocalReadingColors.current.primary,
            textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineLarge)
        Text(detail, color = LocalReadingColors.current.secondary, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium)
    }
}


@Composable
internal fun ReadingAction(label: String, onClick: () -> Unit) {
    val colors = LocalReadingColors.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(28.dp)
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .onFocusChanged { focused = it.isFocused }
            .then(if (focused) Modifier.border(2.dp, colors.accent, shape) else Modifier),
        shape = shape,
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
    }
}
