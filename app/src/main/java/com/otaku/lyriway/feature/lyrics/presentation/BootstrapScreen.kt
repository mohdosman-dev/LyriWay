package com.otaku.lyriway.feature.lyrics.presentation

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.otaku.lyriway.R
import com.otaku.lyriway.core.designsystem.LyriWayTheme
import androidx.lifecycle.compose.LifecycleStartEffect
import com.otaku.lyriway.feature.lyrics.domain.PlaybackStatus
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun BootstrapRoot(viewModel: NowPlayingViewModel = koinViewModel()) {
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
    BootstrapScreen(state, viewModel::onAction)
}

@Composable
internal fun BootstrapScreen(state: NowPlayingState, onAction: (NowPlayingAction) -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge)
            when (state.content) {
                ContentUi.PermissionRequired -> {
                    Text(stringResource(ContentUi.PermissionRequired.explanation.id))
                    Button(onClick = { onAction(NowPlayingAction.OpenSettings) }) {
                        Text(stringResource(R.string.open_settings))
                    }
                }
                ContentUi.Connecting -> Text(stringResource(R.string.connecting))
                ContentUi.NoMedia -> Text(stringResource(R.string.no_media))
                ContentUi.InsufficientMetadata -> Text(stringResource(R.string.incomplete))
                else -> state.track?.let { track ->
                    Text(track.title, style = MaterialTheme.typography.titleLarge)
                    Text(track.artist)
                    track.album?.let { Text(it) }
                    Text(stringResource(when (state.playback) {
                        PlaybackStatus.PLAYING -> R.string.playing
                        PlaybackStatus.PAUSED -> R.string.paused
                        PlaybackStatus.BUFFERING -> R.string.buffering
                        PlaybackStatus.STOPPED -> R.string.stopped
                        PlaybackStatus.UNKNOWN, null -> R.string.unknown
                    }))
                    Text(state.reportedPositionMs?.let { stringResource(R.string.position_ms, it) }
                        ?: stringResource(R.string.unknown_position))
                    track.durationMs?.let { Text(stringResource(R.string.duration_ms, it)) }
                }
            }
            if (state.content != ContentUi.PermissionRequired) {
                Button(onClick = { onAction(NowPlayingAction.Refresh) }) {
                    Text(stringResource(R.string.refresh))
                }
            }
        }
    }
}

@Preview
@Composable
private fun BootstrapPreview() {
    LyriWayTheme { BootstrapScreen(NowPlayingState(content = ContentUi.PermissionRequired)) {} }
}
