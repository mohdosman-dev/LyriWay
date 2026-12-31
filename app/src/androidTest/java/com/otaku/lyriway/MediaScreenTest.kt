package com.otaku.lyriway

import androidx.compose.runtime.mutableStateOf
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
                BootstrapScreen(NowPlayingState(content = ContentUi.PermissionRequired)) { action = it }
            }
        }
        compose.onNodeWithText("Open notification access").performClick()
        compose.runOnIdle { assertEquals(NowPlayingAction.OpenSettings, action) }
    }

    @Test fun sessionLossRemovesTrack() {
        val media = mutableStateOf(NowPlayingState(
            track = TrackUi("Signal", "Test Lab", null, null, null),
            playback = PlaybackStatus.PAUSED,
            content = ContentUi.Loading
        ))
        compose.setContent { LyriWayTheme { BootstrapScreen(media.value) {} } }
        for (text in listOf("Signal", "Test Lab", "Paused", "Position unavailable")) {
            compose.onNodeWithText(text).assertIsDisplayed()
        }
        compose.runOnIdle { media.value = NowPlayingState(content = ContentUi.NoMedia) }
        compose.onNodeWithText("Signal").assertDoesNotExist()
        compose.onNodeWithText("No active track detected").assertIsDisplayed()
    }
}
