# Security

## Reporting a vulnerability
Teragram is pre-release. Until the repository has a public home, report issues privately to the maintainer (Kiran Dinesh) rather than in public issues. Never include session files, API hashes, login codes or recovery keys in a report.

## Threat model (summary)

**What we protect**
- The Telegram session: it gives full account access.
- Files and their integrity.
- Vault content, names and keys.
- The local database (names, paths, positions).

**Who we defend against**
| Adversary | Defence |
| --- | --- |
| Another app or user on the same device | Session and keys in the OS keystore; app-private storage; loopback server bound to 127.0.0.1 with a random port and token |
| Someone with a copy of the Telegram account data | Vault: client-side encryption of content, names and structure; plain files are, by design, readable by Telegram |
| A malicious file in a Source chat | Treated as untrusted data: no auto-open, no execution, path sanitising on download, parser hardening in previews |
| A network attacker | TDLib's MTProto transport; updater verifies signatures; no plaintext HTTP to anything but loopback |
| Supply chain | Pinned dependency versions, licence + advisory checks in CI, minimal dependency set |

**What's out of scope**
- A fully compromised device (malware with root).
- Telegram itself reading non-Vault files.
- A user who loses both the Vault passphrase and the recovery key: the data is unrecoverable by design.

## Security-sensitive areas (focused `security-audit` whenever touched)
- Auth and session storage (`core/telegram`, keystore adapters).
- Vault format and key handling (`core/crypto`). The format spec goes in `docs/VAULT_FORMAT.md` before implementation; it needs external review before it is marked stable.
- Loopback streaming server (`core/stream/LoopbackServer`).
- Downloads writing to user-chosen paths (path traversal, overwrite).
- Import of v1 TDENC2 files (untrusted input parsing).
- Desktop updater and Android update notice (signature checks, downgrade protection).
- Logging (redaction of tokens, phone numbers, Vault names).
- The network drive (D-050): the WebDAV server (`core/dav`), its upload cache, and the NetFS mount.

## Phase audits
Every phase in [PLAN.md](PLAN.md) ends with a full `security-audit` run over the phase's changes (RULES.md §5). Confirmed findings are fixed before the phase closes. Accepted risks are listed below with the reason.

## Known findings

| ID | Phase | Finding | Severity | Status / reason |
| --- | --- | --- | --- | --- |
| TG-P0-01 | 0 | **The Telegram session is unencrypted on disk (desktop).** `TelegramSession` passes an empty `databaseEncryptionKey` to TDLib. The TDLib database under the app data folder (macOS `~/Library/Application Support/Teragram/td-db`) therefore holds the account's auth key in the clear. Any process running as the same user can copy it and take over the Telegram account. This contradicts the "session in the OS keystore" control in the threat model above. Android app-private storage limits this to root/backup paths. | Medium | **Fixed 2026-12-01 (macOS verified; Windows and Android written, not yet run).** Fix: generate a random 32-byte key on first run, store it in Keychain (macOS), DPAPI/Credential Manager (Windows) or Android Keystore-wrapped prefs, pass it as `databaseEncryptionKey`, and create the data folder with owner-only permissions. Now: a random 32-byte key in the login Keychain (macOS), a DPAPI-protected file (Windows) or wrapped by an Android Keystore AES key (Android) encrypts TDLib's database. On this Mac, `db.sqlite` and `td.binlog` were checked: no SQLite header and no readable text. The app data folder is owner-only (`drwx------`). Caveat: in development builds the Keychain item trusts the JDK's `java` binary, so any Java program run by the user could read it. Real per-app protection comes with the signed, bundled app (Phase 6). |
| TG-P0-02 | 0 | **Any local process could exhaust the loopback server.** Connections were handled by an unbounded thread pool with a 120 s timeout before the token was checked. On Android, any installed app can reach 127.0.0.1, and holding many idle connections grew threads without limit. | Low | **Fixed 2026-12-01.** At most 8 concurrent connections (extra ones are closed), and a 5 s deadline for the request head. Regression test `idleConnectionsAreDroppedAndServiceRecovers`. |

