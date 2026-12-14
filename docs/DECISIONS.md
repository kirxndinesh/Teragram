# Decision log

Each decision has a number, a status and its reasons.

**Statuses:**
- **Accepted**: agreed; build on it.
- **Proposed**: recommended and assumed by the docs, but waiting for the owner's yes.
- **Superseded**: replaced by a later decision.

**Changing one:** to change a decision, add a new entry that supersedes it. Don't edit history.

---

## D-001 · Rebuild from scratch, not a fork
**Status:** Accepted (owner request, 2026-12-01)
- Teragram v1 (Tauri + Rust + grammers) and TMPlayer (Kotlin + TDLib) are references for ideas only.
- A new codebase lets us choose a stack that serves Android as well as desktop, and fix v1's storage model.

## D-002 · Clean-room: no code from TMPlayer or v1
**Status:** Accepted
- TMPlayer is GPL-3.0; copying its code would force Teragram under the GPL.
- v1 derives from `caamer20/Telegram-Drive`, which has no licence grant. v1's own README says the adaptation "does not establish redistribution rights".
- We reimplement techniques from public docs (TDLib API, Media3, mpv) and from written lessons.
- See [RULES.md](../RULES.md#1-clean-room).

## D-003 · Kotlin Multiplatform + Compose Multiplatform + TDLib
**Status:** Proposed (recommended)
- **Why this stack:**
  - One codebase for logic and UI across Android, macOS and Windows.
  - TDLib brings parallel part transfers, resume across restarts, FLOOD_WAIT handling, Premium limits and the offset downloads that streaming needs.
  - TMPlayer shows that this exact stack streams well.
- **Rejected:**
  - Tauri + grammers: Android stayed second-class, a WebView can't play MKV/HEVC, and we'd rebuild transfer logic that TDLib already has.
  - Flutter + TDLib FFI + media_kit: viable, but the streaming layer would be new work with no reference.
- **Costs:**
  - Desktop installers are about 130–155 MB because they bundle a JRE.
  - Compose Desktop needs extra polish to feel native.

## D-004 · Virtual folders over a remote manifest (not channel-per-folder)
**Status:** Proposed (recommended)
- **Layout:** one Storage channel holds the bytes; one Index channel holds an op-log plus snapshots.
- **What it fixes from v1:**
  - Nested folders.
  - Instant rename and move with stable file identity.
  - Layout restored on a new device.
  - No channel sprawl.
- **Alternative:** v1's channel-per-folder. It's simpler, but folders stay flat, and moves forward and delete messages, so file identity changes.

## D-005 · Manifest merge orders by Index-channel message ID
**Status:** Proposed
- The server assigns a total order to messages in a channel.
- Last-writer-wins per field by message ID needs no device clocks.
- Conflicts never drop data: they go to the Trash or to `/Recovered`.

## D-006 · Always upload originals as documents
**Status:** Accepted
- `inputMessagePhoto` makes Telegram re-encode the image, so the backup copy would be lost.
- Documents keep the bytes exact.
- Thumbnails and media facts are generated on the device.

## D-007 · Encryption is opt-in per folder ("Vault")
**Status:** Proposed (recommended)
- Unencrypted files keep Telegram-side thumbnails and stay usable in the Telegram apps.
- Vault folders hide content, names and structure.
- The format is chunked AEAD, so encrypted videos still stream.
- **Alternative:** encrypt everything by default, which costs Telegram previews and interop.

## D-008 · Import links existing files in place
**Status:** Proposed (recommended)
- Saved Messages and v1 `[TD]` channels are imported as linked files: manifest entries that point at the original message.
- Nothing is re-uploaded or modified. A "consolidate" option comes later.

## D-009 · New app identity `com.teragram.drive`
**Status:** Proposed (recommended)
- v1 ships as `com.teragram.app`.
- A new identity lets both run side by side; Import is the migration path.
- **Alternative:** upgrade in place over v1.

## D-010 · Platforms for v1.0: macOS (Apple Silicon), Windows x64, Android 8+
**Status:** Proposed
- Linux is nearly free with Compose Desktop and is a likely early addition.
- Android TV, iOS and web: later or never.

## D-011 · No backend
**Status:** Accepted
- The app talks only to Telegram.
- Optional online posters (TMDB, P2) are called directly from the client, opt-in.

## D-012 · Testing: pure-logic unit tests + device journeys
**Status:** Proposed
- Pure `commonMain` logic gets fast unit tests: window maths, merge, part mapping, records, parsers.
- Streaming and transfers are proven on real devices with the seek matrix and the transfer matrix.
- This deliberately differs from v1's E2E-only policy, because the riskiest code here is arithmetic.

## D-013 · Pricing and v1 supporters
**Status:** Open
- v1 promises its $5 lifetime supporters that they will never pay again.
- **Recommendation:** Teragram launches free with no ads. Decide on supporters before any paid feature exists.

## D-014 · Repository visibility and Android source
**Status:** Open
- v1's rule kept Android source out of GitHub.
- In a KMP repo, the Android app sits beside shared code.
- **Recommendation:** a private repo until v1.0, then decide what to open.

## D-016 · Players read Telegram files through a loopback HTTP server (Phase 0)
**Status:** Accepted for Phase 0; revisit in Phase 2
- `TdFileStream` (TDLib partial download) feeds `LoopbackServer` (127.0.0.1, random port, per-run token, Range support).
- mpv and ExoPlayer both play its URL, so both platforms share one tested code path. The same server will serve "Open in another app".
- Phase 2 may add a direct Media3 `DataSource` on Android if measurements show the HTTP hop costs startup or seek time.

## D-017 · A plain spike UI is allowed in Phase 0 only
**Status:** Accepted
- `ui/spike/SpikeApp.kt` uses Material 3 defaults to prove sign-in and streaming before the design system exists. It is exempt from RULES.md §4's tokens rule.
- It is deleted, not restyled, when the real screens are built from `/opendesigner`'s tokens.

## D-018 · A separate web test client (TypeScript + mtcute)
**Status:** Accepted (owner request, 2026-12-01)
- **What:** `webapp/` is a browser client for testing: Telegram sign-in (QR, phone, code, 2FA), Saved Messages videos, and streaming. It uses Vite + TypeScript and **mtcute** (MIT), because TDLib's Kotlin binding can't run in a browser.
- **How it streams:** a Service Worker (`public/sw.js`) answers the `<video>` element's Range requests by pulling chunks from the page's mtcute session. That mirrors `LoopbackServer`.
- **Costs:**
  - The logic is duplicated outside the Kotlin code. Keep it a thin test client, not a fourth product.
  - Browsers play MP4/WebM (H.264, VP9, AV1) but often not MKV/HEVC.
  - The session sits in the browser's IndexedDB.
- **Rejected:** a Compose web (Wasm) build of the shared UI. It could only show demo data.

## D-019 · JSON files before a database
**Status:** Accepted (delegated build, 2026-12-01; owner to review)
- Local state lives in small atomic JSON files per account: Drive cache (a snapshot), outbox, transfers, settings.
- Search runs in memory over the Drive. That's fine for tens of thousands of files.
- SQLDelight + FTS5 is the planned upgrade if libraries reach 100k+ files (PRD performance target).

## D-020 · Design system and demo mode (delegated)
**Status:** Partly superseded by D-022 (look and accent)
- **Tokens:** OpenDesigner sketch from the DESIGN.md brief.
  - Feel: calm, confident, trustworthy, with brand presence lowered so content leads.
  - Accent: teal `#1E7B6B` (not Telegram blue). Moderate radius. System font.
- **Theme:** tokens are generated into `opendesigner/build/compose/DesignTokens.kt` and used through `TeragramTheme` / `Tg`.
- **Media:** uses the dark theatre theme.
- **Signature detail:** the live sync dot ("Saved to Telegram" / "N changes waiting").
- **Demo:** `./gradlew :app-desktop:demo` runs the whole app on sample data; `./gradlew :app-desktop:screens` renders every screen to PNG (light/dark, desktop/phone) for design review.

## D-021 · Spike answers taken without a live account
**Status:** Accepted; verify live
- Android uploads copy `content://` files into the app cache first, then hand the path to TDLib.
- Thumbnails: images on desktop and Android, video frames on Android. Desktop video thumbnails come later.
- Per-file limit: `is_premium` → 2000 MiB or 4000 MiB; splits use limit − 1 MiB.
- Snapshots: plain JSON documents pinned in the Index channel (no compression yet).

## D-022 · The look follows the owner's reference
**Status:** Accepted (owner: "Use ui like this for the app", 2026-12-01; details delegated)
- **Source:** a reference screenshot of a soft, airy mail app. We adapted its design language, not its screens or content.
- **Tokens** (opendesigner decisions D-0019 onward):
  - Near-black `#18191C` is the only accent, replacing teal. In dark mode the accent is an off-white solid with dark text.
  - Roundness 100: 28 dp panels; pill buttons, search and badges; round icon buttons.
  - A cool-to-warm backdrop wash (`surfaceBackdrop`, `surfaceBackdropWarm`).
  - Soft shadows instead of borders (`sizeElevationPanel` 24, `sizeElevationCard` 6).
- **Shell:**
  - The sidebar became an icon-only rail of round buttons; the open section is filled near-black. Labels are tooltips and accessibility labels.
  - Search and the sync status are pills above the content, which sits in one floating panel.
  - Media's panel goes dark (theatre mood), while the wash stays.
- **Drive on wide windows** has two panels:
  - The list.
  - A detail panel showing the last opened item (preview, resume progress, actions, facts), or the folder's totals by type.
  - A single click still opens a file. "Details" in the row menu shows the item in the panel; on phones it stays a dialog.
- **Pills only for single-line controls.** Rows, tiles, menus, snackbars and form fields use the 12 dp nested radius, so outlined labels and multi-line text don't break.
- **Signature kept:** the live sync dot, now a pill beside search.

## D-023 · Vault: AES-256-GCM records with a key per file
**Status:** Accepted (delegated build, 2026-12-01); format is a draft until externally reviewed
- **Spec:** `docs/VAULT_FORMAT.md` (written before the code, per RULES.md).
- **Cipher:** AES-256-GCM instead of the XChaCha20-Poly1305 that ARCHITECTURE.md §7 planned.
  - Why: Android has ChaCha20 only from API 28, and Teragram supports 26.
  - Every file has its own random key, so counter nonces are safe. That was XChaCha's advantage.
  - AES-GCM is built into the JDK and Android, with no native code.
- **Passphrase key:** Argon2id via Bouncy Castle (the one new crypto dependency).
  - Settings: 64 MiB, 3 passes. They are stored with the slot, with floors enforced on read.
- **Recovery key:** 32 random bytes shown once, in base32 with a checksum; "I saved it" is required.
- **Manifest:** ops about items in a Vault are sealed with a key derived from the master key.
  - Sealed ops are replayed in memory only while the Vault is unlocked, and confined to the Vault's subtree (`VaultMerge`).
  - Moving across a Vault's edge is refused.
- **Not in version 1:**
  - Encrypted thumbnails: Vault files show an icon.
  - In-app PDF preview of Vault files, because the PDF readers need a plaintext file.
  - Turning an existing non-empty folder into a Vault: a Vault starts empty.

## D-024 · Local logs, no remote crash reporting
**Status:** Accepted (delegated build, 2026-12-01)
- `AppLog` writes a small rolling log in the app's data folder (owner-only).
  - It records events with ids and counts. A scrubber also removes quoted names, paths, long numbers and tokens from free text.
  - Transfer errors are logged by type only, because their messages can contain file names.
- Crashes are written to the same log.
- Settings › About › Export logs saves it to Downloads for a bug report.
- APP-3's "opt-in crash reporting" stays local until there's a reviewed endpoint and a privacy note. Nothing is sent anywhere (RULES.md §3: no analytics).

## D-025 · Offline pins and folder backup
**Status:** Accepted (delegated build, 2026-12-01)
- **Offline pins (OFF-2):**
  - Pins are per device and per account.
  - Pinned files are kept as verified copies outside TDLib's cache, so cache trimming (OFF-1) can't evict them. They're named by node id, so no names appear on disk.
  - Vault copies stay encrypted.
  - Streaming, previews and downloads use the copy when it's there.
- **Folder backup (SYN-1, SYN-3), desktop:**
  - It polls every minute (no file watcher), so it catches up after sleep or an unplugged disk. A missing folder never reads as "deleted".
  - New and changed files are uploaded into Drive › Backups › <folder>.
  - Replaced and removed files go to the Drive's Trash, never deleted.
  - If more than half the backed-up files disappear at once (10 files or more), the backup pauses and asks.

## D-026 · Strings in Compose resources
**Status:** Accepted (delegated build, 2026-12-01)
- **Where they live:** every string people see is in `ui/src/commonMain/composeResources/values/strings_*.xml`. There is one file per area (common, drive, screens, settings, apps, core), and keys carry the area as a prefix.
  - Both apps use the `ui` module's generated `Res`, so the desktop menus, tray, notifications and Android notifications are covered too.
- **Plurals** use `<plurals>` (one/other), which also fixed "1 files"-style text.
- **Formatting:** numbers are formatted by `formatCount` and passed as `%1$s`.
- **Core can't use UI resources.** So user-visible core messages (transfer errors, backup problems) are `UserText(key, args, english)`; the UI looks the key up in `strings_core.xml` and falls back to the English.
- **Compose resources 1.12.2 quirks:**
  - It doesn't unescape `\'` or `%%`, so the files use ’ and a single `%`.
  - Strings stay on one line, because whitespace is kept as written.
- **Not yet localised:** exception text from TDLib and the network, which is shown as it comes. Adding a language means adding `values-<lang>/` copies of these files.

## D-027 · Update check: notice only, from GitHub Releases
**Status:** Accepted (delegated build, 2026-12-01)
- **What it does:** once a day at most (Settings › Updates, on by default, can be turned off), the app reads `api.github.com/repos/<TG_UPDATE_REPO>/releases/latest`.
  - The request carries only a generic name, "Teragram-update-check".
  - Drafts and pre-releases are ignored.
- **What it opens:** only a release page of that repo on github.com.
- **No auto-install:** releases aren't signed yet (Phase 6), and replacing an app binary from a network response is a risk the project doesn't take before signatures can be checked.
- **Off in dev builds:** the repo is build config (`TG_UPDATE_REPO`), so builds without it never make the request.

## D-028 · Reading Teragram v1's encrypted files (TDENC2)
**Status:** Accepted, **compatibility unverified** (delegated build, 2026-12-01)
- **Source:** written clean-room from v1's public `Docs/TDENC2_FORMAT.md`, never from its code (RULES.md §1).
  - Ciphers: XChaCha20-Poly1305 and Argon2id via Bouncy Castle; HMAC-SHA-256 and HKDF from the platform.
- **Assumptions:** the document leaves three details implicit, and the code marks each one ASSUMED:
  - the header MAC key is the header-auth key;
  - the Argon2id output is a passphrase slot's wrapping key;
  - HKDF(master key, salt = slot salt, info = file-wrap label ‖ UUID ‖ kind ‖ slot id) is a vault slot's wrapping key.
- **Verifying them:** the test `publishedVectorsDecrypt` checks all three once v1's published test vectors are placed in `core/src/jvmTest/resources/tdenc2/` (TESTING.md). Until then the UI says the reader is unverified.
- **The migration:** downloads, decrypts and checks each file against its own digest, then uploads it again as a normal file.
  - The v1 originals are never changed.
  - Files already done are skipped next time.

## D-029 · One version source; the app icon
**Status:** Accepted (delegated build, 2026-12-01)
- **Version:** `teragram.version` in gradle.properties feeds the desktop app, Android `versionName` and the installers, which take the numeric part because macOS and Windows require major ≥ 1.
  - The first public build is `1.0.0-beta.1`, so 1.0.0 counts as an update.
- **App icon:** the rail's mark (cloud on the near-black accent) on the app's wash. It is drawn as SVG and rendered by Skia (`:app-desktop:icons`).
  - It has a heavier small-size variant for 16 and 32 px.
  - Android gets an adaptive icon with a themed monochrome layer.

## D-030 · Home as a visual feed (adapted from Pinterest's home)
**Status:** Accepted (owner: "refer pinterest and adapt the ui of it for our home screen", 2026-12-01; details delegated)
- **What we looked at:** Pinterest's public Explore and topic pages in the browser (the logged-in feed sits behind sign-in, which we didn't use).
  - We studied the patterns: a row of category choices, image-first tiles in a masonry grid at each picture's own shape, quiet titles under the image, boards shown as photo collages, actions that appear on hover.
  - Nothing of Pinterest's branding, colour, logo or copy is used.
