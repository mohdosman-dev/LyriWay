# LyriWay • Android Phase 1

**Approved visual direction · 30 December 2026**  
Use this handoff for T009 and the visual checks in T010. Design approval does not complete either task. Implement only the task IDs requested by the project owner.

Read [AGENTS.md](AGENTS.md), the [behavior spec](specs/001-now-playing-lyrics/spec.md), [technical plan](specs/001-now-playing-lyrics/plan.md) and [task list](specs/001-now-playing-lyrics/tasks.md). Paths assume this file is at the repository root. The spec governs behavior. The linked Figma frames govern appearance. The implementation guidance below explains how to translate the static frames into Compose.

## What the reader sees

Open straight into one full-screen lyrics surface. A compact track header stays visible above a scrolling column. The current lyric stands out through size, color and a short vertical rule. The album image sits faintly behind the text. Keep the rest of the screen quiet. The user controls music in their existing player.

Exclude playback controls, seek bars, queues, floating overlays, settings sheets, word-by-word timing, translation, editing, manual search, accounts, listening history, persistent lyric storage, background lookups and car UI. The reference screenshots are visual inspiration only.

## Foundations

[Design tokens and typography](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=4-2) · [Component masters](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=4-33)

Use the custom Material 3 theme in `com.otaku.lyriway.core.designsystem`. The existing purple and pink template colors are placeholders. Map the two Figma collections to a single semantic Kotlin palette with light and dark values. Follow the system theme and preserve brand colors when Android dynamic color is available.

| Role | Dark | Light | Use |
|---|---|---|---|
| Canvas | #10182D | #F5F7FF | Base background |
| Surface | #203952 | #D9EBF7 | Neutral cover fallback |
| Primary | #FFFFFF | #10182D | Titles, plain text |
| Secondary | #B0C5DA | #435B72 | Artist, supporting copy, surrounding lines |
| Accent | #64F4D3 | #006657 | Current line, rule, reading mode |
| Action | #64F4D3 | #005BC0 | Filled action |
| OnAction | #10182D | #FFFFFF | Action label |
| Teal | #00CBA2 | #00CBA2 | Brand detail |
| Blue | #0085FF | #0085FF | Brand detail |

Draw a full-bleed vertical gradient with stops at 0%, 50% and 100%. Dark uses #123F49 → #101E36 → #0B1226. Light uses #D4F4F2 → #F5F7FF → #DFE9FF. On reading screens, center-crop local artwork over it at 9.5% opacity in dark or 6.8% in light. Leave text fully opaque. Omit the image when unavailable. Keep status screens gradient-only. Check contrast against the combined background, reducing artwork opacity when necessary.

### Type and rhythm

Use Android default sans-serif (Roboto reference). Sizes and line heights are in sp. Dimensions and spacing are in dp.

| Style | Size / line height | Weight | Purpose |
|---|---|---|---|
| Label | 14 / 20 | 500 | Reading mode |
| Body | 17 / 25 | 400 | Artist and explanations |
| Button | 16 / 24 | 700 | Action label |
| Song | 21 / 27 | 700 | Track title, brand name |
| Verse | 26 / 34 | 700 | Inactive synced lines |
| Focus | 32 / 39 | 700 | Current line and state headings |
| Plain | 22 / 32 | 400 | Untimed lyrics |
| Large | 39 / 48 | 700 | Enlarged focus reference |

- Spacing scale is 4, 8, 12, 16, 24 and 32. The synced list uses a specific 28 dp line gap.
- Reference phones are 400 × 868 and 360 × 868. Use available width, 24 dp horizontal gutters and 24 dp between major sections. Respect Android system insets. The Figma clock, signal and gesture bar represent system UI. Do not draw them or duplicate inset padding.
- Keep the header and mode above a weighted scrolling region. Reserve space below it for the action only when needed. Allow wrapping and vertical scrolling on short displays. Use logical start and end for RTL.
- Honor system font scaling once. The enlarged specimen shows the intended hierarchy at increased scale. Avoid applying the enlarged style on top of an already scaled font.

## Component contracts

| Master | Implementation |
|---|---|
| [Symbol](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=2-30) | Use supplied branding assets with their original aspect ratio. The brand row uses a 44 dp symbol and 4 dp gap. Use 96 dp for the permission illustration. Avoid duplicate spoken labels. |
| [Track header](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=4-35) | 60 dp square artwork, 12 dp corners, 16 dp gap, flexible title and artist column. Omit unknown metadata. Keep the neutral tile when cover art is missing. |
| [Lyric line](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=4-43) | Start-aligned Verse in Secondary. Wrap naturally. Preserve line boundaries and repeated lines. |
| [Current line](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=4-46) | Focus in Accent with a 4 dp rounded rule spanning the wrapped line height and a 12 dp gap. Expose the current state to accessibility services. |
| [Primary action](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=4-40) | Full available width, 56 dp default height, 16 dp padding, 28 dp radius. Grow for wrapped text. Keep above the navigation inset. |
| [Signal](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=4-50) | Decorative teal and blue waveform, 64 dp peak height. Center above the status heading. It has no playback action or audio input. |

