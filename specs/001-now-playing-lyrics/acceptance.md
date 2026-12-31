# Feature 001 acceptance

**T011 verification complete · 31 December 2026.** Ready for internal testing of media detection and the synthetic lyric flows. Full Feature 001 acceptance remains open under T010. Live lookup stays disabled.

## Build evidence

Baseline commit `fa6ec1e`, plus the T011 position-message fix and its regression test. Samsung Galaxy A05s (SM-A057F), Android 15 (API 35), connected over USB.

| Command | Result |
| --- | --- |
| `./gradlew clean :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --console=plain --no-build-cache` | PASS in 34 seconds. Debug APK, 41 JVM tests, zero failures or skips. Lint reported 0 errors and 46 warnings. |
| `./gradlew :app:connectedDebugAndroidTest --console=plain --no-build-cache` | PASS in 38 seconds. 12 tests, zero failures or skips. |

An initial combined invocation failed in the connected task with 11 failures, including missing Compose hierarchies. The cause was unconfirmed. The separate connected run completed on the same device. Logs are in `build/t011/`. Test XML is under `app/build/test-results/testDebugUnitTest/` and `app/build/outputs/androidTest-results/connected/debug/`.

## Acceptance matrix

Statuses apply to the controlled scenarios in the approved specification. Additional real-player requirements are tracked below.

| Criterion | Status | Evidence |
| --- | --- | --- |
| AC-01 First use | PASS | Platform playback test and permission UI check verified explanation, settings action and zero requests before permission. |
| AC-02 Current track | PASS | Platform test opened on a controlled Android MediaSession, displayed track identity and fetched the corresponding synthetic lyrics. T010 also saw matching identity from Offline Music Player with provider lookup disabled. |
| AC-03 Synchronized playback | PASS | JVM timing tests verify the 5,000 ms boundary and the position before the first cue. The device platform test and reader tests verify selected-line semantics. |
| AC-04 Pause, resume and seek | PASS | JVM tests cover pause, resume and seek. The device held the paused cue at 4,900 ms and selected updated cues for 6,500 and 1,000 ms. |
| AC-05 Stale response | PASS | Deterministic ViewModel tests exercise A → B and A → B → A, with a late response from the first request. |
| AC-06 Plain lyrics | PASS | The device platform test rendered plain lyrics on return. The Compose reader test verified scrolling, with zero selected lines and no rejoin action. |
| AC-07 Missing and failed lookup | PASS | MockEngine and ViewModel tests distinguish missing lyrics from retryable errors. The connected UI test verifies retry is offered only for temporary failure. |
| AC-08 Foreground only | PASS | The platform test changed track while stopped, observed no new fixture request, and verified fresh identity and content after return. JVM tests cover cancellation and cache clearance. |
| AC-09 No media and revoked access | PASS | Connected tests verify no-song copy and that revocation clears stale identity and lyrics and restores the settings action. |

| Additional verification | Status | Evidence |
| --- | --- | --- |
| Full flow on two supported external players | NOT RUN | T010 confirmed foreground identity from one compatible external player. Full external timed playback, seek, and background track switching remain unverified. See the [T010 evidence](../../ACCEPTANCE_REPORT.md). |
| Non-GMS device | NOT RUN | The connected run covered one Samsung device. |
| Manual TalkBack | NOT RUN | Automated checks passed for 200% text scaling, RTL permission layout, mixed-script lyrics, selection semantics, drag and rejoin. Speech and focus order still need manual verification. |
| Live provider validation | NOT RUN | No authorization to exercise live lyrics lookup was established. |

## PR #5 review

- Fixed the verified missing-position defect. Timed lyrics stay readable and show “Position unavailable” when no playback position is reported. A valid position before the first cue still uses the timed reader mode. The connected regression test verifies readable text and zero selected lines.
- Two follow-scroll findings concern non-drag input during an animation and a possible transition from programmatic seek to browse mode. The connected drag, distant-seek and rejoin tests passed. The reported input and scheduling races remain unverified.
- The Figma link contrast finding concerns an exported design reference outside the Android reader. The exported artifact was left as supplied. [PR #5](https://github.com/mohdosman-dev/LyriWay/pull/5)

## Privacy and rights

- The manifest declares INTERNET and a non-exported notification listener protected by the Android binding permission. The listener tracks connection state and does not read notifications. The visible screen starts media observation and lookup, then tears them down on stop or access loss. The repository cancels work and clears its memory cache when the session ends.
- The default LRCLIB adapter returns `ProviderDisabled` before any HTTP request. The configured adapter would use title, artist, optional album and duration. It excludes artwork, app and session identifiers, and listening history. Source inspection found no HTTP body logger. The archived T010 app-process sample had no synthetic title or artist, LRCLIB host, or fatal exception. Traffic capture was not run.
- API documentation and the server's MIT license do not establish display rights for third-party lyrics. The prior review recorded that the website terms assign responsibility for third-party rights to the user. Separate API terms and catalog display authorization remain unconfirmed. Google Play's intellectual property and user data policies apply before distribution. [LRCLIB documentation](https://lrclib.net/docs), [website terms](https://lrclib.net/terms), [server license](https://github.com/tranxuanthang/lrclib), [Play intellectual property policy](https://support.google.com/googleplay/android-developer/answer/9888072), [Play user data policy](https://support.google.com/googleplay/android-developer/answer/10144311)
