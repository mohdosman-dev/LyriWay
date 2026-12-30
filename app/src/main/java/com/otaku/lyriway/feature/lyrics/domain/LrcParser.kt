package com.otaku.lyriway.feature.lyrics.domain

import com.otaku.lyriway.core.domain.Result

private val timestamp = Regex("""\[(\d+):([0-5]\d)(?:\.(\d{1,3}))?]""")

fun parseLrc(input: String): Result<LyricsContent.Timed, LyricsError> {
    val lines = mutableListOf<TimedLine>()
    for (raw in input.lineSequence()) {
        val line = raw.trim()
        var offset = 0
        val times = mutableListOf<Long>()
        while (true) {
            val tag = timestamp.matchAt(line, offset) ?: break
            val (minutes, seconds, fraction) = tag.destructured
            val remainder = seconds.toLong() * 1000 + fraction.padEnd(3, '0').toLong()
            val minutesValue = minutes.toLongOrNull()
            if (minutesValue != null && minutesValue <= (Long.MAX_VALUE - remainder) / 60000) {
                times.add(minutesValue * 60000 + remainder)
            }
            offset = tag.range.last + 1
        }
        val text = line.substring(offset).trim()
        if (text.isNotEmpty()) times.forEach { lines.add(TimedLine(it, text)) }
    }
    if (lines.isEmpty()) return Result.Failure(LyricsError.Malformed)

    // Stable ordering lets the last source line win a tie during lookup.
    return Result.Success(LyricsContent.Timed(lines.sortedBy { it.timestampMs }))
}
