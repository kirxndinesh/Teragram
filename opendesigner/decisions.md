# Decisions

Append-only, ADR-style (spec 7.9): one entry per decision, newest last. A later entry for the same path supersedes an earlier one; nothing is edited or deleted. set_by is chosen, confirmed_default, auto_default, assumed, delegated, reference, asset or standard.

## D-0001 · init with defaults
- set_by: auto_default · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Start of the design system; every default traces to references/levers.json.

## D-0002 · context.product = "Your files, backed up to Telegram, and every video ready to play."
- set_by: assumed · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: read from the first paragraph of README.md; say if that's wrong
- previous value: ""

## D-0003 · answers.Q-plat-01 = ["web", "android"]
- set_by: assumed · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: read from the files (HTML pages, an Android project); say if that's wrong
- also set: raw.platforms = ["web", "android"] (from Q-plat-01)

## D-0004 · raw.brandColor = "#2f5d8a"
- set_by: assumed · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: read from the code: the colour the CSS uses most on button, buttonBorder, buttonText, focus, token (6 uses, high confidence); say if that's wrong

## D-0005 · answers.Q-theme-01 = "system-light-dark"
- set_by: assumed · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: read from prefers-color-scheme: dark in webapp/src/style.css; say if that's wrong
- also set: raw.flags.darkMode = true (from Q-theme-01)
- also set: raw.defaultTheme = "system" (from Q-theme-01)

## D-0006 · answers.Q-scope-07 = "building"
- set_by: assumed · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: read from the repo: code, but no deploy settings yet; say if that's wrong

## D-0007 · House standards v4: 314 applied
- set_by: standard · locked: yes · date: 2026-12-01 · supersedes: none · source_ref: standards.json v4
- reason: OpenDesigner's house standards (sources marked non-negotiable) are applied without asking and locked. Change one only when the person asks: engine.py standard override <id> --why "<their words>".
- <details><summary>314 standards</summary> STD-when-to-animate-01, STD-when-to-animate-03, STD-when-to-animate-04, STD-when-to-animate-05, STD-when-to-animate-06, STD-when-to-animate-07, STD-when-to-animate-08, STD-when-to-animate-09, STD-when-to-animate-10, STD-when-to-animate-11, STD-when-to-animate-13, STD-when-to-animate-14, STD-when-to-animate-15, STD-when-to-animate-16, STD-when-to-animate-17, STD-when-to-animate-20, STD-when-to-animate-22, STD-easing-duration-01, STD-easing-duration-02, STD-easing-duration-03, STD-easing-duration-06, STD-easing-duration-07, STD-easing-duration-09, STD-easing-duration-10, STD-easing-duration-11, STD-easing-duration-12, STD-easing-duration-13, STD-easing-duration-15, STD-easing-duration-17, STD-easing-duration-19, STD-enter-exit-origin-01, STD-enter-exit-origin-02, STD-enter-exit-origin-03, STD-enter-exit-origin-04, STD-enter-exit-origin-06, STD-enter-exit-origin-08, STD-enter-exit-origin-09, STD-enter-exit-origin-10, STD-enter-exit-origin-11, STD-enter-exit-origin-12, STD-enter-exit-origin-13, STD-enter-exit-origin-16, STD-enter-exit-origin-17, STD-enter-exit-origin-21, STD-enter-exit-origin-23, STD-enter-exit-origin-24, STD-enter-exit-origin-25, STD-enter-exit-origin-26, STD-enter-exit-origin-27, STD-enter-exit-origin-28, STD-enter-exit-origin-29, STD-enter-exit-origin-30, STD-enter-exit-origin-31, STD-enter-exit-origin-33, STD-enter-exit-origin-37, STD-enter-exit-origin-38, STD-enter-exit-origin-39, STD-enter-exit-origin-40, STD-enter-exit-origin-41, STD-enter-exit-origin-42, STD-enter-exit-origin-43, STD-enter-exit-origin-44, STD-springs-gestures-01, STD-springs-gestures-02, STD-springs-gestures-04, STD-springs-gestures-05, STD-springs-gestures-06, STD-springs-gestures-07, STD-springs-gestures-08, STD-springs-gestures-09, STD-springs-gestures-11, STD-springs-gestures-12, STD-springs-gestures-13, STD-springs-gestures-14, STD-springs-gestures-15, STD-springs-gestures-16, STD-springs-gestures-17, STD-springs-gestures-18, STD-springs-gestures-19, STD-springs-gestures-20, STD-springs-gestures-21, STD-springs-gestures-25, STD-springs-gestures-26, STD-springs-gestures-28, STD-springs-gestures-30, STD-springs-gestures-34, STD-springs-gestures-39, STD-springs-gestures-41, STD-springs-gestures-42, STD-springs-gestures-45, STD-springs-gestures-59, STD-springs-gestures-60, STD-springs-gestures-61, STD-springs-gestures-63, STD-performance-properties-01, STD-performance-properties-02, STD-performance-properties-06, STD-performance-properties-09, STD-performance-properties-10, STD-performance-properties-11, STD-performance-properties-12, STD-performance-properties-13, STD-performance-properties-14, STD-performance-properties-15, STD-performance-properties-16, STD-performance-properties-17, STD-performance-properties-18, STD-performance-properties-19, STD-performance-properties-20, STD-performance-properties-24, STD-performance-properties-25, STD-accessibility-motion-01, STD-accessibility-motion-02, STD-accessibility-motion-05, STD-accessibility-motion-06, STD-accessibility-motion-07, STD-accessibility-motion-08, STD-accessibility-motion-09, STD-accessibility-motion-10, STD-accessibility-motion-11, STD-accessibility-motion-12, STD-accessibility-motion-13, STD-accessibility-motion-15, STD-accessibility-motion-16, STD-accessibility-motion-17, STD-accessibility-motion-18, STD-accessibility-motion-20, STD-accessibility-motion-23, STD-accessibility-motion-24, STD-accessibility-motion-26, STD-accessibility-motion-27, STD-components-toasts-drawers-03, STD-components-toasts-drawers-07, STD-components-toasts-drawers-08, STD-components-toasts-drawers-10, STD-components-toasts-drawers-11, STD-components-toasts-drawers-12, STD-components-toasts-drawers-13, STD-components-toasts-drawers-14, STD-components-toasts-drawers-15, STD-components-toasts-drawers-16, STD-components-toasts-drawers-17, STD-components-toasts-drawers-18, STD-components-toasts-drawers-25, STD-components-toasts-drawers-29, STD-components-toasts-drawers-30, STD-components-toasts-drawers-33, STD-components-toasts-drawers-34, STD-components-toasts-drawers-37, STD-components-toasts-drawers-40, STD-components-toasts-drawers-44, STD-components-toasts-drawers-45, STD-components-toasts-drawers-48, STD-components-toasts-drawers-60, STD-components-toasts-drawers-65, STD-components-toasts-drawers-72, STD-components-toasts-drawers-77, STD-mobile-touch-02, STD-mobile-touch-03, STD-mobile-touch-05, STD-mobile-touch-06, STD-mobile-touch-07, STD-mobile-touch-08, STD-mobile-touch-09, STD-mobile-touch-10, STD-mobile-touch-11, STD-mobile-touch-13, STD-mobile-touch-14, STD-mobile-touch-15, STD-mobile-touch-16, STD-mobile-touch-17, STD-mobile-touch-18, STD-mobile-touch-19, STD-mobile-touch-20, STD-mobile-touch-21, STD-mobile-touch-24, STD-mobile-touch-28, STD-mobile-touch-30, STD-mobile-touch-33, STD-mobile-touch-34, STD-mobile-touch-35, STD-mobile-touch-36, STD-mobile-touch-37, STD-mobile-touch-38, STD-mobile-touch-41, STD-mobile-touch-42, STD-mobile-touch-48, STD-mobile-touch-51, STD-mobile-touch-60, STD-mobile-touch-61, STD-mobile-touch-62, STD-mobile-touch-67, STD-mobile-touch-70, STD-visual-details-01, STD-visual-details-02, STD-visual-details-03, STD-visual-details-04, STD-visual-details-05, STD-visual-details-06, STD-visual-details-07, STD-visual-details-08, STD-visual-details-09, STD-visual-details-10, STD-visual-details-11, STD-visual-details-13, STD-visual-details-14, STD-visual-details-15, STD-visual-details-16, STD-visual-details-17, STD-visual-details-18, STD-visual-details-19, STD-visual-details-20, STD-visual-details-21, STD-visual-details-24, STD-visual-details-25, STD-visual-details-26, STD-visual-details-27, STD-visual-details-28, STD-visual-details-29, STD-visual-details-30, STD-visual-details-31, STD-visual-details-32, STD-visual-details-33, STD-visual-details-34, STD-visual-details-35, STD-visual-details-36, STD-visual-details-37, STD-visual-details-38, STD-visual-details-39, STD-visual-details-40, STD-visual-details-41, STD-visual-details-42, STD-visual-details-43, STD-visual-details-44, STD-visual-details-45, STD-visual-details-46, STD-visual-details-47, STD-visual-details-48, STD-visual-details-49, STD-visual-details-50, STD-visual-details-51, STD-visual-details-55, STD-visual-details-56, STD-visual-details-57, STD-visual-details-59, STD-visual-details-64, STD-process-review-taste-01, STD-process-review-taste-02, STD-process-review-taste-03, STD-process-review-taste-04, STD-process-review-taste-05, STD-process-review-taste-06, STD-process-review-taste-07, STD-process-review-taste-08, STD-process-review-taste-09, STD-process-review-taste-10, STD-process-review-taste-11, STD-process-review-taste-12, STD-process-review-taste-13, STD-process-review-taste-14, STD-process-review-taste-15, STD-process-review-taste-16, STD-process-review-taste-17, STD-process-review-taste-18, STD-process-review-taste-19, STD-process-review-taste-20, STD-process-review-taste-21, STD-process-review-taste-22, STD-process-review-taste-23, STD-process-review-taste-24, STD-process-review-taste-25, STD-process-review-taste-26, STD-process-review-taste-27, STD-process-review-taste-28, STD-process-review-taste-29, STD-process-review-taste-30, STD-process-review-taste-31, STD-process-review-taste-32, STD-process-review-taste-33, STD-process-review-taste-34, STD-process-review-taste-35, STD-process-review-taste-36, STD-process-review-taste-37, STD-process-review-taste-38, STD-process-review-taste-39, STD-process-review-taste-40, STD-process-review-taste-41, STD-process-review-taste-42, STD-process-review-taste-43, STD-process-review-taste-44, STD-process-review-taste-45, STD-process-review-taste-46, STD-process-review-taste-47, STD-process-review-taste-48, STD-process-review-taste-49, STD-process-review-taste-50, STD-process-review-taste-51, STD-process-review-taste-52, STD-process-review-taste-53, STD-process-review-taste-54, STD-process-review-taste-55, STD-process-review-taste-56, STD-process-review-taste-57, STD-process-review-taste-58, STD-process-review-taste-59, STD-process-review-taste-60, STD-process-review-taste-62, STD-process-review-taste-63, STD-process-review-taste-64, STD-process-review-taste-65, STD-process-review-taste-66, STD-process-review-taste-67, STD-visual-details-65, STD-visual-details-66</details>
- STD-when-to-animate-01: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-03: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-04: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-05: motion.duration.instant = 0ms
- STD-when-to-animate-06: followed; it sets no values (DESIGN.md and review carry it)
- STD-when-to-animate-07: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-08: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-09: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-10: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-11: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-13: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-14: followed; it sets no values (DESIGN.md and review carry it)
- STD-when-to-animate-15: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-16: followed; it sets no values
- STD-when-to-animate-17: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-20: followed; it sets no values (DESIGN.md carries it)
- STD-when-to-animate-22: followed; it sets no values
- STD-easing-duration-01: motion.easing.linear = [0, 0, 1, 1]
- STD-easing-duration-01: motion.easing.hover = [0.25, 0.1, 0.25, 1]
- STD-easing-duration-02: motion.easing.enter = [0.23, 1, 0.32, 1]
- STD-easing-duration-02: motion.easing.exit = [0.23, 1, 0.32, 1]
- STD-easing-duration-02: motion.easing.standard = [0.77, 0, 0.175, 1]
- STD-easing-duration-03: followed; it sets no values (DESIGN.md and review carry it)
- STD-easing-duration-06: followed; it sets no values (DESIGN.md and review carry it)
- STD-easing-duration-07: motion.duration.micro = 100ms
- STD-easing-duration-07: motion.duration.short = 150ms
- STD-easing-duration-07: motion.duration.medium = 200ms
- STD-easing-duration-07: motion.duration.long = 250ms
- STD-easing-duration-09: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-10: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-11: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-12: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-13: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-15: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-17: followed; it sets no values (DESIGN.md carries it)
- STD-easing-duration-19: followed; it sets no values
- STD-enter-exit-origin-01: motion.scale.enter = 0.95
- STD-enter-exit-origin-02: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-03: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-04: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-06: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-08: motion.duration.medium = 200ms
- STD-enter-exit-origin-08: motion.scale.enter = 0.95
- STD-enter-exit-origin-09: motion.duration.tooltip = 125ms
- STD-enter-exit-origin-09: motion.scale.enter-tooltip = 0.97
- STD-enter-exit-origin-10: motion.duration.instant = 0ms
- STD-enter-exit-origin-11: motion.duration.modal = 250ms
- STD-enter-exit-origin-11: motion.scale.enter-modal = 0.96
- STD-enter-exit-origin-12: motion.duration.modal = 250ms
- STD-enter-exit-origin-13: motion.duration.stagger = 50ms
- STD-enter-exit-origin-16: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-17: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-21: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-23: motion.duration.medium = 200ms
- STD-enter-exit-origin-24: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-25: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-26: motion.duration.reveal = 600ms
- STD-enter-exit-origin-27: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-28: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-29: motion.blur.crossfade = 2px
- STD-enter-exit-origin-30: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-31: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-33: followed; it sets no values (DESIGN.md and review carry it)
- STD-enter-exit-origin-37: followed; it sets no values
- STD-enter-exit-origin-38: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-39: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-40: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-41: motion.easing.drawer = [0.32, 0.72, 0, 1]
- STD-enter-exit-origin-41: motion.duration.drawer = 500ms
- STD-enter-exit-origin-42: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-43: followed; it sets no values (DESIGN.md carries it)
- STD-enter-exit-origin-44: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-01: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-02: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-04: motion.spring.spatial.dampingRatio = 1.0
- STD-springs-gestures-04: motion.spring.spatial.stiffness = 246.7
- STD-springs-gestures-05: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-06: motion.spring.momentum = {"dampingRatio": 0.8, "stiffness": 246.7, "mass": 1}
- STD-springs-gestures-07: followed; it sets no values (DESIGN.md and review carry it)
- STD-springs-gestures-08: motion.spring.sheet = {"dampingRatio": 0.8, "stiffness": 438.6, "mass": 1}
- STD-springs-gestures-09: motion.spring.rotation = {"dampingRatio": 0.8, "stiffness": 246.7, "mass": 1}
- STD-springs-gestures-11: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-12: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-13: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-14: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-15: followed; it sets no values (DESIGN.md and review carry it)
- STD-springs-gestures-16: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-17: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-18: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-19: motion.gesture.deceleration-rate = 0.998
- STD-springs-gestures-20: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-21: motion.gesture.dismiss-velocity = 0.11
- STD-springs-gestures-25: motion.gesture.rubberband-constant = 0.55
- STD-springs-gestures-26: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-28: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-30: motion.gesture.direction-threshold = 10px
- STD-springs-gestures-34: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-39: followed; it sets no values (DESIGN.md and review carry it)
- STD-springs-gestures-41: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-42: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-45: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-59: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-60: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-61: followed; it sets no values (DESIGN.md carries it)
- STD-springs-gestures-63: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-01: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-02: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-06: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-09: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-10: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-11: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-12: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-13: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-14: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-15: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-16: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-17: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-18: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-19: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-20: followed; it sets no values (DESIGN.md and review carry it)
- STD-performance-properties-24: followed; it sets no values (DESIGN.md carries it)
- STD-performance-properties-25: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-01: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-02: raw.reducedMotion = "replace"
- STD-accessibility-motion-02: motion.duration.reduced-fade = 200ms
- STD-accessibility-motion-02: reduced:motion.transition.enter = {"duration": "{motion.duration.reduced-fade}", "delay": {"value": 0, "unit": "ms"}, "timingFunction": [0.25, 0.1, 0.25, 1]}
- STD-accessibility-motion-02: reduced:motion.transition.exit = {"duration": "{motion.duration.reduced-fade}", "delay": {"value": 0, "unit": "ms"}, "timingFunction": [0.25, 0.1, 0.25, 1]}
- STD-accessibility-motion-02: reduced:motion.transition.expand = {"duration": "{motion.duration.reduced-fade}", "delay": {"value": 0, "unit": "ms"}, "timingFunction": [0.25, 0.1, 0.25, 1]}
- STD-accessibility-motion-05: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-06: followed; it sets no values
- STD-accessibility-motion-07: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-08: followed; it sets no values (DESIGN.md and review carry it)
- STD-accessibility-motion-09: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-10: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-11: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-12: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-13: followed; it sets no values (DESIGN.md and review carry it)
- STD-accessibility-motion-15: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-16: followed; it sets no values (DESIGN.md and review carry it)
- STD-accessibility-motion-17: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-18: followed; it sets no values
- STD-accessibility-motion-20: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-23: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-24: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-26: followed; it sets no values (DESIGN.md carries it)
- STD-accessibility-motion-27: followed; it sets no values (DESIGN.md and review carry it)
- STD-components-toasts-drawers-03: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-07: motion.duration.toast = 400ms
- STD-components-toasts-drawers-07: motion.easing.toast = [0.25, 0.1, 0.25, 1]
- STD-components-toasts-drawers-08: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-10: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-11: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-12: component.toast.gap = 14px
- STD-components-toasts-drawers-13: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-14: component.toast.visible = 3
- STD-components-toasts-drawers-15: component.toast.duration = 4000ms
- STD-components-toasts-drawers-16: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-17: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-18: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-25: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-29: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-30: component.toast.offset.desktop = 32px
- STD-components-toasts-drawers-30: component.toast.offset.mobile = 16px
- STD-components-toasts-drawers-33: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-34: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-37: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-40: motion.easing.drawer = [0.32, 0.72, 0, 1]
- STD-components-toasts-drawers-44: motion.gesture.drag-lock-after-scroll = 100ms
- STD-components-toasts-drawers-45: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-48: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-60: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-65: followed; it sets no values
- STD-components-toasts-drawers-72: followed; it sets no values (DESIGN.md carries it)
- STD-components-toasts-drawers-77: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-02: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-03: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-05: motion.scale.press = 0.97
- STD-mobile-touch-05: motion.duration.micro = 100ms
- STD-mobile-touch-06: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-07: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-08: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-09: not mapped (size.target.touch: it would break a check the engine enforces: size.target.touch is 44px, below the 48px minimum)
- STD-mobile-touch-09: size.target.min = 44px
- STD-mobile-touch-10: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-11: font.size.input = 16px
- STD-mobile-touch-13: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-14: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-15: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-16: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-17: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-18: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-19: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-20: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-21: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-24: followed; it sets no values
- STD-mobile-touch-28: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-30: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-33: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-34: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-35: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-36: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-37: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-38: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-41: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-42: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-48: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-51: motion.spring.spatial.dampingRatio = 1.0
- STD-mobile-touch-60: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-61: followed; it sets no values (DESIGN.md and review carry it)
- STD-mobile-touch-62: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-67: followed; it sets no values (DESIGN.md carries it)
- STD-mobile-touch-70: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-01: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-02: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-03: followed; it sets no values (DESIGN.md and review carry it)
- STD-visual-details-04: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-05: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-06: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-07: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-08: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-09: followed; it sets no values (DESIGN.md and review carry it)
- STD-visual-details-10: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-11: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-13: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-14: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-15: followed; it sets no values (DESIGN.md and review carry it)
- STD-visual-details-16: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-17: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-18: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-19: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-20: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-21: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-24: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-25: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-26: followed; it sets no values (DESIGN.md and review carry it)
- STD-visual-details-27: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-28: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-29: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-30: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-31: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-32: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-33: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-34: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-35: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-36: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-37: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-38: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-39: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-40: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-41: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-42: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-43: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-44: followed; it sets no values
- STD-visual-details-45: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-46: followed; it sets no values
- STD-visual-details-47: followed; it sets no values
- STD-visual-details-48: followed; it sets no values
- STD-visual-details-49: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-50: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-51: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-55: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-56: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-57: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-59: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-64: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-01: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-02: followed; it sets no values
- STD-process-review-taste-03: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-04: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-05: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-06: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-07: followed; it sets no values
- STD-process-review-taste-08: followed; it sets no values
- STD-process-review-taste-09: followed; it sets no values
- STD-process-review-taste-10: followed; it sets no values
- STD-process-review-taste-11: followed; it sets no values
- STD-process-review-taste-12: followed; it sets no values
- STD-process-review-taste-13: followed; it sets no values
- STD-process-review-taste-14: followed; it sets no values
- STD-process-review-taste-15: followed; it sets no values
- STD-process-review-taste-16: followed; it sets no values
- STD-process-review-taste-17: followed; it sets no values
- STD-process-review-taste-18: followed; it sets no values
- STD-process-review-taste-19: followed; it sets no values
- STD-process-review-taste-20: followed; it sets no values
- STD-process-review-taste-21: followed; it sets no values
- STD-process-review-taste-22: followed; it sets no values
- STD-process-review-taste-23: followed; it sets no values
- STD-process-review-taste-24: followed; it sets no values
- STD-process-review-taste-25: followed; it sets no values
- STD-process-review-taste-26: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-27: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-28: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-29: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-30: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-31: followed; it sets no values
- STD-process-review-taste-32: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-33: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-34: followed; it sets no values
- STD-process-review-taste-35: followed; it sets no values
- STD-process-review-taste-36: followed; it sets no values (DESIGN.md carries it)
- STD-process-review-taste-37: followed; it sets no values
- STD-process-review-taste-38: followed; it sets no values
- STD-process-review-taste-39: followed; it sets no values
- STD-process-review-taste-40: followed; it sets no values (review carries it)
- STD-process-review-taste-41: followed; it sets no values (review carries it)
- STD-process-review-taste-42: followed; it sets no values
- STD-process-review-taste-43: followed; it sets no values
- STD-process-review-taste-44: followed; it sets no values
- STD-process-review-taste-45: followed; it sets no values
- STD-process-review-taste-46: followed; it sets no values
- STD-process-review-taste-47: followed; it sets no values
- STD-process-review-taste-48: followed; it sets no values
- STD-process-review-taste-49: followed; it sets no values
- STD-process-review-taste-50: followed; it sets no values
- STD-process-review-taste-51: followed; it sets no values
- STD-process-review-taste-52: followed; it sets no values
- STD-process-review-taste-53: followed; it sets no values
- STD-process-review-taste-54: followed; it sets no values
- STD-process-review-taste-55: followed; it sets no values
- STD-process-review-taste-56: followed; it sets no values
- STD-process-review-taste-57: followed; it sets no values
- STD-process-review-taste-58: followed; it sets no values
- STD-process-review-taste-59: followed; it sets no values
- STD-process-review-taste-60: followed; it sets no values
- STD-process-review-taste-62: followed; it sets no values
- STD-process-review-taste-63: followed; it sets no values
- STD-process-review-taste-64: followed; it sets no values
- STD-process-review-taste-65: followed; it sets no values
- STD-process-review-taste-66: followed; it sets no values
- STD-process-review-taste-67: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-65: followed; it sets no values (DESIGN.md carries it)
- STD-visual-details-66: followed; it sets no values (DESIGN.md carries it)

