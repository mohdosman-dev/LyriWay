package com.otaku.lyriway.feature.lyrics.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import com.otaku.lyriway.core.data.coreDataModule
import com.otaku.lyriway.core.domain.Result
import com.otaku.lyriway.feature.lyrics.domain.*
import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.koin.dsl.koinApplication

class SessionLyricsRepositoryTest {
    @Test fun concurrentLookupsShareWorkAndExitDropsCache() = runTest {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var calls = 0
        withProvider({
            calls++
            started.complete(Unit)
            release.await()
            jsonReply(record())
        }) { remote ->
            val repo = SessionLyricsRepository(remote, LruLyricsMemory())
            repo.startSession(this)
            val first = async { repo.lookup(signal) }
            started.await()
            val second = async(start = CoroutineStart.UNDISPATCHED) { repo.lookup(signal) }
            first.cancelAndJoin()
            release.complete(Unit)
            val result = second.await()
            assertThat(result is Result.Success).isTrue()
            assertThat(repo.lookup(signal)).isEqualTo(result)
            assertThat(calls).isEqualTo(1)
            repo.endSession()
            assertThat(runCatching { repo.lookup(signal) }.exceptionOrNull() is CancellationException).isTrue()
            assertThat(calls).isEqualTo(1)
            repo.startSession(this)
            repo.lookup(signal)
            assertThat(calls).isEqualTo(2)
            repo.endSession()
        }
    }

    @Test fun lateReplyCannotReplaceCurrentOrRefillClosedCache() = runTest {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val memory = LruLyricsMemory()
        val remote = object : LyricsRemoteDataSource {
            override suspend fun lookup(key: LyricsKey): Result<LyricsDocument, LyricsError> {
                if (key == signal) {
                    started.complete(Unit)
                    withContext(NonCancellable) { release.await() }
                }
                return Result.Success(LyricsDocument(key.title, LyricsContent.Plain("Test")))
            }
        }
        val repo = SessionLyricsRepository(remote, memory)
        repo.startSession(this)
        val old = async { repo.lookup(signal) }
        started.await()
        val next = signal.copy(title = "New")
        assertThat((repo.lookup(next) as Result.Success).data.providerId).isEqualTo("New")
        release.complete(Unit)
        old.join()
        assertThat(old.isCancelled).isTrue()
        assertThat(memory.get(signal)).isEqualTo(null)
        repo.endSession()
        assertThat(memory.get(next)).isEqualTo(null)
    }

    @Test fun exitCancelsPendingRequest() = runTest {
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        withProvider({
            started.complete(Unit)
            try { awaitCancellation() } finally { cancelled.complete(Unit) }
        }) {
            val repo = SessionLyricsRepository(it, LruLyricsMemory())
            repo.startSession(this)
            val pending = async { repo.lookup(signal) }
            started.await()
            repo.endSession()
            pending.join()
            cancelled.await()
            assertThat(pending.isCancelled).isTrue()
        }
    }

    @Test fun failuresAreRetryableAfterProviderCooldown() = runTest {
        var now = 0L
        var calls = 0
        withProvider({
            if (++calls == 1) respond("", HttpStatusCode.TooManyRequests, headersOf("Retry-After", "2"))
            else jsonReply(record())
        }) {
            val repo = SessionLyricsRepository(it, LruLyricsMemory()) { now }
            repo.startSession(this)
            assertThat(repo.lookup(signal) is Result.Failure).isTrue()
            now = 1999
            assertThat(repo.lookup(signal) is Result.Failure).isTrue()
            assertThat(calls).isEqualTo(1)
            now++
            assertThat(repo.lookup(signal) is Result.Success).isTrue()
            assertThat(calls).isEqualTo(2)
            repo.endSession()
        }
    }

    @Test fun leastRecentlyUsedVersionIsEvicted() {
        val memory = LruLyricsMemory()
        val doc = LyricsDocument("1", LyricsContent.Plain("Sample"))
        val keys = (0..8).map { signal.copy(durationMs = 121000L + it) }
        keys.take(8).forEach { memory.put(it, doc) }
        assertThat(memory.get(keys.first())).isEqualTo(doc)
        memory.put(keys.last(), doc)
        assertThat(memory.get(keys[1])).isEqualTo(null)
        assertThat(memory.get(keys.first())).isEqualTo(doc)
        assertThat(memory.get(signal)).isEqualTo(null)
    }

    @Test fun koinResolvesWithoutLiveAccess() = runTest {
        val app = koinApplication { modules(coreDataModule, lyricsDataModule) }
        try {
            val repo = app.koin.get<LyricsRepository>()
            repo.startSession(this)
            assertThat(repo.lookup(signal)).isEqualTo(Result.Failure(LyricsError.ProviderDisabled))
            repo.endSession()
        } finally {
            app.close()
        }
    }
}
