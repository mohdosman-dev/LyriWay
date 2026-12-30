package com.otaku.lyriway.feature.lyrics.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.junit.jupiter.api.Test

class LyricsSyncEngineTest {
    private var now = 1000L
    private val engine = LyricsSyncEngine { now }
    private val playing = PlaybackSnapshot(
        TrackMetadata("session", "fixture", "Signal", "Lab", durationMs = 12000),
        PlaybackStatus.PLAYING, 4000, now, 1f
    )
    private val timed = LyricsContent.Timed(
        listOf(TimedLine(0, "A"), TimedLine(5000, "B"), TimedLine(10000, "C"))
    )

    @Test
    fun `exact boundaries switch the active line and retain the last one`() {
        for ((position, index) in listOf(0L to 0, 4000L to 0, 4999L to 0, 5000L to 1,
            9999L to 1, 10000L to 2, 11999L to 2)) {
            assertThat(engine.activeIndex(timed, playing.copy(positionMs = position))).isEqualTo(index)
        }
    }

    @Test
    fun `no early highlight and last duplicate wins`() {
        val delayed = LyricsContent.Timed(listOf(TimedLine(5000, "A"), TimedLine(5000, "B")))
        assertThat(engine.activeIndex(delayed, playing)).isNull()
        now += 1000
        assertThat(engine.activeIndex(delayed, playing)).isEqualTo(1)
    }

    @Test
    fun `pause and buffering freeze while resume uses a fresh anchor`() {
        val paused = playing.copy(status = PlaybackStatus.PAUSED)
        now += 30000
        assertThat(engine.activeIndex(timed, paused)).isEqualTo(0)
        assertThat(engine.positionMs(playing.copy(status = PlaybackStatus.BUFFERING))).isEqualTo(4000L)
        val resumed = playing.copy(updatedAtElapsedMs = now)
        assertThat(engine.activeIndex(timed, resumed)).isEqualTo(0)
        now += 1000
        assertThat(engine.activeIndex(timed, resumed)).isEqualTo(1)
    }

    @Test
    fun `seek replaces the anchor in both directions even while paused`() {
        now += 2000
        val forward = playing.copy(positionMs = 11000, updatedAtElapsedMs = now)
        assertThat(engine.activeIndex(timed, forward)).isEqualTo(2)
        val back = forward.copy(positionMs = 1500, status = PlaybackStatus.PAUSED)
        assertThat(engine.activeIndex(timed, back)).isEqualTo(0)
    }

    @Test
    fun `speed changes apply only from their reported anchor`() {
        val slow = playing.copy(speed = 0.5f)
        now += 1999
        assertThat(engine.positionMs(slow)).isEqualTo(4999L)
        val fast = playing.copy(positionMs = 4999, updatedAtElapsedMs = now, speed = 2f)
        now += 1000
        assertThat(engine.positionMs(fast)).isEqualTo(6999L)
    }

    @Test
    fun `invalid time or speed freezes at the report`() {
        now += 3000
        listOf(null, -1L, 0L, now + 1).forEach {
            assertThat(engine.positionMs(playing.copy(updatedAtElapsedMs = it))).isEqualTo(4000L)
        }
        listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY).forEach {
            assertThat(engine.positionMs(playing.copy(speed = it))).isEqualTo(4000L)
        }
    }

    @Test
    fun `unknown position never invents an active line`() {
        val unknown = playing.copy(positionMs = null)
        now += 6000
        assertThat(engine.positionMs(unknown)).isNull()
        assertThat(engine.activeIndex(timed, unknown)).isNull()
    }

    @Test
    fun `clamps to zero and known duration without overflow`() {
        assertThat(engine.positionMs(playing.copy(positionMs = -1))).isEqualTo(0L)
        now += 20000
        assertThat(engine.positionMs(playing)).isEqualTo(12000L)
        val unbounded = playing.copy(track = playing.track.copy(durationMs = null))
        assertThat(engine.positionMs(unbounded)).isEqualTo(24000L)
        assertThat(engine.positionMs(playing.copy(speed = Float.MAX_VALUE))).isEqualTo(12000L)
    }

    @Test
    fun `plain instrumental and empty content never highlight`() {
        val plain = LyricsContent.Plain("Alpha\nBeta")
        listOf(plain, LyricsContent.Instrumental, LyricsContent.Timed(emptyList())).forEach {
            assertThat(engine.activeIndex(it, playing)).isNull()
        }
    }
}
