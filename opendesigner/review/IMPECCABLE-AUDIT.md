# Impeccable audit: Teragram app (native, Compose Multiplatform)

Date: 2026-12-01 · Scope: `ui/src` (shared screens), `app-desktop`, `app-android`. Evidence: source, plus 132 headless renders (desktop 1280, narrow 960, tablet 768, phone 412; light and dark; 200% text; stress data; Vault locked and open). No device or emulator screenshots: Android hasn't run on hardware yet.

## Audit health score (after the fixes below)
| # | Dimension | Score | Key finding |
|---|---|---|---|
| 1 | Accessibility | 3 | Labels, roles, headings and 200% text are in place. Not yet heard through TalkBack, VoiceOver or Narrator |
| 2 | Performance | 3 | Lazy lists, cached thumbnails. Per-row child counting fixed. Vault views decrypt sealed ops on change (cached) |
| 3 | Appearance & theming | 3 | Tokens only, with dark as a first-class scheme. No Dynamic Color, deliberately: the owner's monochrome reference (D-022) |
| 4 | Platform conformance | 3 | Back and edge-to-edge fixed. Lucide icons instead of Material Symbols, and soft shadows instead of tonal elevation, both by design (D-022) |
| 5 | Adaptivity | 3 | Rail from 600 dp, detail panel from 1,100 dp, IME insets. Foldable postures and landscape phones not checked on hardware |
| **Total** | | **15/20** | **Good** |

## Platform conformance verdict
**Pass, with design exceptions noted.** The app uses Material 3 components themed through tokens: buttons, switches, checkboxes, dialogs, snackbars, menus and the navigation bar.
- Before this audit there were two real Android violations: system Back closed the app, and the backdrop stopped short of the system bars. Both are fixed.
- The remaining differences are deliberate brand choices from the owner's reference: one icon family (Lucide), soft panel shadows, and a near-black accent instead of wallpaper colour.

## Findings
- **[P1] System Back left the app from any screen** (fixed)
  - Where: `Shell.kt`; the Android `MainActivity`.
  - Impact: from a deep folder, an open search or any section, Back closed Teragram.
  - Guideline: Material says system Back always works.
  - Fix: `AppPlatform.BackHandler`, wired to `androidx.activity.compose.BackHandler` on Android. Back now:
    - closes search;
    - otherwise goes up a folder;
    - otherwise returns to Home;
    - and only then leaves the app.
    - A show's page in Media steps back to the library.
- **[P1] Edge-to-edge drew window colour behind the system bars** (fixed)
  - Where: `MainActivity` (`safeDrawingPadding` on the root).
  - Impact: dark strips over the light wash under the status and navigation bars.
  - Fix: the backdrop now runs under the bars; the shell, sign-in and setup screens pad their content with `WindowInsets.safeDrawing`, which also covers the keyboard.
- **[P2] Phone bottom bar on tablets in portrait** (fixed)
  - Where: `Shell.kt` breakpoints.
  - Guideline: Material says navigation should match size; never ship a phone bottom bar untouched on a tablet.
  - Fix: the rail and panels start at 600 dp (token `size.breakpoint.medium`).
- **[P2] Folder item counts recomputed per row** (fixed)
  - Where: `DriveScreen.kt`.
  - Impact: O(rows × nodes) on every recomposition in big libraries.
  - Fix: counted once per Drive change.
- **[P2] Screen readers not run** (open)
  - Labels, roles and headings are set in code, but nobody has listened with TalkBack, VoiceOver or Narrator. That's needed before release (APP-5).
- **[P3] No Dynamic Color** (accepted)
  - The owner chose a monochrome, near-black-accent look (D-022). Material allows a brand scheme with a static palette.

## Systemic notes
- **No hard-coded values in screens.** `engine.py review` finds only the 840 dp breakpoint in UI code, and it is now a token. Every dimension and colour is a token.
- **Every string is in resources (D-026),** including the platform shells.

## Positive findings
- Every screen has empty, loading, error and locked states.
- Worst-case data (long names, non-Latin script, 1,234 pending, 128 transfers) and 200% text don't break layouts.
- Contrast is measured, not guessed. The weakest pair fixed in an earlier round was the sync dot.

## Recommended actions
1. **[P2] `/impeccable audit` on device:** a TalkBack and font-scale pass with `adb` once Android runs on hardware.
2. **[P3] `/impeccable polish`:** after the live tests, a final pass on screens seen with real thumbnails.
