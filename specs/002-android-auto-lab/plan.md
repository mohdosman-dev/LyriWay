# Technical plan v0.2

Read current code and AGENTS.md before design; do not assume T011 passed. Keep only existing :app module and feature-layered package architecture.

## Shared logic

Use the existing feature.lyrics.domain contracts, LyricsSyncEngine and existing MVI models/actions. Derive a small pure cue-window projection from the existing active index and lyric list. It must distinguish missing position, pre-first-cue, timed and plain-only states. Reuse existing unit fixtures and test clock. Test first, no second parser or timing engine.

## Local debug UI

In app/src/debug, use a debug-only local activity/screen with non-car routing, fixture source and ViewModel using existing MVI contract where possible. Reuse core.designsystem, local brand tokens, string resources, and the Android Compose/MVI/DI/testing skills. The two surfaces are native Compose previews of the DHU-inspired layout, not actual host views. Use original synthetic lyrics, a neutral artwork placeholder, and explicit simulation controls. No real notifications, new broad permissions, real-player control, network or projection. Generate design.md and local preview references before final visual polishing.

Keep state scoped to the debug activity, cancel timer/observers when not visible and avoid changing production ViewModel behavior. Debug-only bindings, assets and entry points must never affect normal production bindings.

## Standard host exercise (debug only)

Use debug-scoped Media3 dependencies, components, source/resources, and test fixture recordings in the existing module. Use a distinct debug application identity if needed to prevent overwriting release installs. Implement documented standard MediaLibraryService and MediaLibrarySession behavior for genuine bundled non-musical audio playback. The genuine test catalog consists only of playable clips. Standard host playback metadata is solely the recording's own title/artist/artwork/position; the service neither receives nor reads the lyric data. No fake catalog rows, cross-player mirroring, safety-setting changes or real-vehicle deployment. Use documented DHU flow; report unavailable checks as NOT RUN.

## Verification

Run existing regression tests, debug lab projection/Compose tests, and the debug sample host tests when a DHU is available. Inspect the release merged manifest and APK for absence of test activities, service, car declaration and fixture content. Report actual test commands, exact results and coverage of AC-201–207. No publishing.
