# Teragram: Product Requirements

Status: draft v0.1 · 2026-12-01 · Owner: Kiran Dinesh
Related: [PLAN.md](PLAN.md) (roadmap) · [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) (how) · [DESIGN.md](DESIGN.md) (look and feel) · [docs/DECISIONS.md](docs/DECISIONS.md)

---

## 1. Summary

Teragram is a cloud-storage app that keeps your files in **your own Telegram account**. You upload, organise, find, preview and download files the way you would in any cloud drive, on Mac, Windows and Android. Videos play instantly while they download, with an experience as smooth as a streaming service.

**One line:** *Your files, backed up to Telegram, and every video ready to play.*

## 2. Problem

- Cloud storage costs money every month and fills up. Telegram gives each account generous file storage at no cost, but its chat interface is a poor file manager: no folders, no search by file, no previews worth using, and videos must download before they play.
- Teragram v1 proved that people want Telegram-as-a-drive, but it hit limits:
  - flat folders that live as channels;
  - a 2 GB cap;
  - slow single-stream transfers;
  - videos that needed a full download plus FFmpeg;
  - a weak Android port.
- TMPlayer proved that Telegram videos can start in seconds and seek instantly. But it only plays media; it doesn't store or manage files.

Teragram combines both: **a real cloud drive first, with streaming-grade media playback built in.**

## 3. Users

| Persona | Who | Wants |
| --- | --- | --- |
| **Backup-minded user** (primary) | Has years of photos, documents and videos; doesn't want a storage subscription | Back up folders reliably, find anything fast, trust nothing is lost |
| **Media collector** | Keeps films, series, lectures or recordings | Browse them like a streaming service, play instantly on any device, resume where they stopped |
| **Telegram power user** | Already dumps files into Saved Messages and private channels | Turn that mess into an organised drive without re-uploading |
| **Privacy-conscious user** | Stores sensitive documents | Encrypt chosen folders so even Telegram can't read them |

Out of scope as personas: teams/businesses sharing a drive, enterprise admins.

## 4. Goals and non-goals

**Goals (v1.0)**
1. Store any file of any size in Telegram and get it back **byte-for-byte identical**.
2. Organise with real nested folders that stay in sync across Mac, Windows and Android.
3. Find any file instantly: local search over names, paths, tags and types.
4. Play videos within about 4 s of pressing play, and seek anywhere without waiting.
5. Survive interruptions: transfers resume after network loss, sleep and app restarts.
6. Bring existing Telegram files (Saved Messages, v1 channels) in without re-uploading.
7. Feel native and polished on each platform. Design quality is a requirement, not a nice-to-have.

**Non-goals (v1.0)**
- Sharing or collaboration with other people (public links come later).
- A Telegram chat client. Messages are never shown, only files.
- Casting / DLNA, Android TV / D-pad UI, iOS, web app (candidates for later).
- Server components. Teragram has **no backend**: the app talks to Telegram only.
- Unlimited-storage marketing. We never promise more than Telegram allows.

## 5. Glossary

| Term | Meaning |
| --- | --- |
| **Drive** | The user's whole Teragram file tree |
| **Storage channel** | A private Telegram channel created by Teragram that holds file messages (the bytes) |
| **Index channel** | A private Telegram channel that holds the **manifest** (the folder tree and file metadata) |
| **Manifest** | Snapshot plus append-only op-log describing every file, folder, name, tag and position |
| **Source** | A Telegram chat that files come from (Saved Messages, a v1 channel, any picked chat) |
| **Linked file** | A file imported by reference: it stays in its original message and is not re-uploaded |
| **Part** | One piece of a file larger than Telegram's per-file limit |
| **Vault** | Optional client-side encryption for chosen folders |
| **Offline pin** | A file or folder kept downloaded on this device |

## 6. Feature requirements

Priority: **P0** = v1.0 must-have · **P1** = v1.0 should-have · **P2** = after v1.0.

