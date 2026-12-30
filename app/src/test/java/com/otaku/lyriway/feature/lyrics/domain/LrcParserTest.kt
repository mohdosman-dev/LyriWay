package com.otaku.lyriway.feature.lyrics.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.otaku.lyriway.core.domain.Result
import org.junit.jupiter.api.Test

class LrcParserTest {
    @Test
    fun `converts fractions and expands repeated tags in chronological order`() {
        val input = "[01:01.007][00:02.5]إشارة\r\n[00:03.04]Beta\n[00:01]Alpha"
        assertThat(parseLrc(input)).isEqualTo(
            Result.Success(
                LyricsContent.Timed(
                    listOf(
                        TimedLine(1000, "Alpha"),
                        TimedLine(2500, "إشارة"),
                        TimedLine(3040, "Beta"),
                        TimedLine(61007, "إشارة")
                    )
                )
            )
        )
    }

    @Test
    fun `equal timestamps retain input order`() {
        val input = "[00:05]First\n[00:01]Start\n[00:05.000]Second"
        assertThat(parseLrc(input)).isEqualTo(
            Result.Success(
                LyricsContent.Timed(
                    listOf(TimedLine(1000, "Start"), TimedLine(5000, "First"), TimedLine(5000, "Second"))
                )
            )
        )
    }

    @Test
    fun `skips metadata invalid seconds bad fractions and overflow without losing valid lines`() {
        val input = """
            [ar:Fixture]
            no tag
            [00:60]bad
            [-1:02]bad
            [00:02.1234]bad
            [999999999999999999:00]bad
            [00:02
            [00:02.12]Valid
        """.trimIndent()
        assertThat(parseLrc(input)).isEqualTo(
            Result.Success(LyricsContent.Timed(listOf(TimedLine(2120, "Valid"))))
        )
    }

    @Test
    fun `no usable timed text returns a typed failure`() {
        listOf("", "Plain text", "[00:00] ", "[xx:yy]Invalid", "[00:99]Invalid").forEach {
            assertThat(parseLrc(it)).isEqualTo(Result.Failure(LyricsError.Malformed))
        }
    }
}
