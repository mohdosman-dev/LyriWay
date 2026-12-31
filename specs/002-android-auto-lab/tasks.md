# Ordered tasks v0.2

| ID | Task | Dependency | Verification |
|---|---|---|---|
| T201 | Inspect existing checkout, state models/engine, current tests, source sets and build variants. | — | Identify reusable files, no extra module or project. |
| T202 | Test and implement pure context-window projection using existing engine/index. | T201 | AC-201/203 tests pass; no duplicate synchronization. |
| T203 | Add local debug-only Compose lab: compact view, reader view, same fixture state; design.md and previews. | T202 | AC-202–204; visual review; no car service linked. |
| T204 | Add debug-only genuine audio test catalog and standard Media3 service in same app. | T203 approval | AC-205/206; standard playback, without lyrics. |
| T205 | Inspect normal DHU browse/playback lifecycle using official test flow. | T204 | Host evidence or NOT RUN; no settings bypass. |
| T206 | Run regression and release isolation tests, record acceptance. | T203/T205 | AC-201–207 results; production artifact unaffected. |

Stop after T203 for approval. Existing Feature 001 verification is separate.