## D-0008 · answers.Q-aud-01 = "regular"
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: sketch: picked for them
- also set: dials.density = 50 (from Q-aud-01)

## D-0009 · context.audience = "people who use it often, as an everyday app"
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: sketch: plain words for Q-aud-01, picked for them
- previous value: ""

## D-0010 · raw.brandColor = "#1e7b6b"
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0004 · source_ref: none
- reason: sketch: picked for them
- previous value: "#2f5d8a"

## D-0011 · answers.Q-plat-01 = ["android", "desktop"]
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0003 · source_ref: none
- reason: sketch: picked for them
- previous value: ["web", "android"]
- also set: raw.platforms = ["android", "desktop"] (from Q-plat-01)

## D-0012 · raw.stack = ["compose"]
- set_by: chosen · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: sketch: the code stack the person named

## D-0013 · macros = ["deferential", "minimal", "authoritative", "bold", "serious"]
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: sketch: picked for them (feel words: calm, confident, trustworthy)
- previous value: []

## D-0014 · taste.feelWords = ["calm", "confident", "trustworthy"]
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: sketch: feel words picked for them

## D-0015 · answers.Q-theme-01 = "system-light-dark"
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0005 · source_ref: none
- reason: sketch: picked for them
- previous value: "system-light-dark"
- also set: raw.flags.darkMode = true (from Q-theme-01)
- also set: raw.defaultTheme = "system" (from Q-theme-01)

## D-0016 · answers.Q-scope-06 = ["app:operate", "media library:experience"]
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: sketch: picked for them
- also set: context.surfaces = [{"name": "app", "mode": "Operate"}, {"name": "media library", "mode": "Experience"}] (from Q-scope-06)
- also set: raw.productType = "work-tool" (from Q-scope-06)
- also set: raw.marketingSurfaces = true (from Q-scope-06)

## D-0017 · dials.brandPresence = 30
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Brief: calm, quiet workspace; user content (posters, photos) is the hero, so the brand stays in the background (DESIGN.md brief, 'Two moods')

## D-0018 · dials.roundness = 35
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Brief: calm and native on Android and macOS; a moderate radius reads friendly without looking toy-like

## D-0019 · raw.brandColor = "#18191c"
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0010 · source_ref: none
- reason: Owner's reference: near-black is the only accent; active nav, primary buttons and selection are solid near-black
- quote: "Use ui like this for the app"
- previous value: "#1e7b6b"

## D-0020 · dials.roundness = 100
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0018 · source_ref: none
- reason: Owner's reference: 28px floating panels, pill search, pill buttons and circular icon buttons
- quote: "Use ui like this for the app"
- previous value: 35

