# LyriWay — Now playing lyrics

**T009 · Phase 1 · Approved visual direction** · [Open the offline gallery](<LyriWay — Design System & Screens.html>)

## Purpose

Read along with one song playing in another app. Keep the song identity steady while the text changes. All states share one route. No transport controls, search, overlay or background work.

[Specification](001-now-playing-lyrics/spec.md) governs behavior. See the [plan](001-now-playing-lyrics/plan.md), [tasks](001-now-playing-lyrics/tasks.md) and [LyriWay handoff](../DESIGN.md). The handoff supplies the palette, brand, type and component baselines. Use the linked Figma frames for visual decisions. The offline gallery reconstructs them with synthetic content. Extra theme variants, the delayed cue and incomplete metadata are implementation examples. Exact motion, inset and pressed-state values below are suggested defaults.

## Navigation

One route displays the current state. Check notification access on entry. With permission, detect the player, then request lyrics for a valid track. The result selects synced, plain, instrumental, unavailable or retry. Settings opens Android and returns to the same route. Retry repeats the current lookup. Rejoin moves only the lyric viewport.

## Screen layout

All distances in dp. Use a 400 × 868 portrait reference and 360 × 868 compact reference. The gallery reserves 32 top and 24 bottom for sample system insets. Apply actual safe insets once on Android. Add 24 on each horizontal edge and 16 top and bottom inside them. At 400 the content spans x 24–376 and y 48–828. Flat surfaces, no shadows.

- **Brand** — start-align the supplied 44 square symbol and Song wordmark with a 4 gap. Center vertically. No app bar actions.
- **Track** — replace brand with a 60 square center-cropped local cover, radius 12, then 16 gap and a flexible column of Song over Body in Secondary, gap 4. Center vertically, minimum row 60. Wrap long values and omit missing fields. Use a blank Surface tile without art.
- **Status** — below either header leave 24. Center a start-to-finish stack horizontally and vertically in remaining space. Permission uses a 96 square symbol, other statuses use Signal. Leave 16 to the centered Focus heading in Primary and 16 to centered Body in Secondary. No card. When present reserve the bottom action plus 24 above it.
- **Reader** — track header then 24, Accent Label then 24, then the independently scrolling viewport (y 176–828 at default size). Reserve 80 at bottom for rejoin when shown. Preserve a visible line and its offset when resizing. No text underneath actions.
- **Lines** — start-align Verse in Secondary, gap 28 (24 while browsing). Active uses Accent Focus with a 4 wide Accent rule, radius 2, full wrapped height, 12 to text. Other lines use the full width. Plain uses Primary Plain with gap 12. Preserve repeated lines, explicit breaks and natural wrapping. Use track identity plus source index as key.
- **Action** — full content width, minimum 56 high, radius 28, 16 padding, centered Button on Action in OnAction. Grow to fit. Press overlays OnAction at 10%. Keyboard focus adds a 2 Accent outline with 3 clearance. Remove unavailable actions from layout and traversal.

## Screens and acceptance

Read each row in light and dark. Reader copy is the mode label. Other rows give heading and supporting text. A dash means no button. New and partial use the track layout. AC numbers refer to the specification.

