# Teragram: Plan

Status: draft v0.2 · 2026-12-01 · current phase: **whole app built (delegated build, 2026-12-01); live Telegram verification and owner review next**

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
- [x] **Design system:** OpenDesigner tokens (delegated, D-020) exported to Compose and used by every screen; unslop and break-ui review on rendered screenshots (demo data with worst cases) done; fixes applied
- [x] **New look after the owner's reference (D-022):** tokens updated (near-black accent, pill controls, 28 dp panels, backdrop wash, soft shadows); rail, search and sync pills, floating panels, Drive detail panel. Checked on headless renders (desktop 1280 and 960, phone, light and dark, worst-case names)
- [x] Home (D-031/D-032) reviewed as skills, 2026-12-14: `unslop` (light slop, 2 alignment fixes), `break-ui` (worst, empty and one-item data; 6 breaks fixed, D-033), `opendesigner-review` on renders (1 contrast failure, measured from pixels and fixed). 187 unit tests pass; APK builds. Report: `opendesigner/review/REPORT-home.md`
- [ ] Re-run `unslop`, `break-ui` and `opendesigner-review` as skills on the other screens; check the new look in the live app, on an Android device and on Windows
- [ ] Phase gate (security-audit on the Phase 0 code; spike UI exempt from unslop per D-017)
- **Exit:** sign in on all three; seek matrix S1–S4 pass on one desktop and one phone; all spike answers recorded.

