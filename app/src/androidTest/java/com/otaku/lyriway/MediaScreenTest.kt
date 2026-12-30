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
        var action: BootstrapAction? = null
        compose.setContent {
            LyriWayTheme {
                BootstrapScreen(BootstrapState(MediaState.PermissionRequired)) { action = it }
            }
        }
        compose.onNodeWithText("Open notification access").performClick()
        compose.runOnIdle { assertEquals(BootstrapAction.OPEN_SETTINGS, action) }
    }

    @Test fun sessionLossRemovesTrack() {
        val media = mutableStateOf<MediaState>(MediaState.Current(
            PlaybackSnapshot(TrackMetadata("x", null, "Signal", "Test Lab"), PlaybackStatus.PAUSED, null, 1, 0f)
        ))
        compose.setContent { LyriWayTheme { BootstrapScreen(BootstrapState(media.value)) {} } }
        for (text in listOf("Signal", "Test Lab", "Paused", "Position unavailable")) {
            compose.onNodeWithText(text).assertIsDisplayed()
        }
        compose.runOnIdle { media.value = MediaState.NoMedia }
        compose.onNodeWithText("Signal").assertDoesNotExist()
        compose.onNodeWithText("No active track detected").assertIsDisplayed()
    }
}
