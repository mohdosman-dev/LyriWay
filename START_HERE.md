# Start building with SDD and an AI coding agent

The requirements and technical plan have already been specified, clarified, and approved. We have also broken them into 11 implementation tasks. **Do not ask an agent to reinvent the specifications or generate the entire app in one go.**

## 1. Prepare a clean workspace

1. Choose the app's working name and Android application ID with Mohammed. Name clearance and public distribution are separate decisions.
2. Create a new, empty project directory on the Mac. If you prefer, first create a fresh Kotlin/Compose Android project in Android Studio, then open that project directory in your coding agent. Do not scaffold a second project on top of it.
3. Copy the contents of this ZIP into the root of that directory (preserve the `specs/` tree). If AGENTS.md already exists, merge rather than overwrite it. No source code is included in this pack.
4. Open the folder as a new Codex/other coding-agent project. Confirm it can access the Android skills. Paste Prompt 01 from `specs/001-now-playing-lyrics/IMPLEMENTATION_PROMPTS.md` and review its preflight. Approve only the authorized workspace/identity and scope.
5. Proceed one implementation slice at a time. Review the actual diff and test output, then move to the next prompt.

## 2. Artifacts and revision

- `specs/001-now-playing-lyrics/spec.md` — v1.1, approved Phase 1, later car roadmap.
- `specs/001-now-playing-lyrics/plan.md` — v0.3, single-module Android skill-aligned plan.
- `specs/001-now-playing-lyrics/tasks.md` — v0.2, 11 ordered tasks and acceptance mapping.
- `AGENTS.md` — proposed repository-specific implementation guidance.
- `specs/001-now-playing-lyrics/IMPLEMENTATION_PROMPTS.md` — sequence of copy/paste prompts.

These are the repository-ready snapshots. The app name is intentionally not hardcoded. If we later use a different name or package, amend that project identity without changing the approved behavior. The future Android Auto and Automotive OS target does not expand Phase 1.

## 3. SDD vs. vibe coding

| Ordinary vague request | Spec-driven request |
|---|---|
| Build a lyrics app. | Execute T003 from tasks.md, following approved spec and plan. |
| Fix sync issues. | Reproduce AC-04 with a controlled fake clock and revise implementation only. |
| Add features as you go. | Record change in spec, add acceptance cases, update plan/tasks, then implement. |
| Code looks good. | Show exact tests, actual device observations, and remaining blockers. |

You can still use a coding agent conversationally and iterate rapidly; the specification is how you preserve intent across iterations, agents and sessions.

## 4. Optional Spec Kit

The artifact structure follows the core spec → plan → tasks → implement flow, but it is a manually prepared SDD project and does not assume any CLI or Spec Kit installation. Start directly with these files. If you want to adopt a specific Spec Kit workflow, first verify its current official quickstart and supported agent, use a clean directory/branch, and decide how to import these approved docs. Do not overwrite them or regenerate the requirements from scratch.
