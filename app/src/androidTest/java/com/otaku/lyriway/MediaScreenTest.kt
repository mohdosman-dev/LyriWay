package com.otaku.lyriway

import androidx.compose.runtime.mutableStateOf
import com.otaku.lyriway.core.presentation.UiText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.otaku.lyriway.core.designsystem.LyriWayTheme
import com.otaku.lyriway.feature.lyrics.domain.*
import com.otaku.lyriway.feature.lyrics.presentation.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MediaScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun permissionRequiresExplicitAction() {
        var action: NowPlayingAction? = null
        compose.setContent {
            LyriWayTheme {
                NowPlayingScreen(NowPlayingState(content = ContentUi.PermissionRequired)) { action = it }
            }
        }
        compose.onNodeWithText("Open notification settings").performClick()
        compose.runOnIdle { assertEquals(NowPlayingAction.OpenSettings, action) }
    }

    @Test fun sessionLossRemovesTrack() {
        val media = mutableStateOf(NowPlayingState(
            track = TrackUi("Signal", "Test Lab", null, null, null),
            playback = PlaybackStatus.PAUSED,
            content = ContentUi.Loading
        ))
        compose.setContent { LyriWayTheme { NowPlayingScreen(media.value) {} } }
        for (text in listOf("Signal", "Test Lab", "Finding lyrics")) {
            compose.onNodeWithText(text).assertIsDisplayed()
        }
        compose.runOnIdle { media.value = NowPlayingState(content = ContentUi.NoMedia) }
        compose.onNodeWithText("Signal").assertDoesNotExist()
        compose.onNodeWithText("No song detected").assertIsDisplayed()
    }

    @Test fun onlyTemporaryFailureOffersRetry() {
        val track = TrackUi("Signal", "Test Lab", null, null, null)
        val content = mutableStateOf<ContentUi>(ContentUi.Instrumental)
        val actions = mutableListOf<NowPlayingAction>()
        compose.setContent {
            LyriWayTheme {
                NowPlayingScreen(NowPlayingState(track, content = content.value)) { actions.add(it) }
            }
        }
        compose.onNodeWithText("Instrumental").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        compose.runOnIdle { content.value = ContentUi.Unavailable(UiText(R.string.lyrics_disabled)) }
        compose.onNodeWithText("Lyrics lookup is disabled in this build.").assertIsDisplayed()
        compose.onNodeWithText("Try again").assertDoesNotExist()
        compose.runOnIdle { content.value = ContentUi.Retryable(UiText(R.string.lyrics_offline), null) }
        compose.onNodeWithText("Try again").performClick()
        compose.runOnIdle { assertEquals(listOf(NowPlayingAction.Retry), actions) }
    }

    @Test fun revokedAccessClearsIdentityAndOffersSettings() {
        val state = mutableStateOf(NowPlayingState(
            TrackUi("Signal", "Test Lab", null, null, null), content = ContentUi.Plain("Quiet sky")
        ))
        compose.setContent { LyriWayTheme { NowPlayingScreen(state.value, accessRevoked = true) {} } }
        compose.onNodeWithText("Quiet sky").assertIsDisplayed()
        compose.runOnIdle { state.value = NowPlayingState(content = ContentUi.PermissionRequired) }
        compose.onNodeWithText("Signal").assertDoesNotExist()
        compose.onNodeWithText("Quiet sky").assertDoesNotExist()
        compose.onNodeWithText("Access is off").assertIsDisplayed()
        compose.onNodeWithText("Open notification settings").assertIsDisplayed()
    }
}
