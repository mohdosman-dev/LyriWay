package com.otaku.lyriway.feature.lyrics.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.otaku.lyriway.R
import com.otaku.lyriway.core.designsystem.*

@Composable
internal fun SyncedReading(
    track: TrackUi,
    artwork: Painter?,
    lines: List<LineUi>,
    current: Int?,
    follow: Boolean,
    paused: Boolean = false,
    positionAvailable: Boolean = true,
    onRejoin: () -> Unit = {},
    onDrag: () -> Unit
) {
    val mode = when {
        !positionAvailable -> R.string.unknown_position
        paused && !follow -> R.string.paused_browsing
        !follow -> R.string.browsing
        paused -> R.string.paused
        else -> R.string.synced
    }
    Reader(track, artwork, mode, if (follow) null else onRejoin) { list, header ->
        FollowLine(list, current, follow, header, onDrag)
        LazyColumn(
            Modifier.fillMaxSize(), state = list,
            verticalArrangement = Arrangement.spacedBy(if (follow) 28.dp else 24.dp)
        ) {
            if (header != null) item(key = "header") { header() }
            itemsIndexed(lines, key = { index, _ -> index }) { index, line ->
                Verse(line.text, current == index)
            }
        }
    }
}

@Composable
internal fun PlainReading(track: TrackUi, artwork: Painter?, text: String) {
    val lines = remember(text) { text.lines() }
    Reader(track, artwork, R.string.plain_lyrics, null) { list, header ->
        LazyColumn(
            Modifier.fillMaxSize(), state = list,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (header != null) item(key = "header") { header() }
            itemsIndexed(lines, key = { index, _ -> index }) { _, line ->
                Text(line, Modifier.fillMaxWidth(), color = LocalReadingColors.current.primary,
                    style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun Reader(
    track: TrackUi,
    artwork: Painter?,
    mode: Int,
    onRejoin: (() -> Unit)?,
    content: @Composable (LazyListState, (@Composable () -> Unit)?) -> Unit
) {
    key(track.identity ?: track) {
        val list = rememberLazyListState()
        ReadingSurface(artwork) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val compact = maxHeight < 280.dp * LocalDensity.current.fontScale
                val header: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        SongHeader(track.title, track.artist, artwork)
                        ReadingMode(stringResource(mode))
                    }
                }
                if (compact) {
                    content(list, header)
                } else {
                    val limit = maxHeight * .45f
                    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        Box(Modifier.heightIn(max = limit).verticalScroll(rememberScrollState())) { header() }
                        Box(Modifier.weight(1f)) { content(list, null) }
                    }
                }
            }
            if (onRejoin != null) ReadingAction(stringResource(R.string.rejoin), onRejoin)
        }
    }
}

@Composable
private fun FollowLine(
    list: LazyListState,
    current: Int?,
    follow: Boolean,
    header: (@Composable () -> Unit)?,
    onBrowse: () -> Unit
) {
    var moving by remember(list) { mutableStateOf(false) }
    val browse by rememberUpdatedState(onBrowse)
    val following by rememberUpdatedState(follow)
    LaunchedEffect(list) {
        list.interactionSource.interactions.collect {
            if (it is DragInteraction.Start && following) browse()
        }
    }
    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress }.collect { scrolling ->
            if (scrolling && !moving && following) browse()
        }
    }
    val offset = if (header == null) 0 else 1
    LaunchedEffect(list, current, follow, offset) {
        if (!follow) return@LaunchedEffect
        if (current == null) {
            list.requestScrollToItem(0)
            return@LaunchedEffect
        }
        val index = current + offset
        moving = true
        try {
            // A distant seek needs a layout pass before we know the wrapped row height.
            if (list.layoutInfo.visibleItemsInfo.none { it.index == index }) {
                list.requestScrollToItem(index, -list.layoutInfo.viewportSize.height / 3)
                withFrameNanos { }
            }
            val layout = list.layoutInfo
            val row = layout.visibleItemsInfo.firstOrNull { it.index == index } ?: return@LaunchedEffect
            val distance = row.offset + row.size / 2f - layout.viewportSize.height * .4f
            // Compose honors the system animator duration scale, including zero.
            list.animateScrollBy(distance, tween(200, easing = LinearOutSlowInEasing))
        } finally {
            moving = false
        }
    }
}

@Composable
private fun Verse(text: String, active: Boolean) {
    val colors = LocalReadingColors.current
    val description = stringResource(R.string.current_line)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).semantics(mergeDescendants = true) {
        selected = active
        if (active) stateDescription = description
    }) {
        if (active) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(colors.accent, RoundedCornerShape(50)))
            Spacer(Modifier.width(12.dp))
        }
        Text(text, Modifier.weight(1f), color = if (active) colors.accent else colors.secondary,
            style = if (active) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium)
    }
}
