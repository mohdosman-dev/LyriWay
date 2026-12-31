package com.otaku.lyriway.feature.lyrics.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import com.otaku.lyriway.core.data.HttpClientFactory
import com.otaku.lyriway.core.domain.DataError.Network
import com.otaku.lyriway.core.domain.Result
import com.otaku.lyriway.feature.lyrics.domain.*
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.net.UnknownHostException
import java.net.SocketTimeoutException

internal val signal = LyricsKey("Signal & Echo", "Test Lab", "Demo", 120_600)
internal fun record(
    id: Int = 1,
    title: String = signal.title,
    seconds: Double = 121.0,
    timed: String? = "[00:00]Alpha\n[00:05]Beta\n[00:10]Gamma",
    plain: String? = "Alpha",
    instrumental: Boolean = false
): String {
    fun quoted(value: String?) = value?.let { "\"" + it.replace("\n", "\\n") + "\"" } ?: "null"
    return """{"id":$id,"trackName":"$title","artistName":"Test Lab","albumName":"Demo",
        "duration":$seconds,"instrumental":$instrumental,"syncedLyrics":${quoted(timed)},
        "plainLyrics":${quoted(plain)},"extra":true}"""
}

internal fun MockRequestHandleScope.jsonReply(body: String) =
    respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))

internal suspend fun withProvider(
    handler: MockRequestHandler,
    block: suspend (LrclibRemoteDataSource) -> Unit
) {
    val engine = MockEngine(handler)
    val client = HttpClientFactory.create(engine)
    try {
        block(LrclibRemoteDataSource(client, "LyriWay/1.0 (https://example.invalid)"))
    } finally {
        client.close()
        engine.close()
    }
}

class LrclibTest {
    @Test fun exactRequestAndTimedBoundary() = runTest {
        withProvider({ request ->
            assertThat(request.url.encodedPath).isEqualTo("/api/get")
            assertThat(request.url.parameters).isEqualTo(parametersOf(
                "track_name" to listOf(signal.title), "artist_name" to listOf(signal.artist),
                "album_name" to listOf("Demo"), "duration" to listOf("121")
            ))
            assertThat(request.headers[HttpHeaders.UserAgent]!!.contains("LyriWay")).isTrue()
            jsonReply(record())
        }) {
            val doc = (it.lookup(signal) as Result.Success).data
            assertThat(doc.providerId).isEqualTo("1")
            val snapshot = PlaybackSnapshot(TrackMetadata("local", null, "Signal", "Lab"),
                PlaybackStatus.PAUSED, 5000, null, 1f)
            val engine = LyricsSyncEngine { 0 }
            assertThat(engine.activeIndex(doc.content, snapshot.copy(positionMs = 4999))).isEqualTo(0)
            assertThat(engine.activeIndex(doc.content, snapshot)).isEqualTo(1)
        }
    }

    @Test fun missingSignatureSearchRejectsAmbiguity() = runTest {
        withProvider({ request ->
            assertThat(request.url.encodedPath).isEqualTo("/api/search")
            assertThat(request.url.parameters.names()).isEqualTo(setOf("track_name", "artist_name"))
            jsonReply("[${record()},${record(2)}]")
        }) {
            assertThat(it.lookup(signal.copy(album = null, durationMs = null)))
                .isEqualTo(Result.Failure(LyricsError.Ambiguous))
        }
    }

    @Test fun missingDirectRecordSearchesOnceAndValidatesVersion() = runTest {
        var calls = 0
        withProvider({ request ->
            calls++
            if (request.url.encodedPath == "/api/get") respond("", HttpStatusCode.NotFound)
            else jsonReply("[${record(2, "Signal & Echo (Live)")},${record(3)}]")
        }) {
            assertThat((it.lookup(signal) as Result.Success).data.providerId).isEqualTo("3")
            assertThat(calls).isEqualTo(2)
        }
    }

    @Test fun mismatchesAreUnavailable() = runTest {
        for (bad in listOf(record(title = "Signal & Echo (Remix)"), record(seconds = 123.0),
            record().replace("Demo", "Live"), record().replace("Test Lab", "New Lab"))) {
            withProvider({ if (it.url.encodedPath == "/api/get") jsonReply(bad) else jsonReply("[$bad]") }) {
                assertThat(it.lookup(signal)).isEqualTo(Result.Failure(LyricsError.NotFound))
            }
        }
    }

    @Test fun plainFallbackWithMissingOrBrokenTiming() = runTest {
        for (timed in listOf(null, "broken")) {
            withProvider({ jsonReply(record(timed = timed)) }) {
                assertThat((it.lookup(signal) as Result.Success).data.content)
                    .isEqualTo(LyricsContent.Plain("Alpha"))
            }
        }
    }

    @Test fun instrumentalHasItsOwnOutcome() = runTest {
        withProvider({ jsonReply(record(timed = null, plain = null, instrumental = true)) }) {
            assertThat((it.lookup(signal) as Result.Success).data.content).isEqualTo(LyricsContent.Instrumental)
        }
    }

    @Test fun missingIsDistinctFromMalformed() = runTest {
        withProvider({ jsonReply("[]") }) {
            assertThat(it.lookup(signal.copy(album = null))).isEqualTo(Result.Failure(LyricsError.NotFound))
        }
        withProvider({ jsonReply(record(timed = null, plain = null)) }) {
            assertThat(it.lookup(signal)).isEqualTo(Result.Failure(LyricsError.NotFound))
        }
        withProvider({ jsonReply(record(timed = "broken", plain = null)) }) {
            assertThat(it.lookup(signal)).isEqualTo(Result.Failure(LyricsError.Malformed))
        }
    }

    @Test fun failuresNeverTriggerSearch() = runTest {
        suspend fun verify(error: LyricsError, handler: MockRequestHandler) {
            var calls = 0
            withProvider({ calls++; handler(it) }) {
                assertThat(it.lookup(signal)).isEqualTo(Result.Failure(error))
                assertThat(calls).isEqualTo(1)
            }
        }
        verify(LyricsError.Network(Network.RATE_LIMITED, 7000)) {
            respond("", HttpStatusCode.TooManyRequests, headersOf(HttpHeaders.RetryAfter, "7"))
        }
        verify(LyricsError.Network(Network.SERVER)) { respond("", HttpStatusCode.ServiceUnavailable) }
        verify(LyricsError.Network(Network.TIMEOUT)) { throw SocketTimeoutException() }
        verify(LyricsError.Network(Network.NO_INTERNET)) { throw UnknownHostException() }
        verify(LyricsError.Network(Network.SERIALIZATION)) { jsonReply("{bad") }
    }

    @Test fun cancellationPropagates() = runTest {
        withProvider({ throw CancellationException("cancel") }) {
            val result = runCatching { it.lookup(signal) }
            assertThat(result.exceptionOrNull() is CancellationException).isTrue()
        }
    }
}
