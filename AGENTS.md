# Lyrics companion — repository implementation guidance

## Scope and source of truth

Read these files before changing source code:
- `specs/001-now-playing-lyrics/spec.md` — approved Phase 1 behavior and acceptance criteria.
- `specs/001-now-playing-lyrics/plan.md` — approved technical plan (single Gradle `:app` module).
- `specs/001-now-playing-lyrics/tasks.md` — ordered implementation work and definition of done.

Only implement the task IDs the human requests. Never start later features merely because they appear in the backlog. If a requirement changes, propose the specification/acceptance updates before writing code that changes behavior. Product identity and base package are to be confirmed with the human; do not treat the working title as a registered brand.

## Architecture and skills

Kotlin, Jetpack Compose, Material 3, MVI (State/Action/Event, Root/Screen), Coroutines/StateFlow, Koin, Ktor, Kotlinx Serialization, typed Result/DataError. Exactly one Gradle module, `:app`, with feature-layered packages and a version catalog. Keep domain pure Kotlin. No separate Gradle modules or convention-plugin builds unless explicitly approved in a later plan revision.

Read the relevant installed Android skills before performing each task:
`android-module-structure`, `android-data-layer`, `android-di-koin`, `android-presentation-mvi`, `android-compose-ui`, `android-error-handling`, `android-navigation`, `android-testing`.
They are installed on Mohammed's Mac; if a named skill is not available in the agent's environment, check `~/.agents/skills/<name>/SKILL.md` then `~/Downloads/skills/<name>/SKILL.md` (only on an authorized local workspace). If still missing, report the gap rather than claiming you loaded it. Do not install tools without permission. The user explicitly overrides the module-structure skill's multi-module and convention-plugin guidance, but keeps its logical architecture and version catalog. For future authorized drawable work, consult the SVG-to-resource skill in Downloads if needed.

## Implementation and verification rules

- Confirm the target directory and package/app identity before creating files; do not overwrite or modify an unrelated existing project.
- Write tests for the task's behavior first where practical. Use deterministic controls, fake data sources, a fake clock, Ktor MockEngine and synthetic lyric fixtures. No copyrighted material in fixtures, and no external fetching of protected music.
- Verify exact build and test commands actually available in the workspace. Run relevant checks and report failures or unavailable device tests honestly; a generated implementation is not a verified implementation.
- No song playback, overlay, persistent cache, user editing, translation, background lookup, automotive platform integration, or public release in Phase 1. Keep the future Android Auto/AAOS goal conditional on category eligibility, UX restrictions and driver safety.
- Do not collect unrelated notification contents, upload private metadata, log full lyric bodies, introduce third-party services or enable production lyric access without checking terms and rights.
- Keep changes small and reversible. Use existing compatible stable tooling and version catalog; do not silently upgrade existing dependencies or add libraries outside the plan.
- After each slice, report: task IDs and status; changed files; tests/commands/results; acceptance criteria covered; assumptions and blockers; next task. Only mark tasks done after their verification actually passes.

This is project-specific guidance. Merge with any existing repository AGENTS.md rather than overwriting it, and follow the latest explicit human decisions.
