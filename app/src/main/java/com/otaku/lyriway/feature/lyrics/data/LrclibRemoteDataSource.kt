package com.otaku.lyriway.feature.lyrics.data

import com.otaku.lyriway.core.data.HttpFailure
import com.otaku.lyriway.core.data.safeGet
import com.otaku.lyriway.core.domain.Result
import com.otaku.lyriway.feature.lyrics.domain.*
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.http.HttpHeaders
import kotlinx.serialization.Serializable
import kotlin.math.roundToLong

@Serializable
private data class LrclibDto(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val albumName: String? = null,
    val duration: Double,
    val instrumental: Boolean,
    val plainLyrics: String?,
    val syncedLyrics: String?
)

private fun LrclibDto.key() = LyricsKey(
    trackName, artistName, albumName, (duration * 1000).roundToLong()
)

private fun LrclibDto.document(): Result<LyricsDocument, LyricsError> {
    val timed = syncedLyrics?.takeIf { it.isNotBlank() }?.let(::parseLrc)
    val content = when {
        instrumental -> LyricsContent.Instrumental
        timed is Result.Success -> timed.data
        !plainLyrics.isNullOrBlank() -> LyricsContent.Plain(plainLyrics)
        timed != null -> return Result.Failure(LyricsError.Malformed)
        else -> return Result.Failure(LyricsError.NotFound)
    }
    return Result.Success(LyricsDocument(id.toString(), content, "LRCLIB"))
}

internal class LrclibRemoteDataSource(
    private val client: HttpClient,
    // Only configure a client identity once production access is approved.
    private val userAgent: String? = null
) : LyricsRemoteDataSource {
    override suspend fun lookup(key: LyricsKey): Result<LyricsDocument, LyricsError> {
        if (userAgent.isNullOrBlank()) return Result.Failure(LyricsError.ProviderDisabled)
        if (key.title.isBlank() || key.artist.isBlank()) return Result.Failure(LyricsError.NotFound)
        val seconds = key.durationMs?.let { (it / 1000.0).roundToLong() }
        if (!key.album.isNullOrBlank() && seconds != null && seconds in 1L..3600L) {
            when (val direct = fetch<LrclibDto>("get", key, seconds)) {
                is Result.Success -> {
                    val dto = direct.data
                    if (!dto.valid()) return Result.Failure(LyricsError.Malformed)
                    if (key.matches(dto.key())) return dto.document()
                }
                is Result.Failure -> if (direct.error != LyricsError.NotFound) return direct
            }
        }
        return when (val search = fetch<List<LrclibDto>>("search", key)) {
            is Result.Failure -> search
            is Result.Success -> {
                if (search.data.any { !it.valid() }) return Result.Failure(LyricsError.Malformed)
                val matches = search.data.filter { key.matches(it.key()) }.distinctBy { it.id }
                when (matches.size) {
                    0 -> Result.Failure(LyricsError.NotFound)
                    1 -> matches.single().document()
                    else -> Result.Failure(LyricsError.Ambiguous)
                }
            }
        }
    }

    private fun LrclibDto.valid() = id > 0 && trackName.isNotBlank() && artistName.isNotBlank() &&
        duration.isFinite() && duration > 0

    private suspend inline fun <reified T : Any> fetch(
        route: String, key: LyricsKey, seconds: Long? = null
    ): Result<T, LyricsError> {
        val result = safeGet<T> {
            client.get("https://lrclib.net/api/$route") {
                header(HttpHeaders.UserAgent, userAgent)
                parameter("track_name", key.title.trim())
                parameter("artist_name", key.artist.trim())
                if (seconds != null) {
                    parameter("album_name", key.album?.trim())
                    parameter("duration", seconds)
                }
            }
        }
        return when (result) {
            is Result.Success -> result
            is Result.Failure -> Result.Failure(when (val error = result.error) {
                HttpFailure.Missing -> LyricsError.NotFound
                is HttpFailure.Failure -> LyricsError.Network(error.cause, error.retryAfterMs)
            })
        }
    }
}
