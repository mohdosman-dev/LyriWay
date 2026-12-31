package com.otaku.lyriway

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.otaku.lyriway.core.designsystem.LyriWayTheme
import com.otaku.lyriway.feature.lyrics.presentation.*
import com.otaku.lyriway.feature.lyrics.domain.PlaybackStatus
import org.junit.Rule
import org.junit.Test

class ReadingTest {
    @get:Rule val compose = createComposeRule()

    @Test fun detectionAndMissingMetadataHaveDistinctMessages() {
        val content = mutableStateOf<ContentUi>(ContentUi.Connecting)
        compose.setContent {
            LyriWayTheme { NowPlayingScreen(NowPlayingState(content = content.value)) {} }
        }
        compose.onNodeWithText("Finding your song").assertIsDisplayed()
        compose.runOnIdle { content.value = ContentUi.NoMedia }
        compose.onNodeWithText("No song detected").assertIsDisplayed()
        compose.runOnIdle { content.value = ContentUi.InsufficientMetadata }
        compose.onNodeWithText("The player did not provide a title and artist.").assertIsDisplayed()
    }

    @Test fun currentLineFollowsIndexAndDragSignalsBrowsing() {
        val lines = List(30) { LineUi(it * 5000L, "سطر $it • Signal") }
        val current = mutableStateOf<Int?>(null)
        val follow = mutableStateOf(true)
        compose.setContent {
            LyriWayTheme(darkTheme = false) {
                SyncedReading(
                    TrackUi("Salt Glass", "Mira Vale", null, null, null),
                    null, lines, current.value, follow.value
                ) { follow.value = false }
            }
        }
        compose.onAllNodes(isSelected()).assertCountEquals(0)
        for (i in listOf(0, 1, 2, 20, 1)) {
            compose.runOnIdle { current.value = i }
            compose.onNodeWithText(lines[i].text).assertIsDisplayed().assertIsSelected()
        }
        compose.runOnIdle { check(follow.value) }
        compose.onNode(hasScrollAction() and hasAnyDescendant(isSelected())).performTouchInput { swipeUp() }
        compose.runOnIdle { check(!follow.value) }
    }

    @Test fun browseAndRejoinLatestCueWhilePaused() {
        val lines = List(120) { LineUi(it * 5000L, "Line $it") }
        val state = mutableStateOf(NowPlayingState(
            TrackUi("Signal", "Lab", null, null, null), PlaybackStatus.PAUSED,
            reportedPositionMs = 5000L, content = ContentUi.Timed(lines), activeIndex = 1
        ))
        compose.setContent {
            LyriWayTheme {
                NowPlayingScreen(state.value) { action ->
                    state.value = state.value.copy(autoFollow = action == NowPlayingAction.ResumeFollow)
                }
            }
        }
        compose.onNodeWithText("Paused").assertIsDisplayed()
        compose.onNode(hasScrollAction() and hasAnyDescendant(isSelected())).performTouchInput {
            swipeUp(startY = height * .7f, endY = height * .45f, durationMillis = 600)
        }
        compose.onNodeWithText("Paused · Browsing lyrics").assertIsDisplayed()
        compose.runOnIdle { state.value = state.value.copy(activeIndex = 119) }
        compose.onNodeWithText("Line 119").assertDoesNotExist()
        compose.onNodeWithText("Back to current line").performClick()
        compose.onNodeWithText("Line 119").assertIsSelected().assertIsDisplayed()
        compose.onNodeWithText("Paused").assertIsDisplayed()
        compose.onNodeWithText("Back to current line").assertDoesNotExist()
    }

    @Test fun unavailablePositionKeepsTimedLyricsReadable() {
        compose.setContent {
            LyriWayTheme {
                NowPlayingScreen(NowPlayingState(
                    track = TrackUi("Signal", "Lab", null, null, null),
                    content = ContentUi.Timed(listOf(LineUi(5000L, "First signal")))
                )) {}
            }
        }
        compose.onNodeWithText("Position unavailable").assertIsDisplayed()
        compose.onNodeWithText("First signal").assertIsDisplayed()
        compose.onAllNodes(isSelected()).assertCountEquals(0)
    }

    @Test fun plainTextScrollsWithoutTimingOrRejoin() {
        val text = (1..50).joinToString("\n") { "Signal • سطر $it" }
        compose.setContent {
            LyriWayTheme {
                NowPlayingScreen(NowPlayingState(
                    TrackUi("Signal", "Lab", null, null, null), PlaybackStatus.PAUSED,
                    content = ContentUi.Plain(text)
                )) { error("Plain lyrics must not dispatch playback actions") }
            }
        }
        compose.onNodeWithText("Plain lyrics").assertIsDisplayed()
        compose.onNodeWithText("Signal • سطر 1").assertIsDisplayed()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(49)
        compose.onNodeWithText("Signal • سطر 50").assertIsDisplayed()
        compose.onAllNodes(isSelected()).assertCountEquals(0)
        compose.onNodeWithText("Back to current line").assertDoesNotExist()
    }

    @Test fun largeRtlPermissionKeepsCopyAndActionReachable() {
        compose.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, 2f),
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                Box(Modifier.size(320.dp, 320.dp)) {
                    LyriWayTheme { NowPlayingScreen(NowPlayingState(content = ContentUi.PermissionRequired)) {} }
                }
            }
        }
        compose.onNodeWithText("Follow the words").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Open notification settings").performScrollTo().assertIsDisplayed()
    }
}
