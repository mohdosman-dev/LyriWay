package com.otaku.lyriway.feature.lyrics.domain

/** The clock must use the same monotonic time base as the playback snapshots. */
class LyricsSyncEngine(private val elapsedRealtimeMs: () -> Long) {
    fun positionMs(snapshot: PlaybackSnapshot): Long? {
        val reported = snapshot.positionMs ?: return null
        val duration = snapshot.track.durationMs?.takeIf { it >= 0 } ?: Long.MAX_VALUE
        val anchor = reported.coerceIn(0L, duration)
        val updated = snapshot.updatedAtElapsedMs ?: return anchor
        val speed = snapshot.speed
        if (snapshot.status != PlaybackStatus.PLAYING || reported < 0 ||
            updated <= 0 || !speed.isFinite() || speed <= 0f
        ) return anchor

        val now = elapsedRealtimeMs()
        if (now <= updated) return anchor
        val advance = ((now - updated) * speed.toDouble()).toLong()
        return anchor + advance.coerceAtMost(duration - anchor)
    }

    fun activeIndex(content: LyricsContent, snapshot: PlaybackSnapshot): Int? {
        if (content !is LyricsContent.Timed) return null
        val position = positionMs(snapshot) ?: return null
        val lines = content.lines

        // Find the first timestamp strictly after the position, including across ties.
        var low = 0
        var high = lines.size
        while (low < high) {
            val mid = low + (high - low) / 2
            if (lines[mid].timestampMs <= position) low = mid + 1 else high = mid
        }
        return if (low == 0) null else low - 1
    }
}
