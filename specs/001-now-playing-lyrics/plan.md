# Lyrics Companion — Phase 1 Technical Plan

**Version:** 0.3 · Approved v0.2 with Mohammed’s single-module change on 30 December 2026

**Source of truth:** [Feature 001 specification v1.1](spec.md). Phase 1 is unchanged. Technical plan v0.2 was approved, then Mohammed explicitly requested a single Gradle module for now. No implementation has started. Future Android Auto and AAOS surfaces require a separate feasibility spec and are not part of the mobile MVP; keep the domain and UI contracts reusable without adding car platform dependencies now.

# Technical choices

- Android native, Kotlin, Gradle Kotlin DSL and version catalog. Start with a single `:app` Gradle module, organized into feature-layered Clean Architecture packages. Domain, data and presentation remain logically isolated, ready to extract into modules later if needed.

- Jetpack Compose and Material 3, with an original custom theme for the lyrics experience.

- MVI (State, Action, Event, ViewModel) with unidirectional state, Coroutines and StateFlow. Pure Kotlin domain logic and interfaces; use cases for non-trivial coordination.

- Koin for dependency injection. Declare DI modules in their owning layer packages and assemble them at the application entry point. Prefer constructor-reference registrations and constructor injection. Koin modules are DI configuration, not additional Gradle modules.

- Ktor Client, Kotlinx Serialization and a replaceable HTTP engine for testing. LRCLIB is the first candidate provider behind a domain interface, subject to rights and terms.

- Proposed minimum Android API 26; target/compile SDK and library versions verified against current stable tooling and Play requirements during project setup. Do not add a Google Play Services dependency for this feature.

- No Room, backend, account, overlay or foreground service in Phase 1. A small bounded in-memory cache is adequate for a visible session.

# Single-module project structure and dependency rules

```text
:app (only Gradle module)
  src/main/java/<base-package>/
    core/
      domain/
      data/
      presentation/
      designsystem/
    feature/
      lyrics/
        domain/
        data/
        presentation/
    di/
    App.kt
    MainActivity.kt
  src/test/...
  src/androidTest/...
gradle/libs.versions.toml
```

The application entry point assembles Koin modules, hosts type-safe Compose navigation and declares Android entry points. `feature.lyrics.domain` owns pure Kotlin track/lyrics contracts, selection and sync logic, interfaces and feature errors. `feature.lyrics.data` implements Android media observation, LRCLIB DTOs/mappers, and in-memory and remote sources coordinated by a lyrics repository. `feature.lyrics.presentation` owns the MVI ViewModel, screen state, actions/events, UI models and navigation graph. Shared Result, typed errors and generic value types live in `core.domain`; Ktor factory and generic networking helpers in `core.data`; UiText and event observation in `core.presentation`; reusable theme, typography and components in `core.designsystem`.

Package dependency direction: presentation → own domain ← data; every layer may depend on `core.domain`. Data may depend on `core.data`, and presentation on `core.presentation` or `core.designsystem`. Keep domain imports free of Android, data and presentation. Features should not directly depend on other features. These are code organization rules within one module, not Gradle-enforced module boundaries; enforce by review and tests. Put all dependency versions in `libs.versions.toml`. No `:build-logic`, extra Gradle modules or database in Phase 1; extract later only when justified.

# Architecture and ownership

```mermaid
flowchart TD
    UI[Compose UI] --> VM[NowPlayingViewModel]
    VM --> OBS[Observe active media]
    VM --> FETCH[Lyrics repository]
    VM --> SYNC[Pure Kotlin sync engine]
    OBS --> MEDIA[Android media session adapter]
    MEDIA --> NLS[Notification access / MediaSessionManager]
    FETCH --> CACHE[Visible-session memory cache]
    FETCH --> PROVIDER[LyricsProvider interface]
    PROVIDER --> HTTP[LRCLIB HTTP adapter]
```

Keep the Android data source responsible only for producing media snapshots via a domain interface. A lyrics repository coordinates the remote and memory data sources, while matching and the sync engine are testable Kotlin logic in the feature domain. The MVI ViewModel coordinates the current session and exposes a single immutable state flow.

# Data contracts

**TrackMetadata**: local player/session identity, track ID if exposed, title, artist, optional album, optional duration in milliseconds, optional local artwork reference. Track identity is separate from the provider's lookup key. Never send local package/session identifiers or artwork to the provider.

**PlaybackSnapshot**: track identity, state (playing, paused, buffering, stopped/unknown), reported position, elapsed-realtime update timestamp, speed and duration. Position is nullable when not available.

**LyricsDocument**: matched track/provider ID, mode (timed or plain), optional plain text, sorted timed lines, source attribution if required, instrumental or availability outcome. A timed line stores the timestamp in milliseconds and its text. Parse into a domain model; do not let API response objects reach the UI.