| State | Layout | Copy | Action | AC | Pass condition |
| --- | --- | --- | --- | --- | --- |
| [First use](<LyriWay — Design System & Screens.html#s0>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-235) | brand | Follow the words · LyriWay needs notification access to identify the song playing in your music app. It uses only media details while LyriWay is open. | Open notification settings | 01 | Open Android notification listener settings once per tap. Recheck on return. Denial keeps this screen and blocks retrieval. |
| [Access revoked](<LyriWay — Design System & Screens.html#s1>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-257) | brand | Access is off · To see lyrics again, turn on notification access for LyriWay in Android settings. | Open notification settings | 09 | Immediately cancel detection and lookup, remove track and lines, ignore late results. Grant returns to detection. |
| [Detecting](<LyriWay — Design System & Screens.html#s2>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-279) | brand | Finding your song · Checking for an active music player… | — | 08 | With access, read the current session and position on entry or return. Never flash cached lines. |
| [No player](<LyriWay — Design System & Screens.html#s3>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-316) | brand | No song detected · Play a song in your music app, then come back here to see the lyrics. | — | 09 | No supported session clears the header and lyrics. Detect the next eligible session while visible. |
| [Loading](<LyriWay — Design System & Screens.html#s4>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-353) | track | Finding lyrics · Looking for a match for this recording… | — | 02 | Show identity immediately. Start one automatic lookup with sufficient metadata and deduplicate while visible. |
| [Synced](<LyriWay — Design System & Screens.html#s5>) [Dark](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-2) · [Light](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-53) | read | Synced lyrics | — | 03 | At 4 s mark line one. At 5 s transfer the rule to line two. Preserve position across theme changes. |
| [Before first line](<LyriWay — Design System & Screens.html#s6>)  | read | Synced lyrics | — | 03 | For a delayed first cue at 5 s, show no marker at 4 s. Never select a future line. |
| [Paused](<LyriWay — Design System & Screens.html#s7>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-104) | read | [Paused](<LyriWay — Design System & Screens.html#s7>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-104) | — | 04 | Hold line two at 5 s despite elapsed time. Seeking to 10 s selects line three even while paused. Resume from reported position. |
| [Manual scroll](<LyriWay — Design System & Screens.html#s8>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-155) | read | Browsing lyrics | Back to current line | 03 | Drag away to hold the viewport. Continue tracking offscreen. Tap to follow the latest cue without seeking audio. |
| [Plain lyrics](<LyriWay — Design System & Screens.html#s9>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-197) | read | [Plain lyrics](<LyriWay — Design System & Screens.html#s9>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-197) | — | 06 | Matched untimed text scrolls freely with equal emphasis. No timed rule, auto-follow or rejoin. |
| [Unavailable](<LyriWay — Design System & Screens.html#s10>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-392) | track | Lyrics unavailable · We couldn’t find lyrics for this version of the song. | — | 07 | Use for a miss or uncertain match. No unrelated lines or retry. |
| [Instrumental](<LyriWay — Design System & Screens.html#s11>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-431) | track | Instrumental · This recording has no vocals. | — | 07 | Require an explicit instrumental result. An empty response alone is insufficient. |
| [Retry](<LyriWay — Design System & Screens.html#s12>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-470) | track | Couldn’t load lyrics · Check your connection and try again. | Try again | 07 | Temporary failure only. Tap once to replace the button with loading and retry the current visible track. |
| [Large text](<LyriWay — Design System & Screens.html#s13>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-511) | read | Synced lyrics | — | 03 | At 360 dp wrap the active line, keep its marker full height and allow scrolling to the final line. |
| [Track change](<LyriWay — Design System & Screens.html#s14>) [Figma](https://www.figma.com/design/uIqrub1VG1q79S7wNUWDHJ/LyriWay?node-id=5-562) | new | Finding lyrics · Looking for a match for this recording… | — | 05, 08 | Replace Salt Glass with Paper Planets, clear artwork, lines and browsing immediately. Discard late Salt Glass responses. |
| [Incomplete metadata](<LyriWay — Design System & Screens.html#s15>)  | partial | Song details missing · Waiting for more details from your music app. | — | 02, 09 | Show known fields only. Skip lookup until the player supplies enough information. |

## Interaction and edge cases

- Follow the last timestamp ≤ position. Place the active line’s center at 40% of viewport height, clamped to list bounds. Move only on cue changes, seek or rejoin. Use a 200 ms ease-out scroll or jump with reduced motion. Never move accessibility focus.
- User scrolling suspends follow indefinitely. Programmatic scroll does not. While paused and browsing show “Paused · Browsing lyrics”. Rejoin preserves pause. Plain text stays untimed when paused. A changed track resets to follow.
- Stop observation, requests and updates when hidden. Recheck access before reading the current player on return. Never transmit artwork, unrelated notification data or playback history. Root owns lifecycle and settings events. Screen renders state and emits actions. Keep scroll position local.
- Synthetic fixture by Mira Vale, “Salt Glass”. At 0, 5 and 10 seconds use “The ferry slips away”, “A coin of sun”, “Caught in the rigging”. Shift all cues by 5 seconds for delayed entry. Replacement is “Paper Planets” by Elio North. Only the title is known in the partial example.

## Design system

### Color

| Role | Dark | Light | Use |
| --- | --- | --- | --- |
| Canvas | #10182D | #F5F7FF | Base background |
| Surface | #203952 | #D9EBF7 | Neutral cover fallback |
| Primary | #FFFFFF | #10182D | Titles, plain text |
| Secondary | #B0C5DA | #435B72 | Artist, supporting copy, surrounding lines |
| Accent | #64F4D3 | #006657 | Current line, rule, reading mode |
| Action | #64F4D3 | #005BC0 | Filled action |
| OnAction | #10182D | #FFFFFF | Action label |
| Teal | #00CBA2 | #00CBA2 | Brand detail |
| Blue | #0085FF | #0085FF | Brand detail |
| Sky | #123F49 | #D4F4F2 | Top |
| Horizon | #101E36 | #F5F7FF | Middle |
| Depth | #0B1226 | #DFE9FF | Bottom |

Follow system theme with fixed brand tokens. Fill Canvas with a vertical Sky → Horizon → Depth gradient at 0, 50 and 100%. On readers only, overlay center-cropped local art at up to 9.5% dark or 6.8% light for artwork-derived color. Reduce or omit if contrast fails. Never fade foreground text. Missing art uses gradient alone.

### Typography

Android system sans (Roboto reference), normal tracking. Sizes and line heights are sp. Scale once. Large is a reference for enlarged Focus, never an additional multiplier. Rhythm uses 4, 8, 12, 16, 24 and 32 plus the 28 synced gap.

| Style | Size / line | Weight | Use |
| --- | --- | --- | --- |
| Label | 14 / 20 | 500 | Reading mode |
| Body | 17 / 25 | 400 | Artist and explanations |
| Button | 16 / 24 | 700 | Action label |
| Song | 21 / 27 | 700 | Track title, brand name |
| Verse | 26 / 34 | 700 | Inactive synced lines |
| Focus | 32 / 39 | 700 | Current line and state headings |
| Plain | 22 / 32 | 400 | Untimed lyrics |
| Large | 39 / 48 | 700 | Enlarged focus reference |

### Icons

Use the supplied LyriWay symbol at original proportions. Signal is a static decorative waveform of nine rounded 6 wide bars with 6 gaps, heights 16/32/48/24/64/40/52/28/16, vertically centered in 102 × 64. First five Teal, remaining Blue. No microphone or playback meaning. Text-only actions need no icons.

## Accessibility checks

- Verify 4.5:1 normal text and 3:1 large bold text and meaningful graphics against the composited background. Check both themes with bright, dark and absent covers. Keep targets ≥48 × 48.
- TalkBack order is brand or merged song identity, status heading and explanation or mode and individual lines, then action. Hide redundant art, symbols, rule and wave. Expose “Current line” as state on only the active row. Announce status changes politely once, never progress ticks. Buttons speak their visible localized labels.
- Check 320 and 360 widths, landscape and 200% font scale. Let the whole column scroll if fixed content leaves less than one full line. Keep actions reachable after the final line. Mirror start edges and marker for RTL, preserve lyric order and use paragraph direction for mixed scripts.
- Verify drag, keyboard and accessibility scrolling, focus visibility, reduced motion and rejoin at the last cue. The gallery illustrates static states. Compose previews, UI tests and T010 device checks remain separate.
