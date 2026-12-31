package com.otaku.lyriway.feature.lyrics.presentation

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.otaku.lyriway.core.domain.Result
import com.otaku.lyriway.feature.lyrics.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

internal val lyricsPresentationModule = module {
    single { LyricsSyncEngine { SystemClock.elapsedRealtime() } }
    viewModelOf(::NowPlayingViewModel)
}

internal class NowPlayingViewModel(
    private val observer: MediaObserver,
    private val repository: LyricsRepository,
    private val sync: LyricsSyncEngine
) : ViewModel() {
    private val mutableState = MutableStateFlow(NowPlayingState())
    val state = mutableState.asStateFlow()
    private val effects = Channel<NowPlayingEvent>(Channel.CONFLATED)
    val events = effects.receiveAsFlow()

    // Retain only the access history needed for the revoked copy across stops.
    var hasObservedAccess = false
        private set

    private var observation: Job? = null
    private var session: CoroutineScope? = null
    private var request: Job? = null
    private var ticker: Job? = null
    private var generation = 0L
    private var snapshot: PlaybackSnapshot? = null
    private var timed: LyricsContent.Timed? = null

    fun onAction(action: NowPlayingAction) {
        if (observation == null && action !is NowPlayingAction.VisibilityChanged) return
        when (action) {
            NowPlayingAction.OpenSettings -> if (state.value.content == ContentUi.PermissionRequired) {
                effects.trySend(NowPlayingEvent.OpenSettings)
            }
            NowPlayingAction.Refresh -> {
                stop()
                start()
            }
            NowPlayingAction.Retry -> if (state.value.content is ContentUi.Retryable) {
                snapshot?.let { load(it, state.value.track ?: return) }
            }
            NowPlayingAction.ManualScroll, NowPlayingAction.ResumeFollow -> if (timed != null) {
                mutableState.update { it.copy(autoFollow = action == NowPlayingAction.ResumeFollow) }
            }
            is NowPlayingAction.VisibilityChanged -> if (action.visible) start() else stop()
        }
    }

    private fun start() {
        if (observation != null) return
        // The adapter checks permission and connection before opening media controllers.
        observation = viewModelScope.launch {
            observer.observe().collect { media ->
                if (!isActive) return@collect
                if (media != MediaState.PermissionRequired) hasObservedAccess = true
                when (media) {
                    MediaState.PermissionRequired -> clear(ContentUi.PermissionRequired)
                    MediaState.Connecting -> clear(ContentUi.Connecting)
                    MediaState.NoMedia -> clear(ContentUi.NoMedia)
                    MediaState.InsufficientMetadata -> clear(ContentUi.InsufficientMetadata)
                    is MediaState.Current -> accept(media.snapshot)
                }
            }
        }
    }

    private fun stop() {
        observation?.cancel()
        observation = null
        clear(ContentUi.Connecting)
    }

    override fun onCleared() {
        stop()
        effects.close()
    }

    private fun invalidate() {
        generation++
        request?.cancel()
        request = null
        ticker?.cancel()
        ticker = null
        timed = null
        snapshot = null
    }

    private fun clear(content: ContentUi) {
        invalidate()
        session?.let {
            it.cancel()
            repository.endSession()
            session = null
        }
        mutableState.update { NowPlayingState(content = content) }
    }

    private fun accept(next: PlaybackSnapshot) {
        val track = next.track.toUi() ?: return clear(ContentUi.InsufficientMetadata)
        if (next.track.identity != snapshot?.track?.identity) {
            load(next, track)
            return
        }
        snapshot = next
        mutableState.update {
            it.copy(track = track, playback = next.status, reportedPositionMs = next.positionMs,
                activeIndex = timed?.let { lines -> sync.activeIndex(lines, next) })
        }
        updateTicker()
    }

    private fun load(next: PlaybackSnapshot, track: TrackUi) {
        invalidate()
        snapshot = next
        val token = generation
        val identity = next.track.identity
        val scope = session ?: CoroutineScope(
            viewModelScope.coroutineContext + SupervisorJob(viewModelScope.coroutineContext.job)
        ).also {
            session = it
            repository.startSession(it)
        }
        mutableState.update {
            NowPlayingState(track, next.status, next.positionMs, ContentUi.Loading)
        }
        request = scope.launch {
            val result = repository.lookup(LyricsKey(track.title, track.artist, track.album, track.durationMs))
            // Even a cancelled provider may deliver a result, including after A → B → A.
            val current = snapshot ?: return@launch
            if (token != generation || current.track.identity != identity || !isActive) return@launch
            when (result) {
                is Result.Failure -> mutableState.update { it.copy(content = result.error.toUi()) }
                is Result.Success -> {
                    val document = result.data
                    timed = document.content as? LyricsContent.Timed
                    mutableState.update {
                        it.copy(content = document.content.toUi(), attribution = document.attribution,
                            activeIndex = sync.activeIndex(document.content, current))
                    }
                    updateTicker()
                }
            }
        }
    }

    private fun updateTicker() {
        ticker?.cancel()
        val lines = timed ?: return
        val anchor = snapshot ?: return
        if (anchor.status != PlaybackStatus.PLAYING || anchor.positionMs == null ||
            anchor.updatedAtElapsedMs == null || anchor.speed <= 0f || !anchor.speed.isFinite()) return
        ticker = session?.launch {
            while (isActive) {
                delay(200)
                val index = sync.activeIndex(lines, anchor)
                if (index != state.value.activeIndex) mutableState.update { it.copy(activeIndex = index) }
            }
        }
    }
}
