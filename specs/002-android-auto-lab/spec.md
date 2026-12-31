# Feature 002 — LyriWay integrated Android Auto learning lab

**Version 0.2** — supersedes v0.1. Single existing :app module; no separate application project. AAOS deferred.

## Goal

Reuse LyriWay's Feature 001 Kotlin sync engine, playback/lyrics contracts, MVI state and Compose design system to explore the two reference surfaces. Keep the experiment debug-only and local to a desktop emulator or development handset. Separately learn the official Android Auto host's media browsing/playback lifecycle in the same codebase with a standard debug test catalog. Do not connect the reader's lyrics to the car host.

## User stories and behavior

- US-201: Open the integrated debug reader preview and see a compact track summary (track/artist, mock artwork, position, current cue).
- US-202: Navigate to a three-cue context reader (previous/current/next), with an active marker, position and sync status. Back/return preserves the same synthetic playback state.
- US-203: Simulate play, pause, seek and track changes. Timing uses the actual existing engine: no duplicate clock or parser behavior. Pause freezes; seek recalculates; track change immediately invalidates old cues; missing neighbors are absent; unknown position is distinct from pre-first-cue and plain-only.
- US-204: In the same debug build, inspect an ordinary Media3 learning service that plays genuine bundled test recordings. The DHU renders its real catalog and normal playback controls; the test service has no access to the lyric state, outside-player session, or network.
- US-205: Feature 001's normal phone experience and release artifact remain unchanged. The sample service and reader lab cannot be exposed by the release build.

## Acceptance

| ID | Verification |
|---|---|
| AC-201 | Existing :app is the only Gradle module. The existing domain contracts and sync engine are reused, not reimplemented. |
| AC-202 | Both debug Compose surfaces display the same synthetic track and playback snapshot; navigation never resets the simulated state. |
| AC-203 | Exact cue boundaries, pause, resume, seek, last/first cue, track switch, plain-only, missing position and valid pre-first-cue have deterministic coverage. |
| AC-204 | User sees clear sync state; the active marker represents the current lyric, not host input focus. Reading mock uses accessible design and synthetic text. |
| AC-205 | The debug-only standard sample browses actual local non-musical recordings and supports genuine normal play/pause/seek in the DHU with regular metadata. |
| AC-206 | The reader has no projection capability or link to the sample service; no lyrics are published in the car catalog/metadata, no fake playback, no host safety changes, and no real vehicle test. |
| AC-207 | Debug lab components, sample catalog/service, resources and car declaration are absent from the release artifact. Existing Feature 001 tests/permissions/provider defaults and behavior remain intact. |

## Out of scope and decision gate

This lab does not qualify LyriWay as a public Android Auto media app. Do not integrate synchronized lyrics into the car host, bypass safety restrictions, or emulate another player's session. No AAOS, manual offset, editing, permanent cache, translations or public release. Actual car integration requires a documented supported UI surface, eligible category and a separate approved spec.
