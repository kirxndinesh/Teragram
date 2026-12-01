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
- 69 unit tests in total, including the offline seek matrix and the manifest rules.

### Security
- TG-P0-01 fixed: the TDLib session is encrypted at rest, with its key in Keychain, DPAPI or Android Keystore, and the app data folder is owner-only. Verified on macOS.
- TG-P0-02 fixed: the loopback server has bounded connections, a 5 s request-head deadline and disconnect detection. Also: sanitised MIME types and a constant-time token check.
- TG-P0-03 accepted for testing: the web client's session lives in browser storage.
