package com.otaku.lyriway

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.otaku.lyriway.core.domain.DataError
import com.otaku.lyriway.core.domain.Result
import com.otaku.lyriway.feature.lyrics.domain.*
import com.otaku.lyriway.feature.lyrics.presentation.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.time.Duration.Companion.milliseconds

private typealias Reply = Result<LyricsDocument, LyricsError>

@OptIn(ExperimentalCoroutinesApi::class)
class NowPlayingViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val media = MutableStateFlow<MediaState>(MediaState.PermissionRequired)
    private val repo = FakeRepository()
    private lateinit var vm: NowPlayingViewModel
    private val timed = LyricsContent.Timed(listOf(
        TimedLine(0, "Alpha"), TimedLine(5000, "Beta"), TimedLine(10000, "Gamma")
    ))

    @BeforeEach fun setup() {
        Dispatchers.setMain(dispatcher)
        vm = NowPlayingViewModel(MediaObserver { media }, repo, LyricsSyncEngine { now() })
    }

    @AfterEach fun teardown() {
        Dispatchers.resetMain()
    }

    private fun sessionTest(block: suspend TestScope.() -> Unit) = runTest {
        try {
            block()
        } finally {
            // End visible work before runTest drains the virtual clock.
            visible(false)
        }
    }

    private fun now() = dispatcher.scheduler.currentTime + 1
    private fun visible(value: Boolean) = vm.onAction(NowPlayingAction.VisibilityChanged(value))
    private fun play(title: String, position: Long? = 0, status: PlaybackStatus = PlaybackStatus.PLAYING,
                     session: String = "player") {
        media.value = MediaState.Current(PlaybackSnapshot(
            TrackMetadata(session, null, title, "Lab", "Demo", 30000, "content://test"),
            status, position, now(), 1f
        ))
    }

    @Test fun `permission explains access and sends one settings event without lookup`() = sessionTest {
        val app = koinApplication {
            modules(lyricsPresentationModule, module {
                single<MediaObserver> { MediaObserver { media } }
                single<LyricsRepository> { repo }
            })
        }
        try {
            vm = app.koin.get<NowPlayingViewModel>()
            vm.state.test {
                assertThat(awaitItem()).isEqualTo(NowPlayingState())
                visible(true)
                assertThat(awaitItem().content).isEqualTo(ContentUi.PermissionRequired)
                vm.events.test {
                    vm.onAction(NowPlayingAction.OpenSettings)
                    assertThat(awaitItem()).isEqualTo(NowPlayingEvent.OpenSettings)
                    expectNoEvents()
                }
                media.value = MediaState.Connecting
                assertThat(awaitItem().content).isEqualTo(ContentUi.Connecting)
                media.value = MediaState.NoMedia
                assertThat(awaitItem().content).isEqualTo(ContentUi.NoMedia)
                media.value = MediaState.InsufficientMetadata
                assertThat(awaitItem().content).isEqualTo(ContentUi.InsufficientMetadata)
                assertThat(repo.calls.size).isEqualTo(0)
            }
        } finally {
            app.close()
        }
    }

    @Test fun `same track uses latest anchor and follows boundaries pause resume seek and manual follow`() = sessionTest {
        play("A", 4000)
        visible(true)
        vm.state.test {
            val loading = awaitItem()
            assertThat(loading.track?.title).isEqualTo("A")
            assertThat(loading.content).isEqualTo(ContentUi.Loading)
            assertThat(repo.calls.single().key).isEqualTo(LyricsKey("A", "Lab", "Demo", 30000))
            repo.success(0, timed)
            assertThat(awaitItem().activeIndex).isEqualTo(0)
            advanceTimeBy(1000.milliseconds)
            expectNoEvents()
            runCurrent()
            assertThat(awaitItem().activeIndex).isEqualTo(1)
            vm.onAction(NowPlayingAction.ManualScroll)
            assertThat(awaitItem().autoFollow).isEqualTo(false)
            play("A", 5000, PlaybackStatus.PAUSED)
            assertThat(awaitItem().activeIndex).isEqualTo(1)
            advanceTimeBy(15000.milliseconds)
            expectNoEvents()
            play("A", 9000)
            assertThat(awaitItem().activeIndex).isEqualTo(1)
            advanceTimeBy(1000)
            runCurrent()
            val advanced = awaitItem()
            assertThat(advanced.activeIndex).isEqualTo(2)
            assertThat(advanced.autoFollow).isEqualTo(false)
            vm.onAction(NowPlayingAction.ResumeFollow)
            assertThat(awaitItem().autoFollow).isEqualTo(true)
            play("A", 100)
            assertThat(awaitItem().activeIndex).isEqualTo(0)
            play("A", null)
            assertThat(awaitItem().activeIndex).isEqualTo(null)
            advanceTimeBy(5000)
            expectNoEvents()
            assertThat(repo.calls.size).isEqualTo(1)
        }
    }

    @Test fun `late A cannot replace plain B even after switching back to A`() = sessionTest {
        visible(true)
        play("A")
        play("B")
        assertThat(repo.calls.first().job.isCancelled).isEqualTo(true)
        repo.success(1, LyricsContent.Plain("Synthetic B"))
        vm.state.test {
            val b = awaitItem()
            assertThat(b.track?.title).isEqualTo("B")
            assertThat(b.content).isEqualTo(ContentUi.Plain("Synthetic B"))
            assertThat(b.activeIndex).isEqualTo(null)
            repo.success(0, timed)
            advanceTimeBy(10000)
            expectNoEvents()
            play("A")
            assertThat(awaitItem().content).isEqualTo(ContentUi.Loading)
            play("A", session = "other")
            play("A")
            repo.success(4, timed)
            repo.success(3, LyricsContent.Plain("Other session"))
            repo.success(2, LyricsContent.Plain("Old generation"))
            assertThat(expectMostRecentItem().activeIndex).isEqualTo(0)
        }
    }

    @Test fun `background cancels observation and work then samples fresh position on return`() = sessionTest {
        play("A")
        assertThat(media.subscriptionCount.value).isEqualTo(0)
        visible(true)
        visible(true)
        assertThat(media.subscriptionCount.value).isEqualTo(1)
        visible(false)
        assertThat(media.subscriptionCount.value).isEqualTo(0)
        assertThat(repo.calls.single().job.isCancelled).isEqualTo(true)
        assertThat(repo.open).isEqualTo(false)
        vm.state.test {
            assertThat(awaitItem()).isEqualTo(NowPlayingState())
            play("B", 12000, PlaybackStatus.PAUSED)
            vm.onAction(NowPlayingAction.Retry)
            advanceTimeBy(15000)
            expectNoEvents()
            assertThat(repo.calls.size).isEqualTo(1)
            visible(true)
            assertThat(awaitItem().track?.title).isEqualTo("B")
            repo.success(1, timed)
            assertThat(awaitItem().activeIndex).isEqualTo(2)
            repo.success(0, LyricsContent.Plain("Late"))
            expectNoEvents()
            play("B", 0)
            assertThat(awaitItem().activeIndex).isEqualTo(0)
            visible(false)
            assertThat(awaitItem()).isEqualTo(NowPlayingState())
            advanceTimeBy(12000)
            expectNoEvents()
        }
    }

    @Test fun `disconnect and revocation discard pending results and clear active lyrics`() = sessionTest {
        visible(true)
        for (lost in listOf(MediaState.Connecting, MediaState.PermissionRequired)) {
            play("A")
            val pending = repo.calls.lastIndex
            media.value = lost
            assertThat(repo.open).isEqualTo(false)
            assertThat(repo.calls[pending].job.isCancelled).isEqualTo(true)
            repo.success(pending, timed)
            assertThat(vm.state.value.track).isEqualTo(null)
            play("A")
            repo.success(repo.calls.lastIndex, timed)
            assertThat(vm.state.value.activeIndex).isEqualTo(0)
            media.value = lost
            advanceTimeBy(12000)
            val expected = if (lost == MediaState.Connecting) ContentUi.Connecting else ContentUi.PermissionRequired
            assertThat(vm.state.value).isEqualTo(NowPlayingState(content = expected))
        }
    }

    @Test fun `temporary failures retry only on demand and missing lyrics do not retry`() = sessionTest {
        visible(true)
        play("A")
        repo.fail(LyricsError.Network(DataError.Network.NO_INTERNET))
        val failure = vm.state.value.content as ContentUi.Retryable
        assertThat(failure.message.id).isEqualTo(R.string.lyrics_offline)
        play("A", 300)
        advanceTimeBy(10000)
        assertThat(repo.calls.size).isEqualTo(1)
        vm.onAction(NowPlayingAction.Retry)
        vm.onAction(NowPlayingAction.Retry)
        assertThat(repo.calls.size).isEqualTo(2)
        repo.fail(LyricsError.Network(DataError.Network.RATE_LIMITED, 2000))
        assertThat((vm.state.value.content as ContentUi.Retryable).retryAfterMs).isEqualTo(2000L)
        advanceTimeBy(2000)
        vm.onAction(NowPlayingAction.Retry)
        repo.fail(LyricsError.NotFound)
        assertThat((vm.state.value.content as ContentUi.Unavailable).message.id).isEqualTo(R.string.lyrics_missing)
        vm.onAction(NowPlayingAction.Retry)
        assertThat(repo.calls.size).isEqualTo(3)
        play("B")
        repo.success(3, LyricsContent.Instrumental)
        assertThat(vm.state.value.content).isEqualTo(ContentUi.Instrumental)
    }

    @Test fun `seek during loading and before first line never invent a highlight`() = sessionTest {
        visible(true)
        play("A", 10000)
        play("A", 0)
        repo.success(0, LyricsContent.Timed(timed.lines.drop(1)))
        assertThat(vm.state.value.activeIndex).isEqualTo(null)
        advanceTimeBy(5000)
        runCurrent()
        assertThat(vm.state.value.activeIndex).isEqualTo(0)
        vm.onAction(NowPlayingAction.ManualScroll)
        play("B")
        assertThat(vm.state.value.autoFollow).isEqualTo(true)
        assertThat(vm.state.value.activeIndex).isEqualTo(null)
        repo.fail(LyricsError.ProviderDisabled)
        assertThat((vm.state.value.content as ContentUi.Unavailable).message.id).isEqualTo(R.string.lyrics_disabled)
    }

    private class FakeRepository : LyricsRepository {
        data class Call(val key: LyricsKey, val job: Job, val reply: Continuation<Reply>)
        val calls = mutableListOf<Call>()
        var open = false

        override fun startSession(scope: CoroutineScope) {
            check(!open && scope.isActive)
            open = true
        }

        override fun endSession() {
            open = false
        }

        // Deliberately ignore cancellation to exercise the generation check.
        override suspend fun lookup(key: LyricsKey): Reply = suspendCoroutine { reply ->
            check(open)
            calls += Call(key, reply.context.job, reply)
        }

        fun success(index: Int, content: LyricsContent) =
            calls[index].reply.resume(Result.Success(LyricsDocument("fixture", content)))

        fun fail(error: LyricsError) = calls.last().reply.resume(Result.Failure(error))
    }
}
