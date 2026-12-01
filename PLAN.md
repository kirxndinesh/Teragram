# Teragram: Plan

Status: draft v0.2 · 2026-12-01 · current phase: **Phase 0 (in progress: foundations built, live Telegram tests waiting on credentials)**

The *what* is in [PRD.md](PRD.md), the *how* in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), and the *why* in [docs/DECISIONS.md](docs/DECISIONS.md).
This file is the roadmap: phases, tasks, exit criteria and gates. Tick boxes only when the work is done **and verified** (RULES.md §8).

---

## Where the ideas come from

| From | Idea we keep | What we leave behind |
| --- | --- | --- |
| **Teragram v1** (Tauri + Rust + grammers) | Telegram as storage, folders, durable transfer queue, local index + fast search, chunked client-side encryption, folder sync, Photos, importing channels and Saved Messages | Channel-per-folder, captions as the only metadata, 2 GB cap, single-stream transfers, non-resumable downloads, duplicate-on-retry, weak Android |
| **TMPlayer** (Kotlin + TDLib) | Play while downloading by moving TDLib's download to the seek point; native players (Media3, libmpv); a media library instead of messages; Continue watching; episode detection; bounded cache | TV/D-pad UI, casting, decoder remedy ladder (later, maybe); **all its code** (GPL-3.0, D-002) |

## Every phase ends with the gate (RULES.md §5)
- [ ] Exit criteria pass on macOS, Windows and Android (or the gaps are written down)
- [ ] Unit + integration tests green; the relevant matrix in docs/TESTING.md run and recorded
- [ ] `security-audit` run over the phase's changes; confirmed findings fixed; the rest in SECURITY.md
- [ ] If UI changed: `unslop` → `break-ui` → `opendesigner-review`; findings fixed
- [ ] PLAN.md, DECISIONS.md and CHANGELOG.md updated

---

## Phase 0: Spike and foundations
Goal: prove the risky assumptions before building on them.

**Owner inputs needed:** Teragram's API ID/hash from my.telegram.org (into `local.properties`, never chat), and a Telegram **test account**.

- [x] Gradle KMP skeleton: `core`, `ui`, `app-android`, `app-desktop`; version catalog; `.gitignore` in place (2026-12-01)
- [x] Toolchain on the Mac: OpenJDK 21, Gradle 9.8.1 wrapper, Android SDK 37 (2026-12-01)
- [x] Unit tests: download window, HTTP ranges, formatters, loopback server, plus the **offline seek matrix** (`TdFileStream` + server against a fake TDLib with one download per file: far seek, seek back from disk, rapid abandoned seeks, close unblocks reads, end of file). 44 passing, `./gradlew :core:jvmTest`
- [x] Desktop app compiles and launches; Android debug APK builds (55 MB universal)
- [x] Native smoke test on macOS arm64: TDLib answers; mpv plays local and loopback-HTTP streams, seeks, moov-at-end MP4 (`./gradlew :app-desktop:smoke -Pmedia=…`)
- [ ] `TelegramSession` over `tdl-coroutines` (auth states, QR, phone, code, 2FA, Saved Messages video list, partial downloads): **written and compiles, not yet run against Telegram**
- [ ] Streaming spike `TdFileStream` → `LoopbackServer` → mpv / ExoPlayer with `[seek-matrix]` timing logs (D-016): **verified offline against the fake, not yet against Telegram**
- [x] `THIRD_PARTY_NOTICES.md` started
- [x] Focused `security-audit` of the Phase 0 code (loopback server, session, build credentials, Android manifest): TG-P0-02 fixed, TG-P0-01 scheduled for Phase 1 (SECURITY.md)
- [x] Web test client `webapp/` (D-018): mtcute sign-in, Saved Messages videos, Service Worker streaming. Type-checks and builds; the Service Worker's range/seek streaming was verified in Chromium against a local MP4. **Not yet run against Telegram**
- [x] **Owner:** added `TG_API_ID` / `TG_API_HASH` to `local.properties` (2026-12-01). Telegram accepted them: the web client received a live QR login token; sign in with a test account on the desktop app
- [ ] Sign-in verified live: QR (desktop), phone + code + 2FA (Android)
- [ ] Seek matrix S1–S4 against real Telegram on desktop; recorded in docs/TESTING.md
- [ ] Android run on a device or emulator; seek matrix S1–S4 on a phone
- [ ] Windows: smoke test + sign-in on a Windows PC (or CI runner)
- [ ] CI: `.github/workflows/ci.yml` written (Android APK + tests on Linux; tests, native smoke test and DMG/MSI on macOS and Windows; web build). **Runs once the repo is on GitHub**
- [ ] Spike items that need a test account (moved to the start of Phase 1): upload resume and send queue after restart, `inputMessageVideo` byte-identity, size-limit option
- [ ] Spike items moved to their phase: Android `content://` uploads and desktop thumbnails (Phase 1); libsodium/Argon2 (Phase 4); snapshot compression (Phase 1)
- [ ] **Design system:** run `/opendesigner` (taste poll, direction, tokens), then `opendesigner-export` to Compose tokens
- [ ] Phase gate (security-audit on the Phase 0 code; spike UI exempt from unslop per D-017)
- **Exit:** sign in on all three; seek matrix S1–S4 pass on one desktop and one phone; all spike answers recorded.

