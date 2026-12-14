# Changelog

All notable changes to Teragram are recorded here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added
- **Project documents:** README, PRD, PLAN, architecture, decision log, design brief, product summary, rules, testing strategy, security, privacy, third-party notices, agent notes.
- **Phase 0 foundations:**
  - Kotlin Multiplatform project (`core`, `ui`, `app-android`, `app-desktop`).
  - TDLib session with QR, phone, code and 2FA sign-in (not yet run against Telegram).
  - Streaming from partially downloaded Telegram files through a loopback HTTP server into mpv (desktop) and ExoPlayer (Android); verified offline against a fake TDLib.
  - Plain spike UI listing Saved Messages videos.
  - Web test client (`webapp/`, TypeScript + mtcute): Telegram sign-in, Saved Messages videos, Service Worker streaming with seeking. Telegram accepted the API credentials and issued a live QR login token.
  - Native smoke test: TDLib + mpv on macOS arm64.
- **Phase 1 start:**
  - Manifest core: Drive op-log (create, rename, move, star, tags, trash, restore, purge), replayed by Index-channel message ID. Includes cycle and orphan protection, a `Recovered` folder, the wire format for ops and file captions, and node ids.
  - CI workflow for Android, macOS, Windows and the web client.
  - Manifest sync: `DriveSync` with optimistic changes, server-order replay and an offline outbox. Teragram Storage and Index channels are found or created on request, and ops are sent and read over TDLib.
  - Spike Drive screen to test folder sync live.
- **The app (delegated build):**
  - Design system from OpenDesigner, with a Compose theme.
  - Sign-in and first-run setup; Home, Drive, Media (theatre), Photos, Transfers, Trash, Search, Settings.
  - Uploads (split, hashed, resumable) and downloads (verified).
  - Desktop mpv player and Android ExoPlayer player with resume, tracks and next episode.
  - Saved Messages import, cache limit, Android background transfers.
  - Demo mode and a screenshot renderer.
- 108 unit tests in total, including SHA-256 round trips for split uploads.

- Import from Teragram v1 folders; batched manifest changes (many files per Index message).
- Text and code preview; audio plays in the player; desktop video thumbnails with FFmpeg; menu bar and keyboard shortcuts.
- **First live round trip:** sign-in, Drive setup, a folder and two uploads, confirmed in Telegram.

### Added (2026-12-01, continued)
- **Player:** a downloaded-range line under the seek bar (desktop).
- **PDF preview** in the app: PDFBox on desktop, the system renderer on Android.
- **Offline pins:** keep files or folders on this device; they survive cache trimming and work without a connection.
- **Vault** (VLT-1…5, draft format, `docs/VAULT_FORMAT.md`):
  - Encrypted folders whose names and contents Telegram can't see.
  - A passphrase plus a recovery key.
  - Lock, auto-lock and passphrase change.
  - Encrypted streaming with seeking.
- **Folder backup** (desktop) with a mass-delete guard.
- **Tray and notifications** (desktop):
  - Transfers keep running from the tray when the window closes.
  - Finished and failed transfers are announced in batches.
- **Local logs** with Export logs in Settings; crashes are logged locally.
- **New Home** after Pinterest's home feed (D-030): filter chips, folders as photo collages, and recent files in a masonry grid at their own shapes, with video length and resume progress on the tiles.
- **Home rebuilt** (D-031, replaces the masonry feed): tinted folders drawn with their newest pictures peeking out, photo and video cards, and a Files section with Recent, Starred and Offline tabs (a table on wide screens).
- **Home closer to its references** (D-032): bigger glossy folders with a frosted front, a folder tree on wide windows, the file table in a bordered box, ticket-style photo cards with an always-visible menu button, and big folder tiles on phones with a "New folder" tile. With large text, the header buttons move under the title instead of squeezing it.
- **Review fixes on Home** (D-033): long file names and paths are cut in the middle on desktop too, so extensions and the nearest folder stay visible. The folder tree and folder cards show the same counts, and the tree says when it stops at 500 folders. Video cards line up with their neighbours, button labels wrap at large text sizes, and the counts on folder tiles meet contrast in dark mode.
- **Floating footer on phones** (D-034): the tabs sit in a floating white pill above the bottom edge. The open tab shows its name in a dark pill.
- **Update check:** a daily check of the project's GitHub releases (can be turned off) with a link to the release page. It never installs anything.
- **Teragram v1 encrypted files:** decrypt them with the v1 passphrase and bring them into the Drive (Settings › Import). The originals stay untouched. Not yet verified against real v1 files.
- **App icon** for macOS, Windows and Android (adaptive and themed); one version number everywhere (1.0.0-beta.1).
- **Android:** system Back now steps back through search, folders and sections, and the app draws edge to edge. Tablets in portrait get the rail.
- **Localisation-ready (APP-6):** all UI text, including the desktop menus, tray, notifications and player, is in string resources with proper plurals. Core errors are translatable by key.
- **Accessibility:** headings for page and section titles; roles and labels on photo tiles, breadcrumbs and folder pickers.

### Changed
- Dark mode is charcoal and dark grey, keeping the light-mode blue and white text on it; Host Grotesk is the app's only typeface, bundled (SIL OFL 1.1); tabular figures; commas instead of middle dots in metadata; redrawn folder art on the storage card (D-036).
- **Style 5, "soft blue cloud"** (D-035): blue brand colour and pale wash; Home gets a storage card and a Continue watching card; folders become two-tone icons on cards across Home and Drive; wide windows get a labelled sidebar.
- **New look, after the owner's reference (D-022):**
  - A near-black accent and a soft backdrop wash; floating rounded panels with soft shadows.
  - An icon-only rail of round buttons, pill search and buttons, and a sync-status pill.
  - On wide windows, Drive has a detail panel for the open file or the folder's totals.
  - Sign-in and setup sit on floating panels too.

### Fixed
- Drive setup no longer fails with "rememberCoroutineScope left the composition" when the setup screen closes.
- Closing the desktop player now saves where you stopped (the save was cancelled with the window).

### Security
- TG-P0-01 fixed: the TDLib session is encrypted at rest, with its key in Keychain, DPAPI or Android Keystore, and the app data folder is owner-only. Verified on macOS.
- TG-P0-02 fixed: the loopback server has bounded connections, a 5 s request-head deadline and disconnect detection. Also: sanitised MIME types and a constant-time token check.
- TG-P0-03 accepted for testing: the web client's session lives in browser storage.