## D-0021 · overrides.color.surface.backdrop = {"colorSpace": "srgb", "components": [0.9255, 0.9373, 0.9529], "hex": "#eceff3"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Owner's reference: a pale cool wash behind floating white panels
- quote: "Use ui like this for the app"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0022 · overrides.color.surface.backdrop-warm = {"colorSpace": "srgb", "components": [0.9608, 0.9451, 0.9255], "hex": "#f5f1ec"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Owner's reference: the wash warms toward one corner
- quote: "Use ui like this for the app"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0023 · overrides.dark:color.surface.backdrop = {"colorSpace": "srgb", "components": [0.0471, 0.051, 0.0627], "hex": "#0c0d10"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: The same backdrop in dark mode, a step below the panels

## D-0024 · overrides.dark:color.surface.backdrop-warm = {"colorSpace": "srgb", "components": [0.0706, 0.0627, 0.0549], "hex": "#12100e"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: The warm corner of the dark backdrop

## D-0025 · overrides.size.elevation.panel = {"value": 24, "unit": "px"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Owner's reference: panels float on a wide, very soft shadow instead of a border
- quote: "Use ui like this for the app"
- new dimension token in semantic.tokens.json

## D-0026 · overrides.size.elevation.card = {"value": 6, "unit": "px"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Cards inside a panel lift slightly on the same soft shadow
- new dimension token in semantic.tokens.json

## D-0027 · overrides.dark:color.bg.action.primary = {"colorSpace": "srgb", "components": [0.9137, 0.9176, 0.9294], "hex": "#e9eaed"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0028 · overrides.dark:color.bg.accent.bold = {"colorSpace": "srgb", "components": [0.9137, 0.9176, 0.9294], "hex": "#e9eaed"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0029 · overrides.dark:color.bg.brand = {"colorSpace": "srgb", "components": [0.9137, 0.9176, 0.9294], "hex": "#e9eaed"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0030 · overrides.dark:color.bg.action.primary-hover = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0031 · overrides.dark:color.bg.accent.bold-hover = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0032 · overrides.dark:color.bg.action.primary-pressed = {"colorSpace": "srgb", "components": [0.8314, 0.8392, 0.8588], "hex": "#d4d6db"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0033 · overrides.dark:color.bg.accent.bold-pressed = {"colorSpace": "srgb", "components": [0.8314, 0.8392, 0.8588], "hex": "#d4d6db"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0034 · overrides.dark:color.text.accent = {"colorSpace": "srgb", "components": [0.8863, 0.8941, 0.9098], "hex": "#e2e4e8"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0035 · overrides.dark:color.text.link = {"colorSpace": "srgb", "components": [0.8863, 0.8941, 0.9098], "hex": "#e2e4e8"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0036 · overrides.dark:color.icon.accent = {"colorSpace": "srgb", "components": [0.8863, 0.8941, 0.9098], "hex": "#e2e4e8"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0037 · overrides.dark:color.border.focus = {"colorSpace": "srgb", "components": [0.8863, 0.8941, 0.9098], "hex": "#e2e4e8"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0038 · overrides.dark:color.border.accent = {"colorSpace": "srgb", "components": [0.6039, 0.6157, 0.6471], "hex": "#9a9da5"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Dark twin of the owner's near-black accent: an off-white solid with dark text, so dark screens stay monochrome like the reference

## D-0039 · overrides.dark:color.bg.action.primary-pressed = {"colorSpace": "srgb", "components": [0.7686, 0.7804, 0.8039], "hex": "#c4c7cd"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0032 · source_ref: none
- reason: Pressed state needs 1.3:1 from the off-white solid (validate)
- previous value: {"colorSpace": "srgb", "components": [0.8314, 0.8392, 0.8588], "hex": "#d4d6db"}

## D-0040 · overrides.dark:color.bg.accent.bold-pressed = {"colorSpace": "srgb", "components": [0.7686, 0.7804, 0.8039], "hex": "#c4c7cd"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0033 · source_ref: none
- reason: Pressed state needs 1.3:1 from the off-white solid (validate)
- previous value: {"colorSpace": "srgb", "components": [0.8314, 0.8392, 0.8588], "hex": "#d4d6db"}

## D-0041 · overrides.color.bg.action.primary-pressed = {"colorSpace": "srgb", "components": [0.1725, 0.1765, 0.1922], "hex": "#2c2d31"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Pressed near-black stays neutral, not slate blue

## D-0042 · overrides.color.bg.accent.bold-pressed = {"colorSpace": "srgb", "components": [0.1725, 0.1765, 0.1922], "hex": "#2c2d31"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Pressed near-black stays neutral, not slate blue

## D-0043 · overrides.color.bg.action.primary-hover = {"colorSpace": "srgb", "components": [0.0, 0.0, 0.0], "hex": "#000000"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Hover goes to pure black, neutral

## D-0044 · overrides.color.bg.accent.bold-hover = {"colorSpace": "srgb", "components": [0.0, 0.0, 0.0], "hex": "#000000"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Hover goes to pure black, neutral

## D-0045 · overrides.color.bg.action.primary-hover = {"colorSpace": "srgb", "components": [0.0431, 0.0431, 0.0471], "hex": "#0b0b0c"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0043 · source_ref: none
- reason: Hover darkens toward black without pure black (STD-visual-details-66)
- previous value: {"colorSpace": "srgb", "components": [0.0, 0.0, 0.0], "hex": "#000000"}

## D-0046 · overrides.color.bg.accent.bold-hover = {"colorSpace": "srgb", "components": [0.0431, 0.0431, 0.0471], "hex": "#0b0b0c"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0044 · source_ref: none
- reason: Hover darkens toward black without pure black (STD-visual-details-66)
- previous value: {"colorSpace": "srgb", "components": [0.0, 0.0, 0.0], "hex": "#000000"}

## D-0047 · overrides.color.bg.action.primary-pressed = {"colorSpace": "srgb", "components": [0.2275, 0.2314, 0.251], "hex": "#3a3b40"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0041 · source_ref: none
- reason: Pressed near-black stays neutral and 1.3:1 from rest (DC-L01-17)
- previous value: {"colorSpace": "srgb", "components": [0.1725, 0.1765, 0.1922], "hex": "#2c2d31"}

## D-0048 · overrides.color.bg.accent.bold-pressed = {"colorSpace": "srgb", "components": [0.2275, 0.2314, 0.251], "hex": "#3a3b40"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0042 · source_ref: none
- reason: Pressed near-black stays neutral and 1.3:1 from rest (DC-L01-17)
- previous value: {"colorSpace": "srgb", "components": [0.1725, 0.1765, 0.1922], "hex": "#2c2d31"}

## D-0049 · overrides.color.bg.action.primary-hover = {"colorSpace": "srgb", "components": [0.1647, 0.1686, 0.1843], "hex": "#2a2b2f"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0045 · source_ref: none
- reason: Hover lifts a step from near-black so it is visible (DC-L01-17)
- previous value: {"colorSpace": "srgb", "components": [0.0431, 0.0431, 0.0471], "hex": "#0b0b0c"}

## D-0050 · overrides.color.bg.accent.bold-hover = {"colorSpace": "srgb", "components": [0.1647, 0.1686, 0.1843], "hex": "#2a2b2f"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0046 · source_ref: none
- reason: Hover lifts a step from near-black so it is visible (DC-L01-17)
- previous value: {"colorSpace": "srgb", "components": [0.0431, 0.0431, 0.0471], "hex": "#0b0b0c"}

## D-0051 · overrides.color.surface.backdrop = {"colorSpace": "srgb", "components": [0.8902, 0.9137, 0.9412], "hex": "#e3e9f0"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0021 · source_ref: none
- reason: The wash read as plain grey; a touch more cool blue, as in the reference
- previous value: {"colorSpace": "srgb", "components": [0.9255, 0.9373, 0.9529], "hex": "#eceff3"}

## D-0052 · overrides.color.surface.backdrop-warm = {"colorSpace": "srgb", "components": [0.9529, 0.9294, 0.902], "hex": "#f3ede6"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: D-0022 · source_ref: none
- reason: Warm corner a step stronger to match
- previous value: {"colorSpace": "srgb", "components": [0.9608, 0.9451, 0.9255], "hex": "#f5f1ec"}

## D-0053 · overrides.size.breakpoint.expanded = {"value": 840, "unit": "px"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Window class from DESIGN.md: rail + panels above this width
- new dimension token in semantic.tokens.json

## D-0054 · overrides.size.breakpoint.detail = {"value": 1100, "unit": "px"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Drive's detail panel only where the list panel keeps a usable width (D-022)
- new dimension token in semantic.tokens.json

## D-0055 · profile.handoff = "yes"
- set_by: chosen · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: Do it

## D-0056 · overrides.size.breakpoint.medium = {"value": 600, "unit": "px"}
- set_by: delegated · locked: no · date: 2026-12-01 · supersedes: none · source_ref: none
- reason: impeccable audit: tablets in portrait (600–840 dp) get the rail, not the phone's bottom bar (Material: navigation matched to size)
- new dimension token in semantic.tokens.json

## D-0057 · overrides.color.folder.blue = {"colorSpace": "srgb", "components": [0.8627, 0.902, 0.9647], "hex": "#dce6f6"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D)
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0058 · overrides.dark:color.folder.blue = {"colorSpace": "srgb", "components": [0.1451, 0.1961, 0.2745], "hex": "#253246"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D), dark variant

## D-0059 · overrides.color.folder.lilac = {"colorSpace": "srgb", "components": [0.898, 0.8706, 0.9569], "hex": "#e5def4"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D)
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0060 · overrides.dark:color.folder.lilac = {"colorSpace": "srgb", "components": [0.1765, 0.1608, 0.251], "hex": "#2d2940"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D), dark variant

## D-0061 · overrides.color.folder.peach = {"colorSpace": "srgb", "components": [0.9608, 0.8784, 0.8353], "hex": "#f5e0d5"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D)
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0062 · overrides.dark:color.folder.peach = {"colorSpace": "srgb", "components": [0.2314, 0.1686, 0.149], "hex": "#3b2b26"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D), dark variant

## D-0063 · overrides.color.folder.mint = {"colorSpace": "srgb", "components": [0.8549, 0.9294, 0.8824], "hex": "#daede1"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D)
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0064 · overrides.dark:color.folder.mint = {"colorSpace": "srgb", "components": [0.1294, 0.2039, 0.1647], "hex": "#21342a"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D), dark variant

## D-0065 · overrides.color.folder.sand = {"colorSpace": "srgb", "components": [0.949, 0.9059, 0.8039], "hex": "#f2e7cd"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D)
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0066 · overrides.dark:color.folder.sand = {"colorSpace": "srgb", "components": [0.2157, 0.1882, 0.1294], "hex": "#373021"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D), dark variant

## D-0067 · overrides.color.surface.folder-blue = {"colorSpace": "srgb", "components": [0.8627, 0.902, 0.9647], "hex": "#dce6f6"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D). Replaces color.folder.*, which the Compose export skips
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0068 · overrides.dark:color.surface.folder-blue = {"colorSpace": "srgb", "components": [0.1451, 0.1961, 0.2745], "hex": "#253246"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D). Replaces color.folder.*, which the Compose export skips, dark variant

## D-0069 · overrides.color.surface.folder-lilac = {"colorSpace": "srgb", "components": [0.898, 0.8706, 0.9569], "hex": "#e5def4"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D). Replaces color.folder.*, which the Compose export skips
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0070 · overrides.dark:color.surface.folder-lilac = {"colorSpace": "srgb", "components": [0.1765, 0.1608, 0.251], "hex": "#2d2940"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D). Replaces color.folder.*, which the Compose export skips, dark variant

## D-0071 · overrides.color.surface.folder-peach = {"colorSpace": "srgb", "components": [0.9608, 0.8784, 0.8353], "hex": "#f5e0d5"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D). Replaces color.folder.*, which the Compose export skips
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0072 · overrides.dark:color.surface.folder-peach = {"colorSpace": "srgb", "components": [0.2314, 0.1686, 0.149], "hex": "#3b2b26"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D). Replaces color.folder.*, which the Compose export skips, dark variant

## D-0073 · overrides.color.surface.folder-mint = {"colorSpace": "srgb", "components": [0.8549, 0.9294, 0.8824], "hex": "#daede1"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D). Replaces color.folder.*, which the Compose export skips
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0074 · overrides.dark:color.surface.folder-mint = {"colorSpace": "srgb", "components": [0.1294, 0.2039, 0.1647], "hex": "#21342a"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D). Replaces color.folder.*, which the Compose export skips, dark variant

## D-0075 · overrides.color.surface.folder-sand = {"colorSpace": "srgb", "components": [0.949, 0.9059, 0.8039], "hex": "#f2e7cd"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D). Replaces color.folder.*, which the Compose export skips
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0076 · overrides.dark:color.surface.folder-sand = {"colorSpace": "srgb", "components": [0.2157, 0.1882, 0.1294], "hex": "#373021"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Owner rejected the masonry Home ("I didnt like the current ui") and asked for the suggested references: pastel tinted folders (refs B and D). Replaces color.folder.*, which the Compose export skips, dark variant

## D-0077 · overrides.dark:color.surface.folder-blue = {"colorSpace": "srgb", "components": [0.1725, 0.2392, 0.3412], "hex": "#2c3d57"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0068 · source_ref: none
- reason: Dark folder tints read as muddy in the render; one step lighter
- previous value: {"colorSpace": "srgb", "components": [0.1451, 0.1961, 0.2745], "hex": "#253246"}

## D-0078 · overrides.dark:color.surface.folder-lilac = {"colorSpace": "srgb", "components": [0.2196, 0.1961, 0.3137], "hex": "#383250"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0070 · source_ref: none
- reason: Dark folder tints read as muddy in the render; one step lighter
- previous value: {"colorSpace": "srgb", "components": [0.1765, 0.1608, 0.251], "hex": "#2d2940"}

## D-0079 · overrides.dark:color.surface.folder-peach = {"colorSpace": "srgb", "components": [0.2902, 0.2118, 0.1882], "hex": "#4a3630"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0072 · source_ref: none
- reason: Dark folder tints read as muddy in the render; one step lighter
- previous value: {"colorSpace": "srgb", "components": [0.2314, 0.1686, 0.149], "hex": "#3b2b26"}

## D-0080 · overrides.dark:color.surface.folder-mint = {"colorSpace": "srgb", "components": [0.1647, 0.2588, 0.2039], "hex": "#2a4234"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0074 · source_ref: none
- reason: Dark folder tints read as muddy in the render; one step lighter
- previous value: {"colorSpace": "srgb", "components": [0.1294, 0.2039, 0.1647], "hex": "#21342a"}

## D-0081 · overrides.dark:color.surface.folder-sand = {"colorSpace": "srgb", "components": [0.2745, 0.2353, 0.1608], "hex": "#463c29"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0076 · source_ref: none
- reason: Dark folder tints read as muddy in the render; one step lighter
- previous value: {"colorSpace": "srgb", "components": [0.2157, 0.1882, 0.1294], "hex": "#373021"}

## D-0082 · overrides.color.surface.folder-blue = {"colorSpace": "srgb", "components": [0.8667, 0.9216, 0.9882], "hex": "#ddebfc"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0067 · source_ref: none
- reason: Home folders, closer to the references the owner picked ('Close all the gaps'): brighter top of a two-stop gradient
- previous value: {"colorSpace": "srgb", "components": [0.8627, 0.902, 0.9647], "hex": "#dce6f6"}

## D-0083 · overrides.color.surface.folder-blue-deep = {"colorSpace": "srgb", "components": [0.7059, 0.8275, 0.9608], "hex": "#b4d3f5"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Home folders: the deeper bottom of the folder gradient and the back panel; folder name and count sit on it (textSecondary >= 4.5:1)
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0084 · overrides.dark:color.surface.folder-blue = {"colorSpace": "srgb", "components": [0.2275, 0.3216, 0.4549], "hex": "#3a5274"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0077 · source_ref: none
- reason: Home folders, closer to the references the owner picked ('Close all the gaps'): brighter top of a two-stop gradient
- previous value: {"colorSpace": "srgb", "components": [0.1725, 0.2392, 0.3412], "hex": "#2c3d57"}

## D-0085 · overrides.dark:color.surface.folder-blue-deep = {"colorSpace": "srgb", "components": [0.1647, 0.2314, 0.3333], "hex": "#2a3b55"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Home folders: the deeper bottom of the folder gradient and the back panel; folder name and count sit on it (textSecondary >= 4.5:1)

## D-0086 · overrides.color.surface.folder-lilac = {"colorSpace": "srgb", "components": [0.9412, 0.8784, 0.9686], "hex": "#f0e0f7"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0069 · source_ref: none
- reason: Home folders, closer to the references the owner picked ('Close all the gaps'): brighter top of a two-stop gradient
- previous value: {"colorSpace": "srgb", "components": [0.898, 0.8706, 0.9569], "hex": "#e5def4"}

## D-0087 · overrides.color.surface.folder-lilac-deep = {"colorSpace": "srgb", "components": [0.8745, 0.7765, 0.9255], "hex": "#dfc6ec"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Home folders: the deeper bottom of the folder gradient and the back panel; folder name and count sit on it (textSecondary >= 4.5:1)
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0088 · overrides.dark:color.surface.folder-lilac = {"colorSpace": "srgb", "components": [0.2902, 0.2392, 0.4], "hex": "#4a3d66"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0078 · source_ref: none
- reason: Home folders, closer to the references the owner picked ('Close all the gaps'): brighter top of a two-stop gradient
- previous value: {"colorSpace": "srgb", "components": [0.2196, 0.1961, 0.3137], "hex": "#383250"}

## D-0089 · overrides.dark:color.surface.folder-lilac-deep = {"colorSpace": "srgb", "components": [0.2078, 0.1686, 0.2863], "hex": "#352b49"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Home folders: the deeper bottom of the folder gradient and the back panel; folder name and count sit on it (textSecondary >= 4.5:1)

## D-0090 · overrides.color.surface.folder-peach = {"colorSpace": "srgb", "components": [0.9882, 0.902, 0.8549], "hex": "#fce6da"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0071 · source_ref: none
- reason: Home folders, closer to the references the owner picked ('Close all the gaps'): brighter top of a two-stop gradient
- previous value: {"colorSpace": "srgb", "components": [0.9608, 0.8784, 0.8353], "hex": "#f5e0d5"}

## D-0091 · overrides.color.surface.folder-peach-deep = {"colorSpace": "srgb", "components": [0.949, 0.7765, 0.6824], "hex": "#f2c6ae"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Home folders: the deeper bottom of the folder gradient and the back panel; folder name and count sit on it (textSecondary >= 4.5:1)
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0092 · overrides.dark:color.surface.folder-peach = {"colorSpace": "srgb", "components": [0.3608, 0.2588, 0.2118], "hex": "#5c4236"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0079 · source_ref: none
- reason: Home folders, closer to the references the owner picked ('Close all the gaps'): brighter top of a two-stop gradient
- previous value: {"colorSpace": "srgb", "components": [0.2902, 0.2118, 0.1882], "hex": "#4a3630"}

## D-0093 · overrides.dark:color.surface.folder-peach-deep = {"colorSpace": "srgb", "components": [0.2588, 0.1843, 0.1529], "hex": "#422f27"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Home folders: the deeper bottom of the folder gradient and the back panel; folder name and count sit on it (textSecondary >= 4.5:1)

## D-0094 · overrides.color.surface.folder-mint = {"colorSpace": "srgb", "components": [0.8667, 0.9451, 0.8902], "hex": "#ddf1e3"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0073 · source_ref: none
- reason: Home folders, closer to the references the owner picked ('Close all the gaps'): brighter top of a two-stop gradient
- previous value: {"colorSpace": "srgb", "components": [0.8549, 0.9294, 0.8824], "hex": "#daede1"}

## D-0095 · overrides.color.surface.folder-mint-deep = {"colorSpace": "srgb", "components": [0.7137, 0.8706, 0.7608], "hex": "#b6dec2"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Home folders: the deeper bottom of the folder gradient and the back panel; folder name and count sit on it (textSecondary >= 4.5:1)
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0096 · overrides.dark:color.surface.folder-mint = {"colorSpace": "srgb", "components": [0.2039, 0.3373, 0.2471], "hex": "#34563f"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0080 · source_ref: none
- reason: Home folders, closer to the references the owner picked ('Close all the gaps'): brighter top of a two-stop gradient
- previous value: {"colorSpace": "srgb", "components": [0.1647, 0.2588, 0.2039], "hex": "#2a4234"}

## D-0097 · overrides.dark:color.surface.folder-mint-deep = {"colorSpace": "srgb", "components": [0.1451, 0.2392, 0.1765], "hex": "#253d2d"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Home folders: the deeper bottom of the folder gradient and the back panel; folder name and count sit on it (textSecondary >= 4.5:1)

## D-0098 · overrides.color.surface.folder-sand = {"colorSpace": "srgb", "components": [0.9882, 0.9373, 0.7961], "hex": "#fcefcb"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0075 · source_ref: none
- reason: Home folders, closer to the references the owner picked ('Close all the gaps'): brighter top of a two-stop gradient
- previous value: {"colorSpace": "srgb", "components": [0.949, 0.9059, 0.8039], "hex": "#f2e7cd"}

## D-0099 · overrides.color.surface.folder-sand-deep = {"colorSpace": "srgb", "components": [0.949, 0.851, 0.5608], "hex": "#f2d98f"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Home folders: the deeper bottom of the folder gradient and the back panel; folder name and count sit on it (textSecondary >= 4.5:1)
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0100 · overrides.dark:color.surface.folder-sand = {"colorSpace": "srgb", "components": [0.3529, 0.2941, 0.1686], "hex": "#5a4b2b"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0081 · source_ref: none
- reason: Home folders, closer to the references the owner picked ('Close all the gaps'): brighter top of a two-stop gradient
- previous value: {"colorSpace": "srgb", "components": [0.2745, 0.2353, 0.1608], "hex": "#463c29"}

## D-0101 · overrides.dark:color.surface.folder-sand-deep = {"colorSpace": "srgb", "components": [0.251, 0.2078, 0.1216], "hex": "#40351f"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: none · source_ref: none
- reason: Home folders: the deeper bottom of the folder gradient and the back panel; folder name and count sit on it (textSecondary >= 4.5:1)

## D-0102 · raw.brandColor = "#2f6bef"
- set_by: chosen · locked: no · date: 2026-12-14 · supersedes: D-0019 · source_ref: none
- reason: Owner picked style 5 (soft blue cloud) from the round 2 options; replaces the near-black accent
- quote: "5 soft blue cloud"
- previous value: "#18191c"

## D-0103 · overrides.color.bg.action.primary-hover = {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0049 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.1647, 0.1686, 0.1843], "hex": "#2a2b2f"}

## D-0104 · overrides.color.bg.accent.bold-hover = {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0050 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.1647, 0.1686, 0.1843], "hex": "#2a2b2f"}

## D-0105 · overrides.color.bg.action.primary-pressed = {"colorSpace": "srgb", "components": [0.1216, 0.2941, 0.7216], "hex": "#1f4bb8"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0047 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.2275, 0.2314, 0.251], "hex": "#3a3b40"}

## D-0106 · overrides.color.bg.accent.bold-pressed = {"colorSpace": "srgb", "components": [0.1216, 0.2941, 0.7216], "hex": "#1f4bb8"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0048 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.2275, 0.2314, 0.251], "hex": "#3a3b40"}

## D-0107 · overrides.dark:color.bg.action.primary = {"colorSpace": "srgb", "components": [0.5412, 0.6902, 1.0], "hex": "#8ab0ff"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0027 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.9137, 0.9176, 0.9294], "hex": "#e9eaed"}

## D-0108 · overrides.dark:color.bg.accent.bold = {"colorSpace": "srgb", "components": [0.5412, 0.6902, 1.0], "hex": "#8ab0ff"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0028 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.9137, 0.9176, 0.9294], "hex": "#e9eaed"}

## D-0109 · overrides.dark:color.bg.brand = {"colorSpace": "srgb", "components": [0.5412, 0.6902, 1.0], "hex": "#8ab0ff"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0029 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.9137, 0.9176, 0.9294], "hex": "#e9eaed"}

## D-0110 · overrides.dark:color.bg.action.primary-hover = {"colorSpace": "srgb", "components": [0.6392, 0.7569, 1.0], "hex": "#a3c1ff"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0030 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}

## D-0111 · overrides.dark:color.bg.accent.bold-hover = {"colorSpace": "srgb", "components": [0.6392, 0.7569, 1.0], "hex": "#a3c1ff"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0031 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}

## D-0112 · overrides.dark:color.bg.action.primary-pressed = {"colorSpace": "srgb", "components": [0.4353, 0.5922, 0.9176], "hex": "#6f97ea"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0039 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.7686, 0.7804, 0.8039], "hex": "#c4c7cd"}

## D-0113 · overrides.dark:color.bg.accent.bold-pressed = {"colorSpace": "srgb", "components": [0.4353, 0.5922, 0.9176], "hex": "#6f97ea"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0040 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.7686, 0.7804, 0.8039], "hex": "#c4c7cd"}

## D-0114 · overrides.dark:color.text.accent = {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0034 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.8863, 0.8941, 0.9098], "hex": "#e2e4e8"}

## D-0115 · overrides.dark:color.text.link = {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0035 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.8863, 0.8941, 0.9098], "hex": "#e2e4e8"}

## D-0116 · overrides.dark:color.icon.accent = {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0036 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.8863, 0.8941, 0.9098], "hex": "#e2e4e8"}

## D-0117 · overrides.dark:color.border.focus = {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0037 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.8863, 0.8941, 0.9098], "hex": "#e2e4e8"}

## D-0118 · overrides.dark:color.border.accent = {"colorSpace": "srgb", "components": [0.3686, 0.4902, 0.749], "hex": "#5e7dbf"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0038 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): blue accent replaces the near-black one; hover and pressed are darker steps in light, lighter steps in dark
- previous value: {"colorSpace": "srgb", "components": [0.6039, 0.6157, 0.6471], "hex": "#9a9da5"}

## D-0119 · overrides.color.surface.backdrop = {"colorSpace": "srgb", "components": [0.9333, 0.949, 0.9725], "hex": "#eef2f8"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0051 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): one flat pale-blue ground behind white cards, no warm wash
- previous value: {"colorSpace": "srgb", "components": [0.8902, 0.9137, 0.9412], "hex": "#e3e9f0"}

## D-0120 · overrides.color.surface.backdrop-warm = {"colorSpace": "srgb", "components": [0.9333, 0.949, 0.9725], "hex": "#eef2f8"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0052 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): one flat pale-blue ground behind white cards, no warm wash
- previous value: {"colorSpace": "srgb", "components": [0.9529, 0.9294, 0.902], "hex": "#f3ede6"}

## D-0121 · overrides.color.surface.folder-blue = {"colorSpace": "srgb", "components": [0.498, 0.6588, 0.9608], "hex": "#7fa8f5"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0082 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.8667, 0.9216, 0.9882], "hex": "#ddebfc"}

## D-0122 · overrides.color.surface.folder-blue-deep = {"colorSpace": "srgb", "components": [0.2431, 0.451, 0.9098], "hex": "#3e73e8"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0083 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.7059, 0.8275, 0.9608], "hex": "#b4d3f5"}

## D-0123 · overrides.color.surface.folder-lilac = {"colorSpace": "srgb", "components": [0.6902, 0.6078, 0.949], "hex": "#b09bf2"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0086 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.9412, 0.8784, 0.9686], "hex": "#f0e0f7"}

## D-0124 · overrides.color.surface.folder-lilac-deep = {"colorSpace": "srgb", "components": [0.4784, 0.3569, 0.8784], "hex": "#7a5be0"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0087 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.8745, 0.7765, 0.9255], "hex": "#dfc6ec"}

## D-0125 · overrides.color.surface.folder-peach = {"colorSpace": "srgb", "components": [0.9608, 0.6588, 0.5765], "hex": "#f5a893"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0090 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.9882, 0.902, 0.8549], "hex": "#fce6da"}

## D-0126 · overrides.color.surface.folder-peach-deep = {"colorSpace": "srgb", "components": [0.8784, 0.4118, 0.3098], "hex": "#e0694f"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0091 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.949, 0.7765, 0.6824], "hex": "#f2c6ae"}

## D-0127 · overrides.color.surface.folder-mint = {"colorSpace": "srgb", "components": [0.4941, 0.8275, 0.6588], "hex": "#7ed3a8"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0094 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.8667, 0.9451, 0.8902], "hex": "#ddf1e3"}

## D-0128 · overrides.color.surface.folder-mint-deep = {"colorSpace": "srgb", "components": [0.1686, 0.6392, 0.4353], "hex": "#2ba36f"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0095 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.7137, 0.8706, 0.7608], "hex": "#b6dec2"}

## D-0129 · overrides.color.surface.folder-sand = {"colorSpace": "srgb", "components": [0.9608, 0.7843, 0.4667], "hex": "#f5c877"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0098 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.9882, 0.9373, 0.7961], "hex": "#fcefcb"}

## D-0130 · overrides.color.surface.folder-sand-deep = {"colorSpace": "srgb", "components": [0.8902, 0.6039, 0.1804], "hex": "#e39a2e"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0099 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.949, 0.851, 0.5608], "hex": "#f2d98f"}

## D-0131 · overrides.dark:color.surface.folder-blue = {"colorSpace": "srgb", "components": [0.4314, 0.5765, 0.902], "hex": "#6e93e6"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0084 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.2275, 0.3216, 0.4549], "hex": "#3a5274"}

## D-0132 · overrides.dark:color.surface.folder-blue-deep = {"colorSpace": "srgb", "components": [0.2314, 0.4157, 0.8392], "hex": "#3b6ad6"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0085 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.1647, 0.2314, 0.3333], "hex": "#2a3b55"}

## D-0133 · overrides.dark:color.surface.folder-lilac = {"colorSpace": "srgb", "components": [0.5765, 0.4863, 0.8588], "hex": "#937cdb"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0088 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.2902, 0.2392, 0.4], "hex": "#4a3d66"}

## D-0134 · overrides.dark:color.surface.folder-lilac-deep = {"colorSpace": "srgb", "components": [0.4196, 0.3137, 0.7843], "hex": "#6b50c8"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0089 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.2078, 0.1686, 0.2863], "hex": "#352b49"}

## D-0135 · overrides.dark:color.surface.folder-peach = {"colorSpace": "srgb", "components": [0.8706, 0.5569, 0.4706], "hex": "#de8e78"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0092 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.3608, 0.2588, 0.2118], "hex": "#5c4236"}

## D-0136 · overrides.dark:color.surface.folder-peach-deep = {"colorSpace": "srgb", "components": [0.7686, 0.3608, 0.2706], "hex": "#c45c45"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0093 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.2588, 0.1843, 0.1529], "hex": "#422f27"}

## D-0137 · overrides.dark:color.surface.folder-mint = {"colorSpace": "srgb", "components": [0.3608, 0.7255, 0.549], "hex": "#5cb98c"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0096 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.2039, 0.3373, 0.2471], "hex": "#34563f"}

## D-0138 · overrides.dark:color.surface.folder-mint-deep = {"colorSpace": "srgb", "components": [0.149, 0.5686, 0.3725], "hex": "#26915f"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0097 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.1451, 0.2392, 0.1765], "hex": "#253d2d"}

## D-0139 · overrides.dark:color.surface.folder-sand = {"colorSpace": "srgb", "components": [0.8667, 0.6824, 0.3608], "hex": "#ddae5c"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0100 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.3529, 0.2941, 0.1686], "hex": "#5a4b2b"}

## D-0140 · overrides.dark:color.surface.folder-sand-deep = {"colorSpace": "srgb", "components": [0.7882, 0.5333, 0.1529], "hex": "#c98827"}
- set_by: delegated · locked: no · date: 2026-12-14 · supersedes: D-0101 · source_ref: none
- reason: Style 5 (owner: '5 soft blue cloud'): folders become small two-tone icons on white cards; top is the lighter front, deep is the back and tab. No text sits on them
- previous value: {"colorSpace": "srgb", "components": [0.251, 0.2078, 0.1216], "hex": "#40351f"}

## D-0141 · answers.Q-color-21 = "charcoal"
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner disliked the navy-tinted dark mode
- quote: "Keep a charcoal and dark grey combo for dark mode"
- also set: raw.darkBase = "charcoal" (from Q-color-21)

## D-0142 · overrides.color.neutral.dark.1 = {"colorSpace": "srgb", "components": [0.149, 0.149, 0.149], "hex": "#262626"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0143 · overrides.color.neutral.dark.2 = {"colorSpace": "srgb", "components": [0.1765, 0.1765, 0.1765], "hex": "#2d2d2d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0144 · overrides.color.neutral.dark.3 = {"colorSpace": "srgb", "components": [0.2078, 0.2078, 0.2078], "hex": "#353535"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0145 · overrides.color.neutral.dark.4 = {"colorSpace": "srgb", "components": [0.2392, 0.2392, 0.2392], "hex": "#3d3d3d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0146 · overrides.color.neutral.dark.5 = {"colorSpace": "srgb", "components": [0.2667, 0.2667, 0.2667], "hex": "#444444"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0147 · overrides.color.neutral.dark.6 = {"colorSpace": "srgb", "components": [0.298, 0.298, 0.298], "hex": "#4c4c4c"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0148 · overrides.color.neutral.dark.7 = {"colorSpace": "srgb", "components": [0.3294, 0.3294, 0.3294], "hex": "#545454"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0149 · overrides.color.neutral.dark.8 = {"colorSpace": "srgb", "components": [0.5686, 0.5686, 0.5686], "hex": "#919191"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0150 · overrides.color.neutral.dark.9 = {"colorSpace": "srgb", "components": [0.5765, 0.5765, 0.5765], "hex": "#939393"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0151 · overrides.color.neutral.dark.10 = {"colorSpace": "srgb", "components": [0.6588, 0.6588, 0.6588], "hex": "#a8a8a8"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0152 · overrides.color.neutral.dark.11 = {"colorSpace": "srgb", "components": [0.7412, 0.7412, 0.7412], "hex": "#bdbdbd"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0153 · overrides.color.neutral.dark.12 = {"colorSpace": "srgb", "components": [0.9961, 0.9961, 0.9961], "hex": "#fefefe"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: dark ramp as pure greys (charcoal, no navy tint)
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0154 · overrides.dark:color.bg.action.primary = {"colorSpace": "srgb", "components": [0.1843, 0.4196, 0.9373], "hex": "#2f6bef"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0107 · source_ref: none
- reason: same blue as light mode, white on it
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.5412, 0.6902, 1.0], "hex": "#8ab0ff"}

## D-0155 · overrides.dark:color.bg.accent.bold = {"colorSpace": "srgb", "components": [0.1843, 0.4196, 0.9373], "hex": "#2f6bef"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0108 · source_ref: none
- reason: same blue as light mode, white on it
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.5412, 0.6902, 1.0], "hex": "#8ab0ff"}

## D-0156 · overrides.dark:color.bg.brand = {"colorSpace": "srgb", "components": [0.1843, 0.4196, 0.9373], "hex": "#2f6bef"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0109 · source_ref: none
- reason: same blue as light mode, white on it
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.5412, 0.6902, 1.0], "hex": "#8ab0ff"}

## D-0157 · overrides.dark:color.bg.action.primary-hover = {"colorSpace": "srgb", "components": [0.2902, 0.502, 0.949], "hex": "#4a80f2"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0110 · source_ref: none
- reason: same blue as light mode, white on it
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.6392, 0.7569, 1.0], "hex": "#a3c1ff"}

## D-0158 · overrides.dark:color.bg.accent.bold-hover = {"colorSpace": "srgb", "components": [0.2902, 0.502, 0.949], "hex": "#4a80f2"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0111 · source_ref: none
- reason: same blue as light mode, white on it
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.6392, 0.7569, 1.0], "hex": "#a3c1ff"}

