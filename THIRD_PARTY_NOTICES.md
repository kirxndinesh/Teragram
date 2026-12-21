# Third-party notices

Teragram uses the open-source software below. RULES.md §1 requires every dependency to be listed here in the same change that adds it. The full licence texts must ship with release builds (Phase 6).

| Component | Version | Licence | Used for | Source |
| --- | --- | --- | --- | --- |
| TDLib (Telegram Database Library) | 1.8.70 | Boost Software License 1.0 | Telegram client: auth, files, messages | github.com/tdlib/td |
| tdl-coroutines | 18.0.0 | Apache-2.0 | Kotlin bindings and prebuilt TDLib natives | github.com/g000sha256/tdl-coroutines |
| Kotlin standard library, kotlinx.coroutines, kotlinx.serialization | 2.4.21 / 1.11.0 / 1.11.0 | Apache-2.0 | Language runtime, concurrency, JSON | github.com/JetBrains/kotlin, github.com/Kotlin |
| Compose Multiplatform (runtime, foundation, ui, material3, components-resources) | 1.12.2 / 1.12.0-alpha03 | Apache-2.0 | UI on desktop and Android | github.com/JetBrains/compose-multiplatform |
| AndroidX (activity, core, lifecycle) | see `gradle/libs.versions.toml` | Apache-2.0 | Android app shell | android.googlesource.com |
| AndroidX Media3 (ExoPlayer, UI) | 1.11.1 | Apache-2.0 | Android video player | github.com/androidx/media |
| mediamp (api, mpv) | 0.5.2 | Apache-2.0 | Desktop player wrapper around libmpv | github.com/open-ani/mediamp |
| mediamp mpv runtime: libmpv, FFmpeg, libass and their libraries (macOS arm64, Windows x64) | 0.5.2 (mpv 0.41.0) | LGPL-2.1-or-later (dynamically linked) | Desktop video decoding and rendering | github.com/open-ani/mediamp, mpv.io, ffmpeg.org |
| ZXing core | 3.5.4 | Apache-2.0 | QR code for Telegram sign-in | github.com/zxing/zxing |
| JNA, JNA Platform | 5.19.1 | Apache-2.0 or LGPL-2.1 (dual) | macOS Keychain and Windows DPAPI access | github.com/java-native-access/jna |
| Lucide icons for Compose (`icons-lucide-cmp`) | 2.2.1 | MIT (icons: ISC) | One icon family for the whole UI | github.com/composablehorizons/compose-icons, lucide.dev |
| Skiko (Skia for Kotlin), with Skia | via Compose Multiplatform | Apache-2.0 (Skiko), BSD-3-Clause (Skia) | Desktop rendering, image decoding | github.com/JetBrains/skiko, skia.org |
| JetBrains Runtime API (`jbr-api`) | via Compose Desktop | Apache-2.0 | Desktop window integration | github.com/JetBrains/JetBrainsRuntimeApi |
| Guava | via AndroidX Media3 | Apache-2.0 | Media3's own use (Android) | github.com/google/guava |
| JSpecify annotations | via dependencies | Apache-2.0 | Nullness annotations (no runtime behaviour) | jspecify.dev |
| AndroidX (window, startup, profileinstaller, emoji2, navigationevent and their libraries) | via Compose and Activity | Apache-2.0 | Android runtime support | android.googlesource.com |
| AppDirs | 1.4.0 | Apache-2.0 | Per-OS app data folder on desktop | github.com/harawata/appdirs |
| Bouncy Castle (`bcprov-jdk18on`) | 1.87 | Bouncy Castle Licence (MIT) | Argon2id passphrase hashing for the Vault | bouncycastle.org |
| Apache PDFBox (with fontbox, pdfbox-io, commons-logging) | 3.0.8 | Apache-2.0 | PDF preview on desktop (Android uses the system's PdfRenderer) | pdfbox.apache.org |

**Fonts (bundled in the app)**

| Component | Version | Licence | Used for | Source |
| --- | --- | --- | --- | --- |
| Host Grotesk (variable file in `webapp/public/fonts/`) | Google Fonts v5, 2026-12-15 | SIL OFL 1.1, full text in `licenses/HostGrotesk-OFL.txt` | The web test client's typeface. The apps use the system font since D-038 | github.com/Element-Type/HostGrotesk, via github.com/google/fonts |

**Artwork**

| Component | Version | Licence | Used for | Source |
| --- | --- | --- | --- | --- |
| Space wallpapers (Ember, Dusk, Tide, Moss, Dune, Graphite: `ui/src/commonMain/composeResources/drawable/wallpaper_*.jpg`) | 2026-12-15 | MIT (the owner's own Space project) | Home wallpaper, rendered to JPEG from Space's CSS | the owner's Space project |

**Web test client (`webapp/`)**

| Component | Version | Licence | Used for | Source |
| --- | --- | --- | --- | --- |
| mtcute (`@mtcute/web` and its packages) | 0.32.8 | MIT | Telegram client in the browser | github.com/mtcute/mtcute |
| uqr | 0.1.3 | MIT | QR code for sign-in | github.com/unjs/uqr |
| Vite, @vitejs/plugin-basic-ssl, TypeScript (build only) | 8.3.8 / 2.3.0 / 7.0.2 | MIT / MIT / Apache-2.0 | Dev server and bundling | vite.dev, typescriptlang.org |

**Linux note:** mediamp's Linux runtime is built with mpv's `gpl` feature (GPL-2.0-or-later). If Teragram ships on Linux, that build needs a licence review first.

**Not used:** Teragram contains no code from TMPlayer (GPL-3.0) or Teragram v1 / Telegram-Drive (D-002).

## Checked
2026-12-01: compared with the resolved runtime classpaths of `:app-desktop` and `:app-android` (`gradlew dependencies`). Every group shipped is covered above. Release builds must bundle each licence's full text (PLAN Phase 6).

## TMDB (data service, D-043)
Posters and backdrops come from The Movie Database when the user adds their own API key.
This product uses the TMDB API but is not endorsed or certified by TMDB. Terms: https://www.themoviedb.org/api-terms-of-use
