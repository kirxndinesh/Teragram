# Teragram design

This file is Teragram's design spec. Right now it holds only the **design brief**: what the product should feel like, how it's organised, and the rules every screen follows. The visual system (colour, type, spacing, radius, motion tokens) doesn't exist yet. `/opendesigner` creates it, writes it into this file, and exports Compose tokens.

## Design brief

<!-- od:keep -->
_Hand-written brief, 2026-12-01. The `od:keep` markers make it survive when `/opendesigner` regenerates this file. Product requirements are in [PRD.md](PRD.md)._

### What Teragram is, in one breath
A calm, trustworthy cloud drive that happens to live in Telegram, with a media layer that feels like a streaming service. Storage is the core; streaming is the delight.

### Personality
| We are | We are not |
| --- | --- |
| Calm, confident, quiet | Loud, salesy, "✨ AI-powered" |
| Trustworthy: your files are safe and exact | Gimmicky, glossy, decorative |
| Fast and direct | Wizard-heavy, modal-heavy |
| Cinematic in Media (dark, poster-led, immersive) | Cinematic everywhere (Drive is a workspace) |
| Native on each platform | A web page in a window |

### Two moods, one system
- **Workspace mood** (Drive, Transfers, Search, Settings): neutral surfaces, high information density on desktop, clear hierarchy, quiet colour. Colour is for state and selection, not decoration.
- **Theatre mood** (Media, the player, Photos lightbox): imagery leads, chrome recedes, darker surfaces even in light mode, big artwork, generous space.
- Both share one token set. Theatre mood is a surface/context modifier, not a second brand.

### Analogous products to study (for opendesigner's "name the analogous product" step)
- **Storage:**
  - Apple Files and Finder (native file handling);
  - Google Drive (scale and search);
  - Dropbox (transfer clarity).
- **Media:**
  - Infuse (local-library streaming done beautifully);
  - Apple TV app (rows and resume);
  - Plex (library from files).
- **Photos:** Apple Photos (timeline, lightbox).
- **Study these for patterns, not looks.** We don't copy TMPlayer's or Teragram v1's UI either.

### Information architecture
| Destination | Desktop (Mac/Windows) | Android phone | Android tablet |
| --- | --- | --- | --- |
| Home | Sidebar item | Bottom bar tab | Navigation rail |
| Drive | Sidebar with folder tree | Bottom bar tab | Rail + list/detail |
| Media | Sidebar item | Bottom bar tab | Rail |
| Photos | Sidebar item | Inside Home or Media (P1) | Rail |
| Transfers | Toolbar indicator + panel | Notification + sheet from a top-bar indicator | Same as phone |
| Search | ⌘K / Ctrl+K palette + toolbar field | Expanding search in top bar | Same |
| Settings | macOS: app menu ⌘, ; Windows: sidebar footer | Gear on Home | Rail footer |

### Layout
- Window classes:
  - **compact** < 600 dp (phone);
  - **medium** 600–840 dp (tablet portrait, narrow window);
  - **expanded** > 840 dp (desktop, tablet landscape).
- **Desktop is expanded by default:** sidebar + content + optional details pane (inspector) on the right. Minimum window 960×600.
- Drive offers list (default on desktop) and grid (default for Photos and Media). The density setting is comfortable or compact.
- The player is always full-bleed, with controls that hide after inactivity.

### Key screens and the states each must design
Every screen designs **all** of these states, not just the happy path: empty, loading (skeleton), partial (streaming in), error (with action), offline, and very large (100k files, 300-character names).

1. **Sign in:** QR (desktop default) and phone + code + 2FA (Android default).
2. **First-run setup:** what the two channels are; offer import.
3. **Home:** usage, recent, Continue watching, active transfers, quick actions.
4. **Drive:** folder view, selection mode, details inspector, Trash.
5. **Upload/Transfers:** queue rows (progress, speed, ETA, state, actions), grouped by folder upload.
6. **Media:** hero/feature row, Continue watching, Recently added, Shows, Movies, show page with seasons, film page.
7. **Player:** title, timebar with downloaded-range indicator, play/pause, ±10 s, tracks, speed, PiP/mini, next episode.
8. **Photos:** timeline, lightbox.
9. **Search:** palette (desktop), full screen (phone), filters.
10. **Vault:** create, unlock, recovery key display (one-time), locked folder appearance.
11. **Settings:** account, storage & cache, transfers, vault, appearance, advanced, about/licences.

