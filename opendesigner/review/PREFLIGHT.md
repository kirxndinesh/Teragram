# Release preflight: Teragram 1.0.0-beta.1

Date: 2026-12-01. Scope: app icons, installer metadata, the DMG, PRIVACY.md and THIRD_PARTY_NOTICES.md.
- The scripted helper (`preflight.py`) checks web pages and video, so it doesn't apply here. These checks were done by hand, against the checklist's truth, system and small-size items.
- There's no store listing or website yet.

## Fixed in this pass
| # | Severity | Finding | Fix |
|---|---|---|---|
| P-1 | S1 | **No app icon anywhere.** The Dock, taskbar, installers and Android launcher showed generic icons. | One icon built from the system: the rail's mark (a cloud on the near-black accent) on the app's wash.<br>• Desktop: `app-desktop/icons/teragram.svg`, rendered by `./gradlew :app-desktop:icons` to `.icns`, `.ico` and `.png`, plus the window icon.<br>• Android: an adaptive icon (wash background, mark foreground within the 66 dp safe zone, themed monochrome layer). |
| P-2 | S1 | **The version contradicted itself:** installer 1.0.0, About screen 0.1.0, Android "0.1.0-spike". | One source: `teragram.version=1.0.0-beta.1` in gradle.properties. Installers take the numeric part; the apps show the full text and compare with it. |
| P-3 | S2 | **At 16 px the cloud turned to mush.** | A small-size variant (`teragram-small.svg`, bigger mark, heavier stroke) for 16 and 32 px. 32 px now reads cleanly; 16 px is a dark disc with a light mark, the most that size allows. |
| P-4 | S1 | **PRIVACY.md was a pre-launch draft** that mentioned a feature that doesn't exist (TMDB posters) and didn't mention the update check, logs, backup, offline copies or v1 decryption. | Rewritten to match the app as built. |
| P-5 | S2 | **THIRD_PARTY_NOTICES.md missed transitive libraries:** Skiko/Skia, JetBrains Runtime API, Guava, JSpecify, more AndroidX. | Added, checked against both apps' resolved runtime classpaths. |

## Blocks a public release (needs the owner)
1. **Signing.**
   - macOS: Developer ID and notarisation; the DMG is unsigned, so Gatekeeper will refuse it on other Macs.
   - Windows: an Authenticode certificate.
   - Android: a release keystore, kept private and never committed.
2. **A licence for Teragram itself** (D-015). There's no LICENSE file yet.
3. **The release source for update checks.** Set `TG_UPDATE_REPO=owner/repo` in local.properties or CI. Until then, builds say "This build doesn't check for updates".
4. **The live test matrices** (TESTING.md) on all three platforms, recorded.

## Not checked
- The Android icon on a real launcher with each mask shape (circle, squircle, teardrop). The geometry is inside the safe zone, but it hasn't been seen on hardware.
- The Windows installer: MSI builds only on Windows.
- Store screenshots and a listing: none exist yet.