- **Teragram's Home now has:**
  - Filter chips: All, Photos, Videos, Documents, Starred, Offline.
  - A one-line transfer strip.
  - Top-level folders as collage cards: the newest pictures in the folder, then its item count and date. A locked Vault shows as locked.
  - Recent files in a masonry grid: two columns on phones, ~200 dp columns from 600 dp up.
- **Tiles:**
  - Pictures and videos take Telegram's own dimensions; videos show their length and resume progress.
  - Other files are short cards with their type.
  - Quick actions (star, download) appear on hover or keyboard focus. A long press opens the full menu, so touch loses nothing.
- **Demo:** it now draws made-up landscape pictures (`DemoImages`), so layouts that depend on thumbnails can be reviewed in renders.

## D-031 · Home rebuilt from design references (supersedes D-030)
**Status:** Accepted (owner: "I didn't like the current ui", then "Create a ui using your suggestions", 2026-12-14; details delegated)
- **Why:** the owner rejected D-030's masonry feed. From public Pinterest design pins (no sign-in) we suggested four references: A, a calm file manager with drawn folders and a file table; B, pastel folders with image-topped cards; C, a dark drive with a storage bar; D, big colour folder tiles for phones. The owner asked for the suggestion: A's structure, B's cards, D's tiles on phones. Only patterns were taken; no artwork, branding or copy.
- **Home now has, top to bottom:**
  - The title, the totals, Upload and Import, and the one-line transfer strip (kept from D-030).
  - **Folders:** a folder drawn from tokens. The back panel has a tab, and the newest two pictures stand in it like prints; a folder of documents shows two sheets of paper instead. A front panel goes over them. Each folder has a soft tint picked from its id (5 new `surface.folder-*` tokens, light and dark). A Vault is neutral with a lock and never shows its pictures while locked. Folders with content and Vaults come first, then empty ones. There is one row on wide screens and a 2×2 grid on phones, with "See all" opening Drive.
  - **Photos and videos:** cards at one 16:10 shape, each with the date and kind, the name and the folder. Videos keep their length and resume progress; hover shows Star and Download, and a long press opens the menu. There are two rows on wide screens, a sideways row on phones, and "See all" opens Photos.
  - **Files:** Recent, Starred and Offline tabs. Recent shows the newest documents and other files. Starred and Offline list every starred or offline file of any kind, since no other screen lists them. Wide screens from 840 dp get a table (name, folder, size, added and a menu); narrower ones get file rows.