| TG-P4-01 | 4 | **Uploads into a Vault subfolder could go out unencrypted.** A transfer looked up its Vault at run time. While the Vault was locked (auto-lock, restart), its subfolders weren't visible, so the upload took the plain path: plaintext, the real name in the caption, a thumbnail. A closing `put` with the file key could also be sent unsealed. Found by the independent review. | High | **Fixed 2026-12-01.** Fixes: <br>• A transfer records its Vault when queued and refuses to run while it's locked. <br>• Ops whose target isn't visible are refused. <br>• A plain op carrying a key is never sent and is ignored on replay. <br>• Uploads in progress count as Vault use. |
| TG-P4-02 | 4 | **GCM nonce reuse under one file key on re-encryption.** A retried upload re-encrypted with the same key and counter nonces. | High | **Fixed 2026-12-01.** Records use a key derived per ciphertext (HKDF of the file key and the random prefix), and re-encryption also draws a new file key. Test: `sameFileAndKeyTwiceNeverRepeatARecord`. |
| TG-P4-03 | 4 | **One injected Index message could lock a user out of a Vault**: a forged `vault` op replacing the slots, or a plain `purge` of the Vault folder dropping its sealed ops. | High | **Fixed 2026-12-01.** Earlier slot versions are kept and tried. A purged Vault keeps its slots and sealed ops. A master-key commitment from creation rejects keys from forged slots (no key commitment in GCM). |
| TG-P4-04 | 4 | **A forged snapshot or plain op could plant files or keys inside a Vault**, or squat on a Vault file's id. | High | **Fixed 2026-12-01.** File keys are never serialised. Plain ops can't act inside a Vault, and plain nodes inside one are dropped. Sealed creates win over squatters. Tests in `VaultMergeTest`. |
| TG-P4-11 | 4 | **Linked channels bring in content other people write** (D-040): file names and captions from a channel the user only follows, and a steady stream of new posts. | Low | **Mitigated 2026-12-15.** Names are cleaned when stored and again when saved (no separators, control characters or leading dots). Parts with a Teragram caption tag are never imported, so a channel can't plant parts of Drive files. Delete forever only deletes in the Storage channel or a channel the user created, checked live, never in someone else's channel. Uploads go to a linked channel only when the user created it. Open: a busy linked channel adds Index messages as it posts (batched, 200 files a message). |
| TG-P4-12 | 4 | **Delete folder deletes a "[TG]" channel** (D-041, D-042), which can't be undone. | Low | **Mitigated 2026-12-15.** Only Teragram-marked channels. Every post is forwarded to the Recycle Bin channel and each forward confirmed before any message or the channel is deleted; on any failure the channel stays. Resumes after a restart without duplicates (forward origin checked). |
| TG-P4-13 | 4 | **TMDB lookups send titles off the device** (D-043). | Low | **Accepted 2026-12-15; changed 2026-12-16 (D-053).** A build that carries Teragram's own key (`TMDB_API_KEY`, never committed) has posters on by default, with a switch in Settings › Playback to turn them off; without one, off until the user pastes their own key. The built-in key can be read out of the app (TMDB keys are free and rate-limited per address; replace it if abused). Only the cleaned title and year go to api.themoviedb.org over HTTPS (no redirects followed); image paths are checked against a strict pattern; responses are size-capped; nothing is logged. The key sits in settings.json in the app's owner-only data folder. |
| TG-P4-14 | 4 | **Rename [TD] channels changes channel titles in the user's account** (D-046). | Low | **Withdrawn 2026-12-15 (D-049):** the rename was removed before release; no code changes channel titles except Rename folder. |
| TG-P4-05 | 4 | **Replayed sealed ops applied again** (for example an old `trash` re-posted). | Medium | **Fixed 2026-12-01.** Dedupe on the decoded seal nonce. Withholding or reordering by a malicious server remains possible and is out of scope (VAULT_FORMAT.md §1). |
| TG-P4-06 | 4 | **Part adoption after a restart trusted captions alone.** A look-alike message could stand in for a part, and with "delete after upload" the source was gone. | Medium | **Fixed 2026-12-01.** The adopted document's size must match too. Remaining: a same-size forgery by someone who can post in the Storage channel. Logged as a follow-up: adopt only sends this device recorded. |
| TG-P4-07 | 4 | **Vault plaintext on disk**: decrypted names and hashes in `transfers.json`, and partial plaintext left after a cancelled or failed download. | Medium | **Fixed 2026-12-01.** Vault transfers aren't persisted, and partial plaintext is deleted on any failure. Opening a Vault file in another app saves a decrypted copy to Downloads, and the app says so (by design). |
| TG-P4-08 | 4 | **Resource exhaustion from forged data**: <br>• KDF settings up to 1 GiB and 20 passes in a forged slot; <br>• a Vault header length used to size a buffer before authentication; <br>• PDF pages with extreme shapes asking for huge bitmaps. | Low | **Fixed 2026-12-01.** <br>• KDF bounds: 256 MiB and 10 passes. <br>• A header length that disagrees with the sealed size is refused before any buffer is sized. <br>• PDF bitmaps are capped by pixel count (16 M desktop, 8 M Android). |
| TG-P4-09 | 4 | **Passphrases weren't normalised.** The same passphrase typed on different platforms could derive different keys. | Low | **Fixed 2026-12-01.** NFC, then UTF-8, before Argon2id. |
| TG-P4-10 | 4 | **Vault format not externally reviewed.** | — | **Open.** The format is marked draft. The review happened inside this project (an independent agent, source only); a human cryptographer should review it before "stable". |
| TG-P6-01 | 6 | **v1 migration: decrypted copies could clash, be lost or linger.** Message ids repeat across v1's channels, so one file's work folder could delete or overwrite another's plaintext. Files were marked done before their upload finished, and decrypted copies stayed after a failed upload. Found by the independent review. | Medium | **Fixed 2026-12-01.** Work folders are keyed by channel and message. One file at a time, end to end: a file is done only after its upload finishes. The decrypted copy is always deleted, and leftovers from a killed run are swept. |
| TG-P6-02 | 6 | **The update link could escape the repo** with `../` segments in `html_url`, pointing the "Get the update" button at another github.com download. | Medium | **Fixed 2026-12-01.** The link is built from the configured repo and the parsed tag; the response's URL is ignored. Regression test in `ReleasesTest`. |
| TG-P6-03 | 6 | **Attacker-set Argon2 cost in v1 key slots** (up to 8 slots × 256 MiB × 100 passes, before any authentication). An out-of-memory error could also abort a run and leave partial plaintext. | Low | **Fixed 2026-12-01.** At most 2 slots, within 64–128 MiB, 3–10 passes and 1–4 lanes (v1 writes 64 MiB/3/1). Any failure, out of memory included, counts as an unreadable file with cleanup. Runs can be cancelled between files. |
| TG-P6-04 | 6 | **The update check had no overall deadline.** A trickling server could hold "Checking…" indefinitely. | Low | **Fixed 2026-12-01.** A 30 s watchdog disconnects. |
| TG-P6-05 | 6 | **Names from v1 metadata:** Windows device names, overlong UTF-8 and bidi controls. | Low | **Fixed 2026-12-01.** Stripped or prefixed, capped at 150 bytes on a character boundary. Test `V1SafeNameTest`. |
| TG-P6-06 | 6 | **The update check is on by default** and contacts GitHub without an opt-in. | Accepted | It carries no identifiers, is disclosed in PRIVACY.md, can be turned off in Settings › Updates, and is off in builds without `TG_UPDATE_REPO`. The owner can flip the default. |
| TG-P5-01 | 5 | **The network drive's secret was readable by every account on the Mac.** The first version put the per-run token in the URL path, and the mount table (`mount`) lists every mount's address to all local users, who could then read and write the Drive. | High | **Fixed 2026-12-15.** The address carries no secret. Every request needs HTTP Basic with a random per-run password (constant-time compare), handed to macOS's NetFS framework in memory: never on a command line (`ps`), in the address or in the Keychain. Verified live: the mount table shows `http://127.0.0.1:<port>/Teragram/`, and a request without the password gets 401. Test `nothingWithoutThePasswordAndNoSecretInTheAddress`. |
| TG-P5-02 | 5 | **Hidden files copied in through Finder could be lost.** ".gitignore" or ".env" got a 201, were never uploaded and were dropped after 24 h. | Medium | **Fixed 2026-12-15.** Hidden files upload after a minute. Only known app working files ("~$", ".sb-", ".~lock.") stay unuploaded, and the cache never drops anything with bytes in it. Test `hiddenFilesFromAFinderCopyUploadTooOnlyLater`. |
| TG-P5-03 | 5 | **A cut-off upload was kept as a whole file.** A PUT whose sender went away before its Content-Length was stored short and uploaded. | Medium | **Fixed 2026-12-15.** A body that ends early is an error and nothing is kept; a PUT with neither a length nor chunked encoding gets 411. Test `anUploadCutOffMidwayIsNeverKept`. |
| TG-P5-04 | 5 | **Sign-out could delete files that hadn't uploaded.** A failure moving them to Downloads was ignored before the account folder was deleted, and a copy still arriving could land after the rescue. | Low | **Fixed 2026-12-15.** The drive stops taking files (503) and waits for requests in flight; files that can't be moved keep their cache folder in the app's data folder instead of being deleted. Test `signOutKeepsWhatItCouldNotMove`. |
| TG-P5-05 | 5 | **A lost record list deleted the whole cache.** If `drive-inbox.json` couldn't be read, every cached file counted as an orphan. | Low | **Fixed 2026-12-15.** Only half-written ".incoming-" files are removed; a cached file without a record uploads to /Recovered. Test `aCachedFileWithoutItsRecordIsRecoveredNotDeleted`. |
| TG-P5-06 | 5 | **A save during an upload's hand-over could send a file twice**, between the "already queued" check and the queue. | Low | **Fixed 2026-12-15.** Writing and handing over claim the record under one lock; the loser gets 423. |
| TG-P5-07 | 5 | **A client dripping its request head could hold a worker** (the timeout was per read). Also: a renamed Finder file didn't release its memory budget; XML replies passed U+FFFE/U+FFFF. | Low | **Fixed 2026-12-15.** One deadline for the whole head; the budget is released on overwrite; both characters are replaced. |
| TG-P5-08 | 5 | **Files copied in wait unencrypted on disk until they upload**, in the app's owner-only data folder (`accounts/<id>/drive-inbox/`). | Accepted | Same as any file before upload; the folder is owner-only (`rwx------`), files are removed once Telegram has them. Files copied into a Vault can't happen: Vaults aren't on the drive. |
| TG-P0-03 | 0 | **Web test client: the session sits in IndexedDB in the clear.** The mtcute session (auth key) for `webapp/` lives in this browser profile's IndexedDB. Anyone with access to the browser profile, or any script running on the app's origin, could take over the account. | Accepted for testing | `webapp/` is a test tool (D-018): test accounts only, no third-party scripts, localhost by default. Revisit before any public web release. |