Use a compact five-bar accent glyph and an 8 dp gap before the reading mode label. Center status content in the remaining height with 16 dp between illustration, heading and supporting copy. Use the exact text in each linked frame for English string resources. Keep lyrics and track metadata as runtime content.

## Screen and acceptance map

Each link opens the approved phone frame. The acceptance notes beneath the phones are handoff annotations, excluded from the app.

| Frame | Criteria | Expected behavior |
|---|---|---|
| [First use](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-235) | AC-01 | Explain notification access and media-only use. “Open notification settings” opens Android notification listener access settings. Recheck on return. |
| [Access revoked](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-257) | AC-09 | Immediately stop lookups, clear stale content and offer settings again. |
| [Detecting](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-279) | AC-08 | Read the current player and position on foreground entry with permission. |
| [No player](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-316) | AC-09 | Show “No song detected” and explain how to start a song externally. |
| [Loading](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-353) | AC-02, AC-05 | Display the current identity immediately. Request lyrics automatically only with sufficient metadata. |
| [Synced dark](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-2) | AC-03 | Highlight the current line and follow playback. |
| [Synced light](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-53) | AC-03 | Preserve the hierarchy and position across theme changes. |
| [Paused](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-104) | AC-04 | Show “Paused”. Freeze advancement. Recalculate after a seek or resume. |
| [Manual scroll](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-155) | AC-03, FR-004 | Show “Browsing lyrics” and an inline “Back to current line” action. |
| [Plain lyrics](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-197) | AC-06 | Equal emphasis, 12 dp gaps, manual scrolling, no timed marker or rejoin action. |
| [Unavailable](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-392) | AC-07 | Explain that lyrics for this version could not be found. Reject low-confidence matches. |
| [Instrumental](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-431) | AC-07 | Use only for an explicit instrumental result. |
| [Retry](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-470) | AC-07 | “Try again” returns to loading for the current visible track after a temporary failure. |
| [Large text](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-511) | AC-03, T009 | Check wrapping and readability on a 360 dp phone. |
| [Track change](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-562) | AC-05, AC-08 | Clear old lyrics, artwork and scroll state. Ignore late responses and render the new track. |

## Compose behavior

Use the existing single `:app` module. Keep these states on one route under `feature.lyrics.presentation`. Let `NowPlayingRoot` obtain the Koin ViewModel, collect lifecycle-aware state and handle one-off settings events. Keep `NowPlayingScreen` stateless with respect to business logic. Render `NowPlayingState`, emit `NowPlayingAction` and keep scroll mechanics local to Compose. Use typed errors and localized user-facing messages.

1. **Follow.** Use the last timestamp at or before the reported position. Before the first timestamp, highlight nothing. Keep the active line near the upper-middle of the lyric viewport when possible. Scroll on relevant changes, never on every progress tick. Use stable keys incorporating track identity and line index.
2. **Browse.** A user drag away suspends automatic scrolling. Programmatic movement must not trigger browsing. Continue updating the true active index. Rejoin at the latest position on explicit tap. Avoid a timeout or a forced jump during reading. The browsing frame shows 24 dp gaps. Preserve the visible anchor when the action appears.
3. **Reset.** When the track changes, reset follow mode and discard the previous result. Deduplicate requests within the visible session. On backgrounding, stop observation and synchronization, cancel or disregard pending work and re-read on return. Never send artwork, playback history or unrelated notifications to the provider.
4. **Accessibility.** Keep actionable targets at least 48 dp. Aim for 4.5:1 contrast for normal text and 3:1 for large text. Verify TalkBack reading order, current-line semantics, RTL, long metadata, large fonts and reduced motion. Avoid announcing every playback tick or stealing accessibility focus.

## Verification before claiming completion

- Create previews for all 15 frames using the synthetic “Salt Glass” by Mira Vale fixture. Example lines are “The ferry slips away”, “A coin of sun”, “Caught in the rigging” and “We fold the sea into our sleeves”. Use “Paper Planets” by Elio North for replacement without artwork. Never hardcode these into production UI.
- Compare previews at the reference widths with both palettes. Test high-contrast cover art, missing artwork, long wrapped lyrics and a short viewport. Check that the rejoin action leaves the last line reachable.
- Test timestamps at 0, 5 and 10 seconds, including the 4 → 5 transition. Verify pause, seek, drag, rejoin, plain fallback, revocation, retry, background return and a late track A response after track B.
- For T010, record AC-01 through AC-09 results and evidence from at least two supported real players using authorized test material. Record untested cases explicitly. The Figma prototype demonstrates rejoin and retry only. It cannot verify media detection, timing, permissions or lifecycle behavior.
