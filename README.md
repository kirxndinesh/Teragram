# Teragram

**Your files, backed up to Telegram, and every video ready to play.**

Teragram is a cloud drive that keeps your files in your own Telegram account. You get real folders, instant search, previews, and transfers that survive anything. Videos start playing in seconds and seek anywhere without waiting for a download. It's built for **macOS, Windows and Android**.

> **Status: planning.** No code yet. The documents below describe what we're building. Teragram v2 is a ground-up rebuild of [Teragram v1](https://github.com/kirxndinesh/Teragram), with ideas from [TMPlayer](https://github.com/dracu-lah/TMPlayer)'s streaming approach (clean room, no shared code).

## What it does (planned for v1.0)
- **Drive:**
  - Nested folders, rename and move instantly, Trash, stars and tags.
  - Changes sync across all your devices.
- **Transfers:**
  - Upload files and folders of any size; files bigger than Telegram's limit are split automatically.
  - Pause, resume, retry; survives restarts.
  - Originals are kept byte-for-byte.
- **Media:**
  - Every video across your Drive, browsed like a streaming service.
  - Plays while it downloads; Continue watching; episodes grouped.
- **Photos and previews:** timeline, lightbox, PDF/text/audio previews.
- **Search:** instant, on-device.
- **Vault:** optional encrypted folders; even Telegram can't read them.
- **Import:** bring in Saved Messages and Teragram v1 channels without re-uploading.
- **No servers:** Teragram talks only to Telegram. No analytics, no ads.

## Platforms
macOS 13+ (Apple Silicon) · Windows 10/11 (x64) · Android 8.0+

A browser **test client** in `webapp/` (TypeScript + mtcute) covers sign-in and video streaming for quick testing on any device. It isn't a product platform (D-018).

## Built with
Kotlin Multiplatform · Compose Multiplatform · TDLib · Media3 ExoPlayer (Android) · libmpv (desktop) · SQLDelight · libsodium

## Documents
| | |
| --- | --- |
| [PRD.md](PRD.md) | Product requirements: who it's for, every feature with an ID and priority |
| [PLAN.md](PLAN.md) | Roadmap: phases, tasks, exit criteria, gates, risks |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Technical design: modules, storage model, manifest, transfers, streaming, Vault |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Decision log with status and reasons |
| [DESIGN.md](DESIGN.md) | Design brief now; the full design system once created |
| [PRODUCT.md](PRODUCT.md) | Short product summary read by the design tools |
| [docs/TESTING.md](docs/TESTING.md) | Test strategy, seek matrix, transfer matrix |
| [RULES.md](RULES.md) | Project rules: clean room, data safety, secrets, phase gates |
| [SECURITY.md](SECURITY.md) | Threat model, sensitive areas, audit findings |
| [PRIVACY.md](PRIVACY.md) | What data goes where |
| [CLAUDE.md](CLAUDE.md) | Working notes for AI coding agents |
| [CHANGELOG.md](CHANGELOG.md) | Changes by version |

## Building
Instructions arrive with Phase 0. You will need JDK 21, the Android SDK, and Telegram API credentials from [my.telegram.org](https://my.telegram.org) in `local.properties`. That file is never committed.

## Disclaimer
Teragram is independent and is not an official Telegram product. Storage is subject to Telegram's terms and limits. Keep a second backup of anything you can't afford to lose.

---
Made by Kiran Dinesh ([@kirxndinesh](https://github.com/kirxndinesh)). Licence to be decided (see D-015).
