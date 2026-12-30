package com.otaku.lyriway.feature.lyrics.domain

import com.otaku.lyriway.core.domain.Error
import kotlinx.coroutines.flow.Flow

data class TrackIdentity(
    val sessionId: String,
    val mediaId: String?,
    val title: String?,
    val artist: String?,
    val album: String?,
    val durationMs: Long?
)

data class TrackMetadata(
    val sessionId: String,
    val mediaId: String?,
    val title: String?,
    val artist: String?,
    val album: String? = null,
    val durationMs: Long? = null,
    val localArtworkRef: String? = null
) {
    val identity get() = TrackIdentity(sessionId, mediaId, title, artist, album, durationMs)
}

enum class PlaybackStatus { PLAYING, BUFFERING, PAUSED, STOPPED, UNKNOWN }

data class PlaybackSnapshot(
    val track: TrackMetadata,
    val status: PlaybackStatus,
    val positionMs: Long?,
    val updatedAtElapsedMs: Long?,
    val speed: Float
)

sealed interface MediaState {
    data object PermissionRequired : MediaState, Error
    data object Connecting : MediaState
    data object NoMedia : MediaState
    data object InsufficientMetadata : MediaState, Error
    data class Current(val snapshot: PlaybackSnapshot) : MediaState
}

fun interface MediaObserver {
    fun observe(): Flow<MediaState>
}

private val priority = listOf(PlaybackStatus.PLAYING, PlaybackStatus.BUFFERING, PlaybackStatus.PAUSED)

fun selectSession(sessions: Collection<PlaybackSnapshot>): MediaState {
    val selected = sessions.asSequence()
        .filter { it.status in priority }
        .minWithOrNull(
            compareBy<PlaybackSnapshot> { priority.indexOf(it.status) }
                .thenByDescending { it.updatedAtElapsedMs }
                .thenBy { it.track.sessionId }
        ) ?: return MediaState.NoMedia
    return if (selected.track.title.isNullOrBlank() || selected.track.artist.isNullOrBlank()) {
        MediaState.InsufficientMetadata
    } else {
        MediaState.Current(selected)
    }
}