### Components we will need (inventory for the system)
- **Navigation:** sidebar/rail, bottom bar, top app bar, breadcrumbs.
- **Lists and grids:** file row, file tile, poster card, show card, photo tile, list/grid toggle.
- **Inspector and details:** details panel, metadata rows, tag chips.
- **Feedback:** transfer row, progress (linear, circular, segmented for parts), toast/snackbar with Undo, inline error, empty state, skeletons.
- **Input:** search field and command palette, text field, code boxes (login), passphrase field with strength.
- **Overlays:** context menu, menu, dialog, bottom sheet, popover, tooltip.
- **Player:** controls, timebar (buffered + downloaded ranges), track picker, next-episode card.
- **Media:** badges (resolution, encrypted, offline, linked), thumbnails with type fallbacks, file-type icons.

### Motion principles
- Motion explains. It shows where something came from or went (a file moving to a folder, a poster expanding into its page). It is never decoration.
- Fast and interruptible: 150–250 ms for UI, springs for drag and sheets, nothing blocks input.
- Progress feels alive but calm: no pulsing, no shimmer loops on settled content.
- Respect reduced-motion everywhere (crossfades instead of movement).

### Copy and voice
- Plain, short, human. Sentence case. No exclamation marks in system messages.
- Say what happened and what happens next: "Telegram asked us to wait 40 s. Upload resumes by itself."
- Name things the same everywhere (see the glossary in PRD.md): Drive, Storage channel, Vault, Offline.
- Never blame the user; never hide data-loss risk (Vault recovery key warnings are explicit).

### Accessibility floor (non-negotiable)
- **Contrast:** WCAG 2.2 AA for text and controls in both themes.
- **Input:** full keyboard operation on desktop, visible focus rings, logical focus order.
- **Assistive tech:** TalkBack, VoiceOver and Narrator labels on every control. Images and thumbnails get meaningful descriptions or are marked decorative.
- **Touch targets:** ≥ 48 dp on Android, ≥ 28 pt hit areas on desktop.
- **Scaling and motion:** text scales to 200 % without clipping; reduced motion respected.

### Anti-slop rules (checked by `unslop` at every UI phase end)
- **No AI-default styling:** no purple-to-blue gradients, glows, glassy blobs or gradient text.
- **No decoration-as-label:** no emoji labels, no "New ✨" badges, no uppercase letter-spaced micro-labels.
- **Spacing:** consistent and from tokens, never eyeballed.
- **Icons:** one family, one stroke weight, used only where they add recognition.
- **Copy:** real product words, no filler ("Seamlessly manage your files with ease").
- **Imagery:** user content (posters, photos, thumbnails) is the hero, not stock illustrations.

### Platform conventions to honour
- **macOS:** app menu bar, ⌘ shortcuts, sidebar vibrancy is optional (not required), traffic lights respected, Finder-like drag & drop.
- **Windows:** title-bar conventions, Ctrl shortcuts, right-click menus everywhere.
- **Android:** Material 3 behaviour (back gesture, edge-to-edge, system bars, predictive back), bottom sheets, share sheet.

### Open for /opendesigner to decide
- **Visual direction (taste poll):** the look of both moods.
- **Accent colour:** must not read as "Telegram blue clone"; we are independent of Telegram.
- **Typeface:** system fonts vs. one bundled family (Inter-like is the safe default; consider something with more character).
- **Shape:** corner radius language, elevation vs. borders.
- **Icon set:** e.g. Phosphor, Lucide, or Material Symbols, picked for Compose availability.
- **Logo and app icon:** v1 had one; decide whether to keep its spirit or start fresh.
<!-- /od:keep -->
