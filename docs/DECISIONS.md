# Decision log

Each decision has a number, a status and its reasons.

**Statuses:**
- **Accepted**: agreed; build on it.
- **Proposed**: recommended and assumed by the docs, but waiting for the owner's yes.
- **Superseded**: replaced by a later decision.

**Changing one:** to change a decision, add a new entry that supersedes it. Don't edit history.

---

## D-001 · Rebuild from scratch, not a fork
**Status:** Accepted (owner request, 2026-12-01)
- Teragram v1 (Tauri + Rust + grammers) and TMPlayer (Kotlin + TDLib) are references for ideas only.
- A new codebase lets us choose a stack that serves Android as well as desktop, and fix v1's storage model.

## D-002 · Clean-room: no code from TMPlayer or v1
**Status:** Accepted
- TMPlayer is GPL-3.0; copying its code would force Teragram under the GPL.
- v1 derives from `caamer20/Telegram-Drive`, which has no licence grant. v1's own README says the adaptation "does not establish redistribution rights".
- We reimplement techniques from public docs (TDLib API, Media3, mpv) and from written lessons.
- See [RULES.md](../RULES.md#1-clean-room).

## D-003 · Kotlin Multiplatform + Compose Multiplatform + TDLib
**Status:** Proposed (recommended)
- **Why this stack:**
  - One codebase for logic and UI across Android, macOS and Windows.
  - TDLib brings parallel part transfers, resume across restarts, FLOOD_WAIT handling, Premium limits and the offset downloads that streaming needs.
  - TMPlayer shows that this exact stack streams well.
- **Rejected:**
  - Tauri + grammers: Android stayed second-class, a WebView can't play MKV/HEVC, and we'd rebuild transfer logic that TDLib already has.
  - Flutter + TDLib FFI + media_kit: viable, but the streaming layer would be new work with no reference.
- **Costs:**
  - Desktop installers are about 130–155 MB because they bundle a JRE.
  - Compose Desktop needs extra polish to feel native.

## D-004 · Virtual folders over a remote manifest (not channel-per-folder)
**Status:** Proposed (recommended)
- **Layout:** one Storage channel holds the bytes; one Index channel holds an op-log plus snapshots.
- **What it fixes from v1:**
  - Nested folders.
  - Instant rename and move with stable file identity.
  - Layout restored on a new device.
  - No channel sprawl.
- **Alternative:** v1's channel-per-folder. It's simpler, but folders stay flat, and moves forward and delete messages, so file identity changes.

## D-005 · Manifest merge orders by Index-channel message ID
**Status:** Proposed
- The server assigns a total order to messages in a channel.
- Last-writer-wins per field by message ID needs no device clocks.
- Conflicts never drop data: they go to the Trash or to `/Recovered`.

## D-006 · Always upload originals as documents
**Status:** Accepted
- `inputMessagePhoto` makes Telegram re-encode the image, so the backup copy would be lost.
- Documents keep the bytes exact.
- Thumbnails and media facts are generated on the device.

## D-007 · Encryption is opt-in per folder ("Vault")
**Status:** Proposed (recommended)
- Unencrypted files keep Telegram-side thumbnails and stay usable in the Telegram apps.
- Vault folders hide content, names and structure.
- The format is chunked AEAD, so encrypted videos still stream.
- **Alternative:** encrypt everything by default, which costs Telegram previews and interop.

## D-008 · Import links existing files in place
**Status:** Proposed (recommended)
- Saved Messages and v1 `[TD]` channels are imported as linked files: manifest entries that point at the original message.
- Nothing is re-uploaded or modified. A "consolidate" option comes later.

## D-009 · New app identity `com.teragram.drive`
**Status:** Proposed (recommended)
- v1 ships as `com.teragram.app`.
- A new identity lets both run side by side; Import is the migration path.
- **Alternative:** upgrade in place over v1.

## D-010 · Platforms for v1.0: macOS (Apple Silicon), Windows x64, Android 8+
**Status:** Proposed
- Linux is nearly free with Compose Desktop and is a likely early addition.
- Android TV, iOS and web: later or never.

## D-011 · No backend
**Status:** Accepted
- The app talks only to Telegram.
- Optional online posters (TMDB, P2) are called directly from the client, opt-in.

## D-012 · Testing: pure-logic unit tests + device journeys
**Status:** Proposed
- Pure `commonMain` logic gets fast unit tests: window maths, merge, part mapping, records, parsers.
- Streaming and transfers are proven on real devices with the seek matrix and the transfer matrix.
- This deliberately differs from v1's E2E-only policy, because the riskiest code here is arithmetic.

## D-013 · Pricing and v1 supporters
**Status:** Open
- v1 promises its $5 lifetime supporters that they will never pay again.
- **Recommendation:** Teragram launches free with no ads. Decide on supporters before any paid feature exists.

## D-014 · Repository visibility and Android source
**Status:** Open
- v1's rule kept Android source out of GitHub.
- In a KMP repo, the Android app sits beside shared code.
- **Recommendation:** a private repo until v1.0, then decide what to open.

## D-016 · Players read Telegram files through a loopback HTTP server (Phase 0)
**Status:** Accepted for Phase 0; revisit in Phase 2
- `TdFileStream` (TDLib partial download) feeds `LoopbackServer` (127.0.0.1, random port, per-run token, Range support).
- mpv and ExoPlayer both play its URL, so both platforms share one tested code path. The same server will serve "Open in another app".
- Phase 2 may add a direct Media3 `DataSource` on Android if measurements show the HTTP hop costs startup or seek time.

## D-017 · A plain spike UI is allowed in Phase 0 only
**Status:** Accepted
- `ui/spike/SpikeApp.kt` uses Material 3 defaults to prove sign-in and streaming before the design system exists. It is exempt from RULES.md §4's tokens rule.
- It is deleted, not restyled, when the real screens are built from `/opendesigner`'s tokens.

## D-018 · A separate web test client (TypeScript + mtcute)
**Status:** Accepted (owner request, 2026-12-01)
- **What:** `webapp/` is a browser client for testing: Telegram sign-in (QR, phone, code, 2FA), Saved Messages videos, and streaming. It uses Vite + TypeScript and **mtcute** (MIT), because TDLib's Kotlin binding can't run in a browser.
- **How it streams:** a Service Worker (`public/sw.js`) answers the `<video>` element's Range requests by pulling chunks from the page's mtcute session. That mirrors `LoopbackServer`.
- **Costs:**
  - The logic is duplicated outside the Kotlin code. Keep it a thin test client, not a fourth product.
  - Browsers play MP4/WebM (H.264, VP9, AV1) but often not MKV/HEVC.
  - The session sits in the browser's IndexedDB.
- **Rejected:** a Compose web (Wasm) build of the shared UI. It could only show demo data.

## D-015 · Licence for Teragram itself
**Status:** Open
- No LICENSE file until the owner decides.
- Options: proprietary/all-rights-reserved, MIT/Apache-2.0, or GPL-3.0.
- GPL would also allow learning more directly from TMPlayer, but D-002 still applies until this changes.