**NowPlayingState** (presentation): one data class with current track, playback state, active lyric index, follow mode, and a sealed content status for permission required, accessing media, no detectable track, loading lyrics, timed lyrics, plain lyrics, unavailable/instrumental or retryable error. **NowPlayingAction**: sealed user/lifecycle intents such as retry, open permission settings, visibility changed and resume auto-follow. **NowPlayingEvent**: one-off effects such as opening system settings or snackbar, delivered through a Channel. Use `MutableStateFlow.update`, lifecycle-aware collection, and domain-to-UI mappers. Never reuse lyrics from a previous track.

Use a shared generic `Result<T, E : Error>` in `core.domain`, with `DataError.Network`, `DataError.Local` only when local storage exists, and feature-specific errors (for example, missing/ambiguous metadata). Expected failures return typed results; cancellation is rethrown, not converted into a network error. Data owns DTO mapping and catches network/serialization exceptions including body decoding; presentation maps user-facing errors to `UiText` string resources. Domain models contain no Android classes; separate UI models carry presentation formatting.

# Media detection and Android lifecycle

1. Declare a `NotificationListenerService` with the required system binding permission and direct the user to Android's notification-access settings. Recheck permission and listener connection when the user returns; do not confuse permission with connection readiness.

2. Once access is granted and the listener is connected, obtain active sessions via `MediaSessionManager.getActiveSessions(ComponentName)`. Subscribe to changes in the active-session list and register `MediaController.Callback` for relevant metadata and playback state changes. This uses the media session when available instead of guessing playback position from notification text.

3. Resolve one current source: prioritize actually playing sessions, then the recently updated playing session and stable tie-breaker specified in the requirements. If none are playing, retain an appropriate paused session when justified; otherwise no-media state. A notification's media-style metadata may be used as a cautious fallback if session metadata is insufficient and the notification can be identified as media. Never read unrelated notification text or invent an artist/title.

4. Attach active observation only while the lyrics screen is visible (lifecycle STARTED or an equivalent explicit visibility signal). On background/exit, cancel the request job and timing ticker, unregister controller/session callbacks, release artwork references, and discard late results. The OS listener service may remain connected, but ignore unrelated or background callbacks. On return, read the current state afresh. Permission loss or listener disconnection invalidates pending work immediately.

5. No microphone, audio recording, media playback, overlay permission or foreground service. Platform limits and player-specific metadata availability are documented rather than hidden.

# Lyrics retrieval, matching and cache

- On a stable new track identity, use a provider-specific lookup key derived from title, artist, available album and duration. Convert milliseconds to seconds for a provider that requires seconds. Do not aggressively remove version labels or change filenames in ways that confuse different recordings.

- Use the documented LRCLIB lookup operation when the required signature is available. If not found or necessary fields are missing, consider provider search with title and artist and corroborate against other known metadata. Accept only a defensible match; ambiguous results become unavailable, not the wrong song. Validate actual endpoint parameters and response contract when the adapter is built.

- Retain eligible successful results in a bounded cache scoped to the visible session, keyed by exact matching identity. Deduplicate in-flight requests and do not repeatedly fetch because playback position has changed. Clear cache on leaving the visible session for the initial implementation. A persistent store remains a separate future feature.

- Track changes cancel the previous lookup and advance a generation token; verify token and identity again when a response completes before publishing state. Cancellation alone is not sufficient protection against out-of-order replies.

- Distinguish no match, instrumental/no words, malformed data, and temporary HTTP/network failure. Use bounded timeouts; respect provider rate limits and Retry-After for 429. Do not retry endlessly. A user-triggered retry operates only on the current visible track.

- Send only necessary matching metadata. Identify the app as required or recommended by the provider. Do not send private notifications, artwork, player identity or listening history.

Ktor setup: create an engine-injected HttpClient factory in `core.data`, install JSON content negotiation, use typed safe-call/response mapping, and provide the client with Koin. Tests can substitute `MockEngine`. Map 404/empty response and 429 deliberately; do not treat a decoding failure as no lyrics. Avoid all-body logging of listening metadata or lyric content; only safe non-content diagnostics. Define separate `LyricsRemoteDataSource` and `LyricsMemoryDataSource` contracts in feature domain, with a coordinating `LyricsRepository` that genuinely uses both. DTOs and mapper extensions stay in feature data.

# Sync engine

Use a monotonic clock to estimate playback position from the most recent valid session snapshot, updating the highlight at a modest foreground rate. While playing:

```text
estimatedPosition = lastReportedPosition + (elapsedRealtimeNow - lastUpdateElapsedRealtime) × playbackSpeed
```

Clamp to 0 and known duration; only extrapolate when the timestamp and reported position are valid and playback is progressing. Paused or buffering states freeze at the last reliable position rather than advancing with wall-clock time. A seek or newly reported position replaces the previous anchor. Unknown position displays readable lyrics with synchronization unavailable, not an invented active line.

Parse LRC timestamps into sorted millisecond values. Resolve the last timestamp at or before the valid position using binary search. Before the first timestamp, no line is active. Duplicate timestamps have a deterministic tie rule; malformed timestamp lines cannot crash the screen. Keep the synchronization calculation a pure function with an injected clock for deterministic tests. Expose a changed active-line index only when it changes to avoid forcing every row to recompose.

