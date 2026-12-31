package com.otaku.lyriway.feature.lyrics.presentation

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import com.otaku.lyriway.core.designsystem.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.runtime.key
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.otaku.lyriway.R
import androidx.lifecycle.compose.LifecycleStartEffect
import com.otaku.lyriway.feature.lyrics.domain.PlaybackStatus
import org.koin.androidx.compose.koinViewModel

@Serializable
internal data object NowPlayingRoute

internal fun NavGraphBuilder.lyricsGraph() {
    composable<NowPlayingRoute> { NowPlayingRoot() }
}

@Composable
internal fun NowPlayingRoot(viewModel: NowPlayingViewModel = koinViewModel()) {
    LifecycleStartEffect(viewModel) {
        viewModel.onAction(NowPlayingAction.VisibilityChanged(true))
        onStopOrDispose { viewModel.onAction(NowPlayingAction.VisibilityChanged(false)) }
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.onAction(NowPlayingAction.Refresh)
    }
    LaunchedEffect(viewModel, settings) {
        viewModel.events.collect { event ->
            if (event == NowPlayingEvent.OpenSettings) {
                try {
                    settings.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.settings_unavailable, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val artwork = key(state.track) { rememberLocalArtwork(state.track?.artworkRef) }
    NowPlayingScreen(state, viewModel.hasObservedAccess, artwork, viewModel::onAction)
}

@Composable
internal fun NowPlayingScreen(
    state: NowPlayingState,
    accessRevoked: Boolean = false,
    artwork: Painter? = null,
    onAction: (NowPlayingAction) -> Unit
) {
    val track = state.track
    when (val content = state.content) {
        is ContentUi.Timed -> if (track != null) {
            SyncedReading(
                track, artwork, content.lines, state.activeIndex, state.autoFollow,
                paused = state.playback == PlaybackStatus.PAUSED,
                positionAvailable = state.reportedPositionMs != null,
                onRejoin = { onAction(NowPlayingAction.ResumeFollow) },
                onDrag = { onAction(NowPlayingAction.ManualScroll) }
            )
        }
        is ContentUi.Plain -> if (track != null) PlainReading(track, artwork, content.text)
        ContentUi.PermissionRequired -> Status(
            if (accessRevoked) R.string.revoked_title else R.string.access_title,
            if (accessRevoked) R.string.revoked_detail else ContentUi.PermissionRequired.explanation.id,
            action = R.string.open_settings, permission = true
        ) { onAction(NowPlayingAction.OpenSettings) }
        ContentUi.Connecting -> Status(R.string.connecting, R.string.detecting_detail)
        ContentUi.NoMedia -> Status(R.string.no_media, R.string.no_media_detail)
        ContentUi.InsufficientMetadata -> Status(R.string.incomplete_title, R.string.incomplete)
        ContentUi.Loading -> Status(R.string.finding_lyrics, R.string.finding_detail, track, artwork)
        ContentUi.Instrumental -> Status(R.string.instrumental, R.string.instrumental_detail, track, artwork)
        is ContentUi.Unavailable -> Status(R.string.unavailable, content.message.id, track, artwork)
        is ContentUi.Retryable -> Status(
            R.string.failed_lookup, content.message.id, track, artwork, R.string.try_again
        ) { onAction(NowPlayingAction.Retry) }
    }
}

@Composable
private fun Status(
    title: Int,
    detail: Int,
    track: TrackUi? = null,
    artwork: Painter? = null,
    action: Int? = null,
    permission: Boolean = false,
    onClick: () -> Unit = {}
) {
    ReadingSurface {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val height = maxHeight
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = height),
                verticalArrangement = Arrangement.Top
            ) {
                if (track == null) BrandRow() else SongHeader(track.title, track.artist, artwork)
                Spacer(Modifier.height(24.dp))
                Spacer(Modifier.weight(1f))
                SignalStatus(stringResource(title), stringResource(detail), permission)
                Spacer(Modifier.weight(1f))
                if (action != null) {
                    Spacer(Modifier.height(24.dp))
                    ReadingAction(stringResource(action), onClick)
                }
            }
        }
    }
}
