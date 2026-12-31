<p align="center">
  <img src="app/src/main/res/drawable-xxxhdpi/lyriway_splash_icon.png" width="96" alt="">
</p>

# LyriWay

LyriWay is a native Android lyrics companion for music playing in another app. The goal is simple. Start a song in your preferred player, open LyriWay, and follow the words as the song plays. Your music player stays in control of playback.

**Early development.** The Android prototype shows the current track and playback state. JVM tests exercise synchronized lyrics, track matching and the LRCLIB adapter using synthetic responses. Live lookup is disabled and the full-screen reader is still planned.

## What you can try

### Try the media prototype

Run the app and follow the prompt to grant notification access. Start a track you have permission to use in an external player, then return to LyriWay. Pause or resume playback and check the reported state. The metadata and position available depend on the player.

Android grants broad notification access. LyriWay uses it to discover media sessions and ignores notification contents. The prototype observes playback while the screen is visible. You can revoke access in Android settings.

### How synchronization works

An LRC file pairs each line with a timestamp. For example, this synthetic fixture has three cues.

```text
[00:00.00]First signal
[00:05.00]Second signal
[00:10.00]Final signal
```

At 4,999 ms the first line is active. At exactly 5,000 ms the second takes over. The engine estimates progress from the player's last report and playback speed, freezes during pauses or buffering, and follows a new position after a seek. An unknown position leaves every line unhighlighted.

### How lookup works

The [LRCLIB adapter](https://lrclib.net/docs) tries a direct lookup with title, artist, album and duration. When the signature is incomplete or a match is missing, it can search by title and artist. The matcher preserves version labels, checks known album and duration, and rejects ambiguous results. For example, a live recording cannot silently replace the studio version.

The repository shares concurrent requests for the same recording and retains up to eight successful results in memory. Ending a session cancels pending work and clears the cache. Tests drive that lifecycle explicitly. The media screen does not yet start lookups.

## Build and run

Open the repository root in Android Studio with Android SDK Platform 37 installed. Use the included Gradle wrapper and a compatible Gradle JDK. The project has been built with JDK 25.

1. Sync the project with Gradle.
2. Select the `app` run configuration.
3. Choose a device or emulator running Android 8.0 (API 26) or later and press **Run**.

To build a debug APK and run local tests from the repository root, use the following commands. On Windows, replace `./gradlew` with `gradlew.bat`.

```sh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. With a device or emulator connected, run the Compose tests with `./gradlew :app:connectedDebugAndroidTest`.

Run the timing and lookup tests with synthetic fixtures, a fake clock and Ktor MockEngine.

```sh
./gradlew :app:testDebugUnitTest --tests '*LrcParserTest' --tests '*LyricsSyncEngineTest'
./gradlew :app:testDebugUnitTest --tests '*LrclibTest' --tests '*SessionLyricsRepositoryTest'
```

## Architecture

LyriWay uses a single Gradle module, [`:app`](app/build.gradle.kts), with package boundaries inside [the Kotlin source tree](app/src/main/java/com/otaku/lyriway). The application ID is `com.otaku.lyriway`.

| Package | Responsibility |
| --- | --- |
| `core` | Shared domain types, infrastructure, and the Material 3 design system |
| `feature.lyrics.domain` | Platform-independent media and lyrics models, session selection, recording matching and timing rules |
| `feature.lyrics.data` | Android media integration, LRCLIB adapter and visible-session cache |
| `feature.lyrics.presentation` | Compose screens and MVI state managed by ViewModels with StateFlow |
| `di` | Koin module assembly |

The [version catalog](gradle/libs.versions.toml) tracks dependencies. The provider uses Ktor and Kotlinx Serialization. Koin supplies the client and repository. JVM tests use JUnit 5 and AssertK, with Turbine and coroutine test utilities for asynchronous state.

## Roadmap and contributions

The next milestones are connecting lookup to the visible media screen, showing plain text when timing is unavailable, and keeping the active line visible while respecting manual scrolling. Phase 1 excludes audio playback, overlays, background lookups, and persistent lyric storage.

Development follows the [feature specification](specs/001-now-playing-lyrics/spec.md), [technical plan](specs/001-now-playing-lyrics/plan.md), and [task list](specs/001-now-playing-lyrics/tasks.md). Read the [repository guidance](AGENTS.md) before contributing. Include the task ID and test results with each change.

Use synthetic or authorized test material. Check provider terms and content rights before enabling live lyrics requests or distributing lyrics.
