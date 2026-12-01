# Teragram: notes for Claude

Teragram is a cloud drive that stores files in the user's own Telegram account, with instant video streaming. It is built from scratch with Kotlin Multiplatform + Compose Multiplatform + TDLib for macOS, Windows and Android.

@RULES.md

## Read before working
| Need | File |
| --- | --- |
| What we're building and why | [PRD.md](PRD.md) (requirement IDs like `DRV-1`) |
| What phase we're in, what's next | [PLAN.md](PLAN.md) |
| How it works | [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) |
| Why it's built this way | [docs/DECISIONS.md](docs/DECISIONS.md) |
| Look, feel, screens, states | [DESIGN.md](DESIGN.md) (brief now; full system after `/opendesigner`) |
| How to prove it works | [docs/TESTING.md](docs/TESTING.md) |
| Security model and findings | [SECURITY.md](SECURITY.md) |

## Status
Phase 0 in progress: the project builds, tests pass, and native smoke tests pass on macOS. Live Telegram tests wait for API credentials and a test account (see PLAN.md). Decisions marked *Proposed* or *Open* in DECISIONS.md are assumed at their recommended value until the owner says otherwise.

## Working agreements
- **Work by phase.** Pick the next unchecked item in PLAN.md, and tick it when it's done and verified.
- **Requirement IDs:** reference them in commits and code comments where useful (e.g. `TRF-5: never re-send`).
- **Spike items:** anything marked "(spike)" in ARCHITECTURE.md is unproven. Confirm it before building on it, then update the doc.
- **Phase gates (RULES.md §5):** every phase ends with `security-audit`. Any phase that touched UI also gets `unslop`, `break-ui` and `opendesigner-review`.
- **Design work:**
  - Use the installed design skills on your own initiative: `opendesigner` first to build the system, then `opendesigner-export` for Compose tokens; `impeccable` and `emil-design-eng` for screens.
  - Web-only skills (shadcn, Tailwind, ui-styling) don't apply to Compose.
- **Credentials:** never ask for, echo or store the owner's Telegram login codes, API hash or session files. The owner enters them in the app or in `local.properties`.

## Commands
On this Mac, set `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`. The Android SDK is at `~/Library/Android/sdk` (`sdk.dir` in local.properties).
```
./gradlew :core:jvmTest                                  # unit tests (pure logic + loopback server)
./gradlew :app-desktop:smoke -Pmedia=/path/video.mkv     # TDLib + mpv native smoke test, no account needed
./gradlew :app-desktop:run                               # desktop app (spike UI)
./gradlew :app-android:assembleDebug                     # APK in app-android/build/outputs/apk/debug/
./gradlew :app-desktop:packageDmg                        # macOS installer (Windows: packageMsi)
```
Web test client (`webapp/`, D-018), Node 26:
```
npm --prefix webapp install
npm --prefix webapp run dev          # http://localhost:5173
npm --prefix webapp run dev:lan      # HTTPS on your Wi-Fi, for phones (self-signed cert)
npm --prefix webapp run build        # type-check + production build
```

Telegram API credentials: `TG_API_ID` and `TG_API_HASH` in `local.properties` (never committed). They're generated into `BuildCredentials` at build time.
