# Teragram: Architecture

Status: draft v0.1 · 2026-12-01
This is the *how*. The *what* is in [../PRD.md](../PRD.md) and the *when* is in [../PLAN.md](../PLAN.md). Every choice here has a record in [DECISIONS.md](DECISIONS.md).
Items marked **(spike)** are assumptions that Phase 0 must confirm before we build on them.

## Phase 0 spike results (2026-12-01)
| Question | Answer | Evidence |
| --- | --- | --- |
| TDLib natives on macOS arm64 | ✅ Works | `:app-desktop:smoke` loads TDLib 1.8.70 (tdl-coroutines 18.0.0) and gets an auth state |
| TDLib natives on Windows x64 | ⏳ Expected | tdl-coroutines ships Windows x64 (needs the VC++ v14 runtime). **Not run yet**: no Windows machine |
| TDLib on Android | ⏳ Builds | APK packs TDLib for armeabi-v7a, arm64-v8a, x86, x86_64. **Not run on a device yet** |
| `tdl-coroutines` 15.x receiver crash | Avoided | Using 18.0.0 (JSON null and deserializer fixes since 15.x). Keep watching |
| libmpv (mediamp) on macOS arm64 | ✅ Works | Smoke test plays an MKV locally (≈0.3 s) and over the loopback HTTP server, including seeks |
| mpv/FFmpeg licence | LGPL-2.1+ on macOS and Windows | mediamp runtime POM; Linux build is GPL (see THIRD_PARTY_NOTICES.md) |
| MP4 with `moov` at the end over HTTP | ✅ Plays and seeks | Smoke test with a 57 MB file whose index is the last 60 KB |
| How players read Telegram files | **Loopback HTTP for both platforms** in Phase 0 (D-016) | One code path: `TdFileStream` → `LoopbackServer` → mpv / ExoPlayer |
| Seek logic (re-aim, seek back from disk, rapid seeks, disconnects) | ✅ Offline | `TdFileStreamTest` against a fake TDLib with one download per file |
| Seek latency against real Telegram | ⏳ Needs credentials + test account | Spike app logs `[seek-matrix]` timings |
| TDLib upload resume / send queue after restart | ⏳ Phase 1 start | Needs a test account |
| `inputMessageVideo` byte-identical | ⏳ Phase 1 start | Needs a test account |
| Per-file size limit option | ⏳ Phase 1 start | Needs a test account |
| Android `content://` uploads | ⏳ Phase 1 | |
| Desktop thumbnails (mpv frame grab vs ffmpeg) | ⏳ Phase 1 | |
| libsodium binding, Argon2 parameters | ⏳ Phase 4 (moved: not needed before Vault) | |
| Snapshot compression | ⏳ Phase 1 | |
| macOS packaging of TDLib dylibs | Known issue to handle in Phase 6 | tdl-coroutines' macOS dylib install names may need rewriting for a signed bundle (upstream issue #163) |

---

## 1. Stack

