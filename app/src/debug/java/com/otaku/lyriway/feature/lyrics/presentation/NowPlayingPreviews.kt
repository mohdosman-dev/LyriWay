package com.otaku.lyriway.feature.lyrics.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.otaku.lyriway.R
import com.otaku.lyriway.core.presentation.UiText
import com.otaku.lyriway.feature.lyrics.domain.PlaybackStatus
import com.otaku.lyriway.core.designsystem.LyriWayTheme

private val sampleTrack = TrackUi("Salt Glass", "Mira Vale", null, null, null)
private val sampleLines = listOf(
    "The ferry slips away", "A coin of sun", "Caught in the rigging",
    "We fold the sea into our sleeves", "And walk home dripping blue",
    "Your shoes leave little islands", "All along the avenue",
    "By morning they are gone", "The pavement keeps the salt", "I keep the ticket stub"
).mapIndexed { i, text -> LineUi(i * 5000L, text) }

@Composable
private fun Sample(
    content: ContentUi = ContentUi.Timed(sampleLines),
    dark: Boolean = true,
    track: TrackUi? = sampleTrack,
    current: Int? = 3,
    paused: Boolean = false,
    follow: Boolean = true,
    revoked: Boolean = false
) {
    LyriWayTheme(dark) {
        NowPlayingScreen(
            NowPlayingState(
                track = track, playback = if (paused) PlaybackStatus.PAUSED else PlaybackStatus.PLAYING,
                reportedPositionMs = (current ?: 0) * 5000L,
                content = content, activeIndex = current, autoFollow = follow
            ),
            accessRevoked = revoked,
            artwork = if (track == sampleTrack) painterResource(R.drawable.salt_glass) else null
        ) {}
    }
}

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun SyncedDark() = Sample()

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun SyncedLight() = Sample(dark = false)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun FirstUse() = Sample(ContentUi.PermissionRequired, track = null)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun AccessRevoked() = Sample(ContentUi.PermissionRequired, track = null, revoked = true)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun Detecting() = Sample(ContentUi.Connecting, track = null)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun NoPlayer() = Sample(ContentUi.NoMedia, track = null)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun Incomplete() = Sample(ContentUi.InsufficientMetadata, track = null)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun Loading() = Sample(ContentUi.Loading)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun BeforeFirst() = Sample(current = null)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun Paused() = Sample(paused = true)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun Browsing() = Sample(follow = false)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun Plain() = Sample(ContentUi.Plain(sampleLines.joinToString("\n") { it.text }), dark = false)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun Unavailable() = Sample(ContentUi.Unavailable(UiText(R.string.lyrics_missing)))

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun Disabled() = Sample(ContentUi.Unavailable(UiText(R.string.lyrics_disabled)))

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun Instrumental() = Sample(ContentUi.Instrumental)

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun Retry() = Sample(ContentUi.Retryable(UiText(R.string.lyrics_offline), null))

@Preview(widthDp = 360, fontScale = 1.22f, heightDp = 868, showSystemUi = true)
@Composable
private fun LargeText() = Sample()

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun TrackChange() = Sample(ContentUi.Loading, track = TrackUi("Paper Planets", "Elio North", null, null, null))

@Preview(widthDp = 400, heightDp = 868, showSystemUi = true)
@Composable
private fun MixedScript() = Sample(ContentUi.Plain("نسيم البحر\nA quiet horizon\nسطر ٣ • Signal"), dark = false)
