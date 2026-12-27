# Changelog

All notable changes to Teragram are recorded here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added
- **Project documents:** README, PRD, PLAN, architecture, decision log, design brief, product summary, rules, testing strategy, security, privacy, third-party notices, agent notes.
- **Phase 0 foundations:**
  - Kotlin Multiplatform project (`core`, `ui`, `app-android`, `app-desktop`).
  - TDLib session with QR, phone, code and 2FA sign-in (not yet run against Telegram).
  - Streaming from partially downloaded Telegram files through a loopback HTTP server into mpv (desktop) and ExoPlayer (Android); verified offline against a fake TDLib.
  - Plain spike UI listing Saved Messages videos.
  - Web test client (`webapp/`, TypeScript + mtcute): Telegram sign-in, Saved Messages videos, Service Worker streaming with seeking. Telegram accepted the API credentials and issued a live QR login token.
  - Native smoke test: TDLib + mpv on macOS arm64.
- **Phase 1 start:**
  - Manifest core: Drive op-log (create, rename, move, star, tags, trash, restore, purge), replayed by Index-channel message ID. Includes cycle and orphan protection, a `Recovered` folder, the wire format for ops and file captions, and node ids.
  - CI workflow for Android, macOS, Windows and the web client.
  - Manifest sync: `DriveSync` with optimistic changes, server-order replay and an offline outbox. Teragram Storage and Index channels are found or created on request, and ops are sent and read over TDLib.
  - Spike Drive screen to test folder sync live.
- **The app (delegated build):**
  - Design system from OpenDesigner, with a Compose theme.
  - Sign-in and first-run setup; Home, Drive, Media (theatre), Photos, Transfers, Trash, Search, Settings.
  - Uploads (split, hashed, resumable) and downloads (verified).
  - Desktop mpv player and Android ExoPlayer player with resume, tracks and next episode.
  - Saved Messages import, cache limit, Android background transfers.
  - Demo mode and a screenshot renderer.
- 108 unit tests in total, including SHA-256 round trips for split uploads.

- Import from Teragram v1 folders; batched manifest changes (many files per Index message).
- Text and code preview; audio plays in the player; desktop video thumbnails with FFmpeg; menu bar and keyboard shortcuts.
- **First live round trip:** sign-in, Drive setup, a folder and two uploads, confirmed in Telegram.

### Added (2026-12-01, continued)
- **Player:** a downloaded-range line under the seek bar (desktop).
- **PDF preview** in the app: PDFBox on desktop, the system renderer on Android.
- **Offline pins:** keep files or folders on this device; they survive cache trimming and work without a connection.
- **Vault** (VLT-1…5, draft format, `docs/VAULT_FORMAT.md`):
  - Encrypted folders whose names and contents Telegram can't see.
  - A passphrase plus a recovery key.
  - Lock, auto-lock and passphrase change.
  - Encrypted streaming with seeking.
- **Folder backup** (desktop) with a mass-delete guard.
- **Tray and notifications** (desktop):
  - Transfers keep running from the tray when the window closes.
  - Finished and failed transfers are announced in batches.
- **Local logs** with Export logs in Settings; crashes are logged locally.
- **New Home** after Pinterest's home feed (D-030): filter chips, folders as photo collages, and recent files in a masonry grid at their own shapes, with video length and resume progress on the tiles.
- **Home rebuilt** (D-031, replaces the masonry feed): tinted folders drawn with their newest pictures peeking out, photo and video cards, and a Files section with Recent, Starred and Offline tabs (a table on wide screens).
- **Home closer to its references** (D-032): bigger glossy folders with a frosted front, a folder tree on wide windows, the file table in a bordered box, ticket-style photo cards with an always-visible menu button, and big folder tiles on phones with a "New folder" tile. With large text, the header buttons move under the title instead of squeezing it.
- **Review fixes on Home** (D-033): long file names and paths are cut in the middle on desktop too, so extensions and the nearest folder stay visible. The folder tree and folder cards show the same counts, and the tree says when it stops at 500 folders. Video cards line up with their neighbours, button labels wrap at large text sizes, and the counts on folder tiles meet contrast in dark mode.
- **Floating footer on phones** (D-034): the tabs sit in a floating white pill above the bottom edge. The open tab shows its name in a dark pill.
- **Update check:** a daily check of the project's GitHub releases (can be turned off) with a link to the release page. It never installs anything.
- **Teragram v1 encrypted files:** decrypt them with the v1 passphrase and bring them into the Drive (Settings › Import). The originals stay untouched. Not yet verified against real v1 files.
- **App icon** for macOS, Windows and Android (adaptive and themed); one version number everywhere (1.0.0-beta.1).
- **Android:** system Back now steps back through search, folders and sections, and the app draws edge to edge. Tablets in portrait get the rail.
- **Localisation-ready (APP-6):** all UI text, including the desktop menus, tray, notifications and player, is in string resources with proper plurals. Core errors are translatable by key.
- **Accessibility:** headings for page and section titles; roles and labels on photo tiles, breadcrumbs and folder pickers.

