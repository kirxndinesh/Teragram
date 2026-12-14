---
version: alpha
name: "Teragram"
description: "Your files, backed up to Telegram, and every video ready to play."
colors:
  primary: "#2f6bef"
  on-primary: "#ffffff"
  surface: "#fcfdff"
  on-surface: "#222428"
  error: "#d93834"
typography:
  body-md: { fontFamily: "Host Grotesk", fontSize: 14px, lineHeight: 20px }
rounded:
  control: 9999px
  container: 28px
spacing:
  unit: 4px
---

# Teragram

**Teragram**: Your files, backed up to Telegram, and every video ready to play.

- **For:** people who use it often, as an everyday app
- **Screens:** app (screens where people get work done); media library (something people explore and enjoy)
- **Runs on:** android, desktop
- **Feel:** calm, confident, trustworthy (deferential, minimal, authoritative, bold, serious; picked for you)
- **Brand color:** Your brand color (#2F6BEF) is on the buttons exactly, with white text that reads clearly on it. In dark mode, buttons use a lighter shade of it (#5C91FF), so their dark text reads clearly.
- **Decided:** 2 answers you gave, 7 picked for you; everything else uses sourced defaults
- **Standards:** 314 house standards followed (locked, house standards v4); see the Standards section
- **Next:** zoom into Colors, Typography, Layout, or stop here: each level works
- **Licence risks:** Host Grotesk: confirm the web licence (record it with engine.py set raw.fontLicence).

> Generated from `opendesigner/state.json` and `opendesigner/decisions.md`. Made with OpenDesigner 0.3.1. `opendesigner/tokens/` is the source of truth. Change the system with `engine.py set ...` and `engine.py build`, not by editing this file (notes inside `<!-- od:keep -->` blocks survive). Each section opens with one plain sentence; open **More** for the designer and engineer detail.

## Overview

> Zoom: sketch (0 of 3), 5 decisions in this area. To zoom in, answer Q-dir-01, Q-dir-02.
<!-- od:zoom area=overview level=0 -->

**Teragram feels deferential, minimal, authoritative, bold and serious. Screens are comfortable, in a flat style.**
Designers: visual style: flat, tonal, glass · Code: `preset in state.json`

<details><summary>More</summary>

**Your answers here** (each one either sets tokens or is a rule for this section):
- What are these screens mostly for: selling, getting work done, reading, or enjoying an experience? **app (Operate), media library (Experience)** (delegated; tokens; Q-scope-06)
- Where is the project now: an idea, being built, close to launch, or live with real users? **Being built** (assumed; owner input; Q-scope-07)

**Intent.** Your files, backed up to Telegram, and every video ready to play.

- Audience: people who use it often, as an everyday app
- The memorable thing: not recorded yet (Q-brand-02)
- Surfaces: app (Operate: density comfortable; no hero; cards only to group related data); media library (Experience: density spacious; hero moments and big imagery allowed; display styles welcome)
- Platforms: android, desktop; inputs: pointer, touch
- Direction: preset flat2 (the default until Q-dir-01 is answered); feel deferential, minimal, authoritative, bold, serious (words picked for you: calm, confident, trustworthy)

**Principles (ranked).**
No principles recorded yet (Q-brand-07). Until they are, the dials act as the tie-breakers below.

**Dial positions.** Three posture dials set the overall stance. Five character dials fine-tune it.

- **Expression 0/100** (productive to expressive: productive): type ratio 1.2, hero moments: none, expressive motion: none, brand color role: reserved-accent, containment: whitespace.
- **Brand presence 30/100** (native to brand-led: native): typeface suggestion: open-neutral-face, brand color placement: accent-only+content-layer, native component share about 88%, voice guidance: none.
- **Density 50/100** (spacious to compact: balanced): body 14px on the web, default control 40px, density mode comfortable, icons 20px; hit areas never shrink.
- **Energy 15/100** (calm to energetic: calm): standard easing [0.77, 0, 0.175, 1], duration multiplier 0.86, spring damping 1.0, heading weight 600, navigation: recessive.
- **Roundness 100/100** (sharp to soft: soft): control radius full, icon corners rounded, caps round.
- **Depth 30/100** (flat to deep: flat): depth model: ring+faint-shadow.
- **Colorfulness 36/100** (monochrome to vivid: leaning monochrome): scheme tonalSpot, accent chroma 68.5 (HCT), 1 accent(s), surfaces: neutral+one-accent.
- **Warmth 25/100** (cool/formal to warm/friendly: cool/formal): neutral tint chroma 0.027 at hue 264, borders: strong-rules, title-case, contractions none.

**Zoom by area** (sketch, broad, defined, detailed). You can stop at any level; each one works.

| Area | Zoom | Next questions |
|---|---|---|
| Colors | sketch | Q-color-02 |
| Typography | sketch | Q-type-01 |
| Layout | sketch | Q-space-01, Q-space-02, Q-space-03 |
| Elevation & Depth | sketch | Q-depth-01 |
| Shapes | sketch | Q-shape-01 |
| Components | sketch | Q-comp-01, Q-comp-02, Q-state-01 |
| Motion | sketch | Q-motion-01 |
| Modes and Themes | sketch | Q-theme-03 |
| Iconography and Imagery | sketch | Q-icon-01, Q-icon-02, Q-icon-06 |
| Content and Voice | sketch | Q-voice-01, Q-voice-02, Q-voice-03 |
| Accessibility | sketch | Q-aud-02, Q-aud-03, Q-aud-04 |
| Platforms and Devices | sketch | Q-plat-05, Q-plat-10, Q-plat-08 |

The tokens in `opendesigner/tokens/` (DTCG 2025.10 with `opendesigner.resolver.json`) are the source of truth. This file is a generated view.

Decisions: D-0006 (answers.Q-scope-07), D-0008 (answers.Q-aud-01), D-0013 (macros), D-0016 (answers.Q-scope-06), D-0017 (dials.brandPresence).

</details>

**Taste card.** How it looks and feels, in five lines for you, your team and any AI that builds with it. Nothing on it is invented: each line says where it comes from.
Designers: style brief, mood in words · Code: `taste.brief, taste.never`

| Line | What it says | From |
|---|---|---|
| In your words | Not given yet. Describe the look as a picture, not adjectives (for example, "a quiet library at night"). | not asked yet |
| Color | One accent color: your brand color `#2f6bef` (exactly) marks buttons, links and focus. Everything else stays neutral. Keep the accent to small areas, about 15% of a screen at most (a rule of thumb, DC-L15-03). | brand color; colorfulness 36/100 |
| Shape | Buttons and fields have fully round corners; cards have 28px corners. Cards get a faint outline and a very soft shadow. | roundness 100/100, depth 30/100 |
| Motion | Calm. Most movements take 200ms. They turn into fades when a person asks for less motion. | energy 15/100 |
| Never | Nothing yet. Say what it should never look like, or rate real screens in the taste poll. | not asked yet |

## Colors

> Zoom: sketch (0 of 3), 3 decisions in this area. To zoom in, answer Q-color-02.
<!-- od:zoom area=color level=0 -->

**One accent color: your brand color `#2f6bef` (exactly) marks buttons, links and focus.** Everything else stays neutral.
Designers: primary or brand accent · Code: `color.bg.accent`

<details><summary>More</summary>

**Your answers here** (each one either sets tokens or is a rule for this section):
- How dark should dark mode be: pure black, near-black, or charcoal? **Charcoal #262626 to #292929** (chosen; tokens; Q-color-21)

**Intent.** Brand color `#2f6bef` drives the accent ramp's hue; the Colorfulness dial (36) sets its chroma (scheme tonalSpot, peak HCT chroma 68.46). The brand's role is **reserved-accent** and it sits closest to accent step 9. Your brand color #2F6BEF is on the buttons exactly (white text on it reads at 4.70:1). In dark mode, buttons use #5C91FF, a lighter shade of it, because the dark text on dark-mode buttons would read at only 3.22:1 on the exact color.

**How ramps are built.** Each hue gets twelve steps in OKLCH, placed by contrast. Step 8 reaches at least 3:1 (edges and focus). Steps 10 and 11 reach the text minimum on backgrounds 1-4. Step 12 reaches at least 7:1. Steps 2-6 are spaced evenly in lightness between step 1 and step 7. Light and dark ramps are solved separately. Dark solids are lighter and carry dark text (dark mode is a separate mapping, never an inversion). Text minimum: 4.5:1 (WCAG 2.2 AA).

| Ramp | Light steps 1-12 | Solid carries |
|---|---|---|
| `accent` | `#fcfdff` `#eff4ff` `#e2ecff` `#d5e4ff` `#c8dbff` `#bbd3ff` `#aecaff` `#5383e6` `#2f6bef` `#2760dc` `#1f4fbb` `#1a3264` | light |
| `danger` | `#fffcfc` `#fff1ef` `#ffe6e3` `#ffdbd6` `#ffcfc9` `#ffc4bc` `#ffb8af` `#d76258` `#d93834` `#c72f2c` `#a82321` `#5c201c` | light |
| `info` | `#fbfdff` `#eaf6ff` `#d9efff` `#c7e7ff` `#b5e0ff` `#a3d8ff` `#8fd1ff` `#008ed1` `#007cb7` `#0070a6` `#005c8a` `#003755` | light |
| `neutral` | `#fcfdff` `#f1f4fa` `#e8ecf3` `#dee3ec` `#d5dbe6` `#ccd2df` `#c2cad8` `#7f8796` `#6d7686` `#5c6474` `#505765` `#222428` | light |
| `success` | `#f9fef9` `#ebf7ed` `#d9f1dd` `#c6eccc` `#b2e7bc` `#9de2ab` `#87dc9a` `#089a47` `#00883d` `#007b36` `#00652c` `#003d17` | light |
| `warning` | `#fffcf8` `#f8f4ec` `#f5ead9` `#f1e1c6` `#eed8b3` `#ebce9f` `#e7c58b` `#aa7f2c` `#efb239` `#dda331` `#845d00` `#463001` | dark |

**Step-distance guarantee** (neutral, light; WCAG contrast of a foreground step on background steps 1-5):

| Foreground | on 1 | on 2 | on 3 | on 4 | on 5 |
|---|---|---|---|---|---|
| neutral 8 | 3.55 | 3.28 | 3.05 | 2.81 | 2.60 |
| neutral 9 | 4.50 | 4.16 | 3.86 | 3.56 | 3.29 |
| neutral 10 | 5.84 | 5.40 | 5.02 | 4.62 | 4.28 |
| neutral 11 | 7.13 | 6.59 | 6.13 | 5.64 | 5.22 |
| neutral 12 | 15.27 | 14.11 | 13.12 | 12.07 | 11.18 |

**States.** Hover is at least 1.15:1 from its fill and pressed at least 1.3:1, as shade steps (DC-L01-17). Where a color is unknown at design time, use the state opacities in `opacity.state.*`.

| Fill | Base | Hover | Pressed |
|---|---|---|---|
| `color.bg.action.primary` | `#2f6bef` | `#2559d6` (1.29:1) | `#1f4bb8` (1.62:1) |
| `color.bg.accent.bold` | `#2f6bef` | `#2559d6` (1.29:1) | `#1f4bb8` (1.62:1) |

**Semantic roles** (use these, never the ramps):

| Token | Light | Dark | Use |
|---|---|---|---|
| `color.bg.accent.bold` | `#2f6bef` | `#2f6bef` | Solid accent fill. |
| `color.bg.accent.bold-hover` | `#2559d6` | `#2559d6` | Hover: one step, at least 1.15:1 from the solid (DC-L01-17). |
| `color.bg.accent.bold-pressed` | `#1f4bb8` | `#1f4bb8` | Pressed: at least 1.3:1 from the solid. |
| `color.bg.accent.subtle` | `#e2ecff` | `#2b2b2b` | Selected rows, accent badges. |
| `color.bg.accent.subtle-hover` | `#d5e4ff` | `#313131` | Hover on accent subtle fills. |
| `color.bg.accent.subtle-pressed` | `#c8dbff` | `#383838` | Pressed accent subtle fills. |
| `color.bg.action.primary` | `#2f6bef` | `#2f6bef` | Primary action. One per view (DC-L15-03, L15 P08). |
| `color.bg.action.primary-hover` | `#2559d6` | `#2559d6` | Hover: one step, at least 1.15:1 from the solid (DC-L01-17). |
| `color.bg.action.primary-pressed` | `#1f4bb8` | `#1f4bb8` | Pressed: at least 1.3:1 from the solid. |
| `color.bg.brand` | `#2f6bef` | `#2f6bef` | Brand fill for signature surfaces; carries text.on-brand (brandAnchor rule, DC-L01-09). |
| `color.bg.danger.bold` | `#d93834` | `#ed6d62` | Danger solid fill. |
| `color.bg.danger.bold-hover` | `#c72f2c` | `#fd7b6f` | Hover: one step, at least 1.15:1 from the solid (DC-L01-17). |
| `color.bg.danger.bold-pressed` | `#bc2323` | `#ff8c80` | Pressed: at least 1.3:1 from the solid. |
| `color.bg.danger.subtle` | `#ffe6e3` | `#49302d` | Danger banner and badge background. |
| `color.bg.disabled` | `#e8ecf3` | `#242424` | Disabled control fill. |
| `color.bg.field` | `#ffffff` | `#1f1f1f` | Text field fill: outlined fields sit on the raised surface (Q-form-01). |
| `color.bg.info.bold` | `#007cb7` | `#009de6` | Info solid fill. |
| `color.bg.info.bold-hover` | `#0070a6` | `#00abfb` | Hover: one step, at least 1.15:1 from the solid (DC-L01-17). |
| `color.bg.info.bold-pressed` | `#006799` | `#3cb6ff` | Pressed: at least 1.3:1 from the solid. |
| `color.bg.info.subtle` | `#d9efff` | `#173a50` | Info banner and badge background. |
| `color.bg.inverse` | `#222428` | `#fefefe` | Tooltips and toasts: the inverted surface. |
| `color.bg.neutral.subtle` | `#e8ecf3` | `#2a2a2a` | Secondary buttons, chips, hovered rows. |
| `color.bg.neutral.subtle-hover` | `#dee3ec` | `#313131` | Hover: +1 step (DC-L01-17). |
| `color.bg.neutral.subtle-pressed` | `#d5dbe6` | `#383838` | Pressed or selected: +2 steps (DC-L01-17). |
| `color.bg.success.bold` | `#00883d` | `#07ab4f` | Success solid fill. |
| `color.bg.success.bold-hover` | `#007b36` | `#29b95d` | Hover: one step, at least 1.15:1 from the solid (DC-L01-17). |
| `color.bg.success.bold-pressed` | `#007132` | `#39c467` | Pressed: at least 1.3:1 from the solid. |
| `color.bg.success.subtle` | `#d9f1dd` | `#263b2a` | Success banner and badge background. |
| `color.bg.warning.bold` | `#efb239` | `#e6b55d` | Warning solid fill. |
| `color.bg.warning.bold-hover` | `#dda331` | `#f7c56e` | Hover: one step, at least 1.15:1 from the solid (DC-L01-17). |
| `color.bg.warning.bold-pressed` | `#d29921` | `#ffd388` | Pressed: at least 1.3:1 from the solid. |
| `color.bg.warning.subtle` | `#f5ead9` | `#3e3526` | Warning banner and badge background. |
| `color.border.accent` | `#5383e6` | `#4f6db0` | Selected card or accent outline. |
| `color.border.danger` | `#d76258` | `#e07167` | Danger boundary, for example an invalid field (3:1). |
| `color.border.default` | `#7f8796` | `#919191` | Outlines (strong rules). |
| `color.border.focus` | `#2f6bef` | `#a9c3ff` | Focus ring (3:1 against every surface, DC-L04-09). |
| `color.border.info` | `#008ed1` | `#009ae1` | Info boundary, for example an invalid field (3:1). |
| `color.border.input` | `#7f8796` | `#919191` | Text field and select borders (3:1, DC-L01-16). |
| `color.border.separator` | `#d5dbe6` | `#2a2a2a` | Hairlines between table rows and list items, lighter than border.subtle; decorative, so never the only cue (DC-L23-05). |
| `color.border.strong` | `#7f8796` | `#919191` | Boundaries that are the only cue: inputs, checkboxes, switches (3:1, WCAG 1.4.11). |
| `color.border.subtle` | `#c2cad8` | `#2e2e2e` | Dividers (strong rules: Warmth 0-33, S-L06-067 inverse). |
| `color.border.success` | `#089a47` | `#32a657` | Success boundary, for example an invalid field (3:1). |
| `color.border.warning` | `#aa7f2c` | `#b48b40` | Warning boundary, for example an invalid field (3:1). |
| `color.icon.accent` | `#1f4fbb` | `#a9c3ff` | Selected and interactive icons. |
| `color.icon.default` | `#505765` | `#bdbdbd` | Icons beside text; same color as secondary text (DC-L05-08). |
| `color.icon.on-accent` | `#ffffff` | `#ffffff` | Icons on solid accent fills. |
| `color.icon.subtle` | `#5c6474` | `#a8a8a8` | Decorative icons. |
| `color.overlay.scrim` | `#222428 @0.45` | `#000000` | Modal backdrop (DC-L04-18; Q-depth-06). |
| `color.surface.backdrop` | `#eef2f8` | `#161616` | Added by a person (engine.py set). |
| `color.surface.backdrop-warm` | `#eef2f8` | `#161616` | Added by a person (engine.py set). |
| `color.surface.base` | `#fcfdff` | `#181818` | The page background. |
| `color.surface.folder-blue` | `#7fa8f5` | `#6e93e6` | Added by a person (engine.py set). |
| `color.surface.folder-blue-deep` | `#3e73e8` | `#3b6ad6` | Added by a person (engine.py set). |
| `color.surface.folder-lilac` | `#b09bf2` | `#937cdb` | Added by a person (engine.py set). |
| `color.surface.folder-lilac-deep` | `#7a5be0` | `#6b50c8` | Added by a person (engine.py set). |
| `color.surface.folder-mint` | `#7ed3a8` | `#5cb98c` | Added by a person (engine.py set). |
| `color.surface.folder-mint-deep` | `#2ba36f` | `#26915f` | Added by a person (engine.py set). |
| `color.surface.folder-peach` | `#f5a893` | `#de8e78` | Added by a person (engine.py set). |
| `color.surface.folder-peach-deep` | `#e0694f` | `#c45c45` | Added by a person (engine.py set). |
| `color.surface.folder-sand` | `#f5c877` | `#ddae5c` | Added by a person (engine.py set). |
| `color.surface.folder-sand-deep` | `#e39a2e` | `#c98827` | Added by a person (engine.py set). |
| `color.surface.nav` | `#f1f4fa` | `#141414` | Recessive navigation, dimmer than content (Linear 2026, S-L06-067). |
| `color.surface.overlay` | `#ffffff` | `#242424` | Menus, popovers, dialogs; always with elevation.floating or elevation.overlay. |
| `color.surface.raised` | `#ffffff` | `#212121` | Cards and panels on the page. |
| `color.surface.sunken` | `#f1f4fa` | `#141414` | Wells, code blocks, page gutters. |
| `color.text.accent` | `#1f4fbb` | `#a9c3ff` | Accent text and selected labels. |
| `color.text.danger` | `#a82321` | `#ffa89e` | Danger text and icons; pair with an icon or label (DC-L01-15). |
| `color.text.disabled` | `#7f8796` | `#919191` | Disabled labels; exempt from contrast minimums (WCAG 1.4.3 exception). |
| `color.text.info` | `#005c8a` | `#73c6ff` | Info text and icons; pair with an icon or label (DC-L01-15). |
| `color.text.inverse` | `#ffffff` | `#141414` | Text on color.bg.inverse (tooltips, toasts). |
| `color.text.link` | `#1f4fbb` | `#a9c3ff` | Links. Underline them in running text so color is not the only cue. |
| `color.text.on-accent` | `#ffffff` | `#ffffff` | Text and icons on color.bg.accent.bold* (auto-picked light or dark, S-L06-094). |
| `color.text.on-action` | `#ffffff` | `#ffffff` | Text on the primary action fill. |
| `color.text.on-brand` | `#ffffff` | `#ffffff` | Text on color.bg.brand. |
| `color.text.on-danger` | `#ffffff` | `#141414` | Text on bg.danger.bold. |
| `color.text.on-info` | `#ffffff` | `#141414` | Text on bg.info.bold. |
| `color.text.on-success` | `#ffffff` | `#141414` | Text on bg.success.bold. |
| `color.text.on-warning` | `#222428` | `#141414` | Text on bg.warning.bold. |
| `color.text.primary` | `#222428` | `#fefefe` | Body copy, headings, labels (guaranteed >= 7:1 on steps 1-5). |
| `color.text.secondary` | `#505765` | `#bdbdbd` | Supporting text (guaranteed >= the text minimum on surfaces and neutral fills 1-4). |
| `color.text.success` | `#00652c` | `#5cd57d` | Success text and icons; pair with an icon or label (DC-L01-15). |
| `color.text.tertiary` | `#505765` | `#bdbdbd` | Captions and placeholders: the same grey as secondary, so text keeps three greys (primary, secondary, disabled; owner, 2026-11-05). |
| `color.text.warning` | `#845d00` | `#fecf7f` | Warning text and icons; pair with an icon or label (DC-L01-15). |

**Use / avoid.**
- Use one solid accent fill per view for the primary action; spend chroma on small, meaningful elements.
- Avoid gray text on colored fills; use the matching `text.on-*` role.
- Avoid color as the only signal: pair status colors with an icon or label.
- Charts: no chart palette yet (Q-color-19). Take chart colors from the status and accent hues, and check them separately.

**Tailwind classes:** `bg-action-primary`, `hover:bg-action-primary-hover`, `active:bg-action-primary-pressed`, `text-on-action`, `bg-surface-base`, `bg-surface-raised`, `text-fg-primary`, `text-fg-secondary`, `text-fg-link`, `border-line-subtle`, `border-line-input`, `outline-line-focus`, `bg-danger-bold`.

Decisions: D-0015 (answers.Q-theme-01), D-0102 (raw.brandColor), D-0141 (answers.Q-color-21).

</details>

## Typography

> Zoom: sketch (0 of 3), 1 decision in this area. To zoom in, answer Q-type-01.
<!-- od:zoom area=typography level=0 -->

**Body text is 14px, and each larger size is about 1.2 times the one below.**
Designers: type scale: base size and ratio · Code: `font.size.14`

<details><summary>More</summary>

**Intent.** Body text is 14px; sizes follow `round(14 x 1.2^n)` for n from -2 to 5, reaching about 2.5x body (marketing surfaces in scope). Sizes: 12, 14, 17, 20, 29, 35px.

- Text face: Host Grotesk, system-ui, -apple-system, Segoe UI, Roboto, Helvetica Neue, Arial, sans-serif. Licence status (hook H-type): **pending**.
- Licence by platform: text: Host Grotesk: licensed for apps; not recorded for web, self-hosting.
- Compose uses sp, which follows the Android font scale.
- Weights: body 400, label 400, heading 600 (two or three distinct weights per view).
- Emphasized variants: off (they turn on at Expression 67 and up, DC-L02-11).
- Line heights snap to a 4px grid: 1.5 up to 17px, 1.4 to 26px, 1.25 to 44px, 1.12 above.
- Letter spacing, one value per job (`font.tracking.*`): +0.02em at 11-12px, 0 for body, -0.01em from 32px, -0.02em from 48px.
- Capitals never get negative tracking: small capital labels +0.06em, capital headings 0 to +0.02em. Set `font` and `letter-spacing` together, or use the `.ds-text-*` classes: the `font` shorthand alone drops tracking.
- Text scaling: CSS sizes are rem, line heights unitless, so text scales to 200% (WCAG 1.4.4); containers must grow with it.
- Scripts: Latin only; add scripts in raw.scripts to get per-script line heights (DC-L02-25).
- Display scale (marketing surfaces): its own fluid sizes, `text.display.md` 32px on a phone to 48px at 1280px; `text.display.lg` 40px on a phone to 96px at 1280px. The hero takes at most two lines; section titles use `text.display.md`.
- Per page: at most 8 sizes, 3 weights (400, 600) and 2 families, whole px only (`limits` in `tokens/opendesigner.meta.json`).

| Style | Size/line (px) | Weight | Tracking | Use |
|---|---|---|---|---|
| `text.body.lg` | 17/24 | 300 | 0em | Long-form reading, onboarding copy. |
| `text.body.md` | 14/20 | 300 | 0em | Default UI text: forms, tables, descriptions. |
| `text.body.sm` | 12/16 | 300 | 0.02em | Helper text, timestamps, captions. |
| `text.code.md` | 14/20 | 300 | 0em | Code blocks, token names. |
| `text.code.sm` | 12/16 | 300 | 0.02em | Inline values, dense code rows. |
| `text.display.lg` | 96/108 | 600 | -0.02em | The hero line: one per page, at most two lines. |
| `text.display.md` | 48/52 | 600 | -0.02em | Section titles on marketing pages; one per section. |
| `text.headline.md` | 35/44 | 600 | -0.01em | Page and section titles. |
| `text.headline.sm` | 29/36 | 600 | 0em | Page and section titles. |
| `text.label.cta` | 17/24 | 300 | 0em | Call-to-action buttons: sentence case, one filled per view. |
| `text.label.lg` | 14/20 | 300 | 0em | Button and control labels. |
| `text.label.md` | 12/16 | 300 | 0.02em | Small control labels, badges, dense tabs. |
| `text.label.sm` | 12/16 | 300 | 0.06em caps | Overlines in capitals with wide tracking (DC-L02-18). |
| `text.numeric.lg` | 20/28 | 600 | 0em | Key numbers: balances, KPIs. |
| `text.numeric.md` | 14/20 | 300 | 0em | Amounts and table figures: tabular digits line up in columns; right-align numeric columns. |
| `text.title.lg` | 20/28 | 600 | 0em | Card, panel and group titles. |
| `text.title.md` | 17/24 | 600 | 0em | Card, panel and group titles. |
| `text.title.sm` | 14/20 | 600 | 0em | Table headers, field-group titles. |

**Use / avoid.**
- Use at most three sizes and two weights in one view; let color and weight carry hierarchy before size.
- Avoid all caps for sentences and in scripts without case; use weight for emphasis there.

**Tailwind classes:** `text-body-md`, `text-label-lg`, `text-title-md`, `text-headline-md`.

Decisions: D-0191 (raw.textFace).

</details>

## Layout

> Zoom: sketch (0 of 3), 0 decisions in this area. To zoom in, answer Q-space-01, Q-space-02, Q-space-03.
<!-- od:zoom area=layout level=0 -->

**Spacing comes in steps of 4px, and screens use comfortable spacing by default.**
Designers: spacing scale, 0 to 96 · Code: `space.0 to space.96`

<details><summary>More</summary>

**Intent.** Everything sits on a 4px unit: ladder 0, 2, 4, 6, 8, 12, 16, 20, 24, 32, 40, 48, 64, 80, 96. Density is a mode on the semantic layer (default **comfortable**). Primitives and minimum tap areas never change.

| Density | inset xs/sm/md/lg/xl | section sm/md/lg | control sm/md/lg | row sm/md/lg/two-line | outer:inner |
|---|---|---|---|---|---|
| spacious | 6 / 12 / 16 / 20 / 32 | 64 / 80 / 96 | 40 / 48 / 56 | 52 / 56 / 64 / 80 | 3.5 |
| comfortable (default) | 4 / 8 / 12 / 16 / 24 | 32 / 40 / 64 | 32 / 40 / 48 | 44 / 48 / 56 / 72 | 2.5 |
| compact | 2 / 6 / 8 / 12 / 20 | 16 / 24 / 40 | 24 / 32 / 40 | 36 / 40 / 48 / 64 | 2.0 |

- Target sizes: pointer 24px, touch 48px; `size.target.min` is the floor for the primary input, and `space.target.gap` separates adjacent targets.
- Inner gaps stay below outer gaps (at least half), so grouping reads without borders (L15 P16).
- One container for the whole site: `layout.container.max` (1280px). Columns 4 / 8 / 12 (`layout.columns.*`), gutters 16 / 24px, margins 16 / 24px; paragraphs at most 65ch (`layout.measure.prose`), leads 52ch (DC-L03-15, DC-L03-16, DC-L02-17).
- Alignment: A centred hero is fine; within a section the heading and its content share one alignment.

**Use / avoid.**
- Parents own spacing (padding and gap); children never set outer margins.
- Avoid values off the ladder; if one is needed, add it as a decision.

Decisions: none recorded yet; values are defaults from references/levers.json.

</details>

## Elevation & Depth

> Zoom: sketch (0 of 3), 0 decisions in this area. To zoom in, answer Q-depth-01.
<!-- od:zoom area=elevation level=0 -->

**Cards get a faint outline and a very soft shadow.**
Designers: flat, shadowed, tonal or glass · Code: `$extensions.opendesigner.model`

<details><summary>More</summary>

**Intent.** Depth 30/100 selects the **ring+faint-shadow** model. Shadow alpha in light mode is 0.107; dark mode doubles it and lifts surfaces by lightness instead (sunken, base, raised, overlay).

| Token | Layers (x y blur spread) | Use |
|---|---|---|
| `elevation.raised` | 0 0 0 1, 0 1 2 0 | Cards that lift on hover, sticky headers, dragged rows. |
| `elevation.floating` | 0 0 0 1, 0 1 2 0, 0 4 12 0 | Menus, popovers, dropdowns. |
| `elevation.overlay` | 0 0 0 1, 0 1 2 0, 0 12 32 0 | Dialogs and sheets (with color.overlay.scrim). |

- Borders: 1px default, 2px selected and focus, 4px emphasis; width changes use an inset shadow so layout does not jump.
- Stacking: page < raised < floating (menus) < overlay (dialogs with `color.overlay.scrim`).
- No materials or glass in this system.

Decisions: none recorded yet; values are defaults from references/levers.json.

</details>

## Shapes

> Zoom: sketch (0 of 3), 1 decision in this area. To zoom in, answer Q-shape-01.
<!-- od:zoom area=shape level=0 -->

**Buttons and fields have fully round corners; cards have 28px corners.**
Designers: corner radius, sharp to pill · Code: `radius.control, CSS border-radius`

<details><summary>More</summary>

**Intent.** Roundness 100/100 gives controls a **full** radius; details 4px, containers 28px, overlays 32px, people full. Controls under 32px tall use `radius.control-sm` (full).
Buttons are **pill**; square and pill corners are a choice (Q-shape-01), never a default.

- One corner per kind of thing: `radius.control` for buttons and CTAs, inputs, selects, chips, toggles, tabs, carousel arrows; `radius.container` for cards, panels, photos and media; `radius.overlay` for dialogs, sheets, popovers; `radius.detail` for checkboxes, tags, small badges; `radius.person` for avatars, dots and status pips only.
- Nested radius: inner = max(outer - padding, smallest step). Here it is 12px inside a container with `space.inset.lg` padding. Equal radii on nested shapes look uneven (DC-L04-05).
- Focus ring: 2px, 2px offset, radius = control radius + offset (full).
- Icons: rounded corners, round caps.
- Corners (Q-shape-04, DC-L04-04): the radii are the same everywhere; iOS draws them continuous (`DS.Radius.shape(...)`, `.continuous`), Android circular (`RoundedCornerShape`), the web and Figma circular.
- Signature shapes: none generated; a brand shape library is a designer asset (hook H-motif).

Decisions: D-0020 (dials.roundness).

</details>

## Components

> Zoom: sketch (0 of 3), 0 decisions in this area. To zoom in, answer Q-comp-01, Q-comp-02, Q-state-01.
<!-- od:zoom area=components level=0 -->

**Version 1 plans 25 components, all built from these tokens.**
Designers: core set of about 25 components · Code: `button.* (proposed), APG pattern`

<details><summary>More</summary>

**Intent.** v1 components use the semantic tokens only. Base: not chosen yet (Q-comp-01). Buttons are 40px tall (comfortable), full radius, `text.label.lg`; one primary action per view. Calls to action on marketing pages: `size.control.cta` (48px), `text.label.cta` in sentence case, one filled per view; the others outline or text.

| Component | Status |
|---|---|
| button | planned (tokens ready) |
| text-field | planned (tokens ready) |
| textarea | planned (tokens ready) |
| select | planned (tokens ready) |
| checkbox | planned (tokens ready) |
| radio | planned (tokens ready) |
| switch | planned (tokens ready) |
| slider | planned (tokens ready) |
| tabs | planned (tokens ready) |
| tooltip | planned (tokens ready) |
| popover | planned (tokens ready) |
| dialog | planned (tokens ready) |
| menu | planned (tokens ready) |
| progress-bar | planned (tokens ready) |
| spinner | planned (tokens ready) |
| banner | planned (tokens ready) |
| badge | planned (tokens ready) |
| avatar | planned (tokens ready) |
| card | planned (tokens ready) |
| list | planned (tokens ready) |
| table | planned (tokens ready) |
| link | planned (tokens ready) |
| breadcrumbs | planned (tokens ready) |
| side-navigation | planned (tokens ready) |
| accordion | planned (tokens ready) |

**Contested policies:** Validation timing and disabled submit: pending; Field style: pending; Toasts: pending; Undo versus confirm: pending; Danger actions: pending; Button emphasis levels: pending.

**Tables** (defaults; Q-pattern-07 changes them):
- Rows: a 1px `color.border.subtle` line between rows, none around the table (Carbon's default).
- Row heights: `size.row.sm` (dense), `size.row.md` (default), `size.row.lg` (roomy) and `size.row.two-line`; the header row matches the body rows (Carbon, S-L08-092).
- Header: stays in view while the rows scroll (`position: sticky`), with a scroll-edge fade where rows pass under it, never a 1px line (STD-visual-details-15).
- Numbers: right-aligned in `text.numeric.*` (tabular digits), and their column headers right-aligned too, so digits line up and compare at a glance (DC-L19-121, DC-L02-26).
- Text, status chips, row checkboxes and targets follow the same tokens as the rest of the system; a chip carries a word, never color alone (WCAG 1.4.1).

**Use / avoid.**
- Every interactive component shows hover, pressed, focus-visible and disabled states from the tokens.
- Inputs keep a 3:1 boundary (`color.border.input`); signifier strength: balanced.
- Component docs belong in `opendesigner/components/<name>.md` (spec 7.8).

Decisions: none recorded yet; values are defaults from references/levers.json.

</details>

## States

**Every screen says what is happening while it loads, when it is empty, and when something goes wrong.** The overview draws each one with these tokens.

- **Waiting** (Q-state-08, not decided yet: the default is shown): Nothing under 1 second; a looping sign from 1 to 10 seconds; percent done over 10 seconds. No tokens until it is answered: `engine.py pick Q-state-08 <option>`.
- **Empty screens** (Q-pattern-04, not decided yet: the default is shown): Each empty screen says which kind it is (first use, cleared, no results, no permission, error), why it is empty, and one next step. No tokens until it is answered: `engine.py pick Q-pattern-04 <option>`.
- **Errors** (Q-form-03, not decided yet: the default is shown): Each error sits next to the field it is about. No tokens until it is answered: `engine.py pick Q-form-03 <option>`.
- **Not found (404) and offline**: a page that says what happened in one line and offers a way on (home, search or retry), in the page's own layout, never a dead end.
- **Every screen that shows data** has its loading, empty and error state before it ships; skeletons take the final layout's shape, so nothing jumps when the content arrives. Reduced motion stops the skeleton shimmer.

## Status and Feedback

**Each status colour has one meaning, always with an icon or a word, and every action shows what happened.**

| Status | Means | Use it | Tokens (text and icon, background, border) | Say it with |
|---|---|---|---|---|
| Success | an action finished as asked | after an action that worked, and for a state that is good (paid, verified) | `--ds-color-text-success`, `--ds-color-bg-success-subtle`, `--ds-color-border-success` | the circle-check icon and a word such as "Saved" |
| Warning | something needs attention soon, but nothing is lost yet | for a risk the person can still avoid: a limit near, a date close, a change that is hard to undo | `--ds-color-text-warning`, `--ds-color-bg-warning-subtle`, `--ds-color-border-warning` | the triangle-alert icon and a word such as "Check" |
| Danger | something failed or would destroy data | for errors, failures, and actions that delete or cannot be undone | `--ds-color-text-danger`, `--ds-color-bg-danger-subtle`, `--ds-color-border-danger` | the circle-x icon and a word such as "Error" |
| Info | neutral news the person may want | for neutral facts and tips; never for errors or success | `--ds-color-text-info`, `--ds-color-bg-info-subtle`, `--ds-color-border-info` | the info icon and a word such as "Note" |

- **Never colour alone.** Every status carries an icon or a word as well as its colour (WCAG 2.2 SC 1.4.1).
- **One meaning per colour.** Success, warning and danger colours appear only for that status, never for a brand accent, a primary button or decoration. Delete buttons take danger; everything else takes the action colour.
- **After every action, the person sees what happened.** In place, next to what changed, or in a banner over the section; a toast only for a low-stakes confirmation that carries Undo (default until Q-form-04 is answered).
- **Banners and toasts:** a success banner may close after 4 s; the rare toast (low stakes, with Undo) stays until the person acts or closes it; an error stays until the person dismisses it or fixes the cause, and never closes on its own.
- **Undo:** a confirm step for what cannot be undone, and an Undo that stays until used or closed for the rest (default, from house standard STD-visual-details-40).
- The same map, for tools and agents: `build/status.json`.

## Do's and Don'ts

**These rules keep screens clear and easy to read.** The engine checks the ones it can.
Designers: guardrails and design linting · Code: `engine.py validate, engine.py review`

<details><summary>More</summary>

**Enforced by construction.** The generator cannot break these:
- text contrast 4.5:1, and 3:1 for edges, in every mode
- text on colored fills picked automatically
- tap areas pointer 24px, touch 48px
- a 2px focus ring with a 2px offset
- a reduced-motion mode
- inner spacing smaller than outer spacing, three text colors, and nested radii

**Do**
- Use semantic tokens; never raw hex, px or ms values in components.
- Keep one primary action per view and at most three type sizes per view.
- Pair every status color with an icon or label; underline links in running text.

**Don't**
- Don't shrink hit areas in dense layouts; shrink visuals and extend the hit area.
- Don't use motion as the only signal, or flash more than three times a second.
- Don't copy another brand's identity from a reference (colors, typeface, logo, imagery, copy).

**Current validation findings:** warn: 16 text styles; 12 to 15 is the usual range

**Waivers:** od-ignore: owner's typography rule, the export drops it: approved by the owner: "Headings: Host Grotesk, weight 600, letter-spacing -0.02em. Body text: Host Grotesk, weight 400, 17px, line-height 1.5"

</details>

## Standards

**Follow these rules when you build.** They come from sources marked non-negotiable, their values are locked, and `engine.py review` checks the ones it can.

House standards v4: 314 rules followed in this project.

**Don't break these:**
- No motion on 100+ times-a-day actions (STD-when-to-animate-05).
- Never use ease-in on UI (STD-easing-duration-03).
- Never enter from scale(0) (STD-enter-exit-origin-01).
- Never use transition: all (STD-performance-properties-06).
- Never disable pinch zoom (STD-accessibility-motion-27).

<details><summary>Every theme (250 rules)</summary>

- **When to animate** (15 rules, 13 must): Decide whether to animate first; Name a valid purpose for every animation; Scale motion down as frequency rises; No motion on 100+ times-a-day actions; Never animate keyboard-initiated actions; Remove or shrink motion seen tens-of-times daily; Spend delight only on rare moments; Explanatory motion only in marketing, onboarding; and 5 more must rules. Locks `motion.duration.instant` 0ms.
- **Easing and duration** (12 rules, 10 must): Pick easing by the motion's job; Strong custom curves, not built-in keywords; Never use ease-in on UI; UI motion under 300ms unless justified; Duration budget for each element; Nothing over 1s unless illustrative; Duration grows with size and distance; Slow deliberate phase, snappy response; and 2 more must rules. Locks `motion.easing.linear` [0, 0, 1, 1], `motion.easing.hover` [0.25, 0.1, 0.25, 1], `motion.easing.enter` [0.23, 1, 0.32, 1], `motion.easing.exit` [0.23, 1, 0.32, 1], `motion.easing.standard` [0.77, 0, 0.175, 1], `motion.duration.micro` 100ms, `motion.duration.short` 150ms, `motion.duration.medium` 200ms, `motion.duration.long` 250ms.
- **Enter, exit and origin** (31 rules, 18 must): Never enter from scale(0); No opacity-only fade entrances; Scale popovers from their trigger; Keep modals scaling from center; Exit the way it entered; Dropdowns and popovers: scale 0.95, 200ms; Tooltips: scale 0.97, 125ms; Delay only the first tooltip; and 10 more must rules. Locks `motion.scale.enter` 0.95, `motion.duration.medium` 200ms (STD-easing-duration-07 wins), `motion.duration.tooltip` 125ms, `motion.scale.enter-tooltip` 0.97, `motion.duration.instant` 0ms (STD-when-to-animate-05 wins), `motion.duration.modal` 250ms, `motion.scale.enter-modal` 0.96, `motion.duration.stagger` 50ms, `motion.duration.reveal` 600ms, `motion.blur.crossfade` 2px, `motion.easing.drawer` [0.32, 0.72, 0, 1], `motion.duration.drawer` 500ms.
- **Springs and gestures** (32 rules, 21 must): Springs for anything a finger drives; Default springs are critically damped; Bounce only after a momentum gesture; Keep bounce subtle, 0.1 to 0.3; Sheet and drawer spring values; Every animation can be grabbed mid-flight; Never block input during transitions; Start from the on-screen value; and 13 more must rules. Locks `motion.spring.spatial.dampingRatio` 1.0, `motion.spring.spatial.stiffness` 246.7, `motion.spring.momentum` a composite value (see standards.md), `motion.spring.sheet` a composite value (see standards.md), `motion.spring.rotation` a composite value (see standards.md), `motion.gesture.deceleration-rate` 0.998, `motion.gesture.dismiss-velocity` 0.11, `motion.gesture.rubberband-constant` 0.55, `motion.gesture.direction-threshold` 10px.
- **Performance and properties** (17 rules, 11 must): Animate only transform and opacity; Only clip-path, accordion height, childless width; Never use transition: all; Motion: animate the full transform string; Keep per-frame values out of React state; Set drag transforms on the moving element; Pick the cheapest animation tool; Treat dropped frames as a regression; and 3 more must rules.
- **Accessibility in motion** (18 rules, 11 must): Ship reduced motion with the animation; Reduced motion is gentler, never zero; Check reduced motion by toggling it; Reduced transparency makes surfaces solid; Increased contrast gets solid, bordered surfaces; Scale layout with the user's text size; Gate hover motion to fine pointers; Build overlays on accessible primitives; and 3 more must rules. Locks `raw.reducedMotion` "replace", `motion.duration.reduced-fade` 200ms, `reduced:motion.transition.enter` a composite value (see standards.md), `reduced:motion.transition.exit` a composite value (see standards.md), `reduced:motion.transition.expand` a composite value (see standards.md).
- **Toasts, drawers and overlays** (25 rules, 9 must): React Native toasts: 300ms in, 250ms out; Fill gaps between toasts for hover; Pause toast timers in a hidden tab; Toast classNames need !important; Copy Sonner styles into shadow DOM; Drawer curve: cubic-bezier(0.32, 0.72, 0, 1); React Native: form sheets on both platforms; Feedback on press, commit on release; and 1 more must rule. Locks `motion.duration.toast` 400ms, `motion.easing.toast` [0.25, 0.1, 0.25, 1], `component.toast.gap` 14px, `component.toast.visible` 3, `component.toast.duration` 4000ms, `component.toast.offset.desktop` 32px, `component.toast.offset.mobile` 16px, `motion.easing.drawer` [0.32, 0.72, 0, 1] (STD-enter-exit-origin-41 wins), `motion.gesture.drag-lock-after-scroll` 100ms.
- **Mobile and touch** (35 rules, 28 must): Detect touch by capability, never by device; Remove the tap highlight flash globally; Press feedback scales to 0.97, briefly; Remove the tap delay on tappables; Touch targets 44pt on iOS, 48dp on Android; Size full-height layouts with dvh and svh; Form inputs at 16px or larger; Contain overscroll in app layouts; and 20 more must rules. Locks `motion.scale.press` 0.97, `motion.duration.micro` 100ms (STD-easing-duration-07 wins), `size.target.min` 44px, `font.size.input` 16px, `motion.spring.spatial.dampingRatio` 1.0 (STD-springs-gestures-04 wins).
- **Visual details** (51 rules, 21 must): Cap body text near 65ch; Tabular digits for changing numbers; Use the ellipsis character; Loosen tracking on uppercase labels; Make letter-spacing specific to size; Reserve underlines for links; Metric-matched fallback font stack; Never stack light translucent surfaces; and 13 more must rules.
- **Process, review and taste** (14 rules, 8 must): Motion that merely runs is not done; Self-check motion before finishing; Report review findings as one table; Close every motion review with Block or Approve; Make the motion call yourself; Keep the motion note to a few lines; Say when feel can't be judged from code; Judge feel on real hardware.

</details>

Every rule, with its values, reasons and sources: `opendesigner/standards.md` (it also has the 64 rules this file leaves out). Read the themes you touch before you build.

## Motion

> Zoom: sketch (0 of 3), 0 decisions in this area. To zoom in, answer Q-motion-01.
<!-- od:zoom area=motion level=0 -->

**Most movements take 200ms.** They turn into fades when a person asks for less motion.
Designers: motion system: duration, easing, springs · Code: `motion.duration.*, motion.easing.*`

<details><summary>More</summary>

**Intent.** Energy 15/100: the duration multiplier x0.86 scales the extra step (standards fix medium, long). Standard easing `cubic-bezier(0.77, 0, 0.175, 1)`, enter `cubic-bezier(0.23, 1, 0.32, 1)`, exit `cubic-bezier(0.23, 1, 0.32, 1)`. Spatial spring: damping 1.0, stiffness 246.7 (Apple duration 0.4s, bounce 0.0; web `linear()` sample over 590ms).

| Token | Value | Note |
|---|---|---|
| `motion.duration.instant` | 0ms | set by house standard STD-when-to-animate-05 |
| `motion.duration.micro` | 100ms | set by house standard STD-easing-duration-07 |
| `motion.duration.short` | 150ms | set by house standard STD-easing-duration-07 |
| `motion.duration.medium` | 200ms | set by house standard STD-easing-duration-07 |
| `motion.duration.long` | 250ms | set by house standard STD-easing-duration-07 |
| `motion.duration.extra` | 600ms | illustrative and marketing motion only, never UI (STD-easing-duration-06) |
| `motion.duration.medium-exit` | 160ms | derived: about 0.8 x medium |
| `motion.duration.long-exit` | 200ms | derived: about 0.8 x long |
| `motion.duration.drawer` | 500ms | set by house standard STD-enter-exit-origin-41 |
| `motion.duration.modal` | 250ms | set by house standard STD-enter-exit-origin-11 |
| `motion.duration.reduced-fade` | 200ms | set by house standard STD-accessibility-motion-02 |
| `motion.duration.reveal` | 600ms | set by house standard STD-enter-exit-origin-26 |
| `motion.duration.stagger` | 50ms | set by house standard STD-enter-exit-origin-13 |
| `motion.duration.toast` | 400ms | set by house standard STD-components-toasts-drawers-07 |
| `motion.duration.tooltip` | 125ms | set by house standard STD-enter-exit-origin-09 |

- Exits are derived, not set on their own: each is about 20% shorter than the entrance in force (medium-exit 160ms from medium 200ms, long-exit 200ms from long 250ms; STD-easing-duration-11). Change an entrance and its exit follows. Linear easing only for spinners and progress.
- Reduced motion (`prefers-reduced-motion` or `data-motion="reduced"`): travel becomes opacity, feedback stays, `motion.transition.move` is 0ms.
- Springs are stored as damping and stiffness in `$extensions.opendesigner.spring` because DTCG 2025.10 has no spring type.
- Haptics: light intensity where the platform has them; sound: hook H-sound is pending.

Decisions: D-0007 (34 values, standards).

</details>

## Modes and Themes

> Zoom: sketch (0 of 3), 1 decision in this area. To zoom in, answer Q-theme-03.
<!-- od:zoom area=modes level=0 -->

**The system has light and dark color modes, three spacing densities and a reduced-motion mode.**
Designers: modes: light, dark, density, motion · Code: `resolver modifiers, Figma collection modes`

<details><summary>More</summary>

**Your answers here** (each one either sets tokens or is a rule for this section):
- Should the app have light and dark modes that follow the device, or just one mode? **Light and dark, matching the device setting** (delegated; tokens; Q-theme-01)

**Intent.** Modes live in the DTCG resolver (`opendesigner/tokens/opendesigner.resolver.json`); modifiers are orthogonal, so no two set the same token.

| Modifier | Contexts | Default |
|---|---|---|
| theme | light, dark | light |
| density | spacious, comfortable, compact | comfortable |
| motion | standard, reduced | standard |

- Web: `prefers-color-scheme` with a `[data-theme]` override; `[data-density]`; `prefers-reduced-motion` with `[data-motion]` (see `opendesigner/build/css/tokens.css`).
- High-contrast themes are not generated; set `raw.contrastTarget` to AAA for 7:1 text everywhere.
- A second brand or a client re-skin may override the color primitives and `color.bg.brand`; semantic names never change.

Decisions: D-0015 (answers.Q-theme-01).

</details>

## Iconography and Imagery

> Zoom: sketch (0 of 3), 0 decisions in this area. To zoom in, answer Q-icon-01, Q-icon-02, Q-icon-06.
<!-- od:zoom area=iconography level=0 -->

**Icons are 20px by default.** The logo, photos and custom icons come from a person, not from the engine.
Designers: icon system: style, sizes, color · Code: `size.icon.*, icon.stroke.*, color.icon.*`

<details><summary>More</summary>

**Intent.** Default icon size 20px; sizes 16/20/24 pair with 14/16/20px text. Stroke follows the label weight: 1.5px at 16, 1.5px at 20, 2.0px at 24. Rest style: outline.

| Asset | Hook | Status |
|---|---|---|
| Logo and marks | H-logo | pending |
| Favicon set | H-favicon | pending |
| App icon | H-appicon | pending |
| Custom icons | H-icons | pending |
| Illustration | H-illus | pending |
| Photography | H-photo | pending |
| Motifs and brand shapes | H-motif | pending |

- Placeholders are labelled as placeholders. A generated stand-in is never shown as a finished brand asset.
- Icon-only buttons need an accessible name and a hit area of `size.target.min`.

Decisions: none recorded yet; values are defaults from references/levers.json.

</details>

## Content and Voice

> Zoom: sketch (0 of 3), 0 decisions in this area. To zoom in, answer Q-voice-01, Q-voice-02, Q-voice-03.
<!-- od:zoom area=content level=0 -->

**Words stay plain and short, and every button says what it does.**
Designers: content: voice, tone, microcopy · Code: `DESIGN.md Content and Voice section`

<details><summary>More</summary>

**Intent.** Draft: voice guidance level **none** (Brand presence 30); **title-case**; contractions **none** (Warmth 25). Voice guide hook H-voice: pending.

- Buttons say what they do in two to four words; errors say what happened and how to fix it.
- Reading level: plain language; avoid jargon in UI copy.
- Word list: not recorded yet (Q-voice-03).

Decisions: none recorded yet; values are defaults from references/levers.json.

</details>

## Accessibility

> Zoom: sketch (0 of 3), 0 decisions in this area. To zoom in, answer Q-aud-02, Q-aud-03, Q-aud-04.
<!-- od:zoom area=accessibility level=0 -->

**Text passes WCAG 2.2 AA contrast in every mode, and focus is always visible.**
Designers: WCAG 2.2 AA target · Code: `raw.contrastTarget`

<details><summary>More</summary>

**Your answers here** (each one either sets tokens or is a rule for this section):
- Who uses it, and how often: all day for work, often, or now and then on the go? **Often, in an everyday app** (delegated; tokens; Q-aud-01)

**Intent.** Standard: WCAG 2.2 AA. APCA is reported as advice only.

**The system guarantees:**
- text and edge contrast in every mode
- visible focus (2px ring, 2px offset, 3:1)
- minimum target sizes for each kind of input
- a reduced-motion mode
- rem-based type, so text scales to 200%
- text on colored fills chosen automatically

**Product teams own:** accessible names and labels, alt text, reading and focus order, and never using color alone. Also: clear error messages, dialogs that can be closed, no pre-checked consent boxes, and captions for media.

**Test on each platform:**
- keyboard only
- a screen reader (VoiceOver, NVDA or TalkBack)
- 200% zoom
- forced colors (Windows High Contrast)
- reduced motion
- touch on a phone, for every surface that allows touch

Decisions: none recorded yet; values are defaults from references/levers.json.

</details>

## Platforms and Devices

> Zoom: sketch (0 of 3), 1 decision in this area. To zoom in, answer Q-plat-05, Q-plat-10, Q-plat-08.
<!-- od:zoom area=platforms level=0 -->

**It runs on android, desktop, and each platform keeps its own navigation.**
Designers: target platforms · Code: `raw.platforms; size.target.min`

<details><summary>More</summary>

**Your answers here** (each one either sets tokens or is a rule for this section):
- Where will it run first: web, iOS, Android or desktop? **Android, Desktop app (macOS, Windows, or built with web tech)** (delegated; tokens; Q-plat-01)

**Intent.** Platforms: android, desktop. Inputs: pointer, touch. Brand presence 30: each platform keeps its own shapes and materials: yes; each platform keeps its own body text size: yes.

- Navigation, back, sheets and pickers stay native on every platform (DC-L10-02).
- Code files in `opendesigner/build/`: css, tailwind, compose (each uses the same token names, and Figma code syntax matches them). Not written for these platforms: swift (`engine.py export --format <name>` writes one).
- Fonts by platform: text: Host Grotesk: licensed for apps; not recorded for web, self-hosting.

Decisions: D-0011 (answers.Q-plat-01).

</details>

## Decisions

**201 decisions so far.** Each one says who set it and why.
Designers: decision history with reasons · Code: `opendesigner/decisions.md`

<details><summary>More</summary>

Your own decisions first (the newest value per path), then your changes to standards, then one row per standards batch. Full log: [opendesigner/decisions.md](opendesigner/decisions.md).

| Id | Path | Value | Set by | Reason |
|---|---|---|---|---|
| D-0002 | `context.product` | "Your files, backed up to Telegram, and every video ready to play." | assumed | read from the first paragraph of README.md; say if that's wrong |
| D-0006 | `answers.Q-scope-07` | "building" | assumed | read from the repo: code, but no deploy settings yet; say if that's wrong |
| D-0008 | `answers.Q-aud-01` | "regular" | delegated | sketch: picked for them |
| D-0009 | `context.audience` | "people who use it often, as an everyday app" | delegated | sketch: plain words for Q-aud-01, picked for them |
| D-0011 | `answers.Q-plat-01` | ["android", "desktop"] | delegated | sketch: picked for them |
| D-0012 | `raw.stack` | ["compose"] | chosen | sketch: the code stack the person named |
| D-0013 | `macros` | ["deferential", "minimal", "authoritative", "bold", "serious"] | delegated | sketch: picked for them (feel words: calm, confident, trustworthy) |
| D-0014 | `taste.feelWords` | ["calm", "confident", "trustworthy"] | delegated | sketch: feel words picked for them |
| D-0015 | `answers.Q-theme-01` | "system-light-dark" | delegated | sketch: picked for them |
| D-0016 | `answers.Q-scope-06` | ["app:operate", "media library:experience"] | delegated | sketch: picked for them |
| D-0017 | `dials.brandPresence` | 30 | delegated | Brief: calm, quiet workspace; user content (posters, photos) is the hero, so the brand stays in the background (DESIGN.md brief, 'Two moods') |
| D-0020 | `dials.roundness` | 100 | delegated | Owner's reference: 28px floating panels, pill search, pill buttons and circular icon buttons |
| D-0025 | `size.elevation.panel` | {"value": 24, "unit": "px"} | delegated | Owner's reference: panels float on a wide, very soft shadow instead of a border |
| D-0026 | `size.elevation.card` | {"value": 6, "unit": "px"} | delegated | Cards inside a panel lift slightly on the same soft shadow |
| D-0053 | `size.breakpoint.expanded` | {"value": 840, "unit": "px"} | delegated | Window class from DESIGN.md: rail + panels above this width |
| D-0054 | `size.breakpoint.detail` | {"value": 1100, "unit": "px"} | delegated | Drive's detail panel only where the list panel keeps a usable width (D-022) |
| D-0055 | `profile.handoff` | "yes" | chosen | Do it |
| D-0056 | `size.breakpoint.medium` | {"value": 600, "unit": "px"} | delegated | impeccable audit: tablets in portrait (600–840 dp) get the rail, not the phone's bottom bar (Material: navigation matched to size) |
| D-0057 | `color.folder.blue` | {"colorSpace": "srgb", "components": [0.8627, 0.902, 0.9647], "hex": "#dce6f6"} | delegated | Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D) |
| D-0058 | `dark:color.folder.blue` | {"colorSpace": "srgb", "components": [0.1451, 0.1961, 0.2745], "hex": "#253246"} | delegated | Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D), dark variant |
| D-0059 | `color.folder.lilac` | {"colorSpace": "srgb", "components": [0.898, 0.8706, 0.9569], "hex": "#e5def4"} | delegated | Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D) |
| D-0060 | `dark:color.folder.lilac` | {"colorSpace": "srgb", "components": [0.1765, 0.1608, 0.251], "hex": "#2d2940"} | delegated | Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D), dark variant |
| D-0061 | `color.folder.peach` | {"colorSpace": "srgb", "components": [0.9608, 0.8784, 0.8353], "hex": "#f5e0d5"} | delegated | Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D) |
| D-0062 | `dark:color.folder.peach` | {"colorSpace": "srgb", "components": [0.2314, 0.1686, 0.149], "hex": "#3b2b26"} | delegated | Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D), dark variant |
| D-0063 | `color.folder.mint` | {"colorSpace": "srgb", "components": [0.8549, 0.9294, 0.8824], "hex": "#daede1"} | delegated | Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D) |
| D-0064 | `dark:color.folder.mint` | {"colorSpace": "srgb", "components": [0.1294, 0.2039, 0.1647], "hex": "#21342a"} | delegated | Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D), dark variant |
| D-0065 | `color.folder.sand` | {"colorSpace": "srgb", "components": [0.949, 0.9059, 0.8039], "hex": "#f2e7cd"} | delegated | Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D) |
| D-0066 | `dark:color.folder.sand` | {"colorSpace": "srgb", "components": [0.2157, 0.1882, 0.1294], "hex": "#373021"} | delegated | Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D), dark variant |
| D-0102 | `raw.brandColor` | "#2f6bef" | chosen | Owner picked style 5 (soft blue cloud) from the round 2 options; replaces the near-black accent |
| D-0103 | `color.bg.action.primary-hover` | {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"} | delegated | Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark |
| D-0104 | `color.bg.accent.bold-hover` | {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"} | delegated | Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark |
| D-0105 | `color.bg.action.primary-pressed` | {"colorSpace": "srgb", "components": [0.1216, 0.2941, 0.7216], "hex": "#1f4bb8"} | delegated | Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark |
| D-0106 | `color.bg.accent.bold-pressed` | {"colorSpace": "srgb", "components": [0.1216, 0.2941, 0.7216], "hex": "#1f4bb8"} | delegated | Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark |
| D-0114 | `dark:color.text.accent` | {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"} | delegated | Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark |
| D-0115 | `dark:color.text.link` | {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"} | delegated | Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark |
| D-0116 | `dark:color.icon.accent` | {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"} | delegated | Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark |
| D-0117 | `dark:color.border.focus` | {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"} | delegated | Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark |
| D-0119 | `color.surface.backdrop` | {"colorSpace": "srgb", "components": [0.9333, 0.949, 0.9725], "hex": "#eef2f8"} | delegated | Style 5 (owner: '5 soft blue cloud'): one flat pale-blue ground behind white cards, no warm wash |
| D-0120 | `color.surface.backdrop-warm` | {"colorSpace": "srgb", "components": [0.9333, 0.949, 0.9725], "hex": "#eef2f8"} | delegated | Style 5 (owner: '5 soft blue cloud'): one flat pale-blue ground behind white cards, no warm wash |
| D-0121 | `color.surface.folder-blue` | {"colorSpace": "srgb", "components": [0.498, 0.6588, 0.9608], "hex": "#7fa8f5"} | delegated | Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits... |

63 more in the full log.

</details>

## Open Items

**These parts are still defaults, guesses, or waiting for a person.**

- Still defaults (zoom 0, sketch): Colors, Typography, Layout, Elevation & Depth, Shapes, Components, Motion, Modes and Themes, Iconography and Imagery, Content and Voice, Accessibility, Platforms and Devices
- Assets not final: Logo, wordmark, symbol, lockups (H-logo): pending; App icon (H-appicon): pending; Favicon set (H-favicon): pending; Custom icons, pictograms, spot icons (H-icons): pending; Illustration, characters, empty-state art (H-illus): pending; Photography and art direction (H-photo): pending; Brand typeface files (H-type): pending; Fixed brand colors (H-color): pending; Motion signature and rich media (H-motion): pending; Graphic devices, patterns, textures, brand gradients, signature shape (H-motif): pending; UI sounds and sonic logo (H-sound): pending; Custom haptic patterns (H-haptic): pending; Voice and tone guide (H-voice): pending; Brand guidelines PDF (H-brandbook): pending
- Answers taken on assumption or delegated: context.product (assumed), answers.Q-plat-01 (delegated), answers.Q-theme-01 (delegated), answers.Q-scope-07 (assumed), answers.Q-aud-01 (delegated), context.audience (delegated), macros (delegated), taste.feelWords (delegated), answers.Q-scope-06 (delegated), dials.brandPresence (delegated), dials.roundness (delegated), overrides.color.surface.backdrop (delegated), overrides.color.surface.backdrop-warm (delegated), overrides.size.elevation.panel (delegated), overrides.size.elevation.card (delegated), overrides.dark:color.text.accent (delegated), overrides.dark:color.text.link (delegated), overrides.dark:color.icon.accent (delegated), overrides.dark:color.border.focus (delegated), overrides.color.bg.action.primary-pressed (delegated), overrides.color.bg.accent.bold-pressed (delegated), overrides.color.bg.action.primary-hover (delegated), overrides.color.bg.accent.bold-hover (delegated), overrides.size.breakpoint.expanded (delegated), overrides.size.breakpoint.detail (delegated), overrides.size.breakpoint.medium (delegated), overrides.color.folder.blue (delegated), overrides.dark:color.folder.blue (delegated), overrides.color.folder.lilac (delegated), overrides.dark:color.folder.lilac (delegated), overrides.color.folder.peach (delegated), overrides.dark:color.folder.peach (delegated), overrides.color.folder.mint (delegated), overrides.dark:color.folder.mint (delegated), overrides.color.folder.sand (delegated), overrides.dark:color.folder.sand (delegated), overrides.color.surface.folder-blue (delegated), overrides.dark:color.surface.folder-blue (delegated), overrides.color.surface.folder-lilac (delegated), overrides.dark:color.surface.folder-lilac (delegated), overrides.color.surface.folder-peach (delegated), overrides.dark:color.surface.folder-peach (delegated), overrides.color.surface.folder-mint (delegated), overrides.dark:color.surface.folder-mint (delegated), overrides.color.surface.folder-sand (delegated), overrides.dark:color.surface.folder-sand (delegated), overrides.color.surface.folder-blue-deep (delegated), overrides.dark:color.surface.folder-blue-deep (delegated), overrides.color.surface.folder-lilac-deep (delegated), overrides.dark:color.surface.folder-lilac-deep (delegated), overrides.color.surface.folder-peach-deep (delegated), overrides.dark:color.surface.folder-peach-deep (delegated), overrides.color.surface.folder-mint-deep (delegated), overrides.dark:color.surface.folder-mint-deep (delegated), overrides.color.surface.folder-sand-deep (delegated), overrides.dark:color.surface.folder-sand-deep (delegated), overrides.text.title.sm (delegated)
- Waivers: od-ignore: owner's typography rule, the export drops it: approved by the owner: "Headings: Host Grotesk, weight 600, letter-spacing -0.02em. Body text: Host Grotesk, weight 400, 17px, line-height 1.5"
- Licence risks: Host Grotesk: confirm the web licence (record it with engine.py set raw.fontLicence).
- Validation: 0 errors, 1 warnings.

## Audit Ledger

**What each implementation round did, what broke, and what was skipped on purpose, with the reason and who decided.**

| Round | Item | Status | Note, or why it was skipped and who decided |
|---|---|---|---|
| R1 Reference restyle: shell, controls, file items | shell.backdrop | Done |  |
| R1 Reference restyle: shell, controls, file items | shell.rail | Done |  |
| R1 Reference restyle: shell, controls, file items | shell.search | Done |  |
| R1 Reference restyle: shell, controls, file items | shell.panel | Done |  |
| R1 Reference restyle: shell, controls, file items | comp.action.button | Done |  |
| R1 Reference restyle: shell, controls, file items | comp.input.text | Done |  |
| R1 Reference restyle: shell, controls, file items | file.row | Done |  |
| R1 Reference restyle: shell, controls, file items | file.tile | Done |  |
| R1 Reference restyle: shell, controls, file items | phone.nav | Done |  |

Every item is done or skipped on purpose.

## For Agents

**AI agents: read this file and the tokens before you change any screen.**

1. Before any visual work, read this file, PRODUCT.md and `opendesigner/tokens/` (start at `opendesigner/tokens/opendesigner.resolver.json`).
2. Use tokens, never raw values: CSS `var(--ds-...)`, Tailwind classes from `opendesigner/build/tailwind/theme.css`. In Compose: colors from `LocalDsColors.current` (provide `DsLightColors` or `DsDarkColors`), then `DsSpace`, `DsType` and `DsMotion`.
3. Do not change a locked decision without asking the owner. Keep new screens inside the taste card at the top of the Overview, and never add anything on its Never list without asking.
4. To change the system: `engine.py set <path> <value> --why "..."`, then `engine.py generate`, `engine.py validate`, `engine.py design-md`.
5. To extend: add a decision (never hand-edit tokens or this file). Keep semantic names the same across modes. Deprecate instead of deleting.
6. Every build: open a round (`engine.py ledger start "<what>" --items ...`), build from the tokens, run `engine.py review`, check the rendered page with opendesigner-review and show screenshots at phone and desktop width, mark each ledger item done or waived (with the owner's words), then re-read this file.
7. Status colours (success, warning, danger, info) carry one meaning each and never alone: follow Status and Feedback above (`opendesigner/build/status.json` holds the same map). After every action, show what happened as it says.
8. Follow the Standards section. Change a standard only when the person explicitly asks: `engine.py standard override <id> --why "<their words>"`.

**Tailwind v4 classes** (one import: `@import "tailwindcss"; @import "<path>/opendesigner/build/tailwind/theme.css";`; Tailwind's default colors, text sizes, radii and shadows are switched off, so only these exist). They need a Tailwind build that imports that file. In plain HTML with no build step, use the CSS name beside each class from `opendesigner/build/css/tokens.css`; never load Tailwind from a CDN script. Each row is one token under its two names:

| Area | Tailwind class | Plain CSS (no build step) |
|---|---|---|
| Color | `bg-action-primary` | `var(--ds-color-bg-action-primary)` |
| Color | `hover:bg-action-primary-hover` | `var(--ds-color-bg-action-primary-hover)` |
| Color | `active:bg-action-primary-pressed` | `var(--ds-color-bg-action-primary-pressed)` |
| Color | `text-on-action` | `var(--ds-color-text-on-action)` |
| Color | `bg-surface-base` | `var(--ds-color-surface-base)` |
| Color | `bg-surface-raised` | `var(--ds-color-surface-raised)` |
| Color | `text-fg-primary` | `var(--ds-color-text-primary)` |
| Color | `text-fg-secondary` | `var(--ds-color-text-secondary)` |
| Color | `text-fg-link` | `var(--ds-color-text-link)` |
| Color | `border-line-subtle` | `var(--ds-color-border-subtle)` |
| Color | `border-line-input` | `var(--ds-color-border-input)` |
| Color | `outline-line-focus` | `var(--ds-color-border-focus)` |
| Color | `bg-danger-bold` | `var(--ds-color-bg-danger-bold)` |
| Layout | `p-inset-md` | `var(--ds-space-inset-md)` |
| Layout | `gap-stack-md` | `var(--ds-space-stack-md)` |
| Layout | `gap-inline-sm` | `var(--ds-space-inline-sm)` |
| Layout | `h-control-md` | `var(--ds-size-control-md)` |
| Layout | `size-icon-md` | `var(--ds-size-icon-md)` |
| Layout | `min-h-target-min` | `var(--ds-size-target-min)` |
| Shape | `rounded-control` | `var(--ds-radius-control)` |
| Shape | `rounded-container` | `var(--ds-radius-container)` |
| Shape | `rounded-overlay` | `var(--ds-radius-overlay)` |
| Shape | `rounded-full` | `var(--ds-radius-full)` |
| Elevation | `shadow-raised` | `var(--ds-elevation-raised)` |
| Elevation | `shadow-floating` | `var(--ds-elevation-floating)` |
| Elevation | `shadow-overlay` | `var(--ds-elevation-overlay)` |
| Type | `text-body-md` | `.ds-text-body-md` (a text style class) |
| Type | `text-label-lg` | `.ds-text-label-lg` (a text style class) |
| Type | `text-title-md` | `.ds-text-title-md` (a text style class) |
| Type | `text-headline-md` | `.ds-text-headline-md` (a text style class) |
| Motion | `transition-feedback` | `var(--ds-motion-transition-feedback-duration)` and `var(--ds-motion-transition-feedback-easing)` |
| Motion | `ease-enter` | `var(--ds-motion-easing-enter)` |
| Motion | `ease-exit` | `var(--ds-motion-easing-exit)` |
| Motion | `ease-hover` | `var(--ds-motion-easing-hover)` |

## Notes

Hand-written notes kept from sections this file no longer has.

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
| Home | Rail button | Bottom bar tab | Navigation rail |
| Drive | Rail button; list panel + detail panel | Bottom bar tab | Rail + list/detail |
| Media | Rail button | Bottom bar tab | Rail |
| Photos | Rail button | Inside Home or Media (P1) | Rail |
| Transfers | Toolbar indicator + panel | Notification + sheet from a top-bar indicator | Same as phone |
| Search | ⌘K / Ctrl+K palette + toolbar field | Expanding search in top bar | Same |
| Settings | macOS: app menu ⌘, ; rail footer | Gear in the top bar | Rail footer |

### Layout
- Window classes:
  - **compact** < 600 dp (phone);
  - **medium** 600–840 dp (tablet portrait, narrow window);
  - **expanded** > 840 dp (desktop, tablet landscape).
- **Desktop is expanded by default:** an icon rail, then the screen in a floating panel on a soft backdrop; Drive adds a details panel on the right (D-022). Minimum window 960×600.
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
