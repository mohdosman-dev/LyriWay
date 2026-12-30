# Lyrics Companion — Feature 001: Now Playing Lyrics

**Version:** 1.1 · Phase 1 approved on 30 December 2026; future automotive target added, Phase 1 requirements unchanged

**Product:** Android companion to existing music players. The app displays lyrics; it does not play audio. The experience draws inspiration from immersive lyrics interfaces without copying Musixmatch branding or assets.

# Product goal

As a listener, I want to open the app while music is playing elsewhere and see the correct lyrics following the music automatically, without leaving my preferred music player.

# Confirmed scope

- Full-screen lyrics experience first.

- Detect and fetch only while the app is visible. Recheck the current track when the user returns; stop lyric lookup and synchronization when it is no longer visible.

- Prefer synchronized lyrics, with plain-text fallback.

- No music playback, floating window, background fetch, account, manual sync adjustments, lyric creation/editing, persistent lyric cache, translation, offline lyric library, or listening history in Feature 001. These remain out of scope for Phase 1.

# User stories

## US-01 — Discover the currently playing song (P1)

The listener opens the app, grants media/notification access if needed, and sees the title, artist, available artwork, and playback state of the active track.

## US-02 — Display lyrics (P1)

The app automatically retrieves lyrics matching the current track. The listener sees a loading indicator, then synchronized lyrics or a readable plain-text fallback.

## US-03 — Follow playback (P1)

When playback advances, pauses, resumes, seeks, or changes track, the displayed lyrics remain consistent with the current track and position.

## US-04 — Recover gracefully (P1)

The listener can distinguish missing permission, missing media, unsupported or insufficient metadata, lyrics not found, and temporary network/provider failure. They can retry a temporary lookup failure without restarting the app.

# Functional requirements

- **FR-001:** Explain why notification access is needed and guide the user to grant it. If it is denied or revoked, present an actionable permission-required state and stop media retrieval.

- **FR-002:** Resolve one current media track from the available supported player sessions. Obtain the title, artist, and other available matching metadata such as album and duration. Do not invent missing metadata.

- **FR-003:** Request lyrics automatically for the current track while visible; prefer timing information when present. Do not silently display a low-confidence match or lyrics belonging to a different track.

- **FR-004:** Display the song identity and lyrics in an original, readable full-screen UI. Highlight the current synchronized line and auto-scroll when appropriate. Plain lyrics are presented without simulated timing.

- **FR-005:** Derive the active line from playback position and lyric timestamps. Freeze advancement while paused, recalculate after seek, and reset the displayed lyrics on track change.

- **FR-006:** Distinguish no active media, unavailable lyrics, and temporary connection/provider errors. Offer retry for temporary failures.

- **FR-007:** Process only media-related metadata necessary for the feature. Never upload unrelated notifications, and do not transmit playback history or artwork to the lyrics provider.

- **FR-008:** Track detection, network requests and UI synchronization are active only while the app is visible. On exit/background, cancel or disregard pending work; on return, re-read the current player state. No periodic background polling or prefetching.

- **FR-009:** Deduplicate requests for the same current track within the visible session. Ignore stale responses after track changes, permission revocation, or loss of visibility.

# Acceptance scenarios

## AC-01 — First use

Given notification access is missing, when the app opens, then it explains the required permission and provides a way to enable it. No lyrics request occurs before relevant track information is available.

## AC-02 — Current track

Given a supported player is currently playing a track with sufficient metadata, when the app opens, then it displays the song identity and automatically requests matching lyrics.

## AC-03 — Synchronized playback

Given a timed lyric fixture with lines at 0, 5 and 10 seconds, when the playback position moves from 4 to 5 seconds, then the line at 5 seconds becomes active. Before the first timestamp, no later line is active.

## AC-04 — Pause, resume and seek

Given timed lyrics are displayed, when playback pauses, then the active line does not advance just because wall-clock time passes. When playback resumes or seeks to a new position, the highlight follows the reported playback position.

## AC-05 — Stale response

Given a request for track A is pending, when track B becomes current and A's response arrives after B's, then A's lyrics are not displayed.

## AC-06 — Plain lyrics

Given no synchronized result but matched plain lyrics are available, when lookup succeeds, then the user sees readable plain lyrics with no misleading timed highlight.

## AC-07 — Missing and failed lookup

Given a track with no lyrics, when lookup completes, then the screen states that lyrics are unavailable. Given a temporary provider/network failure, then it shows a retryable error instead of claiming no lyrics exist.

## AC-08 — Foreground-only

Given the user leaves the app, when the external player changes songs, then our app makes no new lyric requests or lyric UI updates in the background. When the user returns, it picks up the current song and position, not the stale song.