# UI and design system

Propose a single main screen with a small song identity area above a lyrics list. Use a neutral theme as a fallback, color accents derived from available artwork with contrast safeguards, and a distinct reading-focused typographic scale. Design components independently: SongHeader, PermissionState, LyricsList, CurrentLine, ReturnToCurrentLine, LoadingState and Empty/ErrorState. Use accessible touch targets, system font scaling, meaningful semantics and support for Unicode/RTL text rendering even before the future bilingual feature. Do not reuse another app's assets or exact branded screens.

Auto-scroll only when needed to keep the active line visible. A manual gesture suspends auto-follow until the listener returns to the current line, as agreed in the specification. Re-evaluate this behavior during the UI design review.

MVI and Compose conventions: `NowPlayingRoot` injects `NowPlayingViewModel` with `koinViewModel()`, collects `state` with `collectAsStateWithLifecycle()`, and handles one-time events via `ObserveAsEvents`. `NowPlayingScreen(state, onAction)` is stateless and previewable independently in the app theme; no ViewModel reference below Root. All application state belongs in the ViewModel; only Compose-owned scrolling/animation state remains in composition. Use stable lazy-list keys, accessibility semantics, string resources, realistic synthetic previews, and lightweight animations. Use reusable slot APIs for design-system components and typed parameters for feature-specific components. If using navigation, define a serializable `NowPlayingRoute` and `lyricsGraph` in the feature presentation package; assemble it at the application navigation host, and use callbacks for future cross-feature routes.

# Verification and test strategy

- **JVM unit tests:** JUnit 5, AssertK, kotlinx-coroutines-test and Turbine. Track priority/tie-break rules; incomplete metadata; identity matching and mismatch; timed lyric parsing; binary search boundaries, duplicate timestamps and unknown position; pause, seek, speed and monotonic clock extrapolation.

- **Repository/orchestration and MVI tests:** fake domain data sources/repositories and clock, Ktor MockEngine for HTTP integration, deterministic coroutine tests with `runTest`, Turbine for state and one-time events. Test A→B late responses, duplicate lookup prevention, rate-limited/transient failures, cancellation and invalidation at every foreground exit, permission revoke and session switch. Use `Dispatchers.setMain` for ViewModel tests; inject other dispatchers only where needed to directly test non-main dispatching. No production lyrics in fixtures.

- **Compose UI tests:** ComposeTestRule for permission/error/empty/loading/timed/plain states, active line, manual scrolling and reset behavior, large text and accessibility. Use the robot pattern for these repeated and multi-step flows.

- **Device integration:** test two actual supported players using authorized test material; grant/revoke notification access, play/pause/seek, switch tracks and sources rapidly, background the app, return, verify no background lookup. Check a non-GMS device if available and record actual compatibility. Do not imply support for every player.

- **Traceability:** AC-01 and AC-09 → permissions/media adapter; AC-02 → track selection and repository; AC-03/04 → parser and sync engine; AC-05 → cancellation/token coordination; AC-06/07 → provider mapping and UI; AC-08 → explicit lifecycle gate.

# Implementation sequence (task breakdown comes next)

1. Create the Android project with only `:app`, feature/core packages and version catalog; configure Koin, Ktor, Compose, MVI and test entry points. Do not create Gradle convention-plugin modules for this single-module MVP.

2. Prove media detection and playback position access with synthetic or authorized audio fixtures before investing in UI polish.

3. Implement pure Kotlin track/sync models and parser tests.

4. Introduce the provider interface, matching and in-memory cache; validate using stubbed responses.

5. Integrate the ViewModel state machine and basic full-screen Compose experience.

6. Refine the original design system; run acceptance and physical-device tests.

Each slice is independently testable. API/provider production use and any public distribution remain conditional on the content rights and applicable terms; testing may use synthetic or user-provided materials.

# Android skills baseline

The installed skills used in this plan are `android-module-structure`, `android-data-layer`, `android-di-koin`, `android-presentation-mvi`, `android-compose-ui`, `android-error-handling`, `android-navigation`, and `android-testing`. Apply them at the relevant implementation slice, without expanding Phase 1 requirements. The separate `android-svg-to-resource` skill is available in Downloads for future authorized icon/vector work; it is not required for this architecture or installed by this plan. If a skill conflicts with the approved specification, revisit the design explicitly rather than silently changing product behavior. Mohammed’s explicit single-module decision overrides only the module-structure skill’s physical Gradle modularization and convention plugin recommendations; keep the logical layering, version catalog, and all other applicable skill conventions.

# References

- [Android recommended app architecture](https://developer.android.com/topic/architecture/recommendations)

- [NotificationListenerService reference](https://developer.android.com/reference/android/service/notification/NotificationListenerService)

- [MediaSessionManager reference](https://developer.android.com/reference/android/media/session/MediaSessionManager)

- [PlaybackState reference](https://developer.android.com/reference/android/media/session/PlaybackState)

- [LRCLIB API documentation](https://lrclib.net/docs)
