# Lyrics Companion — Phase 1 Implementation Tasks

**Version:** 0.2 · Ready for implementation planning (single-module MVP)

Approved inputs: [Feature 001 specification v1.1](spec.md) and [technical plan v0.3](plan.md). No source code has been created. The following tasks are ordered by dependency, not estimates. Future automotive targets are backlog only; do not implement Android Auto or AAOS in these tasks.

# Working agreement

A task is done only when its verification passes. Implement only the approved Phase 1 scope; use the relevant local Android skills at the task where they apply. Commit small, testable slices. If implementation reveals a requirement gap, update the spec and acceptance scenario before changing product behavior.

# Milestone A — Foundation and platform feasibility

## T001 — Establish project identity and workspace

**Depends on:** none.

Choose a working name, Android application ID, repository location and whether to use a manual spec-first workflow or Spec Kit. Save the approved artifacts in the new repository as `specs/001-now-playing-lyrics/spec.md`, `plan.md` and `tasks.md` (or the equivalent chosen tool structure). Confirm compatible stable Android/Kotlin/Gradle tooling. Do not run a scaffolding command in an unrelated or nonempty project without verifying its contents.

**Done when:** identity and target directory are confirmed, source artifacts are present, and the working repository is initialized.

## T002 — Bootstrap single-module project and test tooling

**Depends on:** T001. **Skills:** android-module-structure, android-di-koin, android-testing.

Create only the `:app` Gradle module. Organize feature-layered Clean Architecture packages under the base package: `core.domain`, `core.data`, `core.presentation`, `core.designsystem`, `feature.lyrics.domain`, `feature.lyrics.data`, `feature.lyrics.presentation`, and `di`. Use a version catalog, configure the app build directly, and wire Koin application entry. Configure Kotlin, Compose, JUnit 5, AssertK, Turbine and coroutines-test. Do not add Gradle convention-plugin modules, Room or background-work libraries.

**Done when:** clean application build, JVM test and basic Compose smoke test succeed; `:app` is the only Gradle module and domain packages contain no Android/framework, data or presentation dependencies.

## T003 — Define domain contracts and media selection rules (test-first)

**Depends on:** T002. **Skills:** android-data-layer, android-error-handling, android-testing.

Implement generic Result/Error and required typed errors in core domain; track identity, metadata, playback snapshots and lyrics contracts in feature domain. Define media observation and lyrics data-source interfaces. Write tests for playing/paused/no-session selection, recently updated priority, stable ties, incomplete metadata, track change and unknown playback position.

**Done when:** domain tests pass without Android framework dependencies. Covers FR-002 and selection portion of AC-02/09.

## T004 — Prove notification permission and active media observation

**Depends on:** T003. **Skills:** android-data-layer, android-di-koin, android-error-handling.

Implement the minimal NotificationListenerService and platform media adapter, permission-required and connection readiness states, session discovery and callback mapping. Test on an Android device with an authorized or synthetic audio fixture playing in an external player. Verify reported title/artist, state and valid position, and check that unrelated notifications are ignored. Register callbacks only for the visible session and tear them down on exit/revocation.

**Done when:** media metadata and state can be observed, and grant/revoke, background/return and no-media behavior demonstrably work. Document actual device/player support rather than assuming universal compatibility. Covers AC-01, AC-02 (media), AC-08/09.

# Milestone B — Lyrics and synchronization engines

## T005 — Implement LRC parser and synchronization engine (test-first)

**Depends on:** T003. **Skills:** android-testing, android-error-handling.

Start with synthetic lyric fixtures. Parse timestamps into stable sorted lines; test invalid and duplicate timestamps, first/last boundaries, missing timestamps, speed changes, pause, resume, seek, unknown position, monotonic clock and duration clamping. Implement pure Kotlin functions and inject a testable clock.

**Done when:** deterministic JVM tests for AC-03/04/06 pass; no framework, provider or UI is needed to test the engine.

## T006 — Configure Ktor and typed provider adapter

**Depends on:** T003. **Skills:** android-data-layer, android-error-handling, android-di-koin, android-testing.

In `core.data`, implement engine-injected Ktor client factory, serialization and safe HTTP handling. In feature data, implement LRCLIB DTOs, mapper and remote adapter using documented endpoints and parameter units. Use only stub responses/synthetic content in tests. Map no-match, instrumental, malformed responses, 429 with retry information, timeout, offline and server failure; rethrow coroutine cancellation. Avoid sensitive request/body logging.

