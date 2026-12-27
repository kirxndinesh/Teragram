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

## D-071 · A file's record may only point at its own message (2026-12-27)
- **What happened:** one file couldn't be downloaded ("wrong size"). Its record pointed at another file's message, and its own upload was in none of the Teragram channels. The two were uploaded seconds apart into a new folder channel.
- **Cause:** finished sends were looked up by TDLib's temporary message ID alone, and never cleared. Those IDs are numbered per chat, so one channel's finished send could be taken for another's. The upload then counted as done before Telegram had it. That this is what hit the file is inferred from the code and the records; the send itself was not logged.
- **Fix:** outcomes are kept by chat and temporary ID, and used once (`SendOutcomes`). After each send the message is read back: node ID, part number and size must match before it is recorded and before the source may be deleted. The Recycle Bin copy (D-042), which deletes a channel after forwarding, used the same lookup and gets the same fix.
- **Reading:** a Teragram message whose size isn't the record's is refused, so another file is never shown, played or downloaded under this name, and the message says why instead of "Try again".
- **Check:** `driveDoctor -Plinks=<file>` lists every stored message (IDs and sizes only) to compare with the Drive's records. On the owner's account, 803 of 804 links in the scanned channels were right.

## D-070 · Skip fonts with a blank name on a Mac (2026-12-27)
- **What happened:** after the owner's Mac moved to macOS 27.4, every launch failed with an error a few seconds in. One installed font has a blank family name. Java (21 and 27) reads the first letter of each family's name, fails on the blank one and is left with no fonts, so building the window's menus crashes.
- **Fix:** before AWT starts, the app leaves blank-named families out of the list `NSFontManager` gives this process (`MacFonts`). The font file isn't touched, and no other app is affected.
- **Why not a newer Java:** Java 27.0.1 fails the same way.

## D-069 · Find the Drive the account really uses, not the first channel with the marker (2026-12-21)
- **What happened:** the owner signed out and in again, and the Drive showed one empty Movies folder; the phone showed nothing either. The account held two "Teragram Index" channels (and two Storage and Movies channels): the real one with 1,725 changes, and an empty duplicate, probably made by a setup on a device whose lookup couldn't see the first Drive. The lookup took the first channel carrying the marker, which after a fresh sign-in was the empty one. Nothing in Telegram was lost or changed: the file channels were untouched.
- **Lookup:** looks through every chat in the main list and the archive (TDLib knows only the chats it has loaded, and a fresh sign-in has loaded none), and when more than one channel carries a marker, takes the one with the most messages. "Set up my Drive" uses the same lookup, so it no longer makes a duplicate when a Drive exists.
- **Every device looks again once:** `DriveLocation.lookup` records the lookup version. A device on an older version looks again on its next start; if that picks a different Index, everything stored locally about the old one is dropped (cache, unsent changes, saved channel IDs) and the Drive is read again from the Index. Nothing in Telegram is touched.
- **Reading the Index:** an empty first page while the channel has messages is asked again, a failed request is an error, and a whole Drive read as empty from a channel that has messages stops with an error instead of showing and saving an empty Drive.
- **Movies folder:** checked against the synced state itself, so a fresh start can't make it twice.
- **Duplicates are left in place:** Teragram never deletes channels on its own (RULES.md §2). The empty duplicates can be deleted in Telegram by the owner.
- **Tool:** `./gradlew :app-desktop:driveDoctor` lists the Teragram channels in the signed-in account with message counts, read-only, with the app quit.

## D-068 · A download website in site/, light, after the owner's reference (2026-12-21)
- **Owner:** "Create a website design with download buttons for all 3 patforms. Include the app feaures and details inside the webpage." (with a reference screenshot of a light finance-app landing page).
- **Layout from the reference:** a white page; a big two-line headline left with the product in a phone frame right; black pill download buttons; a strip of short facts; three pastel cards with round white icon badges; alternating rows of screenshot and copy. Then "Also inside", one section per platform, a download card per platform with install notes, questions and a footer.
- **Not taken from the reference:** its star ratings and review-site logos. Teragram has no reviews, so the strip states three facts instead.
- **System:** every value comes from `opendesigner/build/css/tokens.css` in its light theme (the app itself stays dark, D-037); pastel cards use the folder tints; buttons use `bg.inverse` and turn the brand blue on hover. One media query (600 px, the medium breakpoint) hides the section links on phones, because media queries can't read custom properties.
- **Pictures:** renders of the app on demo data (`./gradlew :app-desktop:screens`), so no real account data appears.
- **Downloads** point at the GitHub pre-release `v1.0.0-beta.1` on kirxndinesh/Teragram. The site links the tokens by relative path, so it is served from the repository root (for example GitHub Pages) at `/site/`.

