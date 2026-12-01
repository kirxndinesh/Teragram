# Third-party notices

Teragram uses the open-source software below. RULES.md §1 requires every dependency to be listed here in the same change that adds it. The full licence texts must ship with release builds (Phase 6).

| Component | Version | Licence | Used for | Source |
| --- | --- | --- | --- | --- |
| TDLib (Telegram Database Library) | 1.8.70 | Boost Software License 1.0 | Telegram client: auth, files, messages | github.com/tdlib/td |
| tdl-coroutines | 18.0.0 | Apache-2.0 | Kotlin bindings and prebuilt TDLib natives | github.com/g000sha256/tdl-coroutines |
| Kotlin standard library, kotlinx.coroutines, kotlinx.serialization | 2.4.21 / 1.11.0 / 1.11.0 | Apache-2.0 | Language runtime, concurrency, JSON | github.com/JetBrains/kotlin, github.com/Kotlin |
| Compose Multiplatform (runtime, foundation, ui, material3) | 1.12.2 / 1.12.0-alpha03 | Apache-2.0 | UI on desktop and Android | github.com/JetBrains/compose-multiplatform |
| AndroidX (activity, core, lifecycle) | see `gradle/libs.versions.toml` | Apache-2.0 | Android app shell | android.googlesource.com |
| AndroidX Media3 (ExoPlayer, UI) | 1.11.1 | Apache-2.0 | Android video player | github.com/androidx/media |
| mediamp (api, mpv) | 0.5.2 | Apache-2.0 | Desktop player wrapper around libmpv | github.com/open-ani/mediamp |
| mediamp mpv runtime: libmpv, FFmpeg, libass and their libraries (macOS arm64, Windows x64) | 0.5.2 (mpv 0.41.0) | LGPL-2.1-or-later (dynamically linked) | Desktop video decoding and rendering | github.com/open-ani/mediamp, mpv.io, ffmpeg.org |
| ZXing core | 3.5.4 | Apache-2.0 | QR code for Telegram sign-in | github.com/zxing/zxing |
| JNA, JNA Platform | 5.19.1 | Apache-2.0 or LGPL-2.1 (dual) | macOS Keychain and Windows DPAPI access | github.com/java-native-access/jna |
| AppDirs | 1.4.0 | Apache-2.0 | Per-OS app data folder on desktop | github.com/harawata/appdirs |

**Web test client (`webapp/`)**

| Component | Version | Licence | Used for | Source |
| --- | --- | --- | --- | --- |
| mtcute (`@mtcute/web` and its packages) | 0.32.8 | MIT | Telegram client in the browser | github.com/mtcute/mtcute |
| uqr | 0.1.3 | MIT | QR code for sign-in | github.com/unjs/uqr |
| Vite, @vitejs/plugin-basic-ssl, TypeScript (build only) | 8.3.8 / 2.3.0 / 7.0.2 | MIT / MIT / Apache-2.0 | Dev server and bundling | vite.dev, typescriptlang.org |

**Linux note:** mediamp's Linux runtime is built with mpv's `gpl` feature (GPL-2.0-or-later). If Teragram ships on Linux, that build needs a licence review first.

**Not used:** Teragram contains no code from TMPlayer (GPL-3.0) or Teragram v1 / Telegram-Drive (D-002).
