# Testing

Teragram's worst failures would be silent data loss and video that stalls. Testing is aimed at those two.

## 1. Layers

| Layer | What | Where | When |
| --- | --- | --- | --- |
| **Unit (pure)** | Window maths, part mapping, record offsets, manifest merge and replay, episode parser, split planner, cache budget, auth state machine | `core/src/commonTest` | Every commit, CI |
| **Integration (fake Telegram)** | Transfer queue, manifest sync between two simulated devices, import, eviction, all against `FakeTelegramClient` (in-memory messages + files with injected latency, FLOOD_WAIT and disconnects) | `core/src/jvmTest` | Every commit, CI |
| **UI** | Screen states render (empty, loading, error, huge), navigation, accessibility semantics | `ui` Compose tests | Every commit, CI |
| **Live Telegram** | Real round trips with a **test account**; Telegram test DC where possible | Manual + scripted, `scripts/live/` | Phase gates, release candidates |
| **Device matrices** | Seek matrix, transfer matrix, platform checks below | Real devices | Phase gates, release candidates |

## 2. Seek matrix (streaming definition of done)
Run it on the macOS app, the Windows app and an Android mid-range phone (3–4 GB RAM). Network: normal home Wi-Fi unless noted.

| # | Case | Pass |
| --- | --- | --- |
| S1 | Play a large (≥ 4 GB) MKV that has never been opened | First frame ≤ 4 s |
| S2 | Seek 10 min into an undownloaded region | Plays again ≤ 4 s |
| S3 | Seek back into an already watched region | Plays again < 1 s (from disk) |
| S4 | Ten rapid alternating ±10 s / scrub moves | No crash, no stuck buffer, ends at the final position |
| S5 | MP4 with `moov` at the end | Plays and seeks correctly |
| S6 | Seek to the last 30 s | Plays to the end, player closes cleanly |
| S7 | Cut the network during a seek, restore after 20 s | Shows waiting state, then recovers by itself |
| S8 | A **split** file: seek across the part boundary | Same as S2, no glitch at the boundary |
| S9 | A **Vault** (encrypted) video: S1–S4 | Same thresholds |
| S10 | HEVC 10-bit 4K on the phone | Plays in hardware or degrades with a clear message, no crash |

## 3. Transfer matrix (data-safety definition of done)
| # | Case | Pass |
| --- | --- | --- |
| T1 | Upload 1 KB, 50 MB, 1.9 GB, 5 GB (split) files; download them on another device | SHA-256 identical |
| T2 | Upload a 2,000-file folder with nested subfolders | Structure identical on other devices, no duplicates |
| T3 | Kill the app mid-upload, relaunch | Resumes; exactly one message per part |
| T4 | Disconnect the network mid-upload for 2 min | Waits, then resumes; no duplicates |
| T5 | Sleep the laptop mid-transfer, wake | Resumes |
| T6 | Android: start an upload, switch apps, lock the phone for 10 min | Completes in the background with notification |
| T7 | Rename and move on device A while device B is offline; edit the same file on B; reconnect | Deterministic result, nothing lost |
| T8 | Trash on A while renaming on B | File is in Trash with the new name |
| T9 | Delete the local DB, relaunch | Drive restores from the Index channel |
| T10 | Simulate manifest loss (test account): rebuild by caption scan | Every file recovered; orphans in `/Recovered` |
| T11 | Photo upload (JPEG, HEIC, PNG, RAW) | Bytes identical, never recompressed |
| T12 | FLOOD_WAIT injected (integration) / provoked carefully (live) | Visible wait, automatic resume |

## 4. Platform checks (each release candidate)
- **Install, update and uninstall:** DMG (Gatekeeper path), MSI (SmartScreen path), APK (sideload + update over the old version).
- **Coexistence:** v1 `com.teragram.app` installed at the same time; no shared data, no clash.
- **Accessibility:** VoiceOver (macOS), Narrator (Windows), TalkBack (Android) walk through sign-in, Drive, the player and Settings.
- **Keyboard:** complete desktop flows without a mouse.
- **Themes:** light/dark × every main screen; 200 % text scale on Android.
- **Data:** worst-case data (`break-ui`) on Drive, Media and Transfers: 300-character names, RTL names, emoji, 100k files, 0 files.

## 5. Reporting rules
- Record each matrix run in the phase checklist in [PLAN.md](../PLAN.md): date, build, device, result.
- Unrun means **unrun**. Never mark fixture-only or simulated runs as live passes (RULES.md §8).
- A failed case gets an issue and a regression test (unit or integration) before the fix lands, where the failure can be reproduced off-device.


## v1 vectors (TDENC2 compatibility, D-028)
The v1 reader is checked against itself in CI. To check it against **real** v1 files:
1. Download v1's published test vectors from `kirxndinesh/Teragram`, path `app/src-tauri/test-support/crypto-vectors/`:
   - `current-envelope.tdenc` (1,049,046 bytes, SHA-256 `1f927ac0…86ae`);
   - `v3.9.8-envelope.tdenc` (1,049,005 bytes, SHA-256 `48bd35ac…b841`).
2. Check each file's SHA-256 against the manifest, then put them in `core/src/jvmTest/resources/tdenc2/`.
3. Run `./gradlew :core:jvmTest --tests '*Tdenc2Test*'`. `publishedVectorsDecrypt` must pass. It checks the header MAC, the metadata, the content, and the vault-slot unwrap with the published master key.
4. If it passes, set `Tdenc2.v1VectorsVerified = true` (which removes the "unverified" note in the app) and record the run here.