## D-067 · Teragram can live in the menu bar without a Dock icon (2026-12-17)
- **Owner:** "Add an option to hide teragram from the dock so that it could only show in the top menu bar".
- **Setting:** Settings › Appearance › Menu bar › "Hide from the Dock", off by default, Mac only (`AppPlatform.canHideFromDock`). It takes effect at once, without a restart.
- **How:** AppKit's activation policy, set through JNA on AppKit's own main thread (queued with Grand Central Dispatch, since Swing's thread is not AppKit's): "accessory" has no Dock icon and no menu bar, "regular" has both. `apple.awt.UIElement` is also set before AWT starts, which stops the icon flashing when run from Gradle; the packaged app's launcher starts AppKit first, so there the policy is applied as soon as the window is up and the icon can show for a moment at launch.
- **Behaviour while hidden:** closing the window keeps Teragram running in the menu bar (Open, Upload and Quit are in its icon's menu); opening the window from there brings it to the front. With no menu bar, the window handles the File and Go shortcuts (⌘U, ⇧⌘N, ⌘K, ⌘1–5, ⌘,) itself; a press seen by both the menu and the window is acted on once.

## D-066 · Storage and Telegram cards follow the owner's reference, on frosted glass (2026-12-16)
- **Owner:** "Use this design for the storage and telegram card. Keep the translucent behavior of the background. But the current translucent on the telegram card is cheap take references to make it better" (with a reference screenshot).
- **Storage:** "Total storage" and the file count on one line; the size large (new token `size.text.widget.hero` 36) with its unit small (`size.text.widget.unit` 18); one slim bar of rounded parts with gaps, a tiny share still drawn as a dot; a legend of kinds with sizes. Kind colours stay the file-icon tones (not the reference's orange, blue and lavender) so the card agrees with the Drive.
- **Telegram:** "Telegram", then Saved (or "2 moving", "3 waiting"), then a status line with a dot ("Synced with Telegram", "Syncing now", "Waiting to sync"). A thick ring in the Transfers green round a washed green disc with the glyph, cut by the top right corner; progress starts low on the right, where the corner shows it. This brings back R-15 (label and second line) and R-18 (tinted glass) at the owner's request; the dock-icon tile stays removed.
- **Glass:** the old cards were a flat 64% dark tint with a radial glow in one corner. Now, as on macOS and iOS: the wallpaper behind the card, blurred 32 dp and 1.6x more saturated, under the same dark glass colour, a thin section-colour wash for Telegram (14%), a faint sheen at the top, and a hairline brightest on the top edge. Android before 12 can't blur and gets the opaque glass colour.

## D-065 · The thumbnail tag is the file icon's own badge; SVG gets pictures too (2026-12-16)
- **Owner:** "Show pdf,psd,ai,heic tags like this like they used to be, Only add thumbnail which is the deference. Additionally show thumbnails for svg also" (with a screenshot of a ZIP file's icon badge).
- Replaces D-064's dark scrim tag: the corner tag is now `ExtensionBadge`, the same coloured badge file art draws (its tone from `fileTone`, `codeSm`, `radius4`), so a PDF's tag is red with or without a picture.
- **SVG:** drawn by Skia's SVG renderer on desktop from the file itself (up to 4 MB, decrypted in memory for Vault files), with no resource provider, so an SVG can't make the app fetch anything; a test checks no connection is made. Android has no built-in SVG renderer, so SVG keeps its icon there for now.

## D-064 · Pictures for HEIC, PSD, PDF and AI files, with a type tag in a corner (2026-12-16)
- **Owner:** "Add thumbnail for Heic, PSD, PDF, AI files but on one corner add a tag to mark the file extension".
- **Where the picture comes from.** Telegram's own thumbnail when the message has one. Otherwise the app makes one on this device:
  - **PSD/PSB:** Photoshop's built-in preview (image resource 1036, or 1033 from Photoshop 4), read from the file's first 4 MB only, so a 2 GB PSD costs 4 MB. Without one, macOS's `sips` reads the whole file if it is a single part up to 40 MB.
  - **AI:** Illustrator's XMP preview (`xmpGImg:image`), from the first 4 MB. Without one, a PDF-compatible file draws its first page like a PDF.
  - **PDF:** the first page (PDFBox on desktop, PdfRenderer on Android). Single-part files up to 40 MB only; larger ones keep the icon.
  - **HEIC/HEIF:** Android decodes it itself. On a Mac, Skia can't, so macOS's `sips` makes a JPEG (run without a shell, file path as one argument, owner-only temporary output deleted at once).
- **Vault files:** PSD and AI previews are read and decrypted in memory and dropped when the Vault locks; Vault PDF and HEIC files keep their icon, because they would need a decrypted copy on disk.
- At most two pictures are made at once. A file that can't give one is remembered for the session; a failed read (no connection) is tried again.
- **The tag:** the extension in capitals ("PSD"), bottom-left on Drive's grid tiles and file tiles, on the scrim a video's play mark uses, in `labelSm`. List rows (a 40 dp circle) and small list icons show the picture without a tag, which would be too small to read.
- The PSD and XMP readers parse untrusted bytes: pure functions in core with bounds checks on every length and offset, unit-tested on truncated and hostile input (`EmbeddedPreviewTest`).
- **Gaps:** Windows has no built-in HEIC decoder, so HEIC keeps its icon there, as does a PSD without Photoshop's preview. Android before 9 can't decode HEIC. Attaching these pictures to the Telegram message at upload (so every device gets them without reading the file) is a later change: it touches upload code and needs the SHA-256 round-trip test.

## D-063 · TMDB requests use HttpURLConnection, and api.tmdb.org first (2026-12-16)
- **Owner:** after D-062, "None of these film posters are updated". No TMDB picture had ever been fetched by the app.
- **Cause 1:** `Tmdb` used `java.net.http.HttpClient`. The desktop app's trimmed Java runtime leaves out the `java.net.http` module, and Android has no such API at all, so every lookup threw and was swallowed, and the video's own frames showed instead. Requests now use `HttpURLConnection` (in `java.base`, and on Android), with the same limits: no redirects, a connect timeout, a watchdog over the whole request, and size caps on answers (512 KB) and images (8 MB).
- **Cause 2:** on some networks (seen on the owner's) `api.themoviedb.org` resolves to an address that never answers. `api.tmdb.org` is TMDB's other address for the same API and is tried first; the old one is the fallback.
- Checked by running the packaged app's own `Tmdb` class on a JDK limited to the bundle's modules: the lookup found the film and downloaded its picture.

## D-062 · TMDB's key is built into the app; no key in Settings (2026-12-16)
- **Owner:** "Add TMDB key inbuilt in the app inside rather than an option in the setting".
- The app's own TMDB key comes from `TMDB_API_KEY` in `local.properties` (or the CI secret of that name) and is compiled into `BuildCredentials`; it is never committed. The owner's key moved there from the app's settings file.
- Settings › Playback no longer has a key field, a "get a key" link or a note about keys, and Media no longer asks for one. What stays is the "Show posters" switch, since each title and year is sent to TMDB, and TMDB's attribution line.
- A build made without a key shows no posters and no TMDB settings at all. The old `tmdbKey` setting is ignored and kept only so older settings files still read.
- Like any key shipped in an app, it can be read out of the binary; TMDB issues keys for this use, and it reaches nothing of the user's.
- Replaces D-053's "or your own key".

## D-061 · Storage after the owner's "Total storage" reference (2026-12-16)
- **Owner:** shared a device-storage card and said "Use this card for storage, with translucent glass background. use the exact font size from the reference".
- On the same translucent glass as the other cards: "Total storage" (12), the Drive's size (22, semibold) with "/ 214 files" beside it (16, secondary), one bar split by kind with a hairline between kinds, and a legend of the kinds present (videos, photos, documents, other files): a dot, the name and the size, all at 12, sizes right-aligned in tabular figures.
- The reference's sizes are tokens (`size.text.widget.label` 12, `.figure` 22, `.total` 16), scaled with the user's text size. Telegram keeps its D-060 ring card.
- Replaces D-060's ring on the Storage card.

## D-060 · Storage and Telegram go back to the original ring cards (2026-12-16)
- **Owner:** "Use the Storage and telegram card from the old one from the begining. I didn't like the changes".
- Storage and Telegram are the D-055 cards again: glass lit from the top right in the section's colour (Files, Transfers) and one big ring cut off by the corner. Storage's ring is split by kind; Telegram's fills with the first moving file, shows a clock while changes wait and a check when everything is saved ("Saved / Telegram"). The empty Photos card goes back to the same glow and ring.
- Kept from later rounds: the smaller, lighter titles (D-056), the four titles on one line (D-057) and the order Storage, Photos, Now playing, Telegram (D-059).
- Replaces D-056's tint, D-057's mosaic and grid of days, and D-059's rings and stock card. The wallpaper-colour sampling that only fed D-059's rings is removed.

## D-059 · Storage as rings, Telegram as a stock card, rings in the wallpaper's colours (2026-12-16)
- **Owner:** shared a fitness widget (rings around a white disc) and said "Design storage card like this, with translucent background. The Rings should change colors matching with the background." Then marked a stock widget (name, "updated 5m ago", a big price with its change, a glowing line) and said "Use the marked style widget for the Telegram card." Then: "Change the cards order to Storage, photos, now playing, telegram".
- **Storage:** translucent glass. One ring per kind of file (biggest outermost) around a light disc with the total, set in the card's bottom-right corner. Each ring rises out of the bottom edge and runs over the top; its length is its share, its percentage sits in a bead at its end, and it stops before it would leave the card. The two biggest kinds are listed on the left with their sizes; a card under 240 dp keeps only the rings. An empty Drive shows the four empty tracks around "0 B".
- **Ring colours come from the wallpaper:** the picture behind Home is sampled (a 64 × 64 grid), its strongest hues are picked and lifted to one bright, even tone (`WallpaperTones`, tested), so changing the wallpaper changes the rings. A grey wallpaper gets a quiet blue-grey family.
- **Telegram:** the paper-plane mark, "Saved Messages / Telegram", and "updated" with the newest file's time at the top; a big figure with its change beside it ("+12 vs last month", green when up); a line of saves per day for the last 30 days along the bottom (a three-day average, a soft glow and fill under it, a dashed average), in the wallpaper's first colour. While files move, the figure is how many and the chip says how far the first one is; while changes wait, how many wait.
- **Order:** Storage, Photos, Now playing, Telegram.
- Replaces D-057's mosaic and grid of days.

## D-058 · Previews in their own window, file shortcuts, a photo or picture of your own (2026-12-16)
- **Owner:** "I asked you to open the pdf in a new window but consume the same space as a filemanager consumes, same for photos and everything opens using file manager. But add an option to maximize", "Use space button to show preview files like on macbook", "Add default mac and windows shortcuts like cut, copy, paste etc.", "Instead of only slideshow in photos card, give an option to choose a single photo as default", "In settings add an option to upload wallpaper".
- **Preview window:** PDFs, pictures and text open in their own window over the dimmed screen, the same size and place as the file manager. A Maximize button fills the screen and Restore brings it back; Esc, Space, the close button or a click beside it closes it. On a Mac, a maximized preview starts its title after the window buttons. Phones always show it full screen.
- **Quick Look:** Space on a selected file previews it (pictures, PDFs and text in the window, video and audio in the player, anything else opens Get Info).
- **Shortcuts in the Drive**, each platform's own: Cmd/Ctrl+C, X, V (copy, cut, paste into the open folder), Cmd/Ctrl+A, Delete or Cmd+Backspace (to Trash), Return (Mac) or F2 (Windows) to rename, Cmd+O or Cmd+Down (Mac) or Enter (Windows) to open, Cmd+I (Mac) or Alt+Enter (Windows) for Get Info, Cmd+Up (Mac) or Alt+Up and Backspace (Windows) for the parent folder, Cmd+D to duplicate (Mac only: Ctrl+D deletes on Windows), and the arrow keys to move the selection. Text fields keep their own keys.
- **Copy is free and byte-identical:** a copy is a second entry over the same Telegram messages, so nothing is uploaded again. Deleting forever removes a message only when no other entry still uses it (`SharedParts.releasable`, tested). Folders and Vault files aren't copied this way yet; cut and paste moves them.
- **Home photo:** the photo viewer's pin button shows one photo on the Photos card instead of the slideshow; Settings › Appearance names it and has "Use slideshow".
- **Your own wallpaper:** Settings › Appearance › Wallpaper has "Choose…": a picture from this device (up to 40 MB, one Teragram can decode) is copied into the app's own folder, owner-only, and shown cropped to the screen. Its tile then sits first in the picker; the painted ones stay one click away.

## D-057 · Storage as a mosaic, Telegram as a grid of days (2026-12-16)
- **Owner:** "Redesign the storage and telegram card. This is actually looking shit. With a plain color. As a Ui/ux expert please review the cards first." Review: most of each card was an empty tinted field, the icon tile repeated the dock, "Saved Telegram" said nothing, and the four titles sat at different heights. Three directions were shown (Mosaic, Columns, Dots); the owner chose **Mosaic**.
- **Storage:** clear glass with a mosaic above the figure: one tile per kind (videos, photos, documents, the rest), its area its share, in the kind's colour; the largest takes a full-height column, the smallest two share the last. Every tile keeps at least 8% so a small kind never vanishes; tiles of 12% and up carry the kind's icon.
- **Telegram:** a grid of the last weeks, one rounded square per day, brighter the more files were added that day, today bottom right. The title is what happens now: files moving (with the progress line), changes waiting, or files saved in the last 30 days ("38 saved this month").
- Every card keeps room for the progress line, so all four titles sit on one line. An empty Drive and an empty Photos card show the same quiet tiles on plain glass.
- Replaces D-056's tinted glass and dock-icon tiles.

## D-056 · Home cards lighter; PDFs open in the Drive window (2026-12-16)
- **Owner:** "Decrease the text sizes and font weight on the title cards. Redesign the storage and telegram card I didn't like them. Keep that translucent effect" and "Open pdfs in the file manager window itself instead of full screen. Also while full screen the title clips under the action buttons on the top left".
- Card titles use the title size (21) at medium weight instead of the 27 semibold headline.
- Storage and Telegram drop the big corner rings: frosted glass tinted with their dock colour (Files, Transfers), the section's dock icon at the top, and one slim bar under the figure (Storage: split by kind; Telegram: the first transfer's progress). Photos with no pictures uses the same treatment.
- In the Drive, a PDF opens in place of the file list, inside the Drive window, with the sidebar kept; Esc or the close button goes back. Elsewhere (search) the reader still covers the app, and on a Mac its title starts after the window buttons.

## D-055 · Home cards speak in colour, not sentences (2026-12-16)
- **Owner:** keep the four cards in one row, but redesign them after their references (a NASA Apollo card, travel cards whose photo melts into its own colour, a Spotify-style widget, iOS music widgets): "Instead of so many texts bigger texts sizes keep necessary stuffs, keep it low. Try to implement with colors of graphics or something rather than long paragraphs".
- **Now:** every card has one big title (headline size) and at most one small word after it.
  - **Storage:** a large ring cut off by the card's top right corner, split by kind (videos, photos, documents, everything else in the Files orange), on a glass card lit in the Files colour. "71.2 GB stored".
  - **Telegram:** the same ring in the Transfers green: full with a check when saved, filling as the first file moves, empty with a clock while changes wait. "Saved", "2 moving", "3 waiting".
  - **Now playing:** the still edge to edge; its foot melts into a blurred copy of the picture (its own colours) under a light shade; title, a thin progress line and a solid round play button.
  - **Photos:** the slideshow, the same melted foot, "544 Photos". No button: the card is the button.
- Cards are 176 dp tall (was 146) so the art has room. Same layout rules as D-052: four in a row, 2 + 2 when narrow, one column at large text on phones.
- **Removed:** the label row and second lines, the icon badges, the Resume / See all pills (recorded with `engine.py removed add`).
- **No new colour tokens:** the colours are the dock's section tones and the file-kind colours already in the system (the Compose export is at its 124-colour limit).
- **Verified:** renders at desktop, narrow, phone, tablet, 200% text, worst-case and empty data. **Not yet:** on Android and Windows devices; blur is skipped on Android 11 and older (the shade still carries the title).

## D-054 · The player opens on the click, with a spinner until the film plays (2026-12-16)
- **Owner:** "Also open video player right after clicking the video, without any lag. Then create a loading icon inside the player until the video loads, Donot create delay to open player otherwise people think the app is crashed"
- **What was slow (desktop):** the mpv player was made while the player view was being drawn, on the UI thread, and the first one of each run loads mpv's native libraries. Measured with `:app-desktop:smoke` on the owner's Mac: **4.3 to 10.2 s** to load them, 46 to 56 ms to make a player once they're loaded, and 200 to 270 ms from asking to play to the first frame. So the window froze for seconds on the first film of each run.
- **Why the load was slow:** left to itself, mediamp copies its ~50 MB of libraries into a new temp folder on every launch (and never removes it: seven 49 MB folders had piled up), and macOS checks every new library file. Seen live after the first fix (2026-12-16): the background load took 10.7 s, and the Finder drive, which loads its own native library at the same moment, mounted after 10 s instead of 0.3 s.
- **Now:** `MpvRuntime` points mediamp at a fixed folder in the app's data folder (`mpv-runtime/<mediamp jar>-<arch>`). The first run copies the libraries there (about 11 s, in the background); every later run loads them in place in **38 ms** (measured with `:app-desktop:smoke`, two runs). A folder without its "complete" mark (a copy cut short) is copied again; an older mediamp version's folder is removed. The load starts in the background when the app starts; a film clicked before it finishes waits for it off the UI thread instead of starting a second load. The player is made off the UI thread; until it's ready the player already shows its dark stage, Back, the title and the loading mark, and Esc closes it. The mark stays until the film plays, as before. A player made after the window closed is still closed, not leaked. The log gives "mpv loaded in … ms" and "made in … ms" (no file names).
- **Android:** ExoPlayer is made in milliseconds, so nothing changed there except Media3's buffering spinner, which `PlayerView` hides by default: it now shows from the first moment and whenever the film buffers.
- **Verified:** the timings above; the background load live in the owner's app (10.7 s with the temp folder, before the fixed folder). **Not yet:** the fixed folder live (needs two restarts: the first copies), clicking a film in the owner's app, Android on a device.

## D-053 · Teragram's own TMDB key, so posters work without setup (2026-12-16)
- **Owner:** "I'll give you an TMDB key, use that in the app itself instead of everyone adding their own key"
- **How:** the key comes from `TMDB_API_KEY` in `local.properties` (or the CI secret of that name) and is generated into `BuildCredentials` with the Telegram credentials; it is never committed. A build without it behaves as before (D-043: each user adds a key).
- **With the key built in:** posters are on for everyone. Settings › Playback › Posters from TMDB has a **Show posters** switch (on), says what goes to TMDB (only each film's or show's title and year), and keeps an optional field for the user's own key, which wins when filled (their own rate limit). Media's "Add your TMDB key" prompt no longer shows.
- **Privacy:** titles now go to TMDB without the user doing anything, where before they went only after the user pasted a key. That is the owner's call here; the switch turns it off, and nothing else leaves the device (SECURITY.md TG-P4-13).
- **The key isn't secret:** anyone can read it out of the app. TMDB issues free keys for exactly this use and limits requests per address, so the risk is someone using Teragram's key in their own app; the fix then is a new key in the next release.
- **Verified:** builds with and without a key; Settings rendered both ways. **Not yet:** a build with the owner's real key (it isn't in `local.properties` yet).

## D-052 · Home's Now playing and Photos cards after the owner's media-card reference (2026-12-16)
- **Owner:** "Use this reference for Now playing and Photos card" (a dark card: picture edge to edge with large corners, a dark fade at the foot, round translucent buttons at the top, bold title bottom left, a translucent pill with icon and label bottom right). Then, on the first version: "Keep 4 card layouts as before. Merge the telegram and transfer card. In the Now playing card remove the continue playing word, people eventually understands it. Remove the time code under that only keep the progressbar. In the photos card instead of Photos then number of photos use a single title with "325 Photos". Remove the time under that"
- **Both cards** share one picture card: the picture edge to edge under a light shade that deepens at the foot, a round frosted badge with the section's icon top left, a bold title bottom left, and a frosted pill on the right that names the action (Resume, See all). The whole card is the button. Where the card is narrow or the text large, the pill shows only its icon, so the title keeps its room.
- **Now playing:** the still, the title (and "S1 E3" for an episode), Resume, and the progress along the bottom edge. No "Continue watching" label and no time left (owner). Supersedes the round Resume button of D-049 (R-10's replacement).
- **Photos:** the slideshow of the newest (still under reduced motion), one title ("325 Photos", or "No photos yet"), See all.
- **Four cards in a row, as before:** Storage, Telegram, Now playing, Photos. Transfers is folded into Telegram: while files move it shows how many, the first one's meter and name; then changes still waiting; otherwise "Saved". It opens Transfers. Where four don't fit they go 2 + 2, never 3 + 1.
- **The frosted white** uses the light glass line colour (`surface.glass.line.strong`), doubled on hover. A dedicated colour token was tried and backed out: the Compose export puts every colour in one constructor, and at 125 colours the JVM refuses to load the class (ClassFormatError). Reported to OpenDesigner.
- **Verified:** renders at desktop, narrow, tablet, phone, 200% text, worst case and empty. **Not yet:** the owner's live app, Android on a device.

## D-051 · The owner's brand art for every icon and the name (2026-12-15)
**Status:** Accepted (owner supplied the art: "This is app icon, use same as favicon, the transparent icon is for the mac's top bar… use them in wherever necessary for app's branding").
- **Source art** lives in `brand/`: `Icon.svg` (the app icon), `Transparent Icon.svg` (the menu bar mark) and `Wordmark.svg`. They replace the code-drawn `app-desktop/icons/teragram.svg` and its small variant, and the Lucide cloud in the tray and Android launcher.
- **How icons are made:** `brand/render-masters.sh` draws the SVGs with macOS's own renderer (they hold embedded art, filters and clip paths that Skia's SVG support doesn't draw), once on white and once on black; `./gradlew :app-desktop:icons` recovers the transparency from each pair and writes every icon. Masters are committed so other machines needn't run the script.
- **Where each goes:** macOS `.icns` (tile inset on Apple's 824-in-1024 grid, so it matches other Dock icons), Windows `.ico` and Linux PNG (full tile), the window icon, the web client's favicon and Apple touch icon (full tile), Android's adaptive icon (orange gradient background, ring and arrow foreground at 88 of 108 dp so a round mask never cuts the arrow, their solid shape as the themed icon), and the Mac menu bar: the transparent mark as a template image, tinted by macOS. It is drawn from outlines (`MenuBarMark`: the icon's ring, its own clip and its arrow), because a bitmap handed to the tray came out soft in the menu bar (seen live 2026-12-15). Other systems' trays show the full icon.
- **The name:** the wordmark, drawn from its outlines in the text colour, replaces the plain "Teragram" title on sign-in and heads About, with the app icon above it. Its height is the new `size.wordmark` token (24 dp). It does not return to Home's corner (R-11).
- **Updated art (2026-12-16):** the owner sent a new `Icon.svg` (its gradient now starts at a deeper coral, #e86f4d, instead of #fd9c3e). Every icon was made again from it, and Android's background gradient follows.
- **Verified:** the menu bar mark live (white, menu-bar height; the first, bitmap version was soft), the About page render, the installer `.icns` in the built app. the outline version live in the menu bar, as sharp as the system icons beside it. **Not yet:** the Dock (hidden on the owner's Mac), sign-in, Android launchers and Windows.

## D-050 · The Drive in Finder as a network drive, with an upload cache (2026-12-15)
- **Owner:** "Now I want this drive to connect to my finder or filemanager. So that I could directly save or copy my files. The plan is create a cache folder. The copied files should be instanty move to Terragram in finder and upload in the background one by one. After uploaded completely delete the file from cache" · "I mean I want to connect it like a local drive like we do while when we connect using network drives"
- **Owner, on the first try (Finder showed "127.0.0.1" under Locations, then a second Teragram folder inside it):** "If a new person installed this app, How can he connect to his finder or file manager. The process should be easy. Also instead of listing name as 127.0.0.1 the name should be "Teragram" Inside that directly show folders no need for another teragram folder" · chose "Teragram folder (Recommended)" over keeping it under Locations.
- **How:** a small WebDAV server inside the app (RFC 4918, class 1 and 2) on 127.0.0.1 and a random port. Every request must carry a random per-run password (HTTP Basic); the address holds no secret, because the mount table shows it to every account on the Mac. The app mounts it through macOS's NetFS framework, handing over the password in memory (never on a command line, in the address or in the Keychain), as a folder named **Teragram in the home folder** that opens straight onto the Drive's folders. It is mounted "nobrowse", so no "127.0.0.1" server entry appears in Finder and Spotlight doesn't index it. Nothing to set up: it is on by default and mounts after sign-in once the Drive has loaded; the first time, a notification says where it is and to drag it into Finder's sidebar to keep it there. If ~/Teragram already holds the user's own files, the drive mounts under Locations instead. It is ejected on quit, sign-out and when turned off (never waiting more than 20 s); the empty folder stays, so a sidebar shortcut keeps working across runs (checked live: quit took 4 s, the shortcut survived a relaunch). The app never touches the folder's path while macOS is taking the mount down: a first version that removed the folder hung there for good. Closing the window keeps the app (and the drive) in the tray. Settings › Storage turns it off and has Show in Finder.
- **Why not a File Provider extension** (how Google Drive does it): it needs a signed native app extension, which this unsigned Kotlin build can't ship yet. WebDAV needs nothing installed and no signing. Kept as a follow-up.
- **What Finder can do:** browse the Drive, open files (streamed from Telegram, ranges supported), copy files in, make, rename and move folders and files, and delete — to Teragram's Trash, never for good. Vaults and the Trash aren't on the drive. Copy within the drive is refused (a copy would share Telegram parts between two files).
- **The cache (the owner's plan):** a file copied in is written to `accounts/<id>/drive-inbox/` (app-private, not purgeable) and shows in Finder at once. Uploads then run **one at a time**, each after the copy has settled (3 s, Finder's lock released). The cached copy is removed only once the Drive has the file's record and Telegram has confirmed it (not on "saved; waiting to sync"). Failed uploads keep their copy for Retry; Cancel drops it; a restart resumes without sending twice. A file saved over an existing one keeps the old version until the new one is up, then moves the old one to the Trash. A copy into a folder deleted meanwhile lands in /Recovered. Sign-out moves anything still waiting to Downloads.
- **Finder's own files** (.DS_Store, "._" AppleDouble, Spotlight markers) live in memory for the session and are never uploaded. Hidden files (".gitignore") are real data: they upload too, after a minute rather than 3 s, so a safe save can rename its temp file first. An app's working files ("~$" Office owner files, ".sb-" safe-save temps, ".~lock." files) stay in the cache until their app removes them and are never uploaded. Nothing with bytes in it is ever dropped by the cache on its own; a cache folder whose record was lost uploads to /Recovered. Hidden folders are refused only at the top, where one would become a Telegram channel; inside a folder they are real data (a project folder copied in had one, and refusing it stopped the copy with "you don't have permission", 2026-12-15). The system's own folders (.Trashes, .Spotlight-V100, .fseventsd, .TemporaryItems) are refused everywhere.
- **Finder's previews:** Finder reads pieces of files to draw previews while it keeps a long read of the same file open in the background. With the players' rule (only the newest stream may steer Telegram's single download of a file), those small reads waited behind the long one until they timed out, a minute each, and a folder could look empty meanwhile (seen live, 2026-12-15). Reads through the drive now take the download over when they start waiting; players keep the newest-wins rule. Test `aFinderPreviewReadIsNotStuckBehindALongBackgroundRead` fails without the change.
- **Finder copies that stopped with error -8062** (owner, 2026-12-15, copying a folder tree of 74 folders). The failing request wasn't in the log, so it is not proven which one the owner hit. Most likely:
  - **Seen live and fixed:** when a file couldn't be read from Telegram, the server closed the connection without an answer. macOS's WebDAV client then asked again at once, thousands of times a minute (the owner's log has thousands of instant reads at the moment the copy stopped; about 2,800 closed connections were counted in a later stall), and every read and copy on the drive waited behind it. A read that fails before its answer has started now gets 502 and is logged by error type. Test `aFileTelegramCantGiveIsAnsweredNotDropped` fails without the change.

  Also fixed, and the next refusal will be logged:
  - Reproduced in a test and fixed: at most 16 requests ran at once and the 17th had its connection closed. Requests beyond the workers (now 48) wait their turn. Test `aCopyWaitsItsTurnWhileFinderReadsMoreFilesThanThereAreWorkers` fails without the change. In a live stress test the server never saw more than 8 connections, so this may not be what the owner hit.
  - Suspected from the code, not reproduced: a new folder could look missing for a moment. The sync engine applies it at once, but the state Finder reads follows a step later; if the send failed fast (it waits in the outbox), making the folder answered 500 or the next file into it 409. Making a folder now waits (at most 3 s) until it shows. No unit test: DriveService needs a Telegram session.
  - Known, not fixed: macOS's WebDAV client sends only a few requests at a time (8 seen). Many reads of videos not yet downloaded (Finder drawing previews of a large folder) each wait up to a minute, and everything else waits behind them, a copy included. Seen live with 60 cold reads at once.
  - The drive logs every refused or slow request: method, status, the kind of name (item, hidden, system file) and time, never a path or name. Reads are no longer logged one by one (they filled the log in minutes).
- **No free-space figures** (2026-12-15). Every start took 90 s from launch to mounted. The system log showed why: when a server reports quota properties, macOS asks the drive for its free space while it is still mounting, the WebDAV client can't answer from inside the mount call, and the kernel waits out its 90 s timeout ("webdav_sendmsg: sock_receive() timeout. vnop: 15", the free-space request). The drive no longer reports quota: it mounts in under a second, and Finder shows "Zero KB available" but still copies (checked live). Setting `TERAGRAM_DAV_TRACE=1` logs every request (method, status, kind of name, time; never a name) for debugging.
- **Gaps:** if the app crashes, ~/Teragram stays mounted to a dead server until the next launch ejects it (or a restart), and anything reading it meanwhile can wait. Files put into the empty ~/Teragram while the app isn't running stay on the Mac, and the next launch then mounts the drive under Locations, where Finder shows the server's address instead of "Teragram". Windows (the same server works with "Map network drive", but WebClient caps files at 50 MB by default) and Android (would be a DocumentsProvider) aren't wired. macOS's WebDAV client may read a whole file before an app shows it, so films still play best inside Teragram.

## D-049 · App icon with its name, a streaming-style Continue watching, photos cropped on the subject; v1 tools leave Settings (2026-12-15)
- **Owner:** "Not app icon like this. Show it as a proper icon with name under it like every app shows." · "Redesign the Continue watching card like a continue watching widget, take references." · "In the photos card show the main areas of the photos accordingly instead of centre align (eg: face or the subject in the middle)" · "Remove Encrypted V1 Files and Rename TD to TG from settings."
- **App icon:** the full icon with "Teragram" under it, in the same tile as Home's folder shortcuts, in Home's top-left corner below the traffic lights; wide windows only (the corner is free there). It opens Settings › About. The small mark beside the traffic lights is gone (replaces that part of D-045).
- **Continue watching** follows the TV and streaming apps' widgets (Apple TV's Up Next, Netflix's row): the still edge to edge and sharp, a fade at the top for the label and at the foot for the title, "S1 E3 · 19:05 left" for episodes, a light round Resume button, and the progress along the card's bottom edge.
- **Photos card:** each picture is cropped on its subject. A pure function (`FocalPoint`) finds it on a 64 px copy: skin-coloured detail first (faces, upper part of it), else detail in general, with a gentle pull to the middle; no model, nothing leaves the device.
- **Settings › Import** keeps Saved Messages and Import folders. "Encrypted v1 files" and "Rename [TD] channels" are gone; the rename (D-046) is withdrawn entirely, and v1 decryption stays in core without a button.

## D-048 · Home: centred shortcuts, a small +, cards that show pictures; Trash at the bottom (2026-12-15)
- **Owner:** "Move the homescreen shortcuts to centre align and a small + icon on the next to it… Hide transfers all done card. Redesign the continue playing card by adding the movie thumbnail in the back as little blurred. Redesign the photos card by slideshowing photos. Move the trash to bottom left corner."
- The folder shortcuts are centred; a small round + after the last one makes a folder (replaces the New folder tile).
- The Transfers card shows only while something is moving.
- Continue watching has the film's still (or its TMDB backdrop) blurred behind it, under the scrim token, so the text keeps its contrast where blur isn't drawn (older Android).
- Photos cycles through the 12 newest pictures, one every 5 s (new token `component.slideshow.duration`), and stays still under reduced motion.
- Trash is pinned to the bottom of the Drive sidebar (desktop and the phone drawer).

## D-047 · Settings: categories on the left, one page at a time (2026-12-15)
- **Owner:** "The settings page is a one large scroll as of now instead of adding proper setting. Create a plan about what are all the settings that can be included in an app like this."
- The plan is [SETTINGS.md](SETTINGS.md): every setting an app like this could have, marked Built or Planned. Only built ones appear; planned ones wait for the owner's yes.
- Layout follows macOS and Windows Settings: icon and name per category on the left; the page on the right has its rows in rounded groups (name and help on the left, control on the right). On a phone the list fills the screen and a page opens with a back arrow.

## D-046 · Rename the owner's "[TD]" channels to "[TG]" (2026-12-15) · withdrawn by D-049
- **Owner:** "rename the old [TD] channels to [TG]".
- Settings › Import › Rename does it on request (never on its own). Only channels the user created; only the title changes, so posts, members and v1's description marker stay. Delete folder still decides by Teragram's description marker, never by the title, so renaming makes nothing newly deletable.
- Teragram v1 finds its folders by "[TD]" or by its description marker, so v1 may still list them by the marker; if it doesn't, that is the cost of the rename.

## D-045 · Films play inside the main window; no white title bar (2026-12-15)
- **Owner:** "Don't play the movie as a seperate window. Play the movie in the media page itself." and "Why the header bar is white? Blend it with the app color itself no need for extra header bar." Also "Add app icon on the top left corner of the app."
- The desktop player is a layer over the app in the main window, with a Back button; F and the full-screen button make the main window full screen; Esc leaves full screen, then the player. Closing the window to the tray ends playback.
- On a Mac the title bar is transparent over the app (full-window content), native bars use the dark appearance, and the app's icon sits just right of the traffic lights (they own the corner itself). Windows keeps its normal title bar for now (gap).
- Start-up: mpv probes less before the first frame (MP4 and others; Matroska uses mpv's own reader). The log now records how long a film took to start and where the player read, as byte offsets only, to find what the rest of the wait is.

## D-044 · Photos: drawable formats only, masonry, rotation that syncs, folders kept out (2026-12-15)
- **Owner:** "Hide unsupported formats from appearing in photos section (In this case, .NEF Files cannot be previewed here so avoid them). In photos add option to rotate. And stays like that… Also use pinterest like layout for photo showcasing (Only photos hide labels). Allow option to hide particular folders from appearing in photos in the settings section."
- Photos shows only pictures the app can draw (JPEG, PNG, GIF, WebP, BMP). RAW (NEF, CR2, ARW, DNG) and HEIC stay in the Drive, untouched.
- The Photos tab is a masonry wall: each picture at its own shape (very tall or wide ones cropped a little), no month headings. Videos keep the square grid.
- **Rotate** in the viewer (button or R) turns a photo a quarter clockwise. It's a manifest op (`rot`), so it holds on every device; the file never changes. Thumbnails everywhere use it. Old builds skip the op.
- **Settings › Photos** lists every folder holding pictures with a switch; off keeps that folder and its subfolders out of Photos and Home's Photos card.
- **Undo toasts** leave after the toast time (4 s) and sit in the bottom-right corner on desktop (owner: "Hide that few seconds after showing, Show that in a corner").
- **Drag and drop:** files from Finder/Explorer drop anywhere on the window (Compose's drop target; the old AWT one never saw drops over the canvas), with an overlay. Inside the Drive, dragging items onto a folder tile or a sidebar folder moves them, with the Move dialog's Vault rules.

## D-043 · Posters from TMDB with the user's key (2026-12-15)
- **Owner:** "Connect TMDB for movie posters" (MED-11).
- Settings › Playback takes the user's own TMDB API key or read token; empty means off. Media tiles and the billboard then use TMDB backdrops, falling back to the video's own frame.
- Only the cleaned film or show title and year are sent to api.themoviedb.org; images come from image.tmdb.org. Answers (misses too, retried after a week) and images are cached on disk, so a title is asked about once. The TMDB credit line is shown under the key field, as TMDB's terms require.

## D-042 · One confirmation to delete a folder; deleted channels go to a Recycle Bin channel first (2026-12-15)
- **Owner:** "Till continue is enough. No need for the next." and "Create a backup channel named Trash or something. When a folder is deleted in telegram all the files from that channel should be forwarded to this … and deleted completely from the channel before deleting the channel itself."
- Delete folder asks once (supersedes D-041's two steps).
- A deleted folder's own "[TG]" channel is emptied into **Teragram Recycle Bin**, a private channel made on first use: every post is forwarded (the same files, not re-encoded), each forward is confirmed, then the posts and the channel are deleted. If any forward fails, the channel stays and the job is tried again on the next start. A restart never forwards a post twice: posts already in the Bin from that channel are found by their forward origin. Channels Teragram didn't make are never deleted.

## D-041 · Import folders by picking channels; folders delete after asking twice (2026-12-15)
- **Owner:** "Instead of Import Teragram V1 Folders add An option to Import folders and let the user decide what are all the folders to upload. In the file manager and an option to rename or delete folders. Just double ask before delete".
- **Settings › Import › Import folders** replaces "Teragram v1 folders". It lists every channel the user is in, with a search, and imports the ones ticked as top-level folders, linked in place the D-040 way (new posts keep arriving). Teragram v1 / Telegram-Drive channels are marked "Teragram v1" and start ticked; "[TD]" comes off the folder name. v1 folders now land at the top level instead of under a "Teragram v1" folder, and v1's encrypted files are still left out (Encrypted v1 files brings those in).
- **Folders in the Drive** have Rename, Move to Trash and **Delete folder…** in their menu: right-click a folder in the view or in the sidebar. Delete asks twice: first what leaves the Drive (with the item count), then that it can't be undone. It removes the folder everywhere; files Teragram uploaded are deleted from Telegram, and posts linked from other chats stay. A "[TG]" channel Teragram made is deleted too, but only when its whole history, paged to the end (TDLib can return short pages), holds nothing but Telegram's own service messages; any doubt keeps the channel, so no post is ever lost. A Vault, or a folder holding one, doesn't offer Delete here; Vaults keep their own warnings in the Trash.
- **No twins:** a channel whose files are already in the Drive (from the old v1 button or an earlier import) shows as "Already a folder" and can't be ticked again. v1's encrypted files go next to the plain ones when the channel was imported this way.

## D-040 · Folders can be Telegram channels; Media shows the Movies channel (2026-12-15)
**Status:** Decided by the owner. It extends D-004; it does not replace it.
- **Owner:** "While installing app the app should create a seperate channel for movies which is used for viewing in the ott like library. Only the contents inside the movies channel should be visible inside it. ( Or else add an option to link more channel ). Either Create new channcels as folders (Remove the TD at the end and replace with TG). Also add an option to link existing channels as folders".
- **The manifest stays the source of truth.** Nested folders, instant moves and renames, Vaults and the Trash work as before. A folder can now also carry a Telegram channel:
  - **New top-level folders** get their own private channel named "Name [TG]" (marker `teragram:folder:v1`). Uploads into the folder or any folder inside it go to that channel. Renaming the folder renames the channel. Subfolders don't get channels of their own, which keeps well under Telegram's limit on how many channels an account can create. When Telegram won't make the channel (offline, limit reached), the folder is an ordinary one in the Storage channel.
  - **A Movies channel** ("Movies [TG]", marker `teragram:movies:v1`) is made at setup, and on the first start after this change for Drives set up earlier, together with a Movies folder bound to it.
  - **Link a channel** (Drive › New, and Media › Add a channel) shows any channel the user is in as a top-level folder. Its files are linked in place, like an import: nothing is copied or changed. Uploads go to a linked channel only when the user created it and it is private; a public channel would send every upload to its subscribers, so uploads into its folder go to the Storage channel.
  - **New posts show up by themselves.** At start-up and while the app runs, files posted or forwarded into a channel folder from Telegram are added to that folder, linked in place. That includes films forwarded from the Teragram Storage channel (one-part files; a single part of a split file can't stand alone). Each device remembers the newest post it has brought in, so a file deleted for good usually stays gone; on a new device, a deleted file that was the channel's newest post can come back.
- **Media shows only library folders:** the Movies folder, plus any folder marked "Show in Media" (folder menu) or added with Media › Add a channel. Videos elsewhere in the Drive no longer show in Media. Photos are unchanged.
- **Safety (RULES.md §2):**
  - Delete forever removes messages only in the Storage channel or in channels the user created, checked against Telegram at that moment. Posts in channels other people run are never deleted, and no channel is ever deleted.
  - A channel folder can't become a Vault, and a Vault never posts to a channel.
  - An upload records its channel when it's queued, so a retry looks for its parts where it sent them.
- **Moving a file between folders doesn't move its bytes:** it stays in the channel it was uploaded to. The owner can ask for a "move the message too" option later.
- Old builds ignore the new fields and the new `lib` op: they show channel folders as ordinary folders.

## D-039 · Drive selects like Finder; Media is a streaming library (2026-12-15)
- **Owner:** "No need for single clip to selection, act like a normal finder app." and "The Movie page should feel like a proper ott platform. like the TM Player app."
- **Drive on a desktop (Mac, Windows) works like Finder:** no check circles and no floating selection bar. A click selects (the icon gets a grey backdrop, the name an accent pill), a double-click opens, Cmd/Ctrl-click adds, Shift-click extends, and dragging a box from empty space selects what it touches (with Cmd/Ctrl or Shift it adds). The right-click menu and the keys (Delete, Cmd/Ctrl A, Esc, Enter) act on the selection. Phones and tablets keep Space's touch model: tap opens, a long press starts selecting with checks and the selection bar.
- **Media is a streaming library:** a full-bleed billboard that cycles through up to five titles (what you're watching first, then what's new) every 8 s and pauses on hover and with reduced motion; rows of 16:9 tiles (Continue watching, Recently added, Shows, Films and videos) that grow a little on hover, with arrows at the row's ends; a show page with its own billboard, Up next, a season switch and an episode list.
  - A video Telegram has no frame for (a file stored as a plain document, like a screen recording) gets a drawn title card from two of the file-kind tones, never an empty grey box. A real frame at upload time is still a follow-up.
- **Clean room:** TM Player is GPL-3.0 (RULES.md §1). Only the idea of a streaming-app library was taken; no code or assets were read or copied.
- A player window opened outside the main theme crashed after the system-font change (D-038) because the type styles had no default; they now fall back to the system font.

## D-038 · An exact copy of Space: Files, Photos, the system font and Space's motion (supersedes parts of D-022, D-036 and D-037)
- **Owner (2026-12-15):** "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc." Then: "Also the animations".
- **Type:** the system UI font (San Francisco on macOS, Segoe UI on Windows, Roboto on Android) at Space's sizes, weights, line heights and tracking. This supersedes D-036's Host Grotesk, Light (300) text and SemiBold headings, and D-037's 48 px SemiBold greeting: it is now Space's 54 px Regular at -0.03em. The bundled Host Grotesk files are removed from the app; the web test client still self-hosts it.
- **Files (Drive):** Space's Files window. A 228 dp sidebar (Recents, Starred, Offline, Drive, the top-level folders, Trash; a slide-in drawer on phones), a 60 dp head bar with Up, breadcrumbs, a search field that widens on focus, icons/list, sort, New (a menu) and Upload (a menu: files or a folder). Icons view is the default: 124 dp tiles with Space's page-shaped file art and a coloured extension badge; list view has Space's columns (name, added, size, kind; kind hides under 760 dp, the date under 500 dp). Folders first, natural order. A click selects, a double-click opens, shift and Cmd/Ctrl extend; on touch a tap opens and a long press selects. A floating selection bar pops in with Download, Rename, Move, Trash and More. Sort and sort order are saved in Settings.
  - **The detail column (D-022) is gone:** Get info in the item menu opens the details dialog instead, as in Space.
  - Dates read as Space's do: "Just now", "5 min. ago", "Today, 9:41 AM", "Yesterday, ...", then "Dec 3" (with the year when it isn't this year).
- **Photos:** Space's Photos window: a head bar with a Photos/Videos switch and Refresh, a square grid (132 dp cells, 88 on phones) under sticky month headings with a count, a slight zoom on hover, 240 at first then "Show more" in steps of 480, and a count at the foot.
- **Search** is Space's palette over whatever is open (620 dp wide, 12% down, radius 20, a 60 dp field), with Up/Down/Enter/Esc. It keeps the type filter (SRC-3) as a row of small chips.
- **Transfers and Trash** use the same 60 dp head bar.
- **Motion:** Space's curve `cubic-bezier(0.22, 1, 0.36, 1)` everywhere. A window rises 26 dp (40 on phones) from 0.975 scale over 0.45 s while its layer fades in over 0.3 s; Home behind it zooms out to 0.965, blurs 10 dp and fades; closing falls 18 dp to 0.98. On phones the dock slides away while a window is open. Home rises in on load: the head, then the widgets 40 ms later, then the apps. Buttons press to 0.97; the dock icon lifts 2 dp on hover; the selection bar and the palette pop in.
  - **Reduced motion** (macOS Reduce motion, Android animations off) turns all of it into fades only.
- **Values** come from tokens added to the design system with the owner's quote (`opendesigner/decisions.md`). The few Space proportions with no token type (home zoom, the 9% and 12% offsets, file-art proportions, the easing curve) carry `od-ignore` reasons and wait for the owner's approval in `engine.py review`.
- **Still open:** dark only (D-037) or light mode back.

## D-037 · The Space look: wallpaper, dock and windows (supersedes the look of D-035 and D-036)
- **Owner (2026-12-15):** "Create a restrore point for this ui. Go to my git and look for the poject named space that I did. Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- **Restore point:** branch `restore/ui-soft-blue-2026-12-15` at commit 3a77f72 holds the "soft blue cloud" app (D-035, D-036) exactly as it was, generated tokens included. Local only.
- **Source:** Space is the owner's own MIT project, so its look is copied directly (RULES.md §1 covers TMPlayer and Teragram v1 only). Only the look and layout come over: every Teragram feature, string and rule stays.
- **What changed:**
  - Home is a desktop: a wallpaper, a greeting with the date and time, a glass search pill (⌘K / Ctrl K), glass widgets (storage, transfers, Continue watching, photos, sync) and the top-level folders as app icons. It has no sidebar or rail.
  - A dock at the bottom with Home, Drive, Media, Photos, Transfers and Settings as coloured app icons, plus Search. On phones it replaces the floating footer (D-034) and hides while a window is open.
  - Every section opens as a window over the blurred Home (full screen on phones), with a close button; Escape and Back close it.
  - Drive has Space's Files sidebar: Recent, Starred and Offline views across every folder, the Drive and its top-level folders, then Trash. Wide windows keep the detail column (D-022).
  - Settings lists its sections beside one card per section; a click brings that card into view.
  - Folders are Space's orange folder, the Vault a grey one with a lock.
  - Toasts are dark panels with a hairline.
- **Colours:** Space's warm near-black palette with its orange accent `#ff8a3d` (dark text on it). Recorded in `opendesigner/decisions.md`. Two borders were raised to pass the 3:1 floor (`#777274`, danger `#c85a5c`).
- **Dark only:** the app now always uses the dark theme, as Space does. The Appearance setting (System, Light, Dark) is replaced by a wallpaper picker: Ember, Dusk, Tide, Moss, Dune, Graphite. The light tokens still exist and build; they are just not used. Open question for the owner: keep dark only, or bring light mode back.
- **Wallpapers are pictures,** not tokens: six 1600 × 1000 JPEGs rendered from Space's own CSS (gradients, vignette and grain). As colour tokens they pushed the generated `DsColors` class past the JVM's limit on constructor parameters (`ClassFormatError: Too many arguments`), so the 31 wallpaper colour overrides were taken out of `opendesigner/state.json` again. Their entries stay in `opendesigner/decisions.md` (it is append-only).
- **Kept from the owner's earlier rules over Space's own:** Host Grotesk only, headings 600 at -0.02em, Light (300) text, tabular figures, no middle dots (D-036). Space's 54 px Regular greeting is 48 px SemiBold here.
- **Removed:** the sidebar and rail (D-035), the floating footer (D-034), the blue storage card and Home's Recent/Starred/Offline tabs (Recent, Starred and Offline now live in Drive's sidebar). Import stays in Settings.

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