**Phase 1 start review (2026-12-01), no new findings:**
- Index-channel ops and snapshots are treated as untrusted. `Wire.decodeOp` rejects unknown versions, oversized text and malformed JSON without throwing. Names lose control characters and path separators. Tree walks are depth-capped, so a corrupt snapshot with a parent cycle can't hang the app.
- Losing the database key (Keychain item deleted, Android Keystore reset) only resets the local TDLib session: the user signs in again, and nothing in Telegram is lost.

**Web test client review (2026-12-01):**
- All Telegram-provided text (file names, user names) is inserted as text nodes, never as HTML.
- The QR code is built as SVG elements, not markup strings.
- The Service Worker only answers same-origin `/stream/` requests, and only with bytes the page's own session provides. Its MIME type is sanitised the same way as on the server.
- `npm run dev:lan` exposes the dev server to your network over HTTPS with a self-signed certificate. Use it on trusted Wi-Fi only. Other devices get their own empty session; they can't reach yours.
- The API hash is in the JS bundle, as in every Telegram web client.

**Hardening applied in the same review (not findings):**
- MIME types from Telegram messages are reduced to a plain `type/subtype` before they go into response headers (`safeMime`, tested).
- The URL token is compared in constant time.

**Reviewed and fine:**
- The loopback server binds to 127.0.0.1 only; tokens are 192-bit random; it serves only registered files and only answers GET/HEAD.
- Android: cleartext HTTP is allowed to 127.0.0.1 only; `allowBackup=false`; the player activity isn't exported.
- Build credentials are validated (digits / alphanumeric) before they're generated into Kotlin, so `local.properties` can't inject code. They're generated under `build/`, which git ignores.
- Note: the API hash ships inside every Telegram client binary and can be extracted. That's inherent to Telegram apps and not treated as a secret boundary.