## Phase 1: Storage core
- [x] **Security TG-P0-01:** TDLib session encrypted at rest; key in Keychain / DPAPI / Android Keystore; owner-only data folder. Verified on macOS (encrypted files, Keychain item, `drwx------`); Windows and Android not yet run
- [x] Manifest core (pure, tested): op types, replay by message ID, trash/restore/purge, cycle and orphan rules, `Recovered` folder, wire format (`#tgo1`), caption tag (`#tgr1`), node ids. 25 tests
- [x] Manifest sync engine `DriveSync` (pure): optimistic local ops, confirmation by server message ID, late-arrival replay, offline outbox and retry, resume from a snapshot. 6 offline tests with two simulated devices (T7/T8 logic)
- [x] Telegram side, written and compiling: find-or-create Storage + Index channels (only channels you created with the exact marker), Index channel send / history / live updates (`TdIndexChannel`)
- [x] Spike Drive screen (desktop + Android): Set up Drive, create / rename / trash / restore / purge folders, pending-sync indicator
- [ ] **Live test (owner):** sign in to the desktop app with the test account, open Drive, press Set up Drive, make folders, restart the app, and check they come back from Telegram
- [x] Outbox and Drive cache persisted on disk (JSON, D-019); unsent changes retry every 30 s; snapshots written every 500 ops and pinned; fresh devices load the pinned snapshot
- [x] First-run setup screen (ONB-1): explains the two channels, creates them only on "Set up my Drive". Fixed 2026-12-01: setup was cancelled when the screen closed ("rememberCoroutineScope left the composition"), now runs in the account's scope
- [x] Upload pipeline: SHA-256, split above the account limit, caption tags, thumbnails, send-once tracking, adopt parts already sent after a restart, durable queue (TRF-1…6). SHA-256 round-trip tests offline; **not yet run against Telegram**
- [x] Download pipeline: parts → assembled → size and SHA-256 verified → Downloads folder / MediaStore (TRF-7). **Not yet run against Telegram**
- [x] Transfers screen; Android foreground service with progress notification (TRF-3, TRF-8)
- [x] Drive screens: breadcrumbs, nested folders, list/grid, multi-select, rename, move, star, details, trash with undo, drag & drop onto the desktop window (DRV-1…8)
- [x] Search: instant, accent-insensitive, type filters (SRC-1…3)
- [x] Sign out wipes the session, cache and local index (AUTH-5)
- [x] **Live (2026-12-01, owner's account):** sign-in, Drive setup (channels found and reused), folder created and confirmed by the Index channel, two uploads (photo + video) each stored as exactly one message, nothing left unsent
- [ ] Rest of the live transfer matrix (T2–T12): split files, restart mid-upload, offline, second device
- **Exit:** a 5 GB file uploaded on Mac appears live on Windows and Android and downloads with a matching SHA-256; transfer matrix T1–T9 pass.

## Phase 2: Streaming and Media
- [x] `ByteSource` chain: `TdFileStream` + `PartedSource` (split files stream as one), tested offline
- [x] Desktop player (mpv): resume, save position, ±10 s, speed, audio/subtitle tracks, full screen, next episode, keyboard. Android player (ExoPlayer): resume, save position, next episode, PiP
- [x] Continue watching synced via manifest `pos` ops (MED-5)
- [x] Media view: hero, Continue watching, Recently added, Shows (seasons/episodes), Films (MED-6, MED-7)
- [x] **Live (2026-12-01, macOS):** a 50 MB MP4 from the Drive plays in the desktop player; the playback position is saved and confirmed by the Index channel. Fixed: the position save on close was cancelled with the window (now runs in the app scope)
- [x] Downloaded-range timebar (desktop player; computed across split parts, tested offline)
- [ ] Full live seek matrix S1–S10 (large MKV, a file not on this Mac, split files)
- **Exit:** seek matrix S1–S8 and S10 pass on all three platforms.

## Phase 3: Photos, previews and cache
- [x] Photos timeline by month + lightbox with arrow keys and download (PHO-1, PHO-2)
- [x] Other files download and open in the system app (PRV-3); text/code preview in the app and audio in the player (PRV-2, MED-12); PDF preview (PDFBox on desktop, PdfRenderer on Android; bounded bitmaps)
- [x] Cache limit with hourly trim and Clear cache now (OFF-1); offline pins kept outside the cache (OFF-2, D-025)
- [x] Home: totals, quick actions, in-progress transfers, Continue watching, recent files (DRV-10)
- **Exit:** 10k-photo library scrolls smoothly; cache stays under budget across a day of use; T11 passes.

## Phase 4: Import and Vault
- [x] Import Saved Messages and Teragram v1 `[TD]` channels as linked files, no re-upload; encrypted v1 files counted and left out (IMP-1, IMP-2). Imports are batched: many files per Index message. Picked chats still to do
- [x] `docs/VAULT_FORMAT.md` written and self-reviewed before any crypto code (external review still open)
- [x] Vault: create, unlock/lock, auto-lock, recovery key, passphrase change, sealed manifest entries confined to the Vault (VLT-1…5, D-023). Encrypted thumbnails not in version 1. Crypto tested offline (Argon2id and HKDF reference vectors, tamper/truncation/swap, end-to-end flow); **not yet run against Telegram**
- [x] `DecryptingSource`: Vault streaming with random access (VLT-4), tested offline
- [x] v1 TDENC2 reader for migration (IMP-4, D-028): clean room from v1's format document; Settings › Import › Encrypted v1 files decrypts and re-uploads, originals untouched. Self-consistency tested; **compatibility with real v1 files not yet verified** (needs v1's published vectors, TESTING.md)
- [x] Channel folders and the Movies library (D-040): written, unit-tested (`ChannelFolderTest`), rendered; **not yet run against Telegram**
- [ ] **Live (owner):** setup makes Movies [TG]; a new top-level folder makes "Name [TG]"; Link a channel brings its files in; a film forwarded into Movies [TG] (from Telegram, and one forwarded from Teragram Storage) shows in Media; delete a linked folder and link the channel again: its files come back; Delete forever on a linked channel's file leaves the post; Settings › Import folders brings in the ticked channels; Delete folder asks once, forwards a "[TG]" channel's posts to Teragram Recycle Bin and then deletes it; TMDB posters with a key; Photos masonry, rotate, hidden folders; drop files from Finder; drag items onto folders; a film plays inside the window and the log shows its start time; the Mac title bar is gone and the window still drags; Settings pages; the Continue watching card and the Photos crop on real films and photos
- **Exit:** seek matrix S9 passes; an encrypted round trip plus restore on a fresh device with the recovery key; T10 passes.

