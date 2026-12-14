# Design review: reference restyle (D-022)

Date: 2026-12-01 · Scope: the Compose UI in `ui/src` (shell, controls, Drive detail panel, file items). The `webapp/` test client is out of scope.

## Verdict
**NO ERRORS FOUND in the cells that were checked**, after the fixes below. This is a native app, so `probe.js` does not apply. Evidence comes from headless renders (`./gradlew :app-desktop:screens`, 85 PNGs) and contrast worked out from the exported tokens.

## Not checked
- The live app with a real account, including hover, pressed and focus states, keyboard Tab order and menus. Renders are still images.
- A screen reader. Labels were set in code (rail buttons, sync dot, badges) but never heard.
- Android on a device (insets, gesture bar, real font scaling) and Windows.
- Motion and reduced motion: no new animation was added.
- Real thumbnails: the demo data has none.

## Coverage
| Cell | Sizes | Themes | Basis |
| --- | --- | --- | --- |
| Every section + Drive folder, empty, detail, long name | 1280×800, 960×600, 412×915 | light, dark | seen (renders) |
| Stress: 1,234 pending changes, 128 transfers, Bengali name | 1280, 960, 412 | light, dark | seen |
| 200% text: Home, Drive, Settings, detail panel | 960, 412 | light | seen |
| Contrast of every new colour pair | n/a | light, dark | measured (token values, WCAG formula) |

## Findings fixed in this round
1. **Error, measured.** The amber "changes waiting" dot was 1.88:1 on the white pill and 1.54:1 on the backdrop. On phones it stands alone, so it needs 3:1 (WCAG 1.4.11).
   - Fix: the dot uses the text-strength success and warning colours, now 4.84 to 13.44:1.
2. **Error, seen at 200% text.** On phones the Home and Drive action rows cut button labels ("New…", "Import …").
   - Fix: both rows wrap (FlowRow) instead of scrolling sideways.
3. **Warning, seen.** On phones the Drive toolbar's "1234 waiting to sync" squeezed the buttons out of view, and phones had no sync status otherwise.
   - Fix: the toolbar text is gone, and phones show the sync dot beside the wordmark, with a spoken label.
4. **Warning, seen.** Counts had no grouping ("1234"), and three-digit badges covered their icons.
   - Fix: counts read "1,234"; badges cap at "99+" and sit off the button's corner. The full count stays in the label.
5. **Warning, seen.** Ghost buttons ("All transfers", "Media", "Clear finished", "Cancel") looked like plain text once the accent became near-black.
   - Fix: they sit on a quiet neutral pill. Inline text buttons are underlined.
6. **Warning, seen.** In dark mode the folder-icon circles vanished: the accent-subtle fill was nearly the panel colour.
   - Fix: every file icon uses one neutral circle, and folders get the stronger icon colour.
7. **Note, seen.** "1 items" and "1 files" plurals.
   - Fix: "1 file", and a single upload names the file.
8. **Fixed during the build.** Cut-off detail actions at 1280.
   - Fix: a full-width main button with the icon actions under it.
9. **Fixed during the build.** Media captions cut at a rounded corner.
10. **Fixed during the build.** Folder totals that ignored subfolders.

## Independent check (fresh reviewer, no shared reasoning)
The reviewer looked at the renders and reported 11 items. These are fixed and re-rendered:
- **Selected rows:** a selected row hid its icon circle (light) or barely showed (dark). Selection now uses a stronger fill, with a white circle.
- **Settings pills:** the storage pills were cut at the panel edge. They now wrap.
- **Sync pill:** its right edge didn't line up with the panel. It is now flush.
- **Top-level paths:** subtitles showed a stray "/" for top-level items. They now read "Drive".
- **Home progress bars:** they were wider than their cards. They now match.
- **Page titles:** the Drive title was smaller than the Home and Settings titles. All three are now the same size.
- **Badges at 200% text:** badges covered their icon. Badge text now grows only up to 130%; the full count stays in the spoken label.
- **"Clear cache now":** it was the lone underlined link. It is now a pill like the others.

Left as they are (judgement calls):
- Media's hero eyebrow repeats "Continue watching".
- Progress sits inside the thumbnail on Media but under the card on Home.
- Filenames without spaces break mid-word.
- The phone Home row cuts the second card at the panel padding.
- Settings has no selected marker on phones.

Not verified: a faint square corner behind a panel. The reviewer saw it only after boosting contrast. My own crop landed inside the panel rather than on the corner, so this stays open: check it in the live app.

## Contrast (measured, light / dark)
- Primary text on the backdrop: 12.72 / 15.97.
- Secondary text on a panel: 7.26 / 6.65.
- Placeholder on the search pill: 7.26 / 6.65.
- Subtle icons on their circle: 5.02 / 4.07.
- Text on the near-black (or off-white) button: 17.58 / 15.18.
- The panel's edge against the backdrop is 1.22 / 1.27:1. That is decorative, since the shadow and content mark the panel, so no floor applies.

## Known residue
- At 200% text on a 412 dp phone, "Import Saved Messages" still ends in an ellipsis on its own full-width line. It wraps to its own row but the label is longer than the screen. Options: a shorter label ("Import") or a two-line button. That is the owner's call.
- The 840 dp breakpoint is now the token `size.breakpoint.expanded`. `engine.py review` still reports findings in `webapp/` (raw CSS values, pure black with pure white). Out of scope here.
