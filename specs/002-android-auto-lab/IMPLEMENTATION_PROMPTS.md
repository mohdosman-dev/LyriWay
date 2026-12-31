# Agent prompts v0.2 — integrated lab

## Prompt 01 — reuse and local reader
Read AGENTS.md, Feature 001 and Feature 002 spec.md, plan.md, tasks.md. Inspect the current checkout and existing models, LyricsSyncEngine, MVI, Koin and Compose design system. Execute T201–T203 only. Do not create another app or Gradle module. Use the existing :app with debug-only local Compose view/fixtures. Reuse actual domain/timing logic, derive a tested previous/current/next window, and render the compact Now Playing-style and reader views over shared synthetic state. Support explicit simulated play/pause/seek/track switch and no-sync states. Follow applicable Android skills. Document tokens in design.md, run tests, and show screenshots for approval. No projection, real media, provider/network, host service wiring, release changes or safety bypass. Stop.

## Prompt 02 — normal media browser exercise
After T203 approval, execute T204–T205. In the same single :app module, use debug-scoped sources/resources/dependencies and standard Media3 MediaLibraryService/MediaLibrarySession with genuine bundled non-musical audio recordings. Keep the sample independent of lyric or outside-player state. Verify real catalog and normal playback metadata/control via official DHU test flow. Do not put lyrics in host metadata/catalog, simulate playback, change restrictions, or run in an actual vehicle. Preserve production files/behavior; report actual test results and blockers.

## Prompt 03 — regression and isolation verification
Execute T206. Run configured builds/tests and verify release merged manifest and APK exclude debug lab endpoints, media service, car declarations and fixtures. Record AC-201–207 as PASS, FAIL or NOT RUN with evidence and known limitations. Keep shipping LyriWay as a lyrics-only companion; no release, car deployment or extra features.