**Done when:** Ktor MockEngine tests pass and no raw expected failure reaches upper layers. Verify content usage terms before enabling any production provider request. Covers FR-003/006/007 and AC-06/07.

## T007 — Implement lookup matching and visible-session cache

**Depends on:** T005, T006. **Skills:** android-data-layer, android-error-handling, android-testing.

Create domain contracts and implementations for remote and bounded in-memory lyric data sources plus coordinating repository. Define exact track-version key, score/validate matching metadata conservatively, reject ambiguity, deduplicate concurrent requests, cache eligible results within the visible session, clear on exit and distinguish missing from temporary failure. Do not persist lyrics.

**Done when:** tests verify exact match, mismatched versions, ambiguous search result, plain fallback, deduplication, cache lifecycle and retry. Covers FR-003/006/009 and AC-06/07/08.

# Milestone C — User-facing experience

## T008 — MVI orchestration with cancellation and race protection

**Depends on:** T004, T005, T007. **Skills:** android-presentation-mvi, android-di-koin, android-error-handling, android-testing.

Build NowPlayingState, Action, Event and ViewModel, plus UI models and UiText error mapping. Gate observation/request/ticker on visibility and permission; handle new track identity, generation tokens, cancellation, stale responses and manually paused auto-follow. Test with fakes, Turbine and controlled timing.

**Done when:** AC-01 through AC-09 behaviors are covered by unit/orchestration tests, including old response arriving after new track and no background lookup.

## T009 — Create original design system and UI states

**Depends on:** T002, T008 domain/UI contracts. **Skills:** android-compose-ui, android-presentation-mvi, android-navigation, android-di-koin.

Define tokens, theme, typography, contrast and neutral artwork fallback in `core.designsystem`. Create NowPlayingRoot/Screen, Koin ViewModel injection at Root, type-safe route and feature graph at the application's navigation host; render permission, loading, no media, timed/plain lyrics, unavailable, instrumental and retryable states. Use synthetic text in previews, stable keys, meaningful semantics and string resources. Keep user gestures and scrolling responsive, respect large text and RTL rendering. If original vector assets are required, consult the SVG-to-resource skill in Downloads.

**Done when:** all screen states have meaningful previews and approved visual direction; Compose UI tests cover readable states, active line, scrolling and rejoin control. Covers FR-004 and AC-01/03/04/06/07/09.

# Milestone D — Integration and acceptance

## T010 — Run end-to-end playback and lifecycle acceptance

**Depends on:** T008, T009. **Skills:** android-testing, android-compose-ui.

Use controlled fixtures and two supported actual players with authorized test material. Test open, permission denial/revocation, play, pause, seek, track change, late response, lack of lyrics, temporary failure, background/return, manual scroll and resume auto-follow. Verify no new lyric lookup after the screen becomes invisible, and that the returned screen matches current media. Test non-GMS device if available; report untested combinations honestly.

**Done when:** every AC-01–AC-09 has a pass/fail result, relevant build/device information and a reproducible test; unresolved failures are fixed or marked as blockers before calling the MVP complete.

## T011 — Build, privacy review and final verification

**Status:** Verification complete for internal fixture testing. Full Feature 001 acceptance remains open under T010, and live lookup remains disabled. See [acceptance evidence](acceptance.md).

**Depends on:** T010.

Run clean builds and all configured test entry points. Review permissions, network data, cancellation, in-memory cache clearance, logs, accessibility and actual screen behavior. Check current provider license/content terms and applicable distribution rules before public deployment. Keep all Phase 2/3 features out of the release. Archive acceptance evidence and known player limitations; no app-store upload or publication is authorized by this task list.

**Done when:** the project builds, tests pass, acceptance evidence is recorded, and any legal, distribution or device limitation is identified. If such a blocker remains, report it rather than claim production readiness.

# Traceability summary

- AC-01: T004, T008, T009, T010.

- AC-02: T003, T004, T007, T008, T010.

- AC-03/04: T005, T008, T009, T010.

- AC-05: T007, T008, T010.

- AC-06/07: T006, T007, T008, T009, T010.

- AC-08: T004, T007, T008, T010.

- AC-09: T003, T004, T008, T009, T010.

**Next decision:** Confirm the new project identity and workspace. Then start T001–T002 before authorizing implementation of the media spike.
