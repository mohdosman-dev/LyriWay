package com.otaku.lyriway.feature.lyrics.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.otaku.lyriway.R
import com.otaku.lyriway.feature.lyrics.domain.MediaObserver
import com.otaku.lyriway.feature.lyrics.domain.MediaState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

internal val lyricsPresentationModule = module {
    viewModelOf(::BootstrapViewModel)
}

internal data class BootstrapState(val media: MediaState = MediaState.Connecting) {
    val titleRes = R.string.app_name
}

internal enum class BootstrapAction { OPEN_SETTINGS, REFRESH }
internal enum class BootstrapEvent { OPEN_SETTINGS }

@OptIn(ExperimentalCoroutinesApi::class)
internal class BootstrapViewModel(observer: MediaObserver) : ViewModel() {
    private val refresh = MutableStateFlow(0L)
    private val effects = Channel<BootstrapEvent>(Channel.CONFLATED)
    val events = effects.receiveAsFlow()

    val state = refresh.flatMapLatest {
        observer.observe().onStart { emit(MediaState.Connecting) }
    }.map { BootstrapState(it) }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(stopTimeoutMillis = 0, replayExpirationMillis = 0),
        BootstrapState()
    )

    fun onAction(action: BootstrapAction) {
        when (action) {
            BootstrapAction.OPEN_SETTINGS -> effects.trySend(BootstrapEvent.OPEN_SETTINGS)
            BootstrapAction.REFRESH -> refresh.update { it + 1 }
        }
    }
}
