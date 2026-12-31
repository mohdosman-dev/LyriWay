package com.otaku.lyriway.feature.lyrics.data

import com.otaku.lyriway.core.domain.DataError
import com.otaku.lyriway.core.domain.Result
import com.otaku.lyriway.feature.lyrics.domain.*
import kotlinx.coroutines.*
import org.koin.dsl.module
import java.util.LinkedHashMap

internal val lyricsDataModule = module {
    single<LyricsRemoteDataSource> { LrclibRemoteDataSource(get(), "LyriWay/1.0 (https://github.com/mohdosman-dev/LyriWay)") }
    factory<LyricsMemoryDataSource> { LruLyricsMemory() }
    single<LyricsRepository> { SessionLyricsRepository(get(), get()) }
}

internal class LruLyricsMemory : LyricsMemoryDataSource {
    private val entries = object : LinkedHashMap<LyricsKey, LyricsDocument>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LyricsKey, LyricsDocument>) =
            size > 8
    }

    override fun get(key: LyricsKey) = entries[key]
    override fun put(key: LyricsKey, document: LyricsDocument) {
        entries[key] = document
    }
    override fun clear() = entries.clear()
}

private typealias Lookup = Result<LyricsDocument, LyricsError>

internal class SessionLyricsRepository(
    private val remote: LyricsRemoteDataSource,
    private val memory: LyricsMemoryDataSource,
    private val nowMs: () -> Long = { System.nanoTime() / 1_000_000 }
) : LyricsRepository {
    private class Flight(val key: LyricsKey, val request: Deferred<Lookup>) {
        var waiters = 0
    }

    private val lock = Any()
    private var visible: CoroutineScope? = null
    private var active: Flight? = null
    // Provider-wide throttling contains no track data and survives a visibility change.
    private var retryAt = Long.MIN_VALUE

    override fun startSession(scope: CoroutineScope) = synchronized(lock) {
        endSession()
        scope.ensureActive()
        visible = scope
    }

    override fun endSession() = synchronized(lock) {
        visible = null
        invalidate()
        memory.clear()
    }

    private fun invalidate() {
        val previous = active
        active = null
        previous?.request?.cancel()
    }

    override suspend fun lookup(key: LyricsKey): Lookup {
        currentCoroutineContext().ensureActive()
        val flight = synchronized(lock) {
            val scope = visible ?: throw CancellationException("No visible session")
            scope.ensureActive()
            if (active?.key != key) invalidate()
            memory.get(key)?.let { return Result.Success(it) }
            val now = nowMs()
            if (retryAt > now) {
                return Result.Failure(LyricsError.Network(DataError.Network.RATE_LIMITED, retryAt - now))
            }
            val shared = active ?: Flight(key, scope.async(start = CoroutineStart.LAZY) {
                remote.lookup(key)
            }).also { active = it }
            shared.waiters++
            shared
        }
        try {
            val result = flight.request.await()
            currentCoroutineContext().ensureActive()
            synchronized(lock) {
                // Reference identity also protects A → B → A and a reopened session.
                if (active !== flight) throw CancellationException("Superseded lookup")
                visible?.ensureActive()
                when (result) {
                    is Result.Success -> memory.put(key, result.data)
                    is Result.Failure -> {
                        val error = result.error
                        if (error is LyricsError.Network && error.cause == DataError.Network.RATE_LIMITED) {
                            val delay = error.retryAfterMs ?: 1000L
                            retryAt = nowMs().coerceAtMost(Long.MAX_VALUE - delay) + delay
                        }
                    }
                }
            }
            return result
        } finally {
            synchronized(lock) {
                flight.waiters--
                if (active === flight && flight.waiters == 0) invalidate()
            }
        }
    }
}
