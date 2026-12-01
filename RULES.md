# Teragram project rules

These rules bind everyone working on Teragram, human or agent. [CLAUDE.md](CLAUDE.md) imports this file.
To change a rule, write a decision in [docs/DECISIONS.md](docs/DECISIONS.md) first.

## 1. Clean room
- **Never copy code from TMPlayer** (`dracu-lah/TMPlayer`, GPL-3.0) **or from Teragram v1 / Telegram-Drive** (no licence grant). That includes translating it line by line into Kotlin.
- You may study their *docs and behaviour* for ideas. Implement from public specs: TDLib API docs, Media3 docs, mpv docs, RFCs.
- Third-party libraries are added only with a compatible licence and an entry in `THIRD_PARTY_NOTICES.md` in the same change.

## 2. Data safety (highest priority)
- Files must come back **byte-for-byte identical**. Any change to upload, download, split, encryption or streaming code needs a round-trip test with a SHA-256 comparison.
- **Never send originals as `inputMessagePhoto`** or any other mode that re-encodes them.
- **Never delete Telegram messages** except through an explicit user action (Empty Trash, Delete permanently). No automatic purges, ever.
- Conflicts never lose data: they go to the Trash, to `/Recovered` or to a "conflicted copy".
- Retries must never create duplicate messages. Track the send by TDLib's temporary message ID, and don't re-send blindly.
- Vault: never log keys, passphrases, plaintext names or paths. Losing keys must be impossible without an explicit, warned user action.

## 3. Secrets and privacy
- `TG_API_ID`, `TG_API_HASH`, signing keys, keystores and `local.properties` are **never committed**. They come from `local.properties` or CI secrets.
- Never put phone numbers, login codes, session files, file names from a user's account or real Telegram data into issues, logs, tests or fixtures.
- No analytics. Crash reporting is opt-in and scrubbed.
- The loopback server binds to `127.0.0.1` only, with a random port and a random per-session token.

## 4. Architecture
- Respect the module direction: `app-*` → `ui` → `core`. `core/commonMain` stays pure Kotlin, with no Android, JVM or TDLib imports.
- Only `core/telegram` imports `tdl-coroutines`; everything else uses `TelegramClient`.
- Arithmetic with edge cases lives in pure functions with unit tests: window maths, part mapping, record offsets, manifest merge, parsers.
- All UI values come from design tokens (once `/opendesigner` has created them). **No hard-coded colours, sizes or durations** in screens.
- Every screen handles empty, loading, partial, error, offline and huge-data states (see [DESIGN.md](DESIGN.md)).

## 5. Phase gates
A phase in [PLAN.md](PLAN.md) is done only when every item below passes and is recorded in that phase's checklist.
1. The phase's **exit criteria** pass on **all three platforms** (or the gap is written down).
2. **Tests:** unit tests green; the relevant device matrices from [docs/TESTING.md](docs/TESTING.md) run and recorded.
3. **Security audit:** run the `security-audit` skill over the phase's changes, fix every confirmed finding, and record the rest in [SECURITY.md](SECURITY.md#known-findings).
4. **De-slop and design QA** (any phase that touched UI):
   - `unslop` review of the changed screens; its checklist applies to Compose code too;
   - then `break-ui` with worst-case data;
   - then `opendesigner-review`;
   - fix what they find.
5. **Docs updated:** PLAN.md checklist, DECISIONS.md for any new decision, CHANGELOG.md.

During the work, also use `security-audit` in focused mode whenever you touch auth, session storage, crypto, the loopback server, the updater, file paths from outside the app, or anything that parses untrusted data.

## 6. Code style
- Kotlin official style; `ktlint`/`detekt` in CI once set up. Names say what things are.
- Comments explain *why*, not *what*. No commented-out code.
- No new dependency without a reason in the PR/commit message.
- Strings shown to users live in resources (localisable), never inline.

## 7. Git and releases
- Branch per piece of work (`phase0/tdlib-auth`, `fix/upload-dup`). Small commits with clear messages.
- Never push without the owner's say-so. Never publish a release, tag or store listing without explicit approval.
- Version: SemVer; `CHANGELOG.md` follows Keep a Changelog.

## 8. Honesty in reporting
- Never report a skipped, unrun or fixture-only check as passed.
- "Works on my Mac" is not "works on Windows and Android". Name the platforms actually tested.
- Live Telegram tests use a **test account**, never the owner's main account, unless the owner says otherwise.