- **Removed:** the filter chips and the masonry grid.
- **Tokens:** `color.folder.*` (D-0057 to D-0066) were recorded first under a group the Compose export skips. They are superseded by `color.surface.folder-*` and unused. The folder's back panel is shaded with `shadowKey` as a fill; a `surface.folder-shade` token is a possible follow-up. The video pill stays white on the scrim in both themes (`Color.White`, as before).

## D-032 · Home brought closer to its references (amends D-031)
- **Owner:** shown a side-by-side of the four references and the built Home, said "Close all the gaps".
- **Folders (reference A):** bigger (about 240 dp, one row) and glossy: a two-stop gradient from `surface.folder-*` (light top) to the new `surface.folder-*-deep`, and a frosted front. The pictures behind the front are drawn a second time, blurred, with a soft-light blend, so they show through as a ghost. Blend modes need no opacity value; the Compose export has no opacity tokens, so this avoids raw alphas. Name and count are centred under the folder.
- **Folder tree (reference A):** windows of 1100 dp and wider get a folder tree beside Home: top-level folders with counts, a chevron to open subfolders, and a click opening the folder in Drive. Locked Vaults never expand, so no names inside them show. It lists at most 500 lines.
- **File table (reference A):** sits in one box with a hairline border and a shaded header row, with small bare file icons and 48 dp rows.
- **Photo and video cards (reference B):** the white panel overlaps the picture's bottom edge with rounded corners. A ⋯ button sits on every picture all the time and opens the full menu, so touch screens get it too. The hover Star and Download buttons are gone; both are in that menu. Video progress moved to the panel's top edge.
- **Phones (reference D):** big square tiles with the tab on the right, the name and count written on the front, and a dashed "New folder" tile first that makes a folder at the top of the Drive. There are three rows in all.
- **Colours:** every folder colour is brighter. Light theme tops are `#DDEBFC`, `#F0E0F7`, `#FCE6DA`, `#DDF1E3` and `#FCEFCB`, with deeper bottoms. Dark variants are lighter than before. Secondary text on every deep colour is 4.5:1 or more in both themes.
- **Large text:** the Upload and Import buttons go under the title when the text is scaled up. Before, at 200 % on a tablet, the title was squeezed to "H…".
- **Not taken:** reference B's tab-shaped folder cards (A's drawn folders were already chosen), avatars and "added by" (Teragram has one user), and a selected state on folder cards (there's no selection on Home).

## D-033 · Review fixes on Home (amends D-032)
- **Owner:** asked to "Run the reviews" on the D-032 Home: unslop, break-ui with worst-case data, then opendesigner-review.
- **Names are cut in the middle, on every platform.** Compose's `TextOverflow.MiddleEllipsis` falls back to an end cut on desktop, so long file names lost their extension and deep paths lost their nearest folder. A new `MiddleText` component measures and cuts between whole characters (grapheme clusters). It replaces every `MiddleEllipsis` in the app, and Home's folder column and card paths use it too.
- **Folder counts agree.** The tree beside Home counts files inside a folder at every level, the same number as the folder cards. Before, it counted direct children, so one folder showed "1" in the tree and "2 items" on its card.
- **The tree says when it stops.** After 500 folders it ends with "More folders in Drive", which opens Drive, instead of ending silently.
- **Video progress takes no room.** The progress line is drawn over the card panel's padding, so a card with progress lines up with its neighbours.
- **Button labels wrap to two lines.** At 200 % text, "Import Saved Messages" was cut to "Import Saved Messa…".
- **Folder tile counts use the primary text colour.** In dark mode the blended photos lift the tile front, and the secondary text colour measured 3.5:1 on blue (4.1:1 on peach), below the 4.5:1 floor. The primary colour measures 6.6:1 and 7.6:1. Size alone now sets the count below the name.

## D-034 · Floating footer on phones (amends D-022)
- **Owner:** "Use floating footerui in phones".
- Phones replace the full-width Material bottom bar with a floating footer. It is a white pill (`surface.raised`, fully rounded, card shadow) lifted off the backdrop wash below the content panel, inset by `space.inset.lg`, like the desktop rail's round buttons.
- The open tab is a near-black pill (`bg.action.primary`) with its icon and name. The other tabs show only their icon, and their name is what a screen reader announces. Every tab is at least 48 dp. Tabs are announced as a tab group, with the open one selected.
- Switching tabs is instant: no width animation, in keeping with the calm motion setting.
- Tablets and desktops keep the rail (D-0056).
- **Confirmed 2026-12-14:** asked whether to show every tab's name, the owner said "Keep icon-only".

## D-036 · Charcoal dark mode and Host Grotesk (2026-12-15)
- **Dark mode, owner:** "I don't like the look of darmode at all. Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is." Then, with a reference screenshot of a near-black workspace app: "Use this as dark mode colors".
  - The dark neutral ramp is pure grey (no navy tint): near-black wash `#161616`, cards `#212121`, controls one step lighter, hairline borders `#2e2e2e`, the sidebar selection a plain grey `#2b2b2b`.
  - Buttons, the storage card and the brand mark use the light-mode blue `#2f6bef` with white text (hover `#2559d6`, pressed `#1f4bb8`, so white stays at 4.5:1). Blue text and icons on grey stay `#a9c3ff` for contrast.
  - The storage card's bar, legend and folder art are white steps over the blue in both modes. The folder art is three solid folder silhouettes (tab joined to the body) that sit inside the card and run off its bottom edge only; the owner found the old clipped stack "broken".
- **Type, owner's rules (pasted 2026-12-15):** Host Grotesk is the only family, self-hosted (SIL OFL 1.1, the variable font from Google Fonts' repo, bundled as a Compose resource; never fetched at run time). Headings weight 600 at -0.02em. Body text (paragraphs) 17px at 1.5 line height, at most about 75 characters a line (Settings caps its column at 640dp). Tabular figures everywhere, no monospace (the text-file preview and the vault recovery key now use Host Grotesk). No middle dots between metadata: commas instead.
  - Read for an app: "body text" means paragraphs. Dense UI text (row names, metadata, buttons) keeps its 12 to 14px sizes. CSS-variable wording maps to the design tokens (`Tg.type`), which every screen already uses.
  - Supersedes D-035's "the font stays the system font".
  - **Light text, owner:** "Use light font size instead of Regular for the texts". Every text style that was Regular (400) is now Light (300): body, labels, buttons, metadata. Headings stay SemiBold (600). The app bundles Google Fonts' five static weights, because the desktop renderer ignores a variable font's weight axis (every weight drew as the default instance).
  - The OpenDesigner Compose export drops tracking and line-height overrides on text styles, so `TgType` in TeragramTheme.kt applies them (reported with `engine.py feedback --kind bug`).

