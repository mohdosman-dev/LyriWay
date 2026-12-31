# Phase 1 acceptance report

**T010 is partially verified.** The Samsung device passed the real Android media adapter test with a controlled platform session. Offline Music Player exposed the synthetic track and LyriWay displayed its identity. A second compatible external player and full external-player sync remain pending.

**T011 build and test checks passed.** The release-readiness review leaves provider rights, external-player coverage and manual accessibility open.

## Build and device evidence

Samsung Galaxy A05s (SM-A057F), Android 15 (API 35), USB. Gradle 9.6.0, JetBrains JDK 25.0.4.1, AGP 9.5.3, Kotlin 2.2.10.

```sh
./gradlew clean :app:assemble :app:test :app:lint :app:connectedDebugAndroidTest --console=plain --no-build-cache
```

The final uncached verification run against the working tree succeeded in 41 seconds, with debug and unsigned release APKs, 41 JVM tests and 11 instrumented tests. Tests had zero failures, errors or skips. Debug lint reported zero errors and 47 warnings, mainly dependency and resource hygiene. Build logs are local under `build/t010/`. Gradle writes JVM XML to `app/build/test-results/testDebugUnitTest/` and connected XML to `app/build/outputs/androidTest-results/connected/debug/`.

The added [platform acceptance test](app/src/androidTest/java/com/otaku/lyriway/PlatformPlaybackAcceptanceTest.kt) uses the real listener, Android media adapter, repository, ViewModel and Compose screen. It supplies a controlled platform `MediaSession` and an in-memory synthetic provider. It verifies the permission-required screen, launch after access grant, timed selection, pause and forward/backward position changes, no request on a background track change, fresh identity and plain lyrics on return, and removal of stale content on revocation. Notification access is restored in test cleanup. To run it in isolation:

```sh
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.otaku.lyriway.PlatformPlaybackAcceptanceTest --console=plain
```

## External player results

The device probes used two original, quiet 120-second tones tagged with the artist Synthetic Lab. One track had title Acceptance Alpha and the other Acceptance Beta. The test pushed both into the device Music folder, scanned them into MediaStore and opened the resulting content URIs with `ACTION_VIEW` and MIME type `audio/mpeg`. App screen text came from UI Automator and playback state came from `dumpsys media_session`. Local logs are `build/t010/external.log` and `build/t010/offline.log`.

| Player | Observed result |
|---|---|
| Offline Music Player 1.02.179.1201 | Platform reported Acceptance Alpha / Synthetic Lab / LyriWay Acceptance, playing at a reported 0 ms and speed 1.0. LyriWay displayed Acceptance Alpha, Synthetic Lab and the disabled-lookup message in a separate foreground run. Pause/resume/seek and Alpha → Beta were not confirmed in this run. Earlier T004 evidence showed play/pause/resume and background return with a different authorized synthetic track. |
| YouTube Music 9.45.51 | Local preview did not expose a usable active session in the probe. LyriWay showed No song detected. |
| Samsung Sound Picker 10.0.15.15 | Reported a playing session at 0 ms with the fixture filename and Synthetic Lab. It did not supply a usable session after LyriWay took the foreground. |
| Samsung Voice Recorder 21.5.73.12 | Opened a permission prompt in the local-file probe. Player support remains unverified. |

The compatible-player count is one for foreground identity and zero for independently verified timed playback against an external player in T010. The controlled Android session is separate evidence. No non-GMS device run was available.

## Acceptance matrix

| Criterion | Status | Evidence and limitations |
|---|---|---|
| AC-01 | Pass | Fresh launch with access off showed the permission explanation and accessible settings action. Platform test verified zero fixture lookups before grant. |
| AC-02 | Partial | Offline Music Player proved real identity. The controlled device session automatically requested a matching synthetic key and rendered the result. A second compatible external player and external-player lookup with fixtures remain pending. |
| AC-03 | Pass with synthetic playback | Sync tests verify the exact 5-second boundary and no line before the first timestamp. The controlled platform test verified active-line semantics as playback crossed 5 seconds. External-player timed rendering remains pending. |
| AC-04 | Pass with synthetic playback | Clock tests cover pause, resume and seek. On device, a paused anchor at 4,900 ms held across 1.1 seconds. New positions at 6,500 and 1,000 ms selected the corresponding lines. External-player seek and a fresh external-player pause/resume proof remain pending. |
| AC-05 | Pass | The deterministic ViewModel test covers a late A response after B and the A → B → A generation race. |
| AC-06 | Pass | Plain text rendered on device after the synthetic Beta track became current. Compose tests verify scrolling and the absence of timed highlight or rejoin. |
| AC-07 | Pass with controlled responses | MockEngine tests distinguish missing, instrumental, network and HTTP failure. ViewModel tests verify retry versus terminal absence. Compose tests verify retryable and nonretryable messages and actions. No live provider was used. |
| AC-08 | Pass with synthetic playback | Platform test verified no new lookup while stopped and a fresh Beta lookup and text on return. ViewModel and repository tests verify cancellation, current position and visible-session cache teardown. External-player background track switching remains pending. |
| AC-09 | Pass on Samsung | No-song copy verified in the external probes. The platform test verifies revocation clears active track and lyrics while the app is open. The external-player run also returned to Access is off. |

## Accessibility, privacy and provider review

- Connected Compose checks passed for 200% font scale and RTL permission copy, selected lyric semantics, reader scrolling and the rejoin action. Manual TalkBack speech and focus traversal remain pending.
- The listener is non-exported and protected by Android's notification listener binding permission. Its implementation observes connection state and never reads posted notification contents. The media adapter registers callbacks for a visible session and tears them down on exit or access loss. The repository deletes its in-memory lyric cache on session end.
- The provider adapter accepts title, artist, optional album and duration for matching. It excludes app/session identifiers, artwork and playback history. Production Koin wiring supplies no User-Agent, so the adapter returns ProviderDisabled before making a request. An independently edited working-tree manifest adds INTERNET permission. The provider guard remains in place.
- An app-process logcat sample during the external probe contained 320 lines. Search found no synthetic title or artist, LRCLIB host or fatal exception. Source inspection found no HTTP body logger. This was a limited log check, with no traffic capture.
- Reviewed on 31 December 2026. The [LRCLIB API docs](https://lrclib.net/docs) describe client identification, rate limits and optional API authorization. The [LRCLIB website terms](https://lrclib.net/terms) state that third-party lyrics may be copyrighted and place responsibility for their use on the user of the service. The [LRCLIB server repository](https://github.com/tranxuanthang/lrclib) identifies an MIT license for server code. Neither that code license nor the API access documentation establishes permission to display the lyric catalog. Separate API terms and rights-holder clearance remain open. [Google Play Intellectual Property](https://support.google.com/googleplay/android-developer/answer/9888072) and [User Data](https://support.google.com/googleplay/android-developer/answer/10144311) policies were reviewed for licensing and disclosure obligations. Production lookup and release readiness remain blocked.
