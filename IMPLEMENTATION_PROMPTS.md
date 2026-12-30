# Implementation prompts — paste one at a time

All prompts assume the agent is working in the folder that contains AGENTS.md and specs/001-now-playing-lyrics/. Don't advance simply because a response says “done.” Review changes, test evidence and blockers first. The human may choose to run an authorized device test before the next prompt. Each prompt is independent enough to use in a fresh chat after the preceding tasks are complete.

## Prompt 01 — Preflight and project bootstrap (T001–T002)

```text
We are implementing a new Android lyrics companion using Spec-Driven Development. Read AGENTS.md and the three files under specs/001-now-playing-lyrics/ (spec.md, plan.md, tasks.md) in full. Inspect the current project folder and installed Android skills. Identify the confirmed working app name, application ID, target directory, Android SDK/Gradle/JDK tooling and any existing scaffold. If identity or target location is missing, ask one focused question before creating files. Do not alter another project or install tools without permission.

Once the project identity and workspace are confirmed, execute only T001 and T002. Create or adapt a fresh native Kotlin/Compose project with one Gradle module :app, logical Clean Architecture packages, MVI, Koin, Ktor, version catalog and prescribed test setup. Follow the Android skills, except the approved single-module override. Do not implement media detection, lyrics retrieval or later features yet. Ensure the specs remain present and unchanged.

Run the actual available debug build and JVM test commands, and a basic Compose smoke test if an authorized device/emulator is available. Report task IDs, changed files, exact commands/results, any unrun checks, and blockers. Stop after T002, even if the build passes.
```

## Prompt 02 — Domain and media platform proof (T003–T004)

```text
Read AGENTS.md, spec.md, plan.md and tasks.md; inspect the previous T001–T002 changes and verify prerequisites. Implement only T003 and T004. Read the applicable android-data-layer, android-error-handling, android-di-koin, and android-testing skills.

Start with pure Kotlin models, typed results, media observation interfaces and selection tests, then implement the smallest NotificationListenerService and MediaSessionManager adapter required to prove permission, metadata and real playback state access while the app is visible. Recheck permission and connection state, unregister on exit and revocation. Ignore non-media notifications. Do not implement lyrics networking or a polished UI.

Use fake inputs for unit tests and an authorized/synthetic test track in an existing player for a device proof. Do not fetch protected music. Report actual title/artist/state/position behavior, build/test evidence, AC-01/02/08/09 coverage and any device limitation. If a real test is unavailable, report it as pending, not passed. Stop before T005.
```

## Prompt 03 — Pure synchronization engine (T005)

```text
Read project guidance, approved spec/plan/tasks and existing domain code. Implement only T005, using android-testing and android-error-handling. Write deterministic tests first with synthetic timed lines, fake clock and playback snapshots. Cover LRC parsing, malformed/duplicate timestamps, exact timestamp boundaries, pre-first-line behavior, pause/resume/seek, playback speed, unknown position and duration clamping. Keep logic independent of Android and UI. Run relevant JVM tests and report exact results and AC-03/04/06 coverage. Stop after T005.
```

## Prompt 04 — Lyrics lookup and memory cache (T006–T007)

```text
Read the approved project documents, inspect prior code and load android-data-layer, android-error-handling, android-di-koin and android-testing. Execute only T006 and T007. Configure the replaceable Ktor engine, typed HTTP result mapping and LRCLIB adapter using current documented contracts. Use stub/mock responses and synthetic lyric content for tests; do not make unauthorized production content requests. Separate DTOs and domain models. Add conservative track matching, in-flight deduplication and bounded visible-session memory cache. Do not persist lyrics or implement manual editing.

Test with Ktor MockEngine: exact and ambiguous matches, mismatched versions, plain fallback, missing/instrumental versus HTTP/network failure, 429 Retry-After, decoding failure, cancellation, deduplication and cache clear on exit. Report actual tests and AC-03/05/06/07/08 coverage. Stop after T007.
```

## Prompt 05 — MVI and lifecycle orchestration (T008)

```text
Read AGENTS.md and all three approved specs. Verify T004, T005 and T007 prerequisites. Implement only T008. Follow android-presentation-mvi, android-di-koin, android-error-handling and android-testing. Wire state, actions, one-time events, UI models and permission/error mapping. Gate all media observation, lyric lookup and synchronization on visibility/access; cancel jobs, invalidate request-generation tokens and ignore stale responses. Use fakes, controlled coroutine timing and Turbine to test the required scenarios including track A returning after track B and background/return.

Do not introduce Phase 2 or automotive features. Report tested behavior and AC-01–AC-09 traceability, exact commands and any failing or unrun checks. Stop before T009.
```

## Prompt 06 — Original design system and full-screen UI (T009)

```text
Read the approved spec/plan/tasks and the current implementation. Execute only T009. Load android-compose-ui, android-presentation-mvi, android-navigation, android-di-koin and android-testing. Build the original theme, typography, album-art accent fallback and reusable UI components in the single app module's core.designsystem package, then the NowPlayingRoot/Screen. Keep all application state in the MVI layer; use only local Compose-owned scroll/animation state where needed. Build permission, no media, loading, timed/plain lyrics, unavailable and retry states. Write previews using synthetic content and Compose UI tests; honor accessibility, large fonts and RTL layout. Use only original UI assets. If new UI assets require an unresolved design decision, show a small number of options first.

Check actual emulator/device rendering if available; run the relevant tests. Report evidence, build/test commands, acceptance coverage, and remaining UI issues. Stop after T009.
```

## Prompt 07 — Acceptance and release-readiness check (T010–T011)

```text
Read spec.md, plan.md, tasks.md and AGENTS.md and inspect all previous implementation/test reports. Execute only T010 and T011. Run the complete build and test suite. Map AC-01 through AC-09 individually to actual verification evidence; run end-to-end tests against two supported players with synthetic or user-provided/authorized test material on an authorized Android device/emulator. Verify permission grant/revoke, no background fetch, latest-track identity, sync after pause/seek and correct error states. Check accessibility and logs; review content provider usage rights before any production use.

Do not claim missing device tests or provider rights checks succeeded. Fix reproducible defects within the approved spec, report open blockers and complete the acceptance matrix. Do not upload, submit or publish the app. Stop after the verified report.
```

## Reusable prompt — spec-based bug fix

```text
Read the approved spec, plan and tasks and inspect the reported behavior. Identify the applicable acceptance criterion (or document the missing criterion). Reproduce with a failing test before changing code where practical. Make the smallest fix consistent with the approved architecture, then run the relevant regression tests. Do not silently change requirements. Show the exact diff, test commands/results, and unresolved limitations.
```

## Reusable prompt — propose a new feature or requirement change

```text
Do not implement yet. Compare my requested change with the approved specification, document proposed requirement and acceptance-criterion changes, identify affected architecture/tests and update the task breakdown as a proposal. Include tradeoffs and wait for my approval before implementing. Keep manual editing, translations, persistent caching, overlays, Android Auto and AAOS as separately scoped features unless explicitly approved.
```

## Compact template for later sessions

```text
Read AGENTS.md, spec.md, plan.md and tasks.md. Implement only [TASK ID]. Follow the applicable Android skills and the single-module architecture. Write or update tests for the linked acceptance criteria, run exact checks, and report changes, test results, blockers, and next task. No scope expansion; stop when the requested task is verified or blocked.
```
