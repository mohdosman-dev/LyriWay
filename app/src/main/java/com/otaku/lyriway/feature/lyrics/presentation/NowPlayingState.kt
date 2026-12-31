package com.otaku.lyriway.feature.lyrics.presentation

import com.otaku.lyriway.R
import com.otaku.lyriway.core.domain.DataError
import com.otaku.lyriway.core.presentation.UiText
import com.otaku.lyriway.feature.lyrics.domain.*

internal data class NowPlayingState(
    val track: TrackUi? = null,
    val playback: PlaybackStatus? = null,
    val reportedPositionMs: Long? = null,
    val content: ContentUi = ContentUi.Connecting,
    val attribution: String? = null,
    val activeIndex: Int? = null,
    val autoFollow: Boolean = true
)

internal data class TrackUi(
    val title: String,
    val artist: String,
    val album: String?,
    val durationMs: Long?,
    val artworkRef: String?,
    val identity: TrackIdentity? = null
)

internal data class LineUi(val timestampMs: Long, val text: String)

internal sealed interface ContentUi {
    data object Connecting : ContentUi
    data object PermissionRequired : ContentUi {
        val explanation = UiText(R.string.access_explanation)
    }
    data object NoMedia : ContentUi
    data object InsufficientMetadata : ContentUi
    data object Loading : ContentUi
    data class Timed(val lines: List<LineUi>) : ContentUi
    data class Plain(val text: String) : ContentUi
    data object Instrumental : ContentUi
    data class Unavailable(val message: UiText) : ContentUi
    data class Retryable(val message: UiText, val retryAfterMs: Long?) : ContentUi
}

internal sealed interface NowPlayingAction {
    data class VisibilityChanged(val visible: Boolean) : NowPlayingAction
    data object OpenSettings : NowPlayingAction
    data object Refresh : NowPlayingAction
    data object Retry : NowPlayingAction
    data object ManualScroll : NowPlayingAction
    data object ResumeFollow : NowPlayingAction
}

internal sealed interface NowPlayingEvent {
    data object OpenSettings : NowPlayingEvent
}

internal fun TrackMetadata.toUi(): TrackUi? {
    if (title.isNullOrBlank() || artist.isNullOrBlank()) return null
    return TrackUi(title, artist, album, durationMs, localArtworkRef, identity)
}

internal fun LyricsContent.toUi(): ContentUi = when (this) {
    is LyricsContent.Timed -> ContentUi.Timed(lines.map { LineUi(it.timestampMs, it.text) })
    is LyricsContent.Plain -> ContentUi.Plain(text)
    LyricsContent.Instrumental -> ContentUi.Instrumental
}

internal fun LyricsError.toUiText() = UiText(when (this) {
    LyricsError.NotFound -> R.string.lyrics_missing
    LyricsError.Ambiguous -> R.string.lyrics_ambiguous
    LyricsError.Malformed -> R.string.lyrics_invalid
    LyricsError.ProviderDisabled -> R.string.lyrics_disabled
    is LyricsError.Network -> when (cause) {
        DataError.Network.NO_INTERNET -> R.string.lyrics_offline
        DataError.Network.RATE_LIMITED -> R.string.lyrics_limited
        DataError.Network.SERIALIZATION -> R.string.lyrics_invalid
        DataError.Network.TIMEOUT, DataError.Network.SERVER, DataError.Network.UNKNOWN ->
            R.string.lyrics_temporary
    }
})

internal fun LyricsError.toUi(): ContentUi = when (this) {
    is LyricsError.Network -> ContentUi.Retryable(toUiText(), retryAfterMs)
    else -> ContentUi.Unavailable(toUiText())
}