## D-0159 · overrides.dark:color.bg.action.primary-pressed = {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0112 · source_ref: none
- reason: same blue as light mode, white on it
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.4353, 0.5922, 0.9176], "hex": "#6f97ea"}

## D-0160 · overrides.dark:color.bg.accent.bold-pressed = {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0113 · source_ref: none
- reason: same blue as light mode, white on it
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.4353, 0.5922, 0.9176], "hex": "#6f97ea"}

## D-0161 · overrides.dark:color.text.on-accent = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: same blue as light mode, white on it
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0162 · overrides.dark:color.text.on-action = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: same blue as light mode, white on it
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0163 · overrides.dark:color.text.on-brand = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: same blue as light mode, white on it
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0164 · overrides.dark:color.icon.on-accent = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: same blue as light mode, white on it
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0165 · overrides.dark:color.surface.backdrop = {"colorSpace": "srgb", "components": [0.102, 0.102, 0.102], "hex": "#1a1a1a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0023 · source_ref: none
- reason: charcoal backdrop, dark grey cards, selection a grey with a hint of blue
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.0471, 0.051, 0.0627], "hex": "#0c0d10"}

## D-0166 · overrides.dark:color.surface.backdrop-warm = {"colorSpace": "srgb", "components": [0.102, 0.102, 0.102], "hex": "#1a1a1a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0024 · source_ref: none
- reason: charcoal backdrop, dark grey cards, selection a grey with a hint of blue
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.0706, 0.0627, 0.0549], "hex": "#12100e"}

