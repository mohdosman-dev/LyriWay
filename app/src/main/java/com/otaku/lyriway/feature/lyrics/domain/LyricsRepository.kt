package com.otaku.lyriway.feature.lyrics.domain

import com.otaku.lyriway.core.domain.Result
import kotlinx.coroutines.CoroutineScope
import kotlin.math.abs

interface LyricsRepository {
    fun startSession(scope: CoroutineScope)
    suspend fun lookup(key: LyricsKey): Result<LyricsDocument, LyricsError>
    fun endSession()
}

private val whitespace = Regex("\\s+")
private fun String.normalized() = trim().replace(whitespace, " ").lowercase()

// Preserve punctuation and recording qualifiers. Only the provider comparison allows drift.
internal fun LyricsKey.matches(candidate: LyricsKey): Boolean {
    if (title.isBlank() || artist.isBlank()) return false
    if (title.normalized() != candidate.title.normalized() ||
        artist.normalized() != candidate.artist.normalized()) return false
    if (!album.isNullOrBlank() && album.normalized() != candidate.album?.normalized()) return false
    return durationMs == null || (durationMs > 0 && candidate.durationMs != null &&
        candidate.durationMs > 0 && abs(durationMs - candidate.durationMs) <= 2000)
}