- **The Space look** (D-037): Home is a desktop with a wallpaper, a greeting, a search pill, glass widgets and folder icons; a dock opens each section as a window over it. Drive gets a sidebar with Recent, Starred and Offline views; Settings gets a section list and cards, and a wallpaper picker in place of Appearance. Dark only, with an orange accent. The previous look is kept on the `restore/ui-soft-blue-2026-12-15` branch.
- **An exact copy of Space** (D-038): Drive is Space's Files window (sidebar, head bar, icon tiles with file art, list columns, selection bar, Get info); Photos is Space's month grid; Search is Space's palette; the font is the system font at Space's type scale; windows, Home and the dock move with Space's animations, and fall back to fades when the system asks for reduced motion.
- **Finder-style Drive and a streaming Media library** (D-039): on Mac and Windows a click selects, a double-click opens and a drag box selects several, with no check circles or selection bar. Media opens on a rotating billboard with rows of video tiles, show pages with seasons, and drawn title cards for videos without a frame.
- **Folders as Telegram channels** (D-040): new top-level folders get their own "Name [TG]" channel; setup makes a Movies [TG] channel; any channel you're in can be linked as a folder, and new posts in it show up by themselves. Media now shows only the Movies folder and folders you add to it.
- **Import folders and Delete folder** (D-041): Settings › Import › Import folders picks which channels to bring in (v1 folders ticked by default), replacing "Teragram v1 folders". Folders can be renamed or deleted from their menu and the sidebar; Delete asks twice.
- **Recycle Bin channel** (D-042): deleting a channel folder forwards everything in it to "Teragram Recycle Bin" before the channel is deleted. Delete folder asks once.
- **TMDB posters** (D-043): add your TMDB key in Settings › Playback for film and show art in Media.
- **Photos** (D-044): masonry layout, rotate (syncs), RAW/HEIC left out, folders can be hidden in Settings › Photos.
- **Drag and drop** (D-044): drop files from Finder or Explorer onto the window; drag items onto folders to move them. Undo toasts leave after 4 s, bottom-right.
- **Player in the window** (D-045): films play inside the app with a Back button; no separate window and no white title bar on a Mac.
- **Settings** (D-047): categories on the left, one page at a time; the full plan is in docs/SETTINGS.md.
- **Home and Drive** (D-048): centred folder shortcuts with a small +, Transfers card only while moving, blurred film still on Continue watching, a photo slideshow; Trash at the bottom of the sidebar.
- **Media:** a prompt to add a TMDB key where the posters would be.
- **Home** (D-049): Teragram's icon with its name in the top-left corner; Continue watching looks like a streaming app's widget; the Photos card crops on faces and subjects.
- **Teragram in Finder** (D-050): a Teragram folder in your home folder opens straight onto the Drive, with nothing to set up; a one-time tip says to drag it into Finder's sidebar. Open, copy in, rename, move and delete (to the Trash) from Finder; copied files are cached on the Mac and upload one at a time, and each local copy is removed once its upload is confirmed. Settings › Storage turns it off. macOS only for now.
- **Settings › Import** (D-049): the "Encrypted v1 files" and "Rename [TD] channels" rows are gone.