## Phase 5: Sync and polish
- [x] Desktop folder backup (one-way) with mass-delete guard (SYN-1, SYN-3, D-025): diff and guard tested; **not yet run live**
- [x] Desktop menu bar and shortcuts: ⌘K search, ⌘U upload, ⇧⌘N new folder, ⌘1–5 sections, ⌘, settings (APP-4); desktop video thumbnails via the user's FFmpeg
- [x] Tray icon and system notifications (desktop; batched). Android keeps its progress notification
- [ ] Accessibility pass on all screens (APP-5): labels, roles and headings done; 200% text checked on renders; **screen readers (VoiceOver, TalkBack, Narrator) not run**
- [x] Strings externalised (APP-6, D-026): every UI string in `ui/src/commonMain/composeResources/values/strings_*.xml`, plurals included; core messages carry keys (`UserText`). English only so far; renders unchanged apart from curly apostrophes
- [x] Full `impeccable` audit across the app: 15/20 Good; Android Back, edge-to-edge, tablet rail and list cost fixed (opendesigner/review/IMPECCABLE-AUDIT.md)
- [x] The Drive in Finder as a network drive with an upload cache (D-050): 26 tests over loopback with a fake Drive (SHA-256 round trips, one at a time, delete only after confirmation, safe saves, restart, password required, cut-off uploads, lost records recovered, sign-out rescue); mounted live on macOS at ~/Teragram through NetFS, browsed read-only, requests without the password refused, the one-time tip recorded; the owner copied 4 files in through Finder and each uploaded one at a time with its cache copy removed (log; not compared by hash); quit ejects in 4 s and the sidebar shortcut survives a relaunch; Finder previews of a folder of videos: 75 reads, slowest 84 ms, listing not held up (those files were already partly on this Mac; previews of files not yet downloaded are covered by a unit test, not seen live). Owner's copy failed with -8062: most likely failed reads that the server dropped without an answer, which made macOS retry in a tight loop (fixed, test; see D-050). After the fixes, a 17-folder, 19-file tree copied in through Finder's own copy engine with no refused request, every file identical by SHA-256 read back from the cache and again from Telegram after upload; the test files then went to Teragram's Trash. A similar copy also worked before the fixes, so this shows no regression, not that the owner's case is fixed. The new log then caught the owner's next failure: a hidden folder inside a copied folder refused with 403 ("you don't have permission"); fixed (test) and checked live with a Finder copy of a folder holding a hidden folder, SHA-256 identical, test copy removed. Every start took about 90 s from launch to mounted: macOS asked for the free space mid-mount and waited out a kernel timeout. The drive no longer reports free space; launch to mounted is now 0.3 s (live, clean start), and Finder still copies with "Zero KB available" shown. Once, right after a series of test restarts, a start failed to mount (NetFS 22) after 16 s spent clearing an old mount; not seen on a clean quit and start. 60 cold video reads at once still stall the drive for minutes (macOS client limit; open). Focused security review done, findings fixed (SECURITY.md TG-P5-01…07). **Not run live:** copying into the drive (would upload to the account), Windows, Android
- **Exit:** a 10 GB folder backup completes unattended across a sleep/wake; platform checks in docs/TESTING.md §4 pass.

## Phase 6: Release
- [x] macOS DMG builds (`Teragram-1.0.0.dmg`, ~250 MB, unsigned); app identity `com.teragram.drive`
- [ ] Coexistence with v1 verified
- [ ] Signing: Apple Developer ID + notarisation; Windows code signing; Android release keystore (kept private)
- [x] Update check (desktop and Android, D-027): GitHub latest release, once a day, opt-out, opens the release page; never installs. Needs `TG_UPDATE_REPO` set for releases
- [x] Local logs, log export, crashes logged locally (APP-3, D-024). Remote crash reporting deliberately not built
- [x] PRIVACY.md finalised; THIRD_PARTY_NOTICES.md complete (checked against both runtime classpaths)
- [ ] LICENSE decided (D-015): owner
- [x] `opendesigner-preflight` on the release assets: app icon made (desktop .icns/.ico, Android adaptive + themed), one version source (1.0.0-beta.1), small-size icon variant (opendesigner/review/PREFLIGHT.md). Store listing doesn't exist yet
- [ ] Release candidate: every matrix on every platform, recorded
- **Exit:** owner approves the release; publish only on an explicit yes.

## Later (not scheduled)
Two-way sync (SYN-2) · multi-account (AUTH-6) · audio playback (MED-12) · low-storage streaming (OFF-3) · dedup (DRV-11) · consolidate imports (IMP-3) · Linux · Android TV · casting · iOS · sharing links.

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