| Layer | Choice |
| --- | --- |
| Language | Kotlin 2.4+, Kotlin Multiplatform (targets: `android`, `jvm` desktop) |
| UI | Compose Multiplatform (Material 3 foundations under Teragram's own design system) |
| Telegram | TDLib via `dev.g000sha256:tdl-coroutines`, behind our own `TelegramClient` interface |
| Local DB | SQLDelight 2 (SQLite + FTS5) |
| Async | kotlinx.coroutines, Flow |
| DI | Manual constructor injection (`AppGraph`); no framework until it hurts |
| Serialization | kotlinx.serialization (JSON for manifest ops, CBOR/zstd for snapshots, **(spike)** compression lib) |
| Images | Coil 3 |
| Player: Android | AndroidX Media3 ExoPlayer, custom `DataSource`, FFmpeg audio decoder extension |
| Player: desktop | libmpv via `org.openani.mediamp` |
| Crypto | libsodium via a KMP binding **(spike: pick the binding)**: XChaCha20-Poly1305, Argon2id, BLAKE2b/HKDF |
| Build | Gradle (Kotlin DSL), version catalog, Compose Desktop packaging (DMG, MSI) |
| CI | GitHub Actions: Android build + tests on Linux; DMG on macOS runner; MSI on Windows runner |

## 2. Modules

```
teragram/
├─ core/            KMP: commonMain (pure Kotlin) + jvmSharedMain (android+jvm: TDLib, JDK I/O)
│                   Packages today: auth/, media/, stream/ (commonMain); telegram/, stream/ (jvmSharedMain)
│  ├─ telegram/     TelegramClient, AuthFlow, UpdateBus, RateGovernor
│  ├─ drive/        Manifest, OpLog, Snapshot, Merge, DriveRepository, Importer
│  ├─ transfer/     TransferQueue, Uploader, Downloader, Splitter, Fingerprint
│  ├─ stream/       ByteSource, TdWindowSource, PartedSource, DecryptingSource, LoopbackServer
│  ├─ crypto/       Vault, KeySlots, RecordCipher, Tdenc2Reader (import only)
│  ├─ media/        ThumbnailPipeline, MediaProbe, EpisodeParser, PlaybackPositions
│  ├─ sync/         FolderBackup (desktop), later two-way sync
│  ├─ cache/        CacheBudget, OfflinePins, Eviction
│  └─ db/           SQLDelight schema + queries
├─ ui/              Compose MP: design system (tokens), components, screens, navigation, view models
├─ app-android/     Activity, services, Media3 adapter, SAF/MediaStore, share target, notifications
├─ app-desktop/     main(), windows, tray, menus, mpv adapter, file dialogs, drag & drop, updater
└─ docs/
```

**Dependency rule:** `app-*` → `ui` → `core`. `core/commonMain` has no Android, JVM or TDLib imports. Anything with arithmetic worth testing (window maths, part mapping, record offsets, manifest merge, episode parsing) lives there as pure code.

## 3. Telegram layer

- **`TelegramClient`** is a thin interface over TDLib: auth, chats, `sendMessage`, `downloadFile`, `getFile`, `deleteMessages`, `searchChatMessages`, options, and a `Flow<Update>`. Only this layer imports `tdl-coroutines`, so the binding can be swapped.
- **TDLib parameters:**
  - `use_file_database`, `use_chat_info_database` and `use_message_database` are all on.
  - The database and files directories sit under the app's private data folder, separately per account.
- **Credentials:** `TG_API_ID` / `TG_API_HASH` come from `local.properties` or CI secrets and are injected into BuildConfig / a generated Kotlin object. They are never committed. A user override is kept in secure storage.
- **Auth flow:** a pure state machine in `commonMain` (`WaitPhone → WaitCode → WaitPassword → Ready`, plus `WaitQr`). TDLib's `authorizationState` updates drive it.
- **`RateGovernor`** handles the limits TDLib leaves to us:
  - a global concurrency limit for transfers (default 3 up, 3 down);
  - an optional bandwidth cap and daily volume cap;
  - backing off visibly when TDLib reports FLOOD_WAIT on calls that we initiate.
- **Known risk:** the `tdl-coroutines` 15.0.0 update receiver can die on a bad decode. We pin the version, watch the receiver's health, and restart the client if it stops.

## 4. Storage model

### 4.1 Telegram objects
| Object | Telegram form | Created by |
| --- | --- | --- |
| Storage channel | Private broadcast channel `Teragram Storage`, About = `teragram:storage:v1` | First run |
| Index channel | Private broadcast channel `Teragram Index`, About = `teragram:index:v1` | First run |
| File (or part) | A **document** message in a Storage channel | Upload |
| Op | A text message in the Index channel | Every metadata change |
| Snapshot | A document message in the Index channel, pinned | Periodically |
| Linked file | An existing message in a Source chat, referenced by `(chatId, messageId)` | Import |
| Folder channel | Private broadcast channel `Name [TG]`, About = `teragram:folder:v1`; a top-level folder's `mkdir` op carries its chat ID (D-040) | New top-level folder |
| Movies channel | Private broadcast channel `Movies [TG]`, About = `teragram:movies:v1`, bound to the Movies folder, which feeds Media (D-040) | First run |
| Linked channel | Any channel the user is in, bound to a folder; its posts are linked files (D-040) | Link a channel |

Discovery on a new device: search the user's channels for the About markers; if more than one candidate exists, pick the one with the newest pinned snapshot and offer the others.

### 4.2 Caption tag (recovery anchor)
Every file message we upload carries a caption like:
```
#tgr1 f=7c1f…e2 p=1/3 h=9a41c0d2 n=Holiday 2024.mov
```
- `f`: file UUID (base32, 26 chars)
- `p`: part index and count
- `h`: first 8 bytes of SHA-256, hex
- `n`: display name (truncated to fit the 1024-char caption limit)

In a Vault, `n` is omitted and the remote document name is random.

The tag lets a full scan rebuild every file's identity, parts and name if the manifest is lost. Folder placement is lost in that case; such files land in `/Recovered`.

### 4.3 Manifest
- **Op format.** One op is one Index-channel text message, holding a JSON object prefixed with `#tgo1 `:
  ```json
  {"v":1,"op":"move","id":"7c1f…","f":{"parent":"a93b…"},"dev":"mac-3f2a","ts":1764590000}
  ```
  - Ops: `createFile`, `createFolder`, `rename`, `move`, `tag`, `star`, `trash`, `restore`, `purge`, `setPosition`, `setFolderMeta`, `linkFile`, `vaultKeyWrap`.
  - Large payloads (e.g. a 1,000-file folder upload) are batched: one `createFile` op may carry up to N entries within the 4096-char message limit, or become a small JSON document message **(spike: pick the threshold)**.
- **Implemented (2026-12-01):** `core/drive/` holds `Op`, `DriveState.replay`, `Wire` and `CaptionTag`, with wire names `mkdir`, `put`, `ren`, `mv`, `star`, `tags`, `trash`, `restore` and `purge`. `DriveSync` (sync engine) and `DriveChannels` / `TdIndexChannel` (TDLib) are implemented. The outbox isn't persisted yet, and snapshots aren't written yet.
- **Order and merge.** Telegram channel message IDs are a **server-assigned total order**.
  - The value of each field is the one from the op with the highest message ID. That needs no clocks.
  - `trash` vs. a concurrent `rename` both apply (a renamed file in the Trash); `purge` is final.
  - A `move` whose target folder was trashed goes to the target's restore location, or to `/Recovered` if that is gone. Nothing is ever dropped silently.
- **Snapshots.**
  - Every ~500 ops or daily, the device that crosses the threshold uploads a compressed snapshot: the full state plus `lastOpId`.
  - It pins the snapshot and unpins the previous one; old snapshots are kept for 30 days.
  - Two devices snapshotting together is harmless: the newest `lastOpId` wins.
- **Load.** Get the pinned snapshot, then page the Index channel history after `lastOpId`, then subscribe to `updateNewMessage` in the Index channel.
- **Write path.** Apply the op locally first (optimistic UI), then send it. If it fails, retry from a local outbox table. When the server message comes back, the outbox row is confirmed and the op's message ID is recorded.
- **Vault mode.** Ops and snapshots that concern Vault items are sealed with the Vault key before sending (`#tgo1e ` prefix + base64 ciphertext).

### 4.4 Local database (SQLDelight, per account)
| Table | Purpose |
| --- | --- |
| `node` | id, parentId, kind (file/folder), name, size, mime, createdAt, modifiedAt, sha256, vault, trashedAt, starred, origin (`stored`/`linked`) |
| `part` | nodeId, index, chatId, messageId, tdFileId, remoteUniqueId, size |
| `tag` | nodeId, tag |
| `op_applied` | Index message ID, applied flag: idempotent replay |
| `outbox` | Pending local ops not yet confirmed by the server |
| `transfer` | Job id, kind, state, nodeId, source path / URI, bytes done/total, tempMessageId, error, attempts |
| `position` | nodeId, positionMs, durationMs, updatedAt |
| `thumb` | nodeId, local path, w, h |
| `pin` | nodeId (offline pins) |
| `node_fts` | FTS5 over name, path, tags |

## 5. Transfers

### 5.1 Upload state machine
```
Queued → Preparing (fingerprint, hash, split plan, thumbnail)
       → Sending (sendMessage once, store tempMessageId)
       → Confirming (await updateMessageSendSucceeded / Failed)
       → Publishing (append createFile op)
       → Done
Any state → Paused (user) / Waiting (network, FLOOD_WAIT, mobile-data policy) / Failed (retryable or fatal)
```
- **Originals only.** Every file goes as `inputMessageDocument`, so Telegram never compresses it. `inputMessageVideo` is allowed only for containers that the spike proves come back byte-identical **(spike)**.
- **Thumbnails and facts** (duration, width, height) are produced locally and attached:
  - Android: `MediaMetadataRetriever` / `ThumbnailUtils`.
  - Desktop: mpv frame grab or an optional user ffmpeg **(spike)**.
- **Split** when size > the account's limit: 2000 MiB, or 4000 MiB with Premium. Read the limit from a TDLib option if one exists **(spike)**; otherwise use `is_premium`. The part size is the limit minus a margin, and parts upload as separate messages.
- **No duplicates.**
  - The client never re-sends on its own. With the message DB on, TDLib keeps and resumes its own outgoing queue across restarts **(spike)**.
  - We finish the job on the send-succeeded/failed update matched by the stored temp ID.
  - The caption scan is a recovery tool only.
- **Android sources.** `content://` URIs need either a copy to a private cache file or a TDLib generated file **(spike)**. The copy also gives a stable path for fingerprinting.
- **Hash:** SHA-256 is computed while reading. It is stored in the manifest and used for dedup and sync compare.

### 5.2 Download
- TDLib `downloadFile(fileId, priority, offset=0, limit=0, synchronous=false)` handles parallel parts and resumes after restart.
- When the file completes, it is copied or moved from TDLib's cache to the user's destination (MediaStore on Android) and the SHA-256 is checked.
- Split files download all parts and are concatenated into the destination with a streaming copy.
- Vault files are decrypted into the destination record by record.

## 6. Streaming

```
Player (Media3 / mpv / Loopback HTTP)
   └─ ByteSource                              open(position) · read(buf) · size · close
        └─ DecryptingSource (Vault only)      plaintext offset ↔ 1 MiB record index
             └─ PartedSource (split only)     file offset ↔ (part, offset)
                  └─ TdWindowSource           TDLib offset download + updateFile window
```

- **`TdWindowSource`:**
  - `open(pos)`: if `pos` is outside `[downloadOffset, downloadOffset + downloadedPrefixSize)`, or more than 4 MiB ahead of it, call `downloadFile(id, priority=32, offset=pos, limit=0)`.
  - `read`: block until bytes are available at `pos`, then read the partial file.
  - One `updateFile` subscription per open source keeps the window current without polling.
  - A read-ahead buffer serves the tiny reads that container parsers make.
  - The window maths is a pure object in `commonMain` with unit tests.
- **Platform adapters:**
  - Android: `TeragramDataSource : androidx.media3.datasource.DataSource`.
  - Desktop: an mpv stream callback (via mediamp) wrapping `ByteSource`.
  - Both: `LoopbackServer` on `127.0.0.1:<random>` with a per-session token and Range support, for "open in another app" and non-video previews.
- **Cache interaction:**
  - Streamed bytes live in TDLib's file cache.
  - `CacheBudget` evicts least-recently-played streamed files with `deleteFile` once over budget, skipping pinned files and active streams.
- Low-storage rolling window: P2.

## 7. Vault (encryption)

- **Content:** per-file random 32-byte key. Plaintext is split into 1 MiB records, each sealed with XChaCha20-Poly1305.
  - Nonce = random 16-byte file prefix ‖ u64 record index.
  - AAD = file UUID ‖ record index ‖ is-final flag.
  - The final record carries the total length, which detects truncation.
  - Random access stays cheap: the record for any offset is known.
- **Keys:**
  - Vault master key (random) is wrapped by a passphrase key (Argon2id, moderate parameters, tuned per platform in the spike) and by a recovery key (random 256-bit, shown once as words or groups).
  - Per-file keys are wrapped by the master key and stored in the encrypted manifest.
- **Metadata:** names, paths and thumbnails of Vault items exist only inside encrypted ops/snapshots and small encrypted thumbnail messages.
- **Unlock:** the master key lives in memory only while the Vault is unlocked. Optionally it is held by the OS keystore behind biometrics (Android) or Keychain (macOS).
- **Review:** the format spec goes in `docs/VAULT_FORMAT.md` before implementation. External review happens before the format is marked stable.
- **v1 import:** `Tdenc2Reader` is a clean-room reader built from v1's public format doc, used only to migrate.

## 8. Platform integration

| Concern | Android | macOS | Windows |
| --- | --- | --- | --- |
| Background transfers | Foreground service (`dataSync`) + WorkManager to reschedule | App keeps running; tray/menu-bar item optional | Same; tray icon |
| Secure storage | Android Keystore | Keychain | DPAPI / Credential Manager |
| File in | SAF picker, share target, drag & drop on tablets | Open panel, drag & drop, Finder "Open with" | Open dialog, drag & drop |
| File out | MediaStore Downloads / SAF | Save panel, Downloads | Save dialog, Downloads |
| Drive in the file manager (D-050) | Not yet (DocumentsProvider) | WebDAV on 127.0.0.1 (Basic auth, per-run password) mounted through NetFS at `~/Teragram`, nobrowse; copies go through `drive-inbox/`, one upload at a time | Not yet (same server; Map network drive) |
| Player | Media3 | mpv | mpv |
| Updates | In-app check against GitHub Releases | Updater (Conveyor or own) | Same |
| App identity | `com.teragram.drive` | bundle `com.teragram.drive` | `Teragram` + upgrade code |

The app identity differs from v1 (`com.teragram.app`) so both can be installed side by side.

## 9. Error handling principles

- Every user-visible failure says what happened and what Teragram will do next ("Waiting 42 s, Telegram asked us to slow down").
- Retryable errors retry with backoff; fatal ones stop with a clear action.
- Nothing destructive happens automatically: no auto-purge and no auto-overwrite. Conflicts produce copies or Trash entries.
- Logs are local, scrubbed of tokens, phone numbers and file names in Vault folders; the user can export them.
