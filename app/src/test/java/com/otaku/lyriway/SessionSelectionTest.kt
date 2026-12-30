package com.otaku.lyriway.feature.lyrics.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class SessionSelectionTest {
    private fun session(
        id: String = "a",
        status: PlaybackStatus = PlaybackStatus.PLAYING,
        updated: Long? = 10,
        title: String? = "Signal",
        artist: String? = "Test Lab",
        position: Long? = null
    ) = PlaybackSnapshot(TrackMetadata(id, null, title, artist), status, position, updated, 1f)

    @Test fun playingWinsEvenWhenPausedIsNewer() {
        val playing = session()
        val paused = session("b", PlaybackStatus.PAUSED, 20)
        assertThat(selectSession(listOf(paused, playing))).isEqualTo(MediaState.Current(playing))
        assertThat(selectSession(listOf(paused))).isEqualTo(MediaState.Current(paused))
    }

    @Test fun newestWinsAndTiesAreOrderIndependent() {
        val winner = session("b", updated = 20)
        val others = listOf(session(), session("c", updated = 20), session("d", updated = null))
        for (sessions in listOf(others + winner, listOf(winner) + others.reversed())) {
            assertThat(selectSession(sessions)).isEqualTo(MediaState.Current(winner))
        }
    }

    @Test fun stoppedAndUnknownAreIneligible() {
        assertThat(selectSession(emptyList())).isEqualTo(MediaState.NoMedia)
        for (status in listOf(PlaybackStatus.STOPPED, PlaybackStatus.UNKNOWN)) {
            assertThat(selectSession(listOf(session(status = status)))).isEqualTo(MediaState.NoMedia)
        }
    }

    @Test fun bufferingBeatsPaused() {
        val buffering = session(status = PlaybackStatus.BUFFERING)
        assertThat(selectSession(listOf(session("b", PlaybackStatus.PAUSED), buffering)))
            .isEqualTo(MediaState.Current(buffering))
    }

    @Test fun incompletePlayingTrackDoesNotFallBackToAnotherSong() {
        for (bad in listOf(session(title = " "), session(artist = null))) {
            assertThat(selectSession(listOf(bad, session("b", PlaybackStatus.PAUSED))))
                .isEqualTo(MediaState.InsufficientMetadata)
        }
    }

    @Test fun positionIsNullableAndDoesNotIdentifyTheTrack() {
        val first = session()
        assertThat((selectSession(listOf(first)) as MediaState.Current).snapshot.positionMs)
            .isEqualTo(null)
        assertThat(first.track.identity).isEqualTo(session(position = 500).track.identity)
        assertThat(first.track.identity == session(title = "Signal B").track.identity).isEqualTo(false)
        assertThat(first.track.identity == session("b").track.identity).isEqualTo(false)
    }
}
