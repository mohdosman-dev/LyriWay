package com.otaku.lyriway

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.otaku.lyriway.feature.lyrics.domain.*
import com.otaku.lyriway.feature.lyrics.presentation.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class BootstrapViewModelTest {
    private val current = MediaState.Current(
        PlaybackSnapshot(TrackMetadata("x", null, "Signal", "Test Lab"), PlaybackStatus.PLAYING, 42, 5, 1f)
    )
    private val source = MutableStateFlow<MediaState>(MediaState.PermissionRequired)
    private var active = 0
    private val observer = MediaObserver {
        source.onStart { active++ }.onCompletion { active-- }
    }

    @BeforeEach fun setUp() = Dispatchers.setMain(StandardTestDispatcher())
    @AfterEach fun tearDown() = Dispatchers.resetMain()

    @Test fun `permission and connection changes replace stale metadata`() = runTest {
        val app = koinApplication {
            modules(lyricsPresentationModule, module { single<MediaObserver> { observer } })
        }
        try {
            val vm = app.koin.get<BootstrapViewModel>()
            vm.state.test {
                assertThat(awaitItem().titleRes).isEqualTo(R.string.app_name)
                runCurrent()
                for (next in listOf(MediaState.PermissionRequired, MediaState.Connecting, current,
                    MediaState.Connecting, current, MediaState.PermissionRequired, MediaState.NoMedia)) {
                    source.value = next
                    assertThat(awaitItem().media).isEqualTo(next)
                }
            }
        } finally {
            app.close()
        }
    }

    @Test fun `no background observation or stale replay on return`() = runTest {
        source.value = current
        val vm = BootstrapViewModel(observer)
        assertThat(active).isEqualTo(0)
        vm.state.test {
            assertThat(awaitItem().media).isEqualTo(MediaState.Connecting)
            assertThat(awaitItem().media).isEqualTo(current)
            assertThat(active).isEqualTo(1)
        }
        runCurrent()
        assertThat(active).isEqualTo(0)
        source.value = MediaState.NoMedia
        assertThat(vm.state.value.media).isEqualTo(MediaState.Connecting)
        vm.state.test {
            assertThat(awaitItem().media).isEqualTo(MediaState.Connecting)
            assertThat(awaitItem().media).isEqualTo(MediaState.NoMedia)
        }
    }

    @Test fun `permission settings is a one time event`() = runTest {
        val vm = BootstrapViewModel(observer)
        vm.events.test {
            vm.onAction(BootstrapAction.OPEN_SETTINGS)
            assertThat(awaitItem()).isEqualTo(BootstrapEvent.OPEN_SETTINGS)
            expectNoEvents()
        }
    }
}