## AC-09 — No media and revoked access

Given no supported session is available, then the app explains that no song can be detected. Given access is revoked while the app is open, then further media lookups stop and the permission-required state replaces stale content.

# UI direction

- Album-art-derived accents when artwork is available; a neutral fallback otherwise.

- Large lyric typography, visually distinct current line and subdued surrounding lines.

- A clear song title and artist; loading, empty and failure states use the same visual language.

- Maintain readable contrast and support system text sizing. Use original branding and visual assets.

# Proposed defaults to review

- Focus on the actively playing session; if several are active, prefer the most recently updated playing session and use a stable tie-breaker. Do not fetch multiple songs in parallel merely because sessions exist.

- A paused current track may still be displayed, but no line advancement is simulated while paused.

- Insufficient metadata fails safely rather than fetching arbitrary lyrics. Manual search is a later feature unless added in review.

- When the user manually scrolls away from the active line, avoid fighting their gesture; provide a way to return to the current line. Exact interaction details will be specified in UI design.

# Dependencies and constraints

Android-first product. Player compatibility depends on the metadata and position exposed by the external player; no guarantee for every player. Lyrics access requires a provider that offers the relevant content with acceptable usage terms. Use synthetic or user-provided lyric fixtures for automated tests; verify rights for actual lyric display, persistent storage or publication before shipping. Candidate technical references (not implementation commitments): [Android media sessions](https://developer.android.com/reference/android/media/session/MediaSessionManager), [LRCLIB API](https://lrclib.net/docs).

# Definition of done

All nine acceptance scenarios pass with controlled test fixtures, including the pause, seek, track-switch race and foreground-only cases. Confirm the same flow on at least two supported real Android music players with appropriately authorized test material, document any compatibility gaps, and review the accessible full-screen UI. This feature is complete only after measured verification, not merely after the code builds.

# Product roadmap — proposed

The following are backlog candidates, not Phase 1 acceptance requirements. Each receives its own specification before implementation.

## Phase 1 — Reliable automatic lyrics (MVP)

- Full-screen, foreground-only detection and matching; synchronized scrolling and plain-text fallback.

- Permission, empty, loading and error states; correct behavior on pause, resume, seek and track changes.

- In-session request deduplication and temporary in-memory results only. No persistent lyric downloads.

- Success: the core experience works with at least two supported players and all Feature 001 acceptance scenarios pass.

## Phase 2 — Personal lyrics library and corrections

- Manual sync offset: allow the listener to shift the entire timing forward or backward, preview the result and reset it. Store adjustments per matching track/version.

- Add lyrics: allow the user to supply their own text when the provider has no match.

- Edit lyrics: allow correction of a private local copy without silently altering the provider’s original.

- Persistent cache: retain eligible downloaded lyrics locally for later playback or offline reading, with a way to clear them and respect applicable provider/content terms.

- Manual search or match selection when automatic track matching is unsuccessful.

## Phase 3 — Advanced lyrics experience

- Line-by-line manual synchronization: author or refine timestamps for individual lines and preview against playback. This is different from adjusting an overall offset.

- Translation: show original and translated lyrics together, with explicit source-language and target-language choices, and correct RTL rendering where relevant. Confirm rights and translation provider terms before publishing or storing translations.

- Floating lyrics, favorites and a listening history (subject to separate privacy and lifecycle decisions).

## Future platform extension — Android Auto and Android Automotive OS (AAOS)

Mohammed wants a consistent lyrics experience on supported car displays in addition to the mobile app. This is a future feasibility and specification track, not an approved Phase 1 feature or a guarantee of car-store distribution. Treat Android Auto (phone-projected) and AAOS (native in-vehicle) as separate runtime environments. Investigate current supported app categories, media/session access, permitted parked/passenger displays and driver-distraction rules before selecting a solution. Do not show scrolling lyrics in a driver-visible display while driving, circumvent the platform restrictions, or assume a standalone lyrics companion qualifies as a media player. Separate domain logic from presentation and retain platform-neutral branding so future approved surfaces can reuse suitable components. Reference: [Android for Cars supported categories](https://developer.android.com/training/cars) and [car app quality guidelines](https://developer.android.com/docs/quality-guidelines/car-app-quality).

Any sharing/publishing of user-contributed edits or lyrics is a separate future decision; Phase 2 editing is local-first. No direct contribution to an external provider is assumed.

# Next stage

Phase 1 is approved. Proceed to the technical plan and task breakdown for this scope. Any later requirement change starts with updating this specification and its corresponding acceptance scenarios; the future roadmap remains a proposed backlog.
