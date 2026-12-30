package com.otaku.lyriway.feature.lyrics.data

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationManagerCompat
import com.otaku.lyriway.feature.lyrics.domain.MediaObserver
import com.otaku.lyriway.feature.lyrics.domain.MediaState
import com.otaku.lyriway.feature.lyrics.domain.PlaybackSnapshot
import com.otaku.lyriway.feature.lyrics.domain.PlaybackStatus
import com.otaku.lyriway.feature.lyrics.domain.TrackMetadata
import com.otaku.lyriway.feature.lyrics.domain.selectSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

internal val mediaDataModule = module {
    single { ListenerConnection() }
    single<MediaObserver> { AndroidMediaObserver(androidContext(), get()) }
}

internal class AndroidMediaObserver(
    private val context: Context,
    private val connection: ListenerConnection
) : MediaObserver {
    private val component = ComponentName(context, MediaAccessService::class.java)

    private fun granted(): Boolean = if (Build.VERSION.SDK_INT >= 27) {
        context.getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(component)
    } else {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }

    override fun observe(): Flow<MediaState> = callbackFlow {
        val manager = context.getSystemService(MediaSessionManager::class.java)
        val handler = Handler(Looper.getMainLooper())
        val job = launch {
            connection.connected.collectLatest { connected ->
                if (!granted()) {
                    trySend(MediaState.PermissionRequired)
                } else if (!connected) {
                    trySend(MediaState.Connecting)
                } else {
                    val session = VisibleSession(manager, handler) { trySend(it) }
                    try {
                        session.start()
                        kotlinx.coroutines.awaitCancellation()
                    } finally {
                        session.stop()
                    }
                }
            }
        }
        awaitClose { job.cancel() }
    }.flowOn(Dispatchers.Main.immediate).distinctUntilChanged()

    // All registration, callbacks and teardown run on the main looper.
    private inner class VisibleSession(
        private val manager: MediaSessionManager,
        private val handler: Handler,
        private val publish: (MediaState) -> Unit
    ) {
        private var active = true
        private val callbacks = mutableMapOf<MediaController, MediaController.Callback>()
        private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener {
            guarded { replace(manager.getActiveSessions(component)) }
        }

        fun start() = guarded {
            manager.addOnActiveSessionsChangedListener(sessionsChanged, component, handler)
            replace(manager.getActiveSessions(component))
        }

        private fun guarded(block: () -> Unit) {
            if (!active) return
            try {
                if (connection.connected.value && granted()) {
                    block()
                    return
                }
            } catch (_: SecurityException) {
                // Access can change between the check and a binder call.
            }
            stop()
            publish(if (granted()) MediaState.Connecting else MediaState.PermissionRequired)
        }

        private fun replace(controllers: List<MediaController>) {
            clearControllers()
            controllers.forEach { controller ->
                val callback = object : MediaController.Callback() {
                    private fun refresh() {
                        if (callbacks[controller] === this) guarded { readCurrent() }
                    }

                    override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()
                    override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()
                    override fun onSessionDestroyed() {
                        if (callbacks[controller] !== this) return
                        guarded {
                            callbacks.remove(controller)
                            controller.unregisterCallback(this)
                            readCurrent()
                        }
                    }
                }
                callbacks[controller] = callback
                controller.registerCallback(callback, handler)
            }
            readCurrent()
        }

        private fun readCurrent() {
            publish(selectSession(callbacks.keys.map { it.snapshot() }))
        }

        private fun clearControllers() {
            callbacks.forEach { (controller, callback) ->
                try {
                    controller.unregisterCallback(callback)
                } catch (_: SecurityException) {
                    // Continue releasing the other controllers after revocation.
                }
            }
            callbacks.clear()
        }

        fun stop() {
            if (!active) return
            active = false
            try {
                manager.removeOnActiveSessionsChangedListener(sessionsChanged)
            } catch (_: SecurityException) {
                // The system may already have removed this registration.
            } finally {
                clearControllers()
            }
        }
    }
}

private fun MediaController.snapshot(): PlaybackSnapshot {
    val playback = playbackState
    val info = metadata
    fun text(key: String) = info?.getText(key)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    val track = TrackMetadata(
        sessionId = "$packageName:${sessionToken.hashCode()}",
        mediaId = text(MediaMetadata.METADATA_KEY_MEDIA_ID),
        title = text(MediaMetadata.METADATA_KEY_TITLE) ?: text(MediaMetadata.METADATA_KEY_DISPLAY_TITLE),
        artist = text(MediaMetadata.METADATA_KEY_ARTIST),
        album = text(MediaMetadata.METADATA_KEY_ALBUM),
        durationMs = info?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 },
        localArtworkRef = text(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)?.takeIf { it.startsWith("content://") }
    )
    val status = when (playback?.state) {
        PlaybackState.STATE_PLAYING -> PlaybackStatus.PLAYING
        PlaybackState.STATE_PAUSED -> PlaybackStatus.PAUSED
        PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING -> PlaybackStatus.BUFFERING
        PlaybackState.STATE_STOPPED -> PlaybackStatus.STOPPED
        else -> PlaybackStatus.UNKNOWN
    }
    return PlaybackSnapshot(
        track, status,
        playback?.position?.takeIf { it >= 0 && (track.durationMs == null || it <= track.durationMs) },
        playback?.lastPositionUpdateTime?.takeIf { it > 0 },
        playback?.playbackSpeed ?: 0f
    )
}
