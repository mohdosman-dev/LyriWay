package com.otaku.lyriway

import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.otaku.lyriway.core.domain.Result
import com.otaku.lyriway.feature.lyrics.data.LruLyricsMemory
import com.otaku.lyriway.feature.lyrics.data.SessionLyricsRepository
import com.otaku.lyriway.feature.lyrics.data.lyricsDataModule
import com.otaku.lyriway.feature.lyrics.domain.LyricsContent
import com.otaku.lyriway.feature.lyrics.domain.LyricsDocument
import com.otaku.lyriway.feature.lyrics.domain.LyricsKey
import com.otaku.lyriway.feature.lyrics.domain.LyricsRemoteDataSource
import com.otaku.lyriway.feature.lyrics.domain.LyricsRepository
import com.otaku.lyriway.feature.lyrics.domain.TimedLine
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.GlobalContext
import org.koin.dsl.module

class PlatformPlaybackAcceptanceTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun realMediaAdapterTracksVisibilitySeekAndRevocation() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val component = "com.otaku.lyriway/.feature.lyrics.data.MediaAccessService"
        val permission = instrumentation.targetContext.getSystemService(android.app.NotificationManager::class.java)
        val listener = android.content.ComponentName.unflattenFromString(component)!!
        val originalAccess = permission.isNotificationListenerAccessGranted(listener)
        fun access(granted: Boolean) {
            val verb = if (granted) "allow_listener" else "disallow_listener"
            instrumentation.uiAutomation.executeShellCommand("cmd notification $verb $component")
                .let { android.os.ParcelFileDescriptor.AutoCloseInputStream(it) }.use { it.readBytes() }
            compose.waitUntil(10_000) { permission.isNotificationListenerAccessGranted(listener) == granted }
        }

        val lookedUp = CopyOnWriteArrayList<LyricsKey>()
        val remote = object : LyricsRemoteDataSource {
            override suspend fun lookup(key: LyricsKey): Result<LyricsDocument, Nothing> {
                lookedUp += key
                val content = if (key.title == "Acceptance Alpha") {
                    LyricsContent.Timed(listOf(TimedLine(0, "First signal"), TimedLine(5000, "Second signal")))
                } else {
                    LyricsContent.Plain("A quiet synthetic signal")
                }
                return Result.Success(LyricsDocument("acceptance", content))
            }
        }
        val fixtures = SessionLyricsRepository(remote, LruLyricsMemory())
        val overrides = module { single<LyricsRepository> { fixtures } }
        val koin = GlobalContext.get()
        koin.loadModules(listOf(overrides), allowOverride = true)
        val media = MediaSession(instrumentation.targetContext, "LyriWay acceptance fixture")
        fun publish(title: String, position: Long, playing: Boolean = false) {
            media.setMetadata(MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, "Synthetic Lab")
                .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, title)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, 120_000)
                .build())
            media.setPlaybackState(PlaybackState.Builder()
                .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                    position, if (playing) 1f else 0f, SystemClock.elapsedRealtime())
                .build())
            media.isActive = true
        }

        try {
            access(false)
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                awaitText("Open notification settings")
                assertEquals(emptyList<LyricsKey>(), lookedUp.toList())
            }
            publish("Acceptance Alpha", 4000, playing = true)
            access(true)
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                awaitText("Acceptance Alpha")
                awaitText("Synthetic Lab")
                awaitText("Second signal", selected = true)
                publish("Acceptance Alpha", 4900)
                awaitText("First signal", selected = true)
                SystemClock.sleep(1100)
                awaitText("First signal", selected = true)
                publish("Acceptance Alpha", 6500)
                awaitText("Second signal", selected = true)
                publish("Acceptance Alpha", 1000)
                awaitText("First signal", selected = true)

                scenario.moveToState(Lifecycle.State.CREATED)
                publish("Acceptance Beta", 12_000, playing = true)
                assertEquals(listOf("Acceptance Alpha"), lookedUp.map { it.title })
                scenario.moveToState(Lifecycle.State.RESUMED)
                awaitText("Acceptance Beta")
                awaitText("A quiet synthetic signal")
                assertEquals(listOf("Acceptance Alpha", "Acceptance Beta"), lookedUp.map { it.title })

                access(false)
                awaitText("Access is off")
                compose.onNodeWithText("Acceptance Beta").assertDoesNotExist()
                compose.onNodeWithText("A quiet synthetic signal").assertDoesNotExist()
            }
        } finally {
            media.release()
            try {
                access(originalAccess)
            } finally {
                koin.unloadModules(listOf(overrides))
                koin.loadModules(listOf(lyricsDataModule), allowOverride = true)
            }
        }
    }

    private fun awaitText(value: String, selected: Boolean = false) {
        val matcher = if (selected) hasText(value) and androidx.compose.ui.test.SemanticsMatcher.expectValue(
            androidx.compose.ui.semantics.SemanticsProperties.Selected, true
        ) else hasText(value)
        try {
            compose.waitUntil(15_000) {
                compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (failure: androidx.compose.ui.test.ComposeTimeoutException) {
            val visibleText = compose.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(
                androidx.compose.ui.semantics.SemanticsProperties.Text
            )).fetchSemanticsNodes().map { it.config[androidx.compose.ui.semantics.SemanticsProperties.Text] }
            throw AssertionError("Expected $value (selected=$selected). Visible text: $visibleText", failure)
        }
        compose.onNode(matcher).assertIsDisplayed()
    }
}
