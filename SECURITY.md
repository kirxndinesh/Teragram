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

## Phase audits
Every phase in [PLAN.md](PLAN.md) ends with a full `security-audit` run over the phase's changes (RULES.md §5). Confirmed findings are fixed before the phase closes. Accepted risks are listed below with the reason.

## Known findings

| ID | Phase | Finding | Severity | Status / reason |
| --- | --- | --- | --- | --- |
| TG-P0-01 | 0 | **The Telegram session is unencrypted on disk (desktop).** `TelegramSession` passes an empty `databaseEncryptionKey` to TDLib. The TDLib database under the app data folder (macOS `~/Library/Application Support/Teragram/td-db`) therefore holds the account's auth key in the clear. Any process running as the same user can copy it and take over the Telegram account. This contradicts the "session in the OS keystore" control in the threat model above. Android app-private storage limits this to root/backup paths. | Medium | **Fixed 2026-12-01 (macOS verified; Windows and Android written, not yet run).** Fix: generate a random 32-byte key on first run, store it in Keychain (macOS), DPAPI/Credential Manager (Windows) or Android Keystore-wrapped prefs, pass it as `databaseEncryptionKey`, and create the data folder with owner-only permissions. Now: a random 32-byte key in the login Keychain (macOS), a DPAPI-protected file (Windows) or wrapped by an Android Keystore AES key (Android) encrypts TDLib's database. On this Mac, `db.sqlite` and `td.binlog` were checked: no SQLite header and no readable text. The app data folder is owner-only (`drwx------`). Caveat: in development builds the Keychain item trusts the JDK's `java` binary, so any Java program run by the user could read it. Real per-app protection comes with the signed, bundled app (Phase 6). |
| TG-P0-02 | 0 | **Any local process could exhaust the loopback server.** Connections were handled by an unbounded thread pool with a 120 s timeout before the token was checked. On Android, any installed app can reach 127.0.0.1, and holding many idle connections grew threads without limit. | Low | **Fixed 2026-12-01.** At most 8 concurrent connections (extra ones are closed), and a 5 s deadline for the request head. Regression test `idleConnectionsAreDroppedAndServiceRecovers`. |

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