### Changed
- Home: Storage is a mosaic of file kinds and Telegram a grid of saves per day; all four card titles line up (D-057).
- Previews (PDFs, pictures, text) open in their own window the size of the file manager, with Maximize; Space previews the selected file (D-058).
- Drive shortcuts for Mac and Windows: copy, cut, paste, duplicate, rename, open, Get Info, parent folder, select all, arrows (D-058). A copy shares the original's stored messages, so nothing is uploaded again, and Delete forever keeps messages another entry still uses.
- One chosen photo on the Home Photos card instead of the slideshow; your own picture as the wallpaper (D-058).
- Home cards ordered Storage, Photos, Now playing, Telegram (D-059); Telegram back to the original glow-and-ring card (D-060); Storage as a "Total storage" card with a bar and a legend of kinds (D-061).
- TMDB's key is built into the app; Settings no longer asks for one, and only the Show posters switch remains (D-062).
- Fixed: TMDB posters never loaded in the packaged desktop app or on Android, and failed on networks where api.themoviedb.org doesn't answer (D-063).
- Fixed: the photo viewer's previous and next arrows sat on top of the file name in the top-left corner; they are back at the middle of each side.
- HEIC, PSD, PDF and AI files show a picture of the file on their tiles, with the file type tagged in a corner (D-064).
- The corner tag on those pictures is the file icon's own coloured badge, and SVG files show a picture too (D-065).
- Fixed: long file names on tiles broke mid-word (".z" / "ip"); they now break after dashes and underscores and before the extension, and only inside long stretches without spaces.
- Home's Storage and Telegram cards follow the owner's reference, on real frosted glass: the wallpaper behind them blurred and coloured through, instead of a flat tint (D-066).
- Mac: Settings › Appearance › Menu bar › Hide from the Dock keeps Teragram in the menu bar alone; closing its window keeps it running there, and the window still answers its shortcuts without a menu bar (D-067).
- Download website in `site/`: download buttons for macOS, Windows and Android, the app's features with screenshots, install notes and questions (D-068).
- Fixed: after signing in again, the Drive could open empty because the app picked an empty duplicate Index channel. It now uses the channel with the most messages, looks through all chats, and every device looks again once (D-069).
- Fixed: on a Mac, one installed font with a blank name stopped the app from opening (D-070).
- Fixed: when several files uploaded at once into different folders, a file could be recorded under another file's message and be lost. Each upload is now checked in Telegram before it counts as done (D-071).
- Home cards: smaller, lighter titles; Storage and Telegram are tinted glass with their dock icon and one bar. PDFs open inside the Drive window; the reader's title no longer sits under the Mac window buttons (D-056).
- Home cards redesigned (D-055): one big title each, with colour doing the rest: large storage and sync rings, film and photo cards whose foot melts into the picture's own colours, and a round play button.
- Dark mode is charcoal and dark grey, keeping the light-mode blue and white text on it; Host Grotesk is the app's only typeface, bundled (SIL OFL 1.1); tabular figures; commas instead of middle dots in metadata; redrawn folder art on the storage card (D-036).
- **Style 5, "soft blue cloud"** (D-035): blue brand colour and pale wash; Home gets a storage card and a Continue watching card; folders become two-tone icons on cards across Home and Drive; wide windows get a labelled sidebar.
- **New look, after the owner's reference (D-022):**
  - A near-black accent and a soft backdrop wash; floating rounded panels with soft shadows.
  - An icon-only rail of round buttons, pill search and buttons, and a sync-status pill.
  - On wide windows, Drive has a detail panel for the open file or the folder's totals.
  - Sign-in and setup sit on floating panels too.

### Fixed
- **The video player opens the moment a film is clicked** (D-054): on the desktop it used to freeze for 4 to 10 seconds on the first film of each run while mpv loaded. mpv's libraries are now copied once into the app's data folder instead of a new 49 MB temp folder every launch, and load in well under a second. A spinner shows until the film plays, on Android too.
- **Home's Now playing and Photos cards** follow the owner's media-card reference (D-052): picture edge to edge, bold title, a frosted Resume or See all pill. Transfers is folded into the Telegram card, so Home keeps four cards in a row.
- **Posters from TMDB work without a key of your own** when the build carries Teragram's key (D-053); Settings › Playback has a switch to turn them off.
- **The updated app icon** from the owner's new art (D-051).
- **Finder copies into Teragram stopped with error -8062** (D-050): a file Telegram couldn't give made macOS ask for it again thousands of times a minute, and the whole drive waited behind it; it now gets an error answer. Also: a request beyond 16 at once no longer has its connection closed, and a new folder no longer looks missing for a moment after it is made. Refused requests are logged without names.
- **The owner's Teragram brand art everywhere** (D-051): the new app icon on macOS, Windows, Linux, Android (adaptive and themed) and the web favicon; the transparent mark in the Mac menu bar; the wordmark on sign-in and About.
- **Removed the Teragram icon from Home's top-left corner** (owner, R-11). The Dock and window keep the app icon; About is in Settings.
- **Teragram took 90 seconds to appear in Finder after the app started** (D-050): it now appears at once. Finder shows "Zero KB available" for it, which doesn't stop copies.
- **Copying a folder with a hidden folder inside stopped with "you don't have permission"** (D-050): hidden folders are now kept anywhere but the top level, where one would become a Telegram channel.
- The video player window crashed on open after the switch to the system font (D-039).
- Drive setup no longer fails with "rememberCoroutineScope left the composition" when the setup screen closes.
- Closing the desktop player now saves where you stopped (the save was cancelled with the window).

### Security
- TG-P0-01 fixed: the TDLib session is encrypted at rest, with its key in Keychain, DPAPI or Android Keystore, and the app data folder is owner-only. Verified on macOS.
- TG-P0-02 fixed: the loopback server has bounded connections, a 5 s request-head deadline and disconnect detection. Also: sanitised MIME types and a constant-time token check.
- TG-P0-03 accepted for testing: the web client's session lives in browser storage.