## D-035 · Style 5, "soft blue cloud" (supersedes the look of D-031 to D-033)
- **Owner:** shown five redesign directions built from a new reference board (Round 2 canvas), the owner picked "5 soft blue cloud".
- Brand colour `#2f6bef` (was near-black), recorded in `opendesigner/decisions.md`; the pale wash is `#eef2f8`. Dark mode: see D-036.
- Home: a blue storage card ("In your Telegram", the real total, file count, a bar split by the three biggest folders plus Other) and, only when something is part-watched, a Continue watching card. No "no storage limit" line (PRD: no unlimited-storage marketing).
- Folders are small two-tone folder icons on pale cards, one tint per folder picked from its id (`FolderIcon`, shared by Home, Drive rows and the detail panel). The drawn folders with photo prints from D-031 are gone.
- Beside the sidebar, Home has no panel: white cards sit straight on the wash, as in the mock-up. The storage card shares its row with a Recent card (four newest files); below the folders, Continue watching and Latest photos cards appear when there is something to show; what's uploading moves to a card at the foot of the sidebar. The folder tree beside Home is gone (the sidebar and Drive cover it). Owner, on the first build: "the real app feels different in the home screen".
- Windows at least 1,100 dp wide get a white sidebar with every section by name (open one on a pale accent fill). Tablets keep the round rail; phones keep the floating footer (D-034), now with a blue pill.
- The font stays the system font. Offered Plus Jakarta Sans (used in the mock-ups), the owner said "Use sytem font" (2026-12-14). No font files are bundled.

## D-015 · Licence for Teragram itself
**Status:** Open
- No LICENSE file until the owner decides.
- Options: proprietary/all-rights-reserved, MIT/Apache-2.0, or GPL-3.0.
- GPL would also allow learning more directly from TMPlayer, but D-002 still applies until this changes.