## Phase 1: Storage core
- [x] **Security TG-P0-01:** TDLib session encrypted at rest; key in Keychain / DPAPI / Android Keystore; owner-only data folder. Verified on macOS (encrypted files, Keychain item, `drwx------`); Windows and Android not yet run
- [x] Manifest core (pure, tested): op types, replay by message ID, trash/restore/purge, cycle and orphan rules, `Recovered` folder, wire format (`#tgo1`), caption tag (`#tgr1`), node ids. 25 tests
- [ ] Manifest sync over Telegram: Index channel read/write, outbox, snapshots, live updates
- [ ] First-run: create/discover Storage + Index channels (ONB-1)
- [ ] Manifest: op format, outbox, replay, merge by message ID, snapshots; local SQLDelight mirror + FTS (DRV-9, SRC-1)
- [ ] Upload pipeline: fingerprint, SHA-256, split planner, thumbnails, send-once tracking (TRF-1…6)
- [ ] Download pipeline + verification (TRF-7)
- [ ] Transfer queue UI; Android foreground service (TRF-3, TRF-8)
- [ ] Drive screens: browse, nested folders, rename/move/trash/restore, multi-select, drag & drop (DRV-1…5, DRV-8)
- [ ] Search (SRC-1)
- [ ] Sign out wipes everything (AUTH-5)
- **Exit:** a 5 GB file uploaded on Mac appears live on Windows and Android and downloads with a matching SHA-256; transfer matrix T1–T9 pass.

## Phase 2: Streaming and Media
- [ ] `ByteSource` chain: `TdWindowSource` + `PartedSource`; pure window maths with tests
- [ ] Android Media3 adapter; desktop mpv adapter; loopback server (MED-10)
- [ ] Player UI: tracks, subtitles, speed, PiP/mini window, downloaded-range timebar (MED-4, MED-8)
- [ ] Continue watching synced via manifest (MED-5)
- [ ] Media view: rows, posters from thumbnails, episode grouping, next episode (MED-6, MED-7)
- **Exit:** seek matrix S1–S8 and S10 pass on all three platforms.

## Phase 3: Photos, previews and cache
- [ ] Photos timeline + lightbox (PHO-1, PHO-2)
- [ ] Previews: image (HEIC where possible), PDF, text/code, audio (PRV-2)
- [ ] Cache budget + eviction; offline pins (OFF-1, OFF-2)
- [ ] Home screen and storage overview (DRV-10)
- **Exit:** 10k-photo library scrolls smoothly; cache stays under budget across a day of use; T11 passes.

## Phase 4: Import and Vault
- [ ] Import: Saved Messages, v1 `[TD]` channels, picked chats, as linked files (IMP-1, IMP-2)
- [ ] `docs/VAULT_FORMAT.md` written and self-reviewed before any crypto code
- [ ] Vault: create, unlock/lock, recovery key, encrypted manifest entries, encrypted thumbnails (VLT-1…5)
- [ ] `DecryptingSource`: Vault streaming (VLT-4)
- [ ] v1 TDENC2 reader for migration (IMP-4, P2: may slip)
- **Exit:** seek matrix S9 passes; an encrypted round trip plus restore on a fresh device with the recovery key; T10 passes.

## Phase 5: Sync and polish
- [ ] Desktop folder backup (one-way) with mass-delete guard (SYN-1, SYN-3)
- [ ] Tray/menu-bar, notifications, keyboard shortcuts, macOS menus (APP-4)
- [ ] Accessibility pass on all screens (APP-5)
- [ ] Strings externalised (APP-6)
- [ ] Full `impeccable` audit across the app
- **Exit:** a 10 GB folder backup completes unattended across a sleep/wake; platform checks in docs/TESTING.md §4 pass.

## Phase 6: Release
- [ ] App identity `com.teragram.drive`; coexistence with v1 verified
- [ ] Signing: Apple Developer ID + notarisation; Windows code signing; Android release keystore (kept private)
- [ ] Updater (desktop) and update notice (Android)
- [ ] Opt-in crash reporting; log export (APP-3)
- [ ] PRIVACY.md finalised; THIRD_PARTY_NOTICES.md complete; LICENSE decided (D-015)
- [ ] `opendesigner-preflight` on the store/release assets
- [ ] Release candidate: every matrix on every platform, recorded
- **Exit:** owner approves the release; publish only on an explicit yes.

## Later (not scheduled)
Two-way sync (SYN-2) · multi-account (AUTH-6) · TMDB posters (MED-11) · audio playback (MED-12) · low-storage streaming (OFF-3) · dedup (DRV-11) · consolidate imports (IMP-3) · Linux · Android TV · casting · iOS · sharing links.

---

## Risks
| Risk | Mitigation |
| --- | --- |
| Telegram rate-limits or flags heavy accounts | RateGovernor, daily caps, no bots, honest messaging; recommend a second backup for critical data |
| `tdl-coroutines` bugs (receiver crash) | Pin + patch; thin `TelegramClient` interface so the binding can be swapped |
| Manifest conflicts or corruption | Merge by server message ID, snapshots, caption anchors, Trash over deletion; T7–T10 |
| Large desktop installers / less native feel | Accept for v1.0; invest in design polish and platform conventions |
| Codec gaps on cheap phones | FFmpeg audio fallback; "Open in another app"; decoder fallback later |
| Vault crypto mistakes | libsodium primitives, written spec, external review before stable |
| Licence contamination | Clean-room rule (RULES.md §1) |
| Scope creep | PRD priorities; P2 items wait in "Later" |

## Open decisions (see docs/DECISIONS.md)
D-003 stack · D-004 folder model · D-007 encryption default · D-008 import · D-009 app identity · D-010 platforms · D-013 pricing / v1 supporters · D-014 repo visibility · D-015 licence. The docs assume the recommended answers until the owner decides.
