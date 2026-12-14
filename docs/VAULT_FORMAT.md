# Vault format, version 1

**Status:** draft. Self-reviewed on 2026-12-01 (checklist at the end). It needs an external review before it is marked stable (ARCHITECTURE.md §7). Until then the UI says the Vault is new.

The Vault (VLT-1…5, D-007) is a folder whose contents are encrypted on the device before upload. Telegram, and anyone who reads the account, sees only:
- that a Vault folder exists, with its name;
- the sizes and upload times of the encrypted file messages;
- how many changes were made inside the Vault and when.

Everything else stays hidden: file names, contents, folder structure inside the Vault, and thumbnails.

## 1. Threat model
| In scope | Out of scope |
| --- | --- |
| Someone who reads the Telegram account or its servers (cloud storage, a stolen session elsewhere, Telegram itself) | Malware on an unlocked device; someone holding the unlocked device |
| Tampering with stored messages: changing, reordering, truncating or swapping records or files | Hiding *that* a Vault exists, its size, or activity timing |
| Offline guessing of the passphrase from the stored key slots | Weak passphrases chosen against the strength hint (Argon2id slows guessing; it can't stop it) |
| Injected or replayed Index messages: a forged key slot can't lock the user out (§3), and a replayed sealed op applies once (§5) | A malicious server **withholding or reordering** Index messages. That can hide or revert changes, but it can't read anything or make a device accept forged content |

## 2. Primitives
Every primitive is built into the JDK and Android, except Argon2id, which comes from Bouncy Castle (pure Java, MIT licence).
- **AEAD:** AES-256-GCM, 96-bit nonce, 128-bit tag.
- **Passphrase KDF:** Argon2id (RFC 9106) via Bouncy Castle. Version 1 defaults: memory 64 MiB, 3 passes, parallelism 1, 16-byte random salt, 32-byte output. The parameters are stored with the key slot, so later versions can raise them without breaking old Vaults.
- **KDF from key material:** HKDF-SHA256 (RFC 5869).
- **Randomness:** `SecureRandom`.

**Why not XChaCha20-Poly1305** (ARCHITECTURE.md §7 planned it):
- Android only ships ChaCha20 from API 28, and Teragram supports API 26. Shipping it would need native code or a second pure-Java AEAD.
- XChaCha's benefit is safe random 192-bit nonces under one long-lived key. Here **every file has its own random key**, so nonces can be simple counters without any risk of reuse. AES-GCM with a fresh key per file is a standard, hardware-accelerated choice.
- Recorded as D-023.

## 3. Keys
```
passphrase ──Argon2id(salt, params)──► KEK_p ─┐
recovery key (32 random bytes) ──HKDF──► KEK_r ─┼─► wrap(MK)   MK = Vault master key, 32 random bytes
                                               │
MK ──HKDF(info="teragram/vault/v1/ops")─────► K_ops     seals manifest ops
per-file key FK (32 random bytes) ── stored inside a sealed op (so only MK holders see it)
```
- **Key slot:** `nonce(12) ‖ AES-GCM(KEK, nonce, MK, aad = "teragram/vault/v1/slot/" ‖ kind ‖ vaultId)`, where `kind` is `pass` or `recovery`. There are two slots per Vault, one per kind. The AAD binds a slot to its Vault and kind, so it can't be moved to another Vault.
- **KEK_r** = HKDF-SHA256(ikm = recovery key, salt = vaultId bytes, info = "teragram/vault/v1/recovery", 32).
- **Commitment:** `check` = HKDF-SHA256(MK, salt = vaultId, info = "teragram/vault/v1/check", 32), written by the first `vault` op.
  - Later `vault` ops can't change it.
  - An unwrapped key that doesn't match is refused. AES-GCM doesn't commit to its key, so without this a crafted slot could open under a guessed passphrase and hand the device a master key the attacker knows.
  - Unwrapped keys must be exactly 32 bytes.
- **Passphrase bytes:** Unicode NFC, then UTF-8, so the same passphrase typed on any platform gives the same key.
- **Recovery key display:**
  - The 32 bytes plus a 2-byte checksum (the first 2 bytes of SHA-256 of the key) are written in RFC 4648 base32 without padding, lowercase.
  - That is 55 characters, written in groups of 4 with `-` (the last group has 3).
  - The checksum catches typing mistakes before an unlock is tried.
  - It is shown once, at creation, with a warning, and the user must tick "I saved it" (VLT-3).
- **Changing the passphrase** rewrites only the `pass` slot (a new `vault` op), so files are not re-encrypted.
- **Slot history:** a replacement can't be checked while the Vault is locked.
  - Each device therefore keeps up to 8 earlier slot versions and tries them newest first when unlocking. A forged slot, which can't open with the user's passphrase, never locks anyone out.
  - The flip side: an old passphrase keeps working wherever the old slot is known, and the account's message history keeps it anyway.
  - Changing the passphrase is therefore not a revocation. After a leak, make a new Vault and move the files into it.
- **KDF bounds on read:** memory 19–256 MiB, passes 2–20, parallelism 1–16.

## 4. File contents ("records")
The plaintext is split into records of **1 MiB** (1,048,576 bytes); only the last record may be shorter, and an empty file is one empty record. Each record is encrypted on its own:
```
ciphertext file = header ‖ record_0 ‖ record_1 ‖ … ‖ record_{n-1}
header (32 bytes) = magic "TGV1" (4) ‖ reserved zero (4) ‖ plaintext length u64 BE (8) ‖ file nonce prefix (16 random bytes)
RK = HKDF-SHA256(ikm = FK, salt = prefix, info = "teragram/vault/v1/records", 32)   // per ciphertext
record_i = AES-256-GCM(RK, nonce_i, plaintext_i, aad_i)          // ciphertext_i ‖ tag(16)
nonce_i = u32 BE 0 ‖ u64 BE i                                     // unique per (RK, i): every ciphertext has its own RK
aad_i = "TGV1" ‖ nodeId (26 ASCII) ‖ u64 BE i ‖ u8 final(1|0) ‖ u64 BE plaintext length ‖ prefix(16)
```
- **Why a record key:**
  - A retried upload re-encrypts the file. With FK used directly, the same counter nonces would repeat under one key.
  - RK depends on the fresh random prefix, so no (key, nonce) pair ever repeats.
  - Uploads also take a new FK when they re-encrypt.
- **Random access:**
  - Record *i* starts at `32 + i × (1 MiB + 16)`.
  - A plaintext offset *o* lives in record `o / 1 MiB`.
  - A seek costs one record (≤ 1 MiB) of download and decryption. That's what VLT-4 streaming needs.
- **Integrity:**
  - The AAD binds each record to its file (nodeId), its position, whether it is last, and the declared length.
  - Reordering, swapping between files, dropping the tail or extending the file all fail authentication.
  - The header length is also inside every AAD, so a changed header fails on the first record read.
- **Ciphertext size:** `32 + n × 16 + plaintext length`, where `n = max(1, ⌈length / 1 MiB⌉)`.
- **Uploads:**
  - The ciphertext file is what gets split into parts and uploaded.
  - The document's file name is `<nodeId>.tgv`.
  - The caption tag omits `n=` and `h=` (§6).

## 5. Manifest (Index channel)
Two new ops:

| Op | Wire | Visible to Telegram |
| --- | --- | --- |
| `VaultCreate` | `{"op":"vault","id":<vault folder id>,"slots":{"pass":…,"recovery":…},"kdf":{…}}` | that this folder is a Vault, and its KDF parameters |
| `Sealed` | `{"op":"sealed","id":<vault folder id>,"c":<base64 blob>}` | which Vault it belongs to, its size |

- **Sealed blob:**
  - `nonce(12 random) ‖ AES-GCM(K_ops, nonce, json(op), aad = "teragram/vault/v1/op/" ‖ vaultId)`.
  - The plaintext is an ordinary op (`mkdir`, `put` with an extra `k` field holding FK in base64, `ren`, `mv`, `trash`…) about a node **inside** the Vault.
- **Replay:**
  - Each seal uses a random nonce, so two identical ciphertexts mean a replayed message, and only the first is applied.
  - Sealed ops keep their Index message id. When unlocked, the device decrypts them all and replays them, in message-id order, into a separate tree whose root is the Vault folder.
  - When locked, the Vault folder shows as locked and empty.
  - Sealed ops are kept in the cache and in snapshots as ciphertext, never as plaintext on disk.
- **The boundary:**
  - Every op about a node inside a Vault is sealed.
  - Plain ops that touch a node or parent inside a Vault are ignored on replay, as is a plain `put` carrying a key (`k`).
  - Nodes inside a Vault that come from a plain op or a snapshot are dropped before merging.
  - A sealed `put` wins over a plain node squatting on its id.
  - File keys are never serialised, so a cache or a forged snapshot can't hold or supply one.
  - A device refuses to send an op whose target it can't see. Such an op might be inside a locked Vault, so it is never guessed to be plain.
  - Moving items across the Vault boundary isn't allowed. It would leak names or need re-encryption; the UI offers upload or download instead.
  - Trashing or deleting the Vault folder itself is a plain op on the Vault folder.
- **A plain `purge` of a Vault folder** removes the folder from view but keeps its slots (`detachedVaults`) and its sealed ops. A forged purge can't make a Vault's keys unreachable.
- **Delete forever:** a sealed `purge` is replayed like any other op. The device that sent it deletes the file's messages, as for any purge (RULES.md §2: only on explicit user action).

## 6. Caption tag for Vault files
`#tgr1 f=<nodeId> p=i/n v=1`: no name and no hash. A scan of the Storage channel can still tell which messages belong together, but nothing about their content.

## 7. Locking
- **Unlocked:** the master key (MK), K_ops and the decrypted tree live in memory only.
- **Locking** (the Lock button, auto-lock after inactivity, closing the app, signing out) clears the key arrays and drops the tree.
- **Never written to disk:** MK, FK, decrypted names or a plaintext preview. Previews and streams decrypt into memory.
- **Transfers:** Vault transfers are kept in memory only, not in `transfers.json`. A Vault upload that a restart interrupts starts over.
- **Downloads** write plaintext only to the user's Downloads folder; partial plaintext is deleted on any failure or cancel.
- **Opening in another app:** opening a Vault file that has no in-app preview also saves a decrypted copy to Downloads, and the app says so when it does.
- **Auto-lock** defaults to 5 minutes without use (VLT-5).

## 8. Losing keys
- **Passphrase and recovery key both lost:** the Vault cannot be opened, by anyone, ever. The creation flow says so plainly and requires "I saved it" (VLT-3, RULES.md §2).
- **Deleting a Vault's key slots:** there is no operation that does this. A new `vault` op can only replace a slot while the Vault is unlocked.

## Self-review checklist (2026-12-01)
- [x] Nonce uniqueness: per-file random FK plus a record counter; key slots and sealed ops use random 96-bit nonces under keys that seal few messages (far below 2³²).
- [x] Truncation and extension: the final flag and the declared length are in every AAD, and the header length is checked against the record count.
- [x] Cross-file swap: nodeId and the random prefix are in the AAD.
- [x] Slot confusion: the AAD binds a slot to its vault id and kind.
- [x] KDF parameters stored, not assumed; bounds enforced on read (memory 19–256 MiB, passes 2–20) so a tampered slot can neither downgrade nor exhaust a device.
- [x] Forged slot replacement can't lock users out (slot history); replayed sealed ops are applied once.
- [x] A Vault file whose header length differs from the sealed size is refused before any buffer is sized by it.
- [x] No plaintext names in captions, file names, logs or on-disk caches.
- [ ] External review (before "stable").
- [ ] Encrypted thumbnails: not in version 1. Vault files show a generic icon.