## D-0167 · overrides.dark:color.surface.raised = {"colorSpace": "srgb", "components": [0.1686, 0.1686, 0.1686], "hex": "#2b2b2b"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: charcoal backdrop, dark grey cards, selection a grey with a hint of blue
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0168 · overrides.dark:color.bg.accent.subtle = {"colorSpace": "srgb", "components": [0.1529, 0.1686, 0.2], "hex": "#272b33"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: charcoal backdrop, dark grey cards, selection a grey with a hint of blue
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0169 · overrides.dark:color.bg.accent.subtle-hover = {"colorSpace": "srgb", "components": [0.1765, 0.1961, 0.2353], "hex": "#2d323c"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: charcoal backdrop, dark grey cards, selection a grey with a hint of blue
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0170 · overrides.dark:color.bg.accent.subtle-pressed = {"colorSpace": "srgb", "components": [0.2039, 0.2275, 0.2745], "hex": "#343a46"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: charcoal backdrop, dark grey cards, selection a grey with a hint of blue
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."

## D-0171 · overrides.dark:color.border.accent = {"colorSpace": "srgb", "components": [0.3098, 0.4275, 0.6902], "hex": "#4f6db0"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0118 · source_ref: none
- reason: charcoal backdrop, dark grey cards, selection a grey with a hint of blue
- quote: "Keep a charcoal and dark grey combo for dark mode. Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.3686, 0.4902, 0.749], "hex": "#5e7dbf"}

## D-0172 · overrides.dark:color.bg.action.primary-hover = {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0157 · source_ref: none
- reason: hover and press darken, as in light mode, so white text stays readable (4.5:1)
- quote: "Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.2902, 0.502, 0.949], "hex": "#4a80f2"}

## D-0173 · overrides.dark:color.bg.accent.bold-hover = {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0158 · source_ref: none
- reason: hover and press darken, as in light mode, so white text stays readable (4.5:1)
- quote: "Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.2902, 0.502, 0.949], "hex": "#4a80f2"}

## D-0174 · overrides.dark:color.bg.action.primary-pressed = {"colorSpace": "srgb", "components": [0.1216, 0.2941, 0.7216], "hex": "#1f4bb8"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0159 · source_ref: none
- reason: hover and press darken, as in light mode, so white text stays readable (4.5:1)
- quote: "Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"}

## D-0175 · overrides.dark:color.bg.accent.bold-pressed = {"colorSpace": "srgb", "components": [0.1216, 0.2941, 0.7216], "hex": "#1f4bb8"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0160 · source_ref: none
- reason: hover and press darken, as in light mode, so white text stays readable (4.5:1)
- quote: "Keep the blue as it is and the texts inside the blue card as white as it is."
- previous value: {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"}

## D-0176 · overrides.color.neutral.dark.1 = {"colorSpace": "srgb", "components": [0.0784, 0.0784, 0.0784], "hex": "#141414"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0142 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.149, 0.149, 0.149], "hex": "#262626"}

## D-0177 · overrides.color.neutral.dark.2 = {"colorSpace": "srgb", "components": [0.0941, 0.0941, 0.0941], "hex": "#181818"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0143 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.1765, 0.1765, 0.1765], "hex": "#2d2d2d"}

## D-0178 · overrides.color.neutral.dark.3 = {"colorSpace": "srgb", "components": [0.1216, 0.1216, 0.1216], "hex": "#1f1f1f"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0144 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.2078, 0.2078, 0.2078], "hex": "#353535"}

## D-0179 · overrides.color.neutral.dark.4 = {"colorSpace": "srgb", "components": [0.1412, 0.1412, 0.1412], "hex": "#242424"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0145 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.2392, 0.2392, 0.2392], "hex": "#3d3d3d"}

## D-0180 · overrides.color.neutral.dark.5 = {"colorSpace": "srgb", "components": [0.1647, 0.1647, 0.1647], "hex": "#2a2a2a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0146 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.2667, 0.2667, 0.2667], "hex": "#444444"}

## D-0181 · overrides.color.neutral.dark.6 = {"colorSpace": "srgb", "components": [0.1922, 0.1922, 0.1922], "hex": "#313131"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0147 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.298, 0.298, 0.298], "hex": "#4c4c4c"}

## D-0182 · overrides.color.neutral.dark.7 = {"colorSpace": "srgb", "components": [0.2196, 0.2196, 0.2196], "hex": "#383838"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0148 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.3294, 0.3294, 0.3294], "hex": "#545454"}

## D-0183 · overrides.dark:color.surface.backdrop = {"colorSpace": "srgb", "components": [0.0863, 0.0863, 0.0863], "hex": "#161616"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0165 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.102, 0.102, 0.102], "hex": "#1a1a1a"}

## D-0184 · overrides.dark:color.surface.backdrop-warm = {"colorSpace": "srgb", "components": [0.0863, 0.0863, 0.0863], "hex": "#161616"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0166 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.102, 0.102, 0.102], "hex": "#1a1a1a"}

## D-0185 · overrides.dark:color.surface.raised = {"colorSpace": "srgb", "components": [0.1294, 0.1294, 0.1294], "hex": "#212121"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0167 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.1686, 0.1686, 0.1686], "hex": "#2b2b2b"}

## D-0186 · overrides.dark:color.bg.accent.subtle = {"colorSpace": "srgb", "components": [0.1686, 0.1686, 0.1686], "hex": "#2b2b2b"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0168 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.1529, 0.1686, 0.2], "hex": "#272b33"}

## D-0187 · overrides.dark:color.bg.accent.subtle-hover = {"colorSpace": "srgb", "components": [0.1922, 0.1922, 0.1922], "hex": "#313131"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0169 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.1765, 0.1961, 0.2353], "hex": "#2d323c"}

## D-0188 · overrides.dark:color.bg.accent.subtle-pressed = {"colorSpace": "srgb", "components": [0.2196, 0.2196, 0.2196], "hex": "#383838"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0170 · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"
- previous value: {"colorSpace": "srgb", "components": [0.2039, 0.2275, 0.2745], "hex": "#343a46"}

## D-0189 · overrides.dark:color.border.subtle = {"colorSpace": "srgb", "components": [0.1804, 0.1804, 0.1804], "hex": "#2e2e2e"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"

## D-0190 · overrides.dark:color.border.separator = {"colorSpace": "srgb", "components": [0.1647, 0.1647, 0.1647], "hex": "#2a2a2a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner's dark reference (a near-black workspace app): near-black wash, cards one step lighter, hairline borders, grey selection
- quote: "Use this as dark mode colors"

## D-0191 · raw.textFace = "Host Grotesk"
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner typography rules: Host Grotesk only, self-hosted
- quote: "Headings: Host Grotesk, weight 600, letter-spacing -0.02em. Host Grotesk is the only family."
- previous value: "system"

## D-0192 · raw.fontLicence.app = true
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Host Grotesk is SIL OFL 1.1 (Google Fonts), bundled in the app
- quote: "Headings: Host Grotesk, weight 600, letter-spacing -0.02em. Host Grotesk is the only family."

## D-0193 · overrides.font.tracking.heading = -0.02
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner typography rules
- quote: "Headings: Host Grotesk, weight 600, letter-spacing -0.02em. Host Grotesk is the only family."

## D-0194 · overrides.text.headline.md = {"fontFamily": "{font.family.display}", "fontSize": "{font.size.35}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.7, "unit": "px"}, "lineHeight": 1.2571}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner typography rules: every heading tracks -0.02em
- quote: "Headings: Host Grotesk, weight 600, letter-spacing -0.02em."

## D-0195 · overrides.text.headline.sm = {"fontFamily": "{font.family.display}", "fontSize": "{font.size.29}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.58, "unit": "px"}, "lineHeight": 1.2414}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner typography rules: every heading tracks -0.02em
- quote: "Headings: Host Grotesk, weight 600, letter-spacing -0.02em."

## D-0196 · overrides.text.title.lg = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.20}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.4, "unit": "px"}, "lineHeight": 1.4}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner typography rules: every heading tracks -0.02em
- quote: "Headings: Host Grotesk, weight 600, letter-spacing -0.02em."

## D-0197 · overrides.text.title.md = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.17}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.34, "unit": "px"}, "lineHeight": 1.4118}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner typography rules: every heading tracks -0.02em
- quote: "Headings: Host Grotesk, weight 600, letter-spacing -0.02em."

## D-0198 · overrides.text.title.sm = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.28, "unit": "px"}, "lineHeight": 1.4286}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner typography rules: every heading tracks -0.02em
- quote: "Headings: Host Grotesk, weight 600, letter-spacing -0.02em."

## D-0199 · overrides.text.title.sm = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": 0.0, "unit": "px"}, "lineHeight": 1.4286}
- set_by: delegated · locked: no · date: 2026-12-15 · supersedes: D-0198 · source_ref: none
- reason: title.sm (14px) names cards and rows, not headings; small text keeps zero tracking (house standard: no negative tracking on small text)
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.28, "unit": "px"}, "lineHeight": 1.4286}

## D-0200 · overrides.font.weight.body = 300
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner: every Regular text becomes Host Grotesk Light; headings stay 600
- quote: "Use light font size instead of Regular for the texts"

## D-0201 · overrides.font.weight.label = 300
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner: every Regular text becomes Host Grotesk Light; headings stay 600
- quote: "Use light font size instead of Regular for the texts"

## D-0202 · overrides.dark:color.surface.base = {"colorSpace": "srgb", "components": [0.0784, 0.0627, 0.0745], "hex": "#141013", "alpha": 0.92}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): window panel, rgba(20,16,19,.9) over the wallpaper
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0203 · overrides.dark:color.surface.raised = {"colorSpace": "srgb", "components": [0.1098, 0.0941, 0.1059], "hex": "#1c181b"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0185 · source_ref: none
- reason: Space (owner's space-home-server): cards inside windows, white 3.5% over the panel
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1294, 0.1294, 0.1294], "hex": "#212121"}

## D-0204 · overrides.dark:color.surface.sunken = {"colorSpace": "srgb", "components": [0.0588, 0.0471, 0.0549], "hex": "#0f0c0e"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): wells, black 35%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0205 · overrides.dark:color.surface.overlay = {"colorSpace": "srgb", "components": [0.1412, 0.1176, 0.1333], "hex": "#241e22"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): menus, dialogs and toasts
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0206 · overrides.dark:color.surface.nav = {"colorSpace": "srgb", "components": [0.0941, 0.0784, 0.0863], "hex": "#181416"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): window side lists, white 1.5%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0207 · overrides.dark:color.surface.backdrop = {"colorSpace": "srgb", "components": [0.051, 0.0392, 0.0471], "hex": "#0d0a0c"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0183 · source_ref: none
- reason: Space (owner's space-home-server): page under the wallpaper
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.0863, 0.0863, 0.0863], "hex": "#161616"}

## D-0208 · overrides.dark:color.surface.backdrop-warm = {"colorSpace": "srgb", "components": [0.051, 0.0392, 0.0471], "hex": "#0d0a0c"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0184 · source_ref: none
- reason: Space (owner's space-home-server): page under the wallpaper
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.0863, 0.0863, 0.0863], "hex": "#161616"}

