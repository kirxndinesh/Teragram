# Design review: Home after D-031 and D-032

Date: 2026-12-14 · Scope: `ui/src/jvmSharedMain/kotlin/com/teragram/ui/screens/HomeScreen.kt`, plus the shared fixes it led to (`components/MiddleText.kt`, `TgButton` labels). Reviews run: unslop, then break-ui, then opendesigner-review. Fixes are recorded in D-033.

## Verdict
**NO ERRORS FOUND in the cells that were checked**, after the fixes below. This is a native app, so `probe.js` does not apply.
- Evidence comes from headless renders (`./gradlew :app-desktop:screens`, 150 PNGs).
- Contrast on the folder tiles was measured from the rendered pixels with a small sampler, not worked out from tokens. The tokens alone hid the failure: the blended photos lift the tile front.

## Not checked
- The live app: hover, pressed and focus states, Tab order, menus, and the tree's expand chevrons. Renders are still images.
- The "More folders in Drive" row at the end of the tree. It sits below the fold of the 600-folder render and was not seen.
- A screen reader. Labels are set in code but were never heard.
- Android on a device, and Windows.
- Motion: none was added.
- Bright real photos behind a tile front. The demo pictures are mid-tone, so the contrast measured below holds for them. A near-white photo could lift the front further.
- A fresh-context verifier was not run. These results come from the agent that made the fixes.

## break-ui: what broke, and the fix
| # | Severity | Field | Worst-case value | What happened | Fix |
| --- | --- | --- | --- | --- | --- |
| 1 | Broken (desktop, app-wide) | file names | `Full disk backup — MacBook Pro (2021) — before reinstalling macOS.dmg` | `MiddleEllipsis` cuts at the end on desktop, so the extension is lost | `MiddleText` component, 12 call sites; 4 unit tests |
| 2 | Ugly | folder paths | a folder 12 levels deep | End cut hides the nearest folder | `MiddleText` in the table's folder column and card paths |
| 3 | Ugly | tree count | Archive (1 subfolder, 2 files deeper down) | Tree showed "1", the card showed "2 items" | Tree counts files at every level |
| 4 | Fragile | tree length | 600 top-level folders | The list stopped at 500 with no hint | "More folders in Drive" row |
| 5 | Ugly | video card | 10-hour video, half watched | Progress line pushed its text 4 dp below its neighbours | Line drawn over the padding |
| 6 | Ugly | button label at 200 % | "Import Saved Messages" on a phone | Cut to "Import Saved Messa…" | Labels wrap to two lines |

**What held up**
- The empty Drive state and the one-item plurals ("1 item", "1 file").
- 1,284 files, with a thousands separator.
- Sizes: 1.2 TB and 0 B. Duration: 10:04:00.
- Arabic and Cyrillic names, and a one-letter folder name.
- A folder name near the 255-character limit: one line on wide windows, two lines on phones.
- 600 folders in the tree. It is a lazy list, so it stays fast.
- Folder ordering by most recent change.

## opendesigner-review findings
| Severity | Where | Measured | Expected | Fix |
| --- | --- | --- | --- | --- |
| Error (floor) | Phone folder tiles, dark: the "N items" line | 3.5:1 on blue, 4.1:1 on peach (background luminance 0.081 and 0.064) | 4.5:1 | `textPrimary`: now 6.6:1 and 7.6:1 |
| Error (regression from the break-ui fix) | Drive detail panel: the value column | Values were start-aligned: `MiddleText` ignored `textAlign` | End-aligned, as before | The inner text fills the width when an alignment is given; re-rendered and seen right-aligned |
| Passed | Phone folder tiles, dark: the name line next to the Documents tile's white papers | Brightest background 0.098, which gives 5.8:1 | 4.5:1 | — |

- `engine.py review`: still 40 findings, all of them already there before this change and none in Home. They are in `webapp/` CSS, `AndroidPdf.kt`, and three window sizes in `app-desktop`.

## Coverage
| Cell | Sizes | Themes | Basis |
| --- | --- | --- | --- |
| Home with demo data | 1280×800, 1280×2200, 960×600, 768×1024, 412×915, 412×1700 | light, dark | seen |
| Home with worst-case data (D-033 fixture), empty and one-item data | 1280×2200, 412×1700, 960×600 | light, dark | seen |
| 200 % text: Home | 412, 768, 960 (including worst-case data on 412) | light | seen |
| Folder tile text contrast | 412 | light, dark | measured (pixels) |
| Middle cut | — | — | unit tests (4) |
| Other screens after the shared changes: Drive detail, Drive and Settings at 200 %, Transfers | 1280, 960, 412 | light | seen |
