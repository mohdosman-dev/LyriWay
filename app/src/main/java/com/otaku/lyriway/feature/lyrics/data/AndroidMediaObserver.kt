package com.otaku.lyriway.feature.lyrics.data

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import java.util.UUID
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

// Accessed on the main thread by the visible observer and Compose root.
internal object SessionArtwork {
    private var entry: Pair<String, Bitmap>? = null

    fun referenceFor(bitmap: Bitmap): String {
        entry?.takeIf { it.second === bitmap }?.let { return it.first }
        val reference = "bitmap:${UUID.randomUUID()}"
        entry = reference to bitmap
        return reference
    }

    fun bitmapFor(reference: String?): Bitmap? =
        entry?.takeIf { it.first == reference }?.second

    fun clear(reference: String?) {
        if (entry?.first == reference) entry = null
    }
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
        private var artworkReference: String? = null
        private val metadata = mutableMapOf<MediaController, MediaMetadata?>()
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

                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        if (callbacks[controller] !== this) return
                        guarded {
                            this@VisibleSession.metadata[controller] = metadata
                            readCurrent()
                        }
                    }
                    override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()
                    override fun onSessionDestroyed() {
                        if (callbacks[controller] !== this) return
                        guarded {
                            callbacks.remove(controller)
                            metadata.remove(controller)
                            controller.unregisterCallback(this)
                            readCurrent()
                        }
                    }
                }
                callbacks[controller] = callback
                controller.registerCallback(callback, handler)
                metadata[controller] = controller.metadata
            }
            readCurrent()
        }

        private fun readCurrent() {
            val snapshots = metadata.map { (controller, info) -> controller.snapshot(info) to info }
            val current = selectSession(snapshots.map { it.first })
            val bitmap = (current as? MediaState.Current)?.let { selected ->
                snapshots.first { it.first === selected.snapshot }.second?.coverBitmap()
            }
            val nextReference = bitmap?.let(SessionArtwork::referenceFor)
            if (artworkReference != nextReference) SessionArtwork.clear(artworkReference)
            artworkReference = nextReference
            publish(if (current is MediaState.Current && nextReference != null) {
                val snapshot = current.snapshot
                MediaState.Current(snapshot.copy(track = snapshot.track.copy(localArtworkRef = nextReference)))
            } else {
                current
            })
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
            metadata.clear()
        }

        fun stop() {
            if (!active) return
            active = false
            SessionArtwork.clear(artworkReference)
            artworkReference = null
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

private fun MediaMetadata.coverBitmap(): Bitmap? =
    getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

private fun MediaController.snapshot(info: MediaMetadata?): PlaybackSnapshot {
    val playback = playbackState
    fun text(key: String) = info?.getText(key)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    val track = TrackMetadata(
        sessionId = "$packageName:${sessionToken.hashCode()}",
        mediaId = text(MediaMetadata.METADATA_KEY_MEDIA_ID),
        title = text(MediaMetadata.METADATA_KEY_TITLE) ?: text(MediaMetadata.METADATA_KEY_DISPLAY_TITLE),
        artist = text(MediaMetadata.METADATA_KEY_ARTIST),
        album = text(MediaMetadata.METADATA_KEY_ALBUM),
        durationMs = info?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 },
        localArtworkRef = sequenceOf(
            MediaMetadata.METADATA_KEY_ALBUM_ART_URI,
            MediaMetadata.METADATA_KEY_ART_URI,
            MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI
        ).mapNotNull(::text).firstOrNull { it.startsWith("content://") }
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