### 6.1 Account and onboarding
| ID | Requirement | P |
| --- | --- | --- |
| AUTH-1 | Sign in with QR code (scan from the Telegram phone app) | P0 |
| AUTH-2 | Sign in with phone number, login code, and 2FA cloud password | P0 |
| AUTH-3 | Works without the user entering an API ID/hash (Teragram's own, injected at build) | P0 |
| AUTH-4 | "Use my own API ID" option in Advanced settings | P1 |
| AUTH-5 | Sign out wipes the session, cache, local DB and keys from the device | P0 |
| AUTH-6 | Multiple accounts, switch between them | P2 |
| ONB-1 | First run creates (or finds) the Storage and Index channels; explains what they are in one screen | P0 |
| ONB-2 | First run offers the import of existing files (see IMP) and can be skipped | P1 |
| ONB-3 | Proxy (SOCKS5 / MTProto) for restricted networks | P1 |

### 6.2 Drive: files and folders
| ID | Requirement | P |
| --- | --- | --- |
| DRV-1 | Nested folders: create, rename, move, delete | P0 |
| DRV-2 | List and grid views; sort by name, date, size, type | P0 |
| DRV-3 | Multi-select with bulk move, delete, download, star | P0 |
| DRV-4 | Rename and move are instant metadata edits (no re-upload) | P0 |
| DRV-5 | Trash with restore; empty Trash permanently deletes the Telegram messages | P0 |
| DRV-6 | Starred files; tags | P1 |
| DRV-7 | File details: size, type, dates, location, hash, parts, encryption state | P1 |
| DRV-8 | Drag & drop in and out of the window (desktop) | P0 |
| DRV-9 | Changes made on one device appear on the others within ~5 s while online | P0 |
| DRV-10 | Storage overview: total stored, by type, cache used on this device | P1 |
| DRV-11 | Duplicate detection by content hash, offered as "link instead of upload" | P2 |

### 6.3 Transfers
| ID | Requirement | P |
| --- | --- | --- |
| TRF-1 | Upload files and whole folders (structure preserved) | P0 |
| TRF-2 | Files larger than the per-file limit are split into parts automatically and appear as one file | P0 |
| TRF-3 | Queue with progress, speed and time left; pause, resume, retry, cancel | P0 |
| TRF-4 | Transfers survive network loss, sleep and app restart | P0 |
| TRF-5 | A retry never creates a duplicate file | P0 |
| TRF-6 | Originals are stored byte-for-byte (photos are never compressed) | P0 |
| TRF-7 | Downloads to a chosen folder (desktop) or Downloads / MediaStore (Android) | P0 |
| TRF-8 | Android: transfers continue in the background with a progress notification | P0 |
| TRF-9 | Mobile-data policy: ask / never / allow | P1 |
| TRF-10 | Bandwidth limit and daily volume cap (protects the account) | P1 |
| TRF-11 | Share-to-Teragram from other Android apps | P1 |

### 6.4 Media (streaming)
| ID | Requirement | P |
| --- | --- | --- |
| MED-1 | Videos start playing in ≤ 4 s on a decent connection without a full download | P0 |
| MED-2 | Seek anywhere; seeking into an undownloaded part resumes in ≤ 4 s | P0 |
| MED-3 | Plays common containers and codecs: MP4, MKV, MOV, WebM, AVI, TS; H.264, HEVC, VP9, AV1 where the device supports them | P0 |
| MED-4 | Audio and subtitle track switching; external .srt/.ass | P0 |
| MED-5 | Continue watching, synced across devices | P0 |
| MED-6 | Media view: all videos across the drive, as a poster grid with rows (Continue watching, Recently added, Shows, Movies) | P0 |
| MED-7 | Episode detection (`S01E02`, `1x02`, `Season 1 Episode 2`), next-episode autoplay | P1 |
| MED-8 | Speed control, PiP (Android), mini window (desktop) | P1 |
| MED-9 | Split and encrypted videos stream and seek like normal ones | P0 |
| MED-10 | "Open in another player" (VLC/IINA/etc.) via local stream | P1 |
| MED-11 | Online posters and info (TMDB), opt-in, with attribution | P2 |
| MED-12 | Audio file playback | P2 |

### 6.5 Photos and previews
| ID | Requirement | P |
| --- | --- | --- |
| PHO-1 | Photos view: timeline of images and videos across chosen folders | P1 |
| PHO-2 | Lightbox with keyboard / swipe navigation and zoom | P1 |
| PRV-1 | Thumbnails for images and videos in Drive | P0 |
| PRV-2 | Previews for images (incl. HEIC where possible), PDF, text/code, audio | P1 |
| PRV-3 | Anything else opens in the system's default app after download | P0 |

### 6.6 Search
| ID | Requirement | P |
| --- | --- | --- |
| SRC-1 | Instant local search over names, paths, tags and types | P0 |
| SRC-2 | Forgiving matching: word order, accents, small typos | P1 |
| SRC-3 | Filters: type, folder, date, size | P1 |

### 6.7 Offline and cache
| ID | Requirement | P |
| --- | --- | --- |
| OFF-1 | Cache size limit per device (user-set) with automatic eviction | P0 |
| OFF-2 | Offline pins for files and folders; never evicted | P1 |
| OFF-3 | Low-storage streaming mode (keeps only a rolling window of a video on disk) | P2 |

### 6.8 Import
| ID | Requirement | P |
| --- | --- | --- |
| IMP-1 | Import from Saved Messages, Teragram v1 channels (`[TD]`), or any picked chat | P1 |
| IMP-2 | Import links files in place (no re-upload); originals untouched | P1 |
| IMP-3 | Optional consolidate: copy linked files into the Storage channel | P2 |
| IMP-4 | Read and re-encrypt v1 TDENC2 encrypted files with the user's v1 passphrase | P2 |

### 6.9 Vault (encryption)
| ID | Requirement | P |
| --- | --- | --- |
| VLT-1 | Mark a folder as Vault: new files in it are encrypted on device before upload | P1 |
| VLT-2 | Names and folder structure in the Vault are hidden from Telegram | P1 |
| VLT-3 | Passphrase plus recovery key; clear warning that losing both loses the data | P1 |
| VLT-4 | Vault videos stream and seek | P1 |
| VLT-5 | Lock / unlock; auto-lock after inactivity | P1 |

### 6.10 Sync (desktop)
| ID | Requirement | P |
| --- | --- | --- |
| SYN-1 | One-way backup of a local folder into a Drive folder, watching for changes | P1 |
| SYN-2 | Two-way sync with explicit conflict choices | P2 |
| SYN-3 | Mass-delete guard (pause if more than 50 % of files would be removed) | P1 |

### 6.11 Settings and app
| ID | Requirement | P |
| --- | --- | --- |
| APP-1 | Light, dark, system appearance | P0 |
| APP-2 | Auto-update (desktop) and update notice (Android sideload) | P1 |
| APP-3 | Opt-in crash reporting; local logs export | P1 |
| APP-4 | Keyboard shortcuts on desktop; system menu on macOS | P1 |
| APP-5 | Accessibility: screen readers, keyboard navigation, text scaling, reduced motion | P0 |
| APP-6 | English first; strings externalised for localisation | P0 / P2 for other languages |

## 7. Key user flows

1. **First run:** open → QR or phone sign-in → "Teragram will create two private channels in your account" → Drive (empty state with Upload and Import).
2. **Back up a folder:** drag a folder in (desktop) or pick it (Android) → upload progress → files appear on the other devices.
3. **Watch a film:** Media → poster → Play → playing in a few seconds → seek to 1:20:00 → plays within ~4 s → close → it's in Continue watching on the phone.
4. **Find a document:** ⌘K / search → type part of the name → open the preview → download.
5. **Recover after reinstall:** sign in on a fresh device → the folder tree and positions load from the Index channel → everything is there.
6. **Private folder:** create a Vault folder → set passphrase, save the recovery key → upload → the files are unreadable in Telegram but open normally in Teragram.

## 8. Non-functional requirements

| Area | Requirement |
| --- | --- |
| Integrity | Every upload is verified by SHA-256 on download in testing; no silent data loss on any conflict path (Trash, never drop) |
| Performance | Drive with 100,000 files: opening a folder < 200 ms; search results < 100 ms (local) |
| Startup | Cold start to usable Drive < 2 s desktop, < 3 s Android mid-range |
| Memory | Playback on a 3 GB RAM Android phone without being killed |
| Footprint | Desktop installer ≤ ~160 MB; Android APK per-ABI ≤ ~60 MB |
| Privacy | No Teragram server; no analytics; crash reports only with consent |
| Security | Session and keys in the OS keystore; local DB inside the app sandbox; loopback server token-protected |
| Reliability | Respect Telegram rate limits automatically; never hammer the API |
| Platforms | macOS 13+ (Apple Silicon first), Windows 10/11 x64, Android 8.0+ (API 26) |

## 9. Success metrics (personal-project scale)

- Zero data-loss bugs across the release candidate period.
- 100 % pass on the seek matrix ([docs/TESTING.md](docs/TESTING.md)) on every platform.
- A 10 GB folder backup completes unattended, including across a sleep/wake.
- The owner uses Teragram daily instead of v1 and other storage.

## 10. Constraints and risks

- **Telegram's terms and limits.** The account belongs to the user; heavy use can trigger rate limits. Teragram paces itself and tells users plainly that a second backup of critical data is wise.
- **No code from TMPlayer (GPL-3.0) or v1 (no upstream licence grant).** Clean-room only. See [RULES.md](RULES.md).
- **Per-file limits** (2000 MiB, or 4000 MiB with Premium) are handled by splitting.
- Full risk list in [PLAN.md](PLAN.md#risks).

## 11. Open questions

These are tracked in [docs/DECISIONS.md](docs/DECISIONS.md). The documents assume the recommended answer until the owner says otherwise.