## D-0209 · overrides.dark:color.text.primary = {"colorSpace": "srgb", "components": [0.9647, 0.9451, 0.9255], "hex": "#f6f1ec"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): text
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0210 · overrides.dark:color.text.secondary = {"colorSpace": "srgb", "components": [0.7216, 0.702, 0.6902], "hex": "#b8b3b0"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): muted text, 72% over the panel
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0211 · overrides.dark:color.text.tertiary = {"colorSpace": "srgb", "components": [0.5451, 0.5255, 0.5176], "hex": "#8b8684"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): faint text, 50% over the panel
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0212 · overrides.dark:color.text.disabled = {"colorSpace": "srgb", "components": [0.4196, 0.4039, 0.3961], "hex": "#6b6765"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): disabled
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0213 · overrides.dark:color.text.inverse = {"colorSpace": "srgb", "components": [0.0784, 0.0627, 0.0745], "hex": "#141013"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): text on light fills
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0214 · overrides.dark:color.text.link = {"colorSpace": "srgb", "components": [1.0, 0.702, 0.3608], "hex": "#ffb35c"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0115 · source_ref: none
- reason: Space (owner's space-home-server): accent-2 links
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"}

## D-0215 · overrides.dark:color.text.accent = {"colorSpace": "srgb", "components": [1.0, 0.6039, 0.3333], "hex": "#ff9a55"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0114 · source_ref: none
- reason: Space (owner's space-home-server): accent as text
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"}

## D-0216 · overrides.dark:color.text.on-accent = {"colorSpace": "srgb", "components": [0.1137, 0.0549, 0.0157], "hex": "#1d0e04"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0161 · source_ref: none
- reason: Space (owner's space-home-server): on-accent
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}

## D-0217 · overrides.dark:color.text.on-action = {"colorSpace": "srgb", "components": [0.1137, 0.0549, 0.0157], "hex": "#1d0e04"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0162 · source_ref: none
- reason: Space (owner's space-home-server): on-accent
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}

## D-0218 · overrides.dark:color.text.on-brand = {"colorSpace": "srgb", "components": [0.1137, 0.0549, 0.0157], "hex": "#1d0e04"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0163 · source_ref: none
- reason: Space (owner's space-home-server): on-accent
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}

## D-0219 · overrides.dark:color.text.success = {"colorSpace": "srgb", "components": [0.2471, 0.8196, 0.5451], "hex": "#3fd18b"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ok
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0220 · overrides.dark:color.text.on-success = {"colorSpace": "srgb", "components": [0.0235, 0.1294, 0.0588], "hex": "#06210f"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): on ok
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0221 · overrides.dark:color.text.warning = {"colorSpace": "srgb", "components": [1.0, 0.7098, 0.2784], "hex": "#ffb547"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): warn
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0222 · overrides.dark:color.text.on-warning = {"colorSpace": "srgb", "components": [0.1647, 0.102, 0.0078], "hex": "#2a1a02"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): on warn
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0223 · overrides.dark:color.text.danger = {"colorSpace": "srgb", "components": [1.0, 0.5412, 0.5412], "hex": "#ff8a8a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): danger text
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0224 · overrides.dark:color.text.on-danger = {"colorSpace": "srgb", "components": [0.1647, 0.0196, 0.0196], "hex": "#2a0505"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): on danger
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0225 · overrides.dark:color.text.info = {"colorSpace": "srgb", "components": [0.4157, 0.6588, 1.0], "hex": "#6aa8ff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): blue
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0226 · overrides.dark:color.text.on-info = {"colorSpace": "srgb", "components": [0.0157, 0.0784, 0.1647], "hex": "#04142a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): on blue
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0227 · overrides.dark:color.bg.neutral.subtle = {"colorSpace": "srgb", "components": [0.1333, 0.1176, 0.1294], "hex": "#221e21"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): field, white 6%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0228 · overrides.dark:color.bg.neutral.subtle-hover = {"colorSpace": "srgb", "components": [0.1804, 0.1647, 0.1765], "hex": "#2e2a2d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): hover, white 11%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0229 · overrides.dark:color.bg.neutral.subtle-pressed = {"colorSpace": "srgb", "components": [0.2275, 0.2118, 0.2235], "hex": "#3a3639"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): pressed, white 16%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0230 · overrides.dark:color.bg.field = {"colorSpace": "srgb", "components": [0.1333, 0.1176, 0.1294], "hex": "#221e21"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): field, white 6%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0231 · overrides.dark:color.bg.disabled = {"colorSpace": "srgb", "components": [0.1098, 0.0941, 0.1059], "hex": "#1c181b"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): disabled
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0232 · overrides.dark:color.bg.inverse = {"colorSpace": "srgb", "components": [0.9647, 0.9451, 0.9255], "hex": "#f6f1ec"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): inverse
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0233 · overrides.dark:color.bg.accent.subtle = {"colorSpace": "srgb", "components": [0.2275, 0.1412, 0.102], "hex": "#3a241a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0186 · source_ref: none
- reason: Space (owner's space-home-server): accent-soft, orange 16%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1686, 0.1686, 0.1686], "hex": "#2b2b2b"}

## D-0234 · overrides.dark:color.bg.accent.subtle-hover = {"colorSpace": "srgb", "components": [0.2824, 0.1686, 0.1098], "hex": "#482b1c"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0187 · source_ref: none
- reason: Space (owner's space-home-server): accent-soft hover
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1922, 0.1922, 0.1922], "hex": "#313131"}

## D-0235 · overrides.dark:color.bg.accent.subtle-pressed = {"colorSpace": "srgb", "components": [0.3373, 0.1961, 0.1216], "hex": "#56321f"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0188 · source_ref: none
- reason: Space (owner's space-home-server): accent-soft pressed
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.2196, 0.2196, 0.2196], "hex": "#383838"}

## D-0236 · overrides.dark:color.bg.accent.bold = {"colorSpace": "srgb", "components": [1.0, 0.5412, 0.2392], "hex": "#ff8a3d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0155 · source_ref: none
- reason: Space (owner's space-home-server): accent
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1843, 0.4196, 0.9373], "hex": "#2f6bef"}

## D-0237 · overrides.dark:color.bg.accent.bold-hover = {"colorSpace": "srgb", "components": [1.0, 0.5961, 0.3216], "hex": "#ff9852"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0173 · source_ref: none
- reason: Space (owner's space-home-server): accent hover
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"}

## D-0238 · overrides.dark:color.bg.accent.bold-pressed = {"colorSpace": "srgb", "components": [0.9412, 0.4784, 0.1765], "hex": "#f07a2d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0175 · source_ref: none
- reason: Space (owner's space-home-server): accent pressed
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1216, 0.2941, 0.7216], "hex": "#1f4bb8"}

## D-0239 · overrides.dark:color.bg.action.primary = {"colorSpace": "srgb", "components": [1.0, 0.5412, 0.2392], "hex": "#ff8a3d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0154 · source_ref: none
- reason: Space (owner's space-home-server): primary button
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1843, 0.4196, 0.9373], "hex": "#2f6bef"}

## D-0240 · overrides.dark:color.bg.action.primary-hover = {"colorSpace": "srgb", "components": [1.0, 0.5961, 0.3216], "hex": "#ff9852"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0172 · source_ref: none
- reason: Space (owner's space-home-server): primary hover
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1451, 0.349, 0.8392], "hex": "#2559d6"}

## D-0241 · overrides.dark:color.bg.action.primary-pressed = {"colorSpace": "srgb", "components": [0.9412, 0.4784, 0.1765], "hex": "#f07a2d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0174 · source_ref: none
- reason: Space (owner's space-home-server): primary pressed
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1216, 0.2941, 0.7216], "hex": "#1f4bb8"}

## D-0242 · overrides.dark:color.bg.brand = {"colorSpace": "srgb", "components": [1.0, 0.5412, 0.2392], "hex": "#ff8a3d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0156 · source_ref: none
- reason: Space (owner's space-home-server): brand
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1843, 0.4196, 0.9373], "hex": "#2f6bef"}

## D-0243 · overrides.dark:color.bg.success.subtle = {"colorSpace": "srgb", "components": [0.0902, 0.2, 0.1529], "hex": "#173327"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ok 16%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0244 · overrides.dark:color.bg.success.bold = {"colorSpace": "srgb", "components": [0.2471, 0.8196, 0.5451], "hex": "#3fd18b"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ok
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0245 · overrides.dark:color.bg.success.bold-hover = {"colorSpace": "srgb", "components": [0.3216, 0.8471, 0.5961], "hex": "#52d898"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ok hover
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0246 · overrides.dark:color.bg.success.bold-pressed = {"colorSpace": "srgb", "components": [0.2, 0.7216, 0.4706], "hex": "#33b878"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ok pressed
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0247 · overrides.dark:color.bg.warning.subtle = {"colorSpace": "srgb", "components": [0.2275, 0.1686, 0.0941], "hex": "#3a2b18"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): warn 16%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0248 · overrides.dark:color.bg.warning.bold = {"colorSpace": "srgb", "components": [1.0, 0.7098, 0.2784], "hex": "#ffb547"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): warn
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0249 · overrides.dark:color.bg.warning.bold-hover = {"colorSpace": "srgb", "components": [1.0, 0.7529, 0.4], "hex": "#ffc066"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): warn hover
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0250 · overrides.dark:color.bg.warning.bold-pressed = {"colorSpace": "srgb", "components": [0.9176, 0.6353, 0.2], "hex": "#eaa233"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): warn pressed
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0251 · overrides.dark:color.bg.danger.subtle = {"colorSpace": "srgb", "components": [0.2275, 0.1098, 0.1176], "hex": "#3a1c1e"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): danger 16%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0252 · overrides.dark:color.bg.danger.bold = {"colorSpace": "srgb", "components": [1.0, 0.3922, 0.3922], "hex": "#ff6464"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): danger
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0253 · overrides.dark:color.bg.danger.bold-hover = {"colorSpace": "srgb", "components": [1.0, 0.4784, 0.4784], "hex": "#ff7a7a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): danger hover
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0254 · overrides.dark:color.bg.danger.bold-pressed = {"colorSpace": "srgb", "components": [0.9098, 0.3294, 0.3294], "hex": "#e85454"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): danger pressed
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0255 · overrides.dark:color.bg.info.subtle = {"colorSpace": "srgb", "components": [0.1137, 0.149, 0.2196], "hex": "#1d2638"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): blue 16%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0256 · overrides.dark:color.bg.info.bold = {"colorSpace": "srgb", "components": [0.4157, 0.6588, 1.0], "hex": "#6aa8ff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): blue
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0257 · overrides.dark:color.bg.info.bold-hover = {"colorSpace": "srgb", "components": [0.502, 0.7137, 1.0], "hex": "#80b6ff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): blue hover
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0258 · overrides.dark:color.bg.info.bold-pressed = {"colorSpace": "srgb", "components": [0.3333, 0.5804, 0.9176], "hex": "#5594ea"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): blue pressed
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0259 · overrides.dark:color.border.subtle = {"colorSpace": "srgb", "components": [0.1725, 0.1529, 0.1647], "hex": "#2c272a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0189 · source_ref: none
- reason: Space (owner's space-home-server): line, white 9%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1804, 0.1804, 0.1804], "hex": "#2e2e2e"}

## D-0260 · overrides.dark:color.border.separator = {"colorSpace": "srgb", "components": [0.1725, 0.1529, 0.1647], "hex": "#2c272a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0190 · source_ref: none
- reason: Space (owner's space-home-server): line
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.1647, 0.1647, 0.1647], "hex": "#2a2a2a"}

## D-0261 · overrides.dark:color.border.default = {"colorSpace": "srgb", "components": [0.2353, 0.2157, 0.2235], "hex": "#3c3739"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): line-strong, white 16%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0262 · overrides.dark:color.border.strong = {"colorSpace": "srgb", "components": [0.3529, 0.3333, 0.3412], "hex": "#5a5557"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): strong line
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0263 · overrides.dark:color.border.input = {"colorSpace": "srgb", "components": [0.4157, 0.3961, 0.4039], "hex": "#6a6567"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): field edge, kept at 3:1
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0264 · overrides.dark:color.border.focus = {"colorSpace": "srgb", "components": [1.0, 0.5412, 0.2392], "hex": "#ff8a3d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0117 · source_ref: none
- reason: Space (owner's space-home-server): focus ring
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"}

## D-0265 · overrides.dark:color.border.accent = {"colorSpace": "srgb", "components": [0.5373, 0.302, 0.1569], "hex": "#894d28"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0171 · source_ref: none
- reason: Space (owner's space-home-server): accent-line, orange 50%
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.3098, 0.4275, 0.6902], "hex": "#4f6db0"}

## D-0266 · overrides.dark:color.border.success = {"colorSpace": "srgb", "components": [0.1686, 0.4784, 0.3333], "hex": "#2b7a55"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ok line
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0267 · overrides.dark:color.border.warning = {"colorSpace": "srgb", "components": [0.5412, 0.3882, 0.1529], "hex": "#8a6327"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): warn line
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0268 · overrides.dark:color.border.danger = {"colorSpace": "srgb", "components": [0.5412, 0.2275, 0.2353], "hex": "#8a3a3c"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): danger line
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0269 · overrides.dark:color.border.info = {"colorSpace": "srgb", "components": [0.2392, 0.3725, 0.5608], "hex": "#3d5f8f"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): blue line
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0270 · overrides.dark:color.icon.default = {"colorSpace": "srgb", "components": [0.7216, 0.702, 0.6902], "hex": "#b8b3b0"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): icons take the muted text colour
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0271 · overrides.dark:color.icon.subtle = {"colorSpace": "srgb", "components": [0.5451, 0.5255, 0.5176], "hex": "#8b8684"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): faint icons
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0272 · overrides.dark:color.icon.accent = {"colorSpace": "srgb", "components": [1.0, 0.5412, 0.2392], "hex": "#ff8a3d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0116 · source_ref: none
- reason: Space (owner's space-home-server): accent icon
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.6627, 0.7647, 1.0], "hex": "#a9c3ff"}

## D-0273 · overrides.dark:color.icon.on-accent = {"colorSpace": "srgb", "components": [0.1137, 0.0549, 0.0157], "hex": "#1d0e04"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0164 · source_ref: none
- reason: Space (owner's space-home-server): on accent
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}

## D-0274 · overrides.dark:color.overlay.scrim = {"colorSpace": "srgb", "components": [0.0, 0.0, 0.0], "hex": "#000000", "alpha": 0.45}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dialog scrim
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0275 · overrides.color.surface.glass = {"colorSpace": "srgb", "components": [0.0863, 0.0667, 0.0784], "hex": "#161114", "alpha": 0.64}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): glass widgets and pills on the wallpaper
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0276 · overrides.color.surface.glass-hover = {"colorSpace": "srgb", "components": [0.1333, 0.1059, 0.1216], "hex": "#221b1f", "alpha": 0.72}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): glass hover
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0277 · overrides.color.surface.glass-strong = {"colorSpace": "srgb", "components": [0.0863, 0.0667, 0.0824], "hex": "#161115", "alpha": 0.78}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): sign-in card glass
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0278 · overrides.color.surface.dock = {"colorSpace": "srgb", "components": [0.1176, 0.0902, 0.1098], "hex": "#1e171c", "alpha": 0.5}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dock glass
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0279 · overrides.color.surface.glass-line = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff", "alpha": 0.09}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): hairline on glass
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0280 · overrides.color.surface.glass-line-strong = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff", "alpha": 0.16}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): stronger hairline on glass
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0281 · overrides.color.surface.wallpaper-shade = {"colorSpace": "srgb", "components": [0.0, 0.0, 0.0], "hex": "#000000", "alpha": 0.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): vignette over the wallpaper
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0282 · overrides.color.surface.window-dim = {"colorSpace": "srgb", "components": [0.0, 0.0, 0.0], "hex": "#000000", "alpha": 0.18}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): veil over the home screen while a window is open
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0283 · overrides.color.surface.tone-home = {"colorSpace": "srgb", "components": [0.4157, 0.6157, 1.0], "hex": "#6a9dff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Home icon top
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0284 · overrides.color.surface.tone-home-deep = {"colorSpace": "srgb", "components": [0.2667, 0.4471, 0.8902], "hex": "#4472e3"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Home icon bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0285 · overrides.color.surface.tone-files = {"colorSpace": "srgb", "components": [1.0, 0.6039, 0.302], "hex": "#ff9a4d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Drive icon top
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0286 · overrides.color.surface.tone-files-deep = {"colorSpace": "srgb", "components": [0.9412, 0.4627, 0.1686], "hex": "#f0762b"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Drive icon bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0287 · overrides.color.surface.tone-photos = {"colorSpace": "srgb", "components": [0.8353, 0.4784, 0.902], "hex": "#d57ae6"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Photos icon top
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0288 · overrides.color.surface.tone-photos-deep = {"colorSpace": "srgb", "components": [0.6784, 0.3098, 0.7765], "hex": "#ad4fc6"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Photos icon bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0289 · overrides.color.surface.tone-usage = {"colorSpace": "srgb", "components": [0.2353, 0.8118, 0.5882], "hex": "#3ccf96"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Transfers icon top (Space Usage)
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0290 · overrides.color.surface.tone-usage-deep = {"colorSpace": "srgb", "components": [0.1059, 0.6471, 0.4549], "hex": "#1ba574"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Transfers icon bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0291 · overrides.color.surface.tone-settings = {"colorSpace": "srgb", "components": [0.6196, 0.6353, 0.6745], "hex": "#9ea2ac"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Settings icon top
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0292 · overrides.color.surface.tone-settings-deep = {"colorSpace": "srgb", "components": [0.4157, 0.4314, 0.4745], "hex": "#6a6e79"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Settings icon bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0293 · overrides.color.surface.tone-media = {"colorSpace": "srgb", "components": [1.0, 0.5608, 0.7216], "hex": "#ff8fb8"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Media icon top (Space music cover)
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0294 · overrides.color.surface.tone-media-deep = {"colorSpace": "srgb", "components": [0.6078, 0.3608, 1.0], "hex": "#9b5cff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Media icon bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0295 · overrides.color.surface.tone-glass = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff", "alpha": 0.14}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): Search icon in the dock
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0296 · overrides.color.surface.tone-icon = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): glyph on app icons
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0297 · overrides.color.surface.folder-back = {"colorSpace": "srgb", "components": [0.8118, 0.4196, 0.1725], "hex": "#cf6b2c"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): folder icon back
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0298 · overrides.color.surface.folder-front = {"colorSpace": "srgb", "components": [1.0, 0.6118, 0.3098], "hex": "#ff9c4f"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): folder icon front
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0299 · overrides.color.surface.doc-page = {"colorSpace": "srgb", "components": [0.9529, 0.9373, 0.9216], "hex": "#f3efeb"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): file icon page
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0300 · overrides.color.surface.doc-fold = {"colorSpace": "srgb", "components": [0.8353, 0.8118, 0.7882], "hex": "#d5cfc9"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): file icon fold
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0301 · overrides.color.surface.wallpaper-ember-glow-a = {"colorSpace": "srgb", "components": [1.0, 0.4157, 0.1686], "hex": "#ff6a2b"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ember wallpaper glow-a
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0302 · overrides.color.surface.wallpaper-ember-glow-b = {"colorSpace": "srgb", "components": [0.5882, 0.2039, 0.8235], "hex": "#9634d2", "alpha": 0.75}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ember wallpaper glow-b
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0303 · overrides.color.surface.wallpaper-ember-glow-c = {"colorSpace": "srgb", "components": [0.7216, 0.0902, 0.3098], "hex": "#b8174f"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ember wallpaper glow-c
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0304 · overrides.color.surface.wallpaper-ember-glow-d = {"colorSpace": "srgb", "components": [1.0, 0.5882, 0.2353], "hex": "#ff963c", "alpha": 0.18}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ember wallpaper glow-d
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0305 · overrides.color.surface.wallpaper-ember-top = {"colorSpace": "srgb", "components": [0.1137, 0.0627, 0.0824], "hex": "#1d1015"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ember wallpaper top
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0306 · overrides.color.surface.wallpaper-ember-bottom = {"colorSpace": "srgb", "components": [0.0471, 0.0275, 0.0353], "hex": "#0c0709"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): ember wallpaper bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0307 · overrides.color.surface.wallpaper-dusk-glow-a = {"colorSpace": "srgb", "components": [1.0, 0.4784, 0.5412], "hex": "#ff7a8a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dusk wallpaper glow-a
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0308 · overrides.color.surface.wallpaper-dusk-glow-b = {"colorSpace": "srgb", "components": [1.0, 0.6275, 0.4314], "hex": "#ffa06e", "alpha": 0.55}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dusk wallpaper glow-b
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0309 · overrides.color.surface.wallpaper-dusk-glow-c = {"colorSpace": "srgb", "components": [0.3529, 0.2745, 0.8627], "hex": "#5a46dc", "alpha": 0.7}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dusk wallpaper glow-c
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0310 · overrides.color.surface.wallpaper-dusk-top = {"colorSpace": "srgb", "components": [0.051, 0.0431, 0.149], "hex": "#0d0b26"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dusk wallpaper top
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0311 · overrides.color.surface.wallpaper-dusk-bottom = {"colorSpace": "srgb", "components": [0.2941, 0.1451, 0.3216], "hex": "#4b2552"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dusk wallpaper bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0312 · overrides.color.surface.wallpaper-tide-glow-a = {"colorSpace": "srgb", "components": [0.0627, 0.7098, 0.651], "hex": "#10b5a6"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): tide wallpaper glow-a
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0313 · overrides.color.surface.wallpaper-tide-glow-b = {"colorSpace": "srgb", "components": [0.1569, 0.4314, 1.0], "hex": "#286eff", "alpha": 0.65}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): tide wallpaper glow-b
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0314 · overrides.color.surface.wallpaper-tide-glow-c = {"colorSpace": "srgb", "components": [0.4706, 0.902, 1.0], "hex": "#78e6ff", "alpha": 0.18}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): tide wallpaper glow-c
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0315 · overrides.color.surface.wallpaper-tide-top = {"colorSpace": "srgb", "components": [0.0157, 0.0706, 0.1216], "hex": "#04121f"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): tide wallpaper top
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0316 · overrides.color.surface.wallpaper-tide-bottom = {"colorSpace": "srgb", "components": [0.0118, 0.0863, 0.1137], "hex": "#03161d"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): tide wallpaper bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0317 · overrides.color.surface.wallpaper-moss-glow-a = {"colorSpace": "srgb", "components": [0.3608, 0.5608, 0.1804], "hex": "#5c8f2e"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): moss wallpaper glow-a
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0318 · overrides.color.surface.wallpaper-moss-glow-b = {"colorSpace": "srgb", "components": [0.8392, 0.6667, 0.2353], "hex": "#d6aa3c", "alpha": 0.6}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): moss wallpaper glow-b
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0319 · overrides.color.surface.wallpaper-moss-glow-c = {"colorSpace": "srgb", "components": [0.0784, 0.4314, 0.3137], "hex": "#146e50", "alpha": 0.8}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): moss wallpaper glow-c
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0320 · overrides.color.surface.wallpaper-moss-top = {"colorSpace": "srgb", "components": [0.0588, 0.0863, 0.0471], "hex": "#0f160c"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): moss wallpaper top
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0321 · overrides.color.surface.wallpaper-moss-bottom = {"colorSpace": "srgb", "components": [0.0275, 0.0627, 0.0353], "hex": "#071009"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): moss wallpaper bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0322 · overrides.color.surface.wallpaper-dune-glow-a = {"colorSpace": "srgb", "components": [0.7843, 0.3922, 0.2275], "hex": "#c8643a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dune wallpaper glow-a
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0323 · overrides.color.surface.wallpaper-dune-glow-b = {"colorSpace": "srgb", "components": [0.8902, 0.6275, 0.4157], "hex": "#e3a06a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dune wallpaper glow-b
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0324 · overrides.color.surface.wallpaper-dune-glow-c = {"colorSpace": "srgb", "components": [0.4706, 0.3137, 0.549], "hex": "#78508c", "alpha": 0.55}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dune wallpaper glow-c
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0325 · overrides.color.surface.wallpaper-dune-top = {"colorSpace": "srgb", "components": [0.1686, 0.1098, 0.1333], "hex": "#2b1c22"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dune wallpaper top
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0326 · overrides.color.surface.wallpaper-dune-bottom = {"colorSpace": "srgb", "components": [0.5608, 0.3216, 0.2118], "hex": "#8f5236"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): dune wallpaper bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0327 · overrides.color.surface.wallpaper-graphite-glow-a = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "hex": "#ffffff", "alpha": 0.13}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): graphite wallpaper glow-a
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0328 · overrides.color.surface.wallpaper-graphite-glow-b = {"colorSpace": "srgb", "components": [1.0, 0.549, 0.2745], "hex": "#ff8c46", "alpha": 0.14}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): graphite wallpaper glow-b
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0329 · overrides.color.surface.wallpaper-graphite-top = {"colorSpace": "srgb", "components": [0.149, 0.149, 0.1647], "hex": "#26262a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): graphite wallpaper top
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0330 · overrides.color.surface.wallpaper-graphite-bottom = {"colorSpace": "srgb", "components": [0.0706, 0.0706, 0.0784], "hex": "#121214"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): graphite wallpaper bottom
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0331 · overrides.dark:color.border.strong = {"colorSpace": "srgb", "components": [0.4667, 0.4471, 0.4549], "hex": "#777274"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0262 · source_ref: none
- reason: Space (owner's space-home-server): strong line at 3:1 on every surface
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.3529, 0.3333, 0.3412], "hex": "#5a5557"}

## D-0332 · overrides.dark:color.border.input = {"colorSpace": "srgb", "components": [0.4667, 0.4471, 0.4549], "hex": "#777274"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0263 · source_ref: none
- reason: Space (owner's space-home-server): field edge at 3:1 (Space draws it fainter; the floor wins)
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.4157, 0.3961, 0.4039], "hex": "#6a6567"}

## D-0333 · overrides.dark:color.border.danger = {"colorSpace": "srgb", "components": [0.7843, 0.3529, 0.3608], "hex": "#c85a5c"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0268 · source_ref: none
- reason: Space (owner's space-home-server): danger line at 3:1
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.5412, 0.2275, 0.2353], "hex": "#8a3a3c"}

## D-0334 · overrides.color.surface.glass-fallback = {"colorSpace": "srgb", "components": [0.102, 0.0824, 0.0941], "hex": "#1a1518"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space (owner's space-home-server): solid twin of glass for reduced transparency
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0335 · overrides.dark:color.bg.action.primary-hover = {"colorSpace": "srgb", "components": [1.0, 0.6431, 0.4], "hex": "#ffa466"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0240 · source_ref: none
- reason: Space (owner's space-home-server): hover visible (1.15:1)
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [1.0, 0.5961, 0.3216], "hex": "#ff9852"}

## D-0336 · overrides.dark:color.bg.accent.bold-hover = {"colorSpace": "srgb", "components": [1.0, 0.6431, 0.4], "hex": "#ffa466"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0237 · source_ref: none
- reason: Space (owner's space-home-server): hover visible
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [1.0, 0.5961, 0.3216], "hex": "#ff9852"}

## D-0337 · overrides.dark:color.bg.action.primary-pressed = {"colorSpace": "srgb", "components": [0.902, 0.4353, 0.1333], "hex": "#e66f22"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0241 · source_ref: none
- reason: Space (owner's space-home-server): pressed visible (1.3:1)
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.9412, 0.4784, 0.1765], "hex": "#f07a2d"}

## D-0338 · overrides.dark:color.bg.accent.bold-pressed = {"colorSpace": "srgb", "components": [0.902, 0.4353, 0.1333], "hex": "#e66f22"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0238 · source_ref: none
- reason: Space (owner's space-home-server): pressed visible
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- previous value: {"colorSpace": "srgb", "components": [0.9412, 0.4784, 0.1765], "hex": "#f07a2d"}

## D-0339 · overrides.radius.control = 10
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space radii
- quote: "Copy the exact ui of it"

## D-0340 · overrides.radius.container = 16
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space: windows 24, cards 16, controls and rows 10, small segments 8, buttons 36 tall
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0341 · overrides.radius.overlay = 24
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space: windows 24, cards 16, controls and rows 10, small segments 8, buttons 36 tall
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0342 · overrides.radius.nested = {"value": 10, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space: windows 24, cards 16, controls and rows 10, small segments 8, buttons 36 tall
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0343 · overrides.radius.control-sm = {"value": 8, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space: windows 24, cards 16, controls and rows 10, small segments 8, buttons 36 tall
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0344 · overrides.radius.focus = {"value": 12, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space: windows 24, cards 16, controls and rows 10, small segments 8, buttons 36 tall
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"

## D-0345 · overrides.size.control.md = {"value": 36, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space: windows 24, cards 16, controls and rows 10, small segments 8, buttons 36 tall
- quote: "Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation"
- changed the comfortable density only (the default); the other densities keep their values. Set one with a prefix, for example compact:size.control.md

## D-0346 · removed.R-01 = "The app sidebar and tablet rail (D-035), and the phone floating footer (D-034)"
- set_by: chosen · locked: yes · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation
- instead: Space's dock of app icons; each section opens as a window over Home
- review cannot see it: check each screen by hand

## D-0347 · removed.R-02 = "The blue storage card and Home's Recent, Starred and Offline tabs"
- set_by: chosen · locked: yes · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Copy the exact ui of it with our functionalities and implement it. I think that's a way better implementation
- instead: Glass widgets on Home; Recent, Starred and Offline in Drive's sidebar
- review cannot see it: check each screen by hand

## D-0348 · overrides.text.display.md = {"fontFamily": "{font.family.text}", "fontSize": {"value": 54, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": -1.62, "unit": "px"}, "lineHeight": 1.05}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's greeting (.greeting)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."

## D-0349 · overrides.text.headline.md = {"fontFamily": "{font.family.text}", "fontSize": {"value": 33, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": -0.99, "unit": "px"}, "lineHeight": 1.05}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0194 · source_ref: none
- reason: Space's phone greeting
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.display}", "fontSize": "{font.size.35}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.7, "unit": "px"}, "lineHeight": 1.2571}

## D-0350 · overrides.text.headline.sm = {"fontFamily": "{font.family.text}", "fontSize": {"value": 27, "unit": "px"}, "fontWeight": 600, "letterSpacing": {"value": -0.54, "unit": "px"}, "lineHeight": 1.1}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0195 · source_ref: none
- reason: Space's widget figure (.w-value)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.display}", "fontSize": "{font.size.29}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.58, "unit": "px"}, "lineHeight": 1.2414}

## D-0351 · overrides.text.title.lg = {"fontFamily": "{font.family.text}", "fontSize": {"value": 21, "unit": "px"}, "fontWeight": 600, "letterSpacing": {"value": -0.42, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0196 · source_ref: none
- reason: Space's sidebar title (.side-title)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.20}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.4, "unit": "px"}, "lineHeight": 1.4}

## D-0352 · overrides.text.title.md = {"fontFamily": "{font.family.text}", "fontSize": {"value": 18, "unit": "px"}, "fontWeight": 600, "letterSpacing": {"value": -0.27, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0197 · source_ref: none
- reason: Space's window head (.app-head h2)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.17}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.34, "unit": "px"}, "lineHeight": 1.4118}

## D-0353 · overrides.text.title.sm = {"fontFamily": "{font.family.text}", "fontSize": {"value": 15, "unit": "px"}, "fontWeight": 600, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.4}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0199 · source_ref: none
- reason: Space's group and card heads
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": 0.0, "unit": "px"}, "lineHeight": 1.4286}

## D-0354 · overrides.text.body.lg = {"fontFamily": "{font.family.text}", "fontSize": {"value": 15, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.45}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's body text (body: 15px / 1.45)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."

## D-0355 · overrides.text.body.md = {"fontFamily": "{font.family.text}", "fontSize": {"value": 14, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.45}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's 14px text (rows, dialogs)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."

## D-0356 · overrides.text.body.sm = {"fontFamily": "{font.family.text}", "fontSize": {"value": 13, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's small text (.small, tile names)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."

## D-0357 · overrides.text.label.lg = {"fontFamily": "{font.family.text}", "fontSize": {"value": 14, "unit": "px"}, "fontWeight": 500, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.4}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's sidebar items and crumbs
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."

## D-0358 · overrides.text.label.md = {"fontFamily": "{font.family.text}", "fontSize": {"value": 13, "unit": "px"}, "fontWeight": 500, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's labels (app names, widget labels)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."

## D-0359 · overrides.text.label.sm = {"fontFamily": "{font.family.text}", "fontSize": {"value": 12, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's meta text (.f-meta)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."

## D-0360 · overrides.text.label.cta = {"fontFamily": "{font.family.text}", "fontSize": {"value": 14, "unit": "px"}, "fontWeight": 600, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's buttons (.btn)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."

## D-0361 · overrides.font.weight.body = 400
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0200 · source_ref: none
- reason: Space's body is Regular
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: 300

## D-0362 · overrides.font.weight.label = 500
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0201 · source_ref: none
- reason: Space's labels are Medium
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: 300

## D-0363 · raw.textFace = "system"
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0191 · source_ref: none
- reason: Space uses the system font: SF Pro, Segoe UI, Roboto
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: "Host Grotesk"

## D-0364 · overrides.font.size.54 = {"value": 54, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: a step of Space's type scale
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in primitives.tokens.json

## D-0365 · overrides.font.size.33 = {"value": 33, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: a step of Space's type scale
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in primitives.tokens.json

## D-0366 · overrides.font.size.27 = {"value": 27, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: a step of Space's type scale
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in primitives.tokens.json

## D-0367 · overrides.font.size.21 = {"value": 21, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: a step of Space's type scale
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in primitives.tokens.json

## D-0368 · overrides.font.size.18 = {"value": 18, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: a step of Space's type scale
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in primitives.tokens.json

## D-0369 · overrides.font.size.15 = {"value": 15, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: a step of Space's type scale
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in primitives.tokens.json

## D-0370 · overrides.font.size.14 = {"value": 14, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: a step of Space's type scale
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."

## D-0371 · overrides.font.size.13 = {"value": 13, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: a step of Space's type scale
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in primitives.tokens.json

## D-0372 · overrides.font.size.12 = {"value": 12, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: a step of Space's type scale
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."

## D-0373 · overrides.text.display.md = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.54}", "fontWeight": 400, "letterSpacing": {"value": -1.62, "unit": "px"}, "lineHeight": 1.05}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0348 · source_ref: none
- reason: Space's greeting (.greeting)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 54, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": -1.62, "unit": "px"}, "lineHeight": 1.05}

## D-0374 · overrides.text.headline.md = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.33}", "fontWeight": 400, "letterSpacing": {"value": -0.99, "unit": "px"}, "lineHeight": 1.05}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0349 · source_ref: none
- reason: Space's phone greeting
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 33, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": -0.99, "unit": "px"}, "lineHeight": 1.05}

## D-0375 · overrides.text.headline.sm = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.27}", "fontWeight": 600, "letterSpacing": {"value": -0.54, "unit": "px"}, "lineHeight": 1.1}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0350 · source_ref: none
- reason: Space's widget figure (.w-value)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 27, "unit": "px"}, "fontWeight": 600, "letterSpacing": {"value": -0.54, "unit": "px"}, "lineHeight": 1.1}

## D-0376 · overrides.text.title.lg = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.21}", "fontWeight": 600, "letterSpacing": {"value": -0.42, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0351 · source_ref: none
- reason: Space's sidebar title (.side-title)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 21, "unit": "px"}, "fontWeight": 600, "letterSpacing": {"value": -0.42, "unit": "px"}, "lineHeight": 1.3}

## D-0377 · overrides.text.title.md = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.18}", "fontWeight": 600, "letterSpacing": {"value": -0.27, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0352 · source_ref: none
- reason: Space's window head (.app-head h2)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 18, "unit": "px"}, "fontWeight": 600, "letterSpacing": {"value": -0.27, "unit": "px"}, "lineHeight": 1.3}

## D-0378 · overrides.text.title.sm = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.15}", "fontWeight": 600, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.4}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0353 · source_ref: none
- reason: Space's group and card heads
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 15, "unit": "px"}, "fontWeight": 600, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.4}

## D-0379 · overrides.text.body.lg = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.15}", "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.45}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0354 · source_ref: none
- reason: Space's body text (body: 15px / 1.45)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 15, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.45}

## D-0380 · overrides.text.body.md = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.45}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0355 · source_ref: none
- reason: Space's 14px text (rows, dialogs)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 14, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.45}

## D-0381 · overrides.text.body.sm = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.13}", "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0356 · source_ref: none
- reason: Space's small text (.small, tile names)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 13, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}

## D-0382 · overrides.text.label.lg = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": 500, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.4}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0357 · source_ref: none
- reason: Space's sidebar items and crumbs
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 14, "unit": "px"}, "fontWeight": 500, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.4}

## D-0383 · overrides.text.label.md = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.13}", "fontWeight": 500, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0358 · source_ref: none
- reason: Space's labels (app names, widget labels)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 13, "unit": "px"}, "fontWeight": 500, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}

## D-0384 · overrides.text.label.sm = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.12}", "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0359 · source_ref: none
- reason: Space's meta text (.f-meta)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 12, "unit": "px"}, "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}

## D-0385 · overrides.text.label.cta = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": 600, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0360 · source_ref: none
- reason: Space's buttons (.btn)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": {"value": 14, "unit": "px"}, "fontWeight": 600, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}

## D-0386 · overrides.text.display.md = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.54}", "fontWeight": "{font.weight.body}", "letterSpacing": {"value": -1.62, "unit": "px"}, "lineHeight": 1.05}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0373 · source_ref: none
- reason: Space's greeting (.greeting)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.54}", "fontWeight": 400, "letterSpacing": {"value": -1.62, "unit": "px"}, "lineHeight": 1.05}

## D-0387 · overrides.text.headline.md = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.33}", "fontWeight": "{font.weight.body}", "letterSpacing": {"value": -0.99, "unit": "px"}, "lineHeight": 1.05}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0374 · source_ref: none
- reason: Space's phone greeting
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.33}", "fontWeight": 400, "letterSpacing": {"value": -0.99, "unit": "px"}, "lineHeight": 1.05}

## D-0388 · overrides.text.headline.sm = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.27}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.54, "unit": "px"}, "lineHeight": 1.1}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0375 · source_ref: none
- reason: Space's widget figure (.w-value)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.27}", "fontWeight": 600, "letterSpacing": {"value": -0.54, "unit": "px"}, "lineHeight": 1.1}

## D-0389 · overrides.text.title.lg = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.21}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.42, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0376 · source_ref: none
- reason: Space's sidebar title (.side-title)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.21}", "fontWeight": 600, "letterSpacing": {"value": -0.42, "unit": "px"}, "lineHeight": 1.3}

## D-0390 · overrides.text.title.md = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.18}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": -0.27, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0377 · source_ref: none
- reason: Space's window head (.app-head h2)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.18}", "fontWeight": 600, "letterSpacing": {"value": -0.27, "unit": "px"}, "lineHeight": 1.3}

## D-0391 · overrides.text.title.sm = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.15}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.4}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0378 · source_ref: none
- reason: Space's group and card heads
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.15}", "fontWeight": 600, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.4}

## D-0392 · overrides.text.body.lg = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.15}", "fontWeight": "{font.weight.body}", "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.45}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0379 · source_ref: none
- reason: Space's body text (body: 15px / 1.45)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.15}", "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.45}

## D-0393 · overrides.text.body.md = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": "{font.weight.body}", "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.45}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0380 · source_ref: none
- reason: Space's 14px text (rows, dialogs)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.45}

## D-0394 · overrides.text.body.sm = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.13}", "fontWeight": "{font.weight.body}", "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0381 · source_ref: none
- reason: Space's small text (.small, tile names)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.13}", "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}

## D-0395 · overrides.text.label.lg = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": "{font.weight.label}", "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.4}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0382 · source_ref: none
- reason: Space's sidebar items and crumbs
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": 500, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.4}

## D-0396 · overrides.text.label.md = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.13}", "fontWeight": "{font.weight.label}", "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0383 · source_ref: none
- reason: Space's labels (app names, widget labels)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.13}", "fontWeight": 500, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}

## D-0397 · overrides.text.label.sm = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.12}", "fontWeight": "{font.weight.body}", "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0384 · source_ref: none
- reason: Space's meta text (.f-meta)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.12}", "fontWeight": 400, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}

## D-0398 · overrides.text.label.cta = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0385 · source_ref: none
- reason: Space's buttons (.btn)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- previous value: {"fontFamily": "{font.family.text}", "fontSize": "{font.size.14}", "fontWeight": 600, "letterSpacing": {"value": 0, "unit": "px"}, "lineHeight": 1.3}

## D-0399 · overrides.size.window.head = {"value": 60, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's window header (.app-head)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0400 · overrides.size.sidebar.files = {"value": 228, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's Files sidebar (.files grid column)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0401 · overrides.size.sidebar.settings = {"value": 250, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's Settings sidebar (.settings grid column)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0402 · overrides.size.files.tile = {"value": 124, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's icon-view tile minimum width
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0403 · overrides.size.files.tile-phone = {"value": 100, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's icon-view tile on phones
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0404 · overrides.size.files.thumb-width = {"value": 92, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's tile picture box (.f-thumb)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0405 · overrides.size.files.thumb-height = {"value": 76, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's tile picture box (.f-thumb)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0406 · overrides.size.files.icon-width = {"value": 70, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file and folder art (.fi)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0407 · overrides.size.files.icon-height = {"value": 64, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file and folder art (.fi)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0408 · overrides.size.files.search = {"value": 210, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's search field in Files (.f-search)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0409 · overrides.size.files.col-date = {"value": 170, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's list view Modified column
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0410 · overrides.size.files.col-size = {"value": 90, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's list view Size column
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0411 · overrides.size.files.col-kind = {"value": 110, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's list view Kind column
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0412 · overrides.size.row.file = {"value": 46, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's list view row (.f-row)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0413 · overrides.size.row.file-head = {"value": 38, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's list view header row (.f-head)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0414 · overrides.size.photos.cell = {"value": 132, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's photo grid cell minimum (.p-grid)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0415 · overrides.size.photos.cell-phone = {"value": 88, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's photo grid cell on phones
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0416 · overrides.size.app.icon = {"value": 66, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's home app icon (.app-icon)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0417 · overrides.size.app.icon-phone = {"value": 60, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's home app icon on phones
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0418 · overrides.size.app.tile = {"value": 96, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's home app tile (.app)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0419 · overrides.size.widget.min = {"value": 178, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's widget minimum width
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0420 · overrides.size.widget.height = {"value": 146, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's widget minimum height
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0421 · overrides.size.content.max = {"value": 1040, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's home content width (.widgets, .apps)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0422 · overrides.size.window.max-width = {"value": 1240, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's window width
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0423 · overrides.size.window.max-height = {"value": 880, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's window height
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0424 · overrides.size.search.pill = {"value": 420, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's home search pill
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0425 · overrides.size.search.palette = {"value": 620, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's search palette
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0426 · overrides.size.menu.min = {"value": 210, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's menu minimum width
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0427 · overrides.size.dialog.max = {"value": 440, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's dialog width
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0428 · overrides.size.wallpaper.swatch = {"value": 136, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's wallpaper picker swatch
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0429 · overrides.size.settings.body = {"value": 760, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's settings column (.s-body)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in semantic.tokens.json

## D-0430 · overrides.color.icon.kind-image = {"colorSpace": "srgb", "components": [0.2471, 0.749, 0.498], "hex": "#3fbf7f"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file-type tone (fileicons.js)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0431 · overrides.color.icon.kind-video = {"colorSpace": "srgb", "components": [0.8784, 0.3373, 0.4235], "hex": "#e0566c"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file-type tone (fileicons.js)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0432 · overrides.color.icon.kind-audio = {"colorSpace": "srgb", "components": [0.651, 0.4196, 1.0], "hex": "#a66bff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file-type tone (fileicons.js)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0433 · overrides.color.icon.kind-pdf = {"colorSpace": "srgb", "components": [0.9373, 0.2941, 0.2471], "hex": "#ef4b3f"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file-type tone (fileicons.js)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0434 · overrides.color.icon.kind-archive = {"colorSpace": "srgb", "components": [0.7882, 0.5843, 0.2902], "hex": "#c9954a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file-type tone (fileicons.js)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0435 · overrides.color.icon.kind-text = {"colorSpace": "srgb", "components": [0.5412, 0.5804, 0.651], "hex": "#8a94a6"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file-type tone (fileicons.js)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0436 · overrides.color.icon.kind-doc = {"colorSpace": "srgb", "components": [0.3098, 0.549, 1.0], "hex": "#4f8cff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file-type tone (fileicons.js)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0437 · overrides.motion.duration.window = {"value": 450, "unit": "ms"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's window open (.window transition 0.45s)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new duration token in primitives.tokens.json

## D-0438 · overrides.motion.duration.layer = {"value": 300, "unit": "ms"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's window layer fade (0.3s)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new duration token in primitives.tokens.json

## D-0439 · overrides.motion.duration.menu = {"value": 140, "unit": "ms"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's menu in (0.14s)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new duration token in primitives.tokens.json

## D-0440 · overrides.motion.duration.rise = {"value": 450, "unit": "ms"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's home rise on load (0.45s)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new duration token in primitives.tokens.json

## D-0441 · overrides.motion.duration.rise-step = {"value": 40, "unit": "ms"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's home rise stagger (0.04s)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new duration token in primitives.tokens.json

## D-0442 · overrides.motion.scale.enter = 0.975
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: D-0007 · source_ref: none
- reason: Owner: 'When I meant exact layout I meant exact. Just copy it' and 'Also the animations' (Space's window opens from 0.975)
- house standard STD-enter-exit-origin-01: Never animate an element in from scale(0) or out to scale(0); start from scale(0.9–0.97) together with opacity: 0, and use scale(0.95) + opacity: 0 as the replacement.
- why the house follows it: scale(0) looks like the element comes out of nowhere; nothing in the real world appears from nothing (or disappears and reappears completely), and a higher start scale is like a balloon, which keeps a visible shape even when deflated.
- previous value of motion.scale.enter: 0.95
- unlocked: motion.scale.enter
- also taken back from STD-enter-exit-origin-08 (--all-holders)

## D-0443 · overrides.color.bg.item-hover = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "alpha": 0.045, "hex": "#ffffff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's tile and row hover (white at 4.5%)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0444 · overrides.color.bg.item-alt = {"colorSpace": "srgb", "components": [1.0, 1.0, 1.0], "alpha": 0.018, "hex": "#ffffff"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's even list rows (white at 1.8%)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0445 · overrides.font.size.10 = {"value": 10, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file extension badge (.fi-ext, 10px)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new dimension token in primitives.tokens.json

## D-0446 · overrides.color.icon.kind-code = {"colorSpace": "srgb", "components": [0.2471, 0.6549, 0.8392], "hex": "#3fa7d6"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file-type tone (fileicons.js)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0447 · overrides.color.icon.kind-sheet = {"colorSpace": "srgb", "components": [0.1843, 0.6588, 0.4157], "hex": "#2fa86a"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file-type tone (fileicons.js)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0448 · overrides.color.icon.kind-slides = {"colorSpace": "srgb", "components": [0.9412, 0.549, 0.1804], "hex": "#f08c2e"}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file-type tone (fileicons.js)
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0449 · overrides.text.code.sm = {"fontFamily": "{font.family.text}", "fontSize": "{font.size.10}", "fontWeight": "{font.weight.heading}", "letterSpacing": {"value": 0.3, "unit": "px"}, "lineHeight": 1.2}
- set_by: chosen · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Space's file extension badge (.fi-ext: 10px semibold, 0.03em); the small code style was unused
- quote: "When I meant exact layout I meant exact. Just copy it, The file manager Ui, The photos Ui, The Font  etc."

## D-0450 · removed.R-03 = "Drive's detail column beside the file list (D-022)"
- set_by: chosen · locked: yes · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: When I meant exact layout I meant exact. Just copy it, The file manager Ui
- instead: Get info in the item menu opens the details dialog, as in Space's Files
- review cannot see it: check each screen by hand

## D-0451 · overrides.component.slideshow.duration = {"value": 5000, "unit": "ms"}
- set_by: delegated · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Owner: 'Redesign the photos card by slideshowing photos'. One photo every 5 s on Home's Photos card; it stays still under reduced motion.
- new duration token in semantic.tokens.json

## D-0452 · removed.R-04 = "The Transfers card on Home while nothing is moving (\"All done\")"
- set_by: chosen · locked: yes · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Hide transfers all done card.
- instead: The card appears only while files are moving
- review cannot see it: check each screen by hand

## D-0453 · removed.R-05 = "The big New folder tile in Home's folder shortcuts"
- set_by: chosen · locked: yes · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Move the homescreen shortcuts to centre align and a small + icon on the next to it to add a folder inside of consuming this much space.
- instead: A small round + after the last folder, shortcuts centred
- review cannot see it: check each screen by hand

## D-0454 · removed.R-06 = "The separate player window on desktop, and its white title bar"
- set_by: chosen · locked: yes · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Don't play the movie as a seperate window. Play the movie in the medica page itself. Why the header bar is white? Blend it with the app color itself no need for extra header bar
- instead: The player fills the main window; the Mac title bar is transparent over the app
- review cannot see it: check each screen by hand

## D-0455 · removed.R-07 = "Settings as one long scroll of cards"
- set_by: chosen · locked: yes · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: The settings page is a one large scroll as of now instead of adding proper setting.
- instead: Categories on the left, one page at a time, rows in rounded groups
- review cannot see it: check each screen by hand

## D-0456 · removed.R-08 = "The small app mark beside the Mac traffic lights"
- set_by: chosen · locked: yes · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Not app icon like this. Show it as a proper icon with name under it like every app shows.
- instead: The full icon with its name under it in Home's top-left corner
- review cannot see it: check each screen by hand

## D-0457 · removed.R-09 = "Settings rows Encrypted v1 files and Rename [TD] channels"
- set_by: chosen · locked: yes · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Remove Encrypted V1 Files and Rename TD to TG from settings.
- instead: Import keeps Saved Messages and Import folders only
- review cannot see it: check each screen by hand

## D-0458 · removed.R-10 = "The blurred still behind Continue watching"
- set_by: chosen · locked: yes · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Redesign the Continue watching card like a continue watching widget, take references.
- instead: A sharp still edge to edge with fades, a round Resume button and progress on the bottom edge
- review cannot see it: check each screen by hand

## D-0459 · removed.R-11 = "The Teragram icon with its name in Home's top-left corner (D-049)"
- set_by: chosen · locked: yes · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Remove app icon from the top left
- instead: Nothing in that corner; About stays in Settings, the Dock and window keep the app icon
- review cannot see it: check each screen by hand

## D-0460 · overrides.size.wordmark = {"value": 24, "unit": "px"}
- set_by: asset · locked: no · date: 2026-12-15 · supersedes: none · source_ref: none
- reason: Height of the owner's Teragram wordmark (brand/Wordmark.svg) where the app shows its name: sign-in and About
- new dimension token in semantic.tokens.json

## D-0461 · overrides.color.surface.media = {"colorSpace": "srgb", "components": [1, 1, 1], "hex": "#ffffff", "alpha": 0.2}
- set_by: reference · locked: no · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Frosted light pill and round badge on a picture card (Continue watching, Photos), from the owner's media-card reference; it always sits on a darkened picture
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0462 · overrides.dark:color.surface.media = {"colorSpace": "srgb", "components": [1, 1, 1], "hex": "#ffffff", "alpha": 0.2}
- set_by: reference · locked: no · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Frosted light pill and round badge on a picture card (Continue watching, Photos), from the owner's media-card reference; it always sits on a darkened picture

## D-0463 · overrides.color.surface.media-hover = {"colorSpace": "srgb", "components": [1, 1, 1], "hex": "#ffffff", "alpha": 0.3}
- set_by: reference · locked: no · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Hover of the frosted pill on a picture card
- new color token in semantic.color.dark.tokens.json, semantic.color.light.tokens.json

## D-0464 · overrides.dark:color.surface.media-hover = {"colorSpace": "srgb", "components": [1, 1, 1], "hex": "#ffffff", "alpha": 0.3}
- set_by: reference · locked: no · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Hover of the frosted pill on a picture card

## D-0465 · removed.R-12 = "Home's Now playing card: the \"Continue watching\" label and the time left under the title"
- set_by: chosen · locked: yes · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: In the Now playing card remove the continue playing word, people eventually understands it. Remove the time code under that only keep the progressbar.
- instead: The title (and S1 E3 for an episode); progress along the bottom edge
- review cannot see it: check each screen by hand

## D-0466 · removed.R-13 = "Home's Photos card: the separate \"Photos\" label over the count, and when the shown photo was added"
- set_by: chosen · locked: yes · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: In the photos card instead of Photos then number of photos use a single title with "325 Photos". Remove the time under that
- instead: One title: "325 Photos"
- review cannot see it: check each screen by hand

## D-0467 · removed.R-14 = "Home's separate Transfers card"
- set_by: chosen · locked: yes · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Keep 4 card layouts as before. Merge the telegram and transfer card.
- instead: The Telegram card shows moving files and their meter while anything moves, then Saved
- review cannot see it: check each screen by hand

## D-0468 · removed.R-15 = "Home cards: the label row (icon + Storage / Telegram) and the second line (file and folder counts, 'Every change is in Telegram', the moving file's name)"
- set_by: chosen · locked: yes · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Instead of so many texts bigger texts sizes keep necessary stuffs, keep it low. Try to implement with colors of graphics or something rather than long paragraphs
- instead: one big title with one small word after it; a large coloured ring carries the rest
- review cannot see it: check each screen by hand

## D-0469 · removed.R-16 = "Home picture cards: the round icon badge top left and the frosted Resume / See all pills"
- set_by: chosen · locked: yes · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Instead of so many texts bigger texts sizes keep necessary stuffs, keep it low. Try to implement with colors of graphics or something rather than long paragraphs
- instead: a solid round play button on Now playing only; the whole card is the button
- review cannot see it: check each screen by hand

## D-0470 · removed.R-17 = "The big corner rings on the Home Storage and Telegram cards"
- set_by: chosen · locked: yes · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: I didn't like them. Keep that translucent effect
- instead: Glass tinted with the section's dock colour, its dock icon, and one slim bar
- review cannot see it: check each screen by hand

## D-0471 · removed.R-18 = "Tinted glass and the dock-icon tile on the Home Storage and Telegram cards"
- set_by: chosen · locked: yes · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: This is actually looking shit. With a plain color.
- instead: Clear glass with a graphic of the data: the storage mosaic and the grid of days
- review cannot see it: check each screen by hand

## D-0472 · removed.R-19 = "Home Storage mosaic and Telegram grid of days"
- set_by: chosen · locked: yes · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Owner: Design storage card like this (rings), Use the marked style widget for the Telegram card
- instead: Storage rings around a total disc; Telegram stock-style card with a line of daily saves (D-059)
- review cannot see it: check each screen by hand

## D-0473 · removed.R-17 = null
- set_by: chosen · locked: no · date: 2026-12-16 · supersedes: D-0470 · source_ref: none
- reason: Owner: Use the Storage and telegram card from the old one from the begining. I didn't like the changes
- brought back: The big corner rings on the Home Storage and Telegram cards

## D-0474 · removed.R-20 = "Home Storage rings around a total disc and the stock-style Telegram card with a line of daily saves (D-059)"
- set_by: chosen · locked: yes · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Owner: Use the Storage and telegram card from the old one from the begining. I didn't like the changes
- instead: The original D-055 cards: glass lit in the section colour with a big corner ring (D-060)
- review cannot see it: check each screen by hand

## D-0475 · overrides.size.text.widget.label = {"value": 12, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Storage card reference: label, legend names and sizes at 12
- quote: "Use this card for storage, with translucent glass background. use the exact font size from the reference"
- new dimension token in semantic.tokens.json

## D-0476 · overrides.size.text.widget.figure = {"value": 22, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Storage card reference: the total at 22
- quote: "Use this card for storage, with translucent glass background. use the exact font size from the reference"
- new dimension token in semantic.tokens.json

## D-0477 · overrides.size.text.widget.total = {"value": 16, "unit": "px"}
- set_by: chosen · locked: no · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Storage card reference: the count beside the total at 16
- quote: "Use this card for storage, with translucent glass background. use the exact font size from the reference"
- new dimension token in semantic.tokens.json

## D-0478 · overrides.size.text.widget.hero = {"value": 36, "unit": "px"}
- set_by: reference · locked: no · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: Home Storage card's total, measured from the owner's 2026-12-16 reference (72 px on a 482 px card, scaled to our 250 dp card)
- new dimension token in semantic.tokens.json

## D-0479 · overrides.size.text.widget.unit = {"value": 18, "unit": "px"}
- set_by: reference · locked: no · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: The unit after the Storage card's total (GB), from the same reference
- new dimension token in semantic.tokens.json

## D-0480 · removed.R-15 = null
- set_by: chosen · locked: no · date: 2026-12-16 · supersedes: D-0468 · source_ref: none
- reason: Use this design for the storage and telegram card. Keep the translucent behavior of the background. But the current translucent on the telegram card is cheap take references to make it better (reference shows a Telegram label over Saved and a 'Synced with Telegram' line)
- brought back: Home cards: the label row (icon + Storage / Telegram) and the second line (file and folder counts, 'Every change is in Telegram', the moving file's name)

## D-0481 · removed.R-18 = null
- set_by: chosen · locked: no · date: 2026-12-16 · supersedes: D-0471 · source_ref: none
- reason: Use this design for the storage and telegram card. Keep the translucent behavior of the background. But the current translucent on the telegram card is cheap take references to make it better (reference Telegram card is green-tinted glass)
- brought back: Tinted glass and the dock-icon tile on the Home Storage and Telegram cards

## D-0482 · removed.R-21 = "The dock-icon tile on Home's Storage and Telegram cards"
- set_by: chosen · locked: yes · date: 2026-12-16 · supersedes: none · source_ref: none
- reason: This is actually looking shit. With a plain color.
- instead: The reference's big corner ring with a check disc (D-066)
- review cannot see it: check each screen by hand
