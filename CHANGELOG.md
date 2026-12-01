# Changelog

All notable changes to Teragram are recorded here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added
- Phase 0 foundations:
  - Kotlin Multiplatform project (`core`, `ui`, `app-android`, `app-desktop`).
  - TDLib session with QR, phone, code and 2FA sign-in (not yet run against Telegram).
  - Streaming from partially downloaded Telegram files through a loopback HTTP server into mpv (desktop) and ExoPlayer (Android); verified offline against a fake TDLib.
  - Plain spike UI listing Saved Messages videos.
  - Web test client (`webapp/`, TypeScript + mtcute): Telegram sign-in, Saved Messages videos, Service Worker streaming with seeking.
  - 44 unit tests, including the offline seek matrix, and a native smoke test (TDLib + mpv on macOS arm64).

### Security
- Loopback server: bounded connections, 5 s request-head deadline, disconnect detection, sanitised MIME types, constant-time token check (TG-P0-02).
- Known open: TG-P0-01, the desktop session is unencrypted at rest until Phase 1. Use a test account.
- Project documents: README, PRD, PLAN, architecture, decision log, design brief, product summary, rules, testing strategy, security, privacy, agent notes.
