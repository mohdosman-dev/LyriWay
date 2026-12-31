package com.otaku.lyriway.feature.lyrics.domain

import com.otaku.lyriway.core.domain.DataError
import com.otaku.lyriway.core.domain.Error
import com.otaku.lyriway.core.domain.Result

// Only fields suitable for matching may cross the remote boundary.
data class LyricsKey(val title: String, val artist: String, val album: String?, val durationMs: Long?)
data class TimedLine(val timestampMs: Long, val text: String)

sealed interface LyricsContent {
    data class Timed(val lines: List<TimedLine>) : LyricsContent
    data class Plain(val text: String) : LyricsContent
    data object Instrumental : LyricsContent
}

data class LyricsDocument(
    val providerId: String,
    val content: LyricsContent,
    val attribution: String? = null
)

sealed interface LyricsError : Error {
    data object ProviderDisabled : LyricsError
    data object NotFound : LyricsError
    data object Ambiguous : LyricsError
    data object Malformed : LyricsError
    data class Network(val cause: DataError.Network, val retryAfterMs: Long? = null) : LyricsError
}

interface LyricsRemoteDataSource {
    suspend fun lookup(key: LyricsKey): Result<LyricsDocument, LyricsError>
}

interface LyricsMemoryDataSource {
    fun get(key: LyricsKey): LyricsDocument?
    fun put(key: LyricsKey, document: LyricsDocument)
    fun clear()
}
