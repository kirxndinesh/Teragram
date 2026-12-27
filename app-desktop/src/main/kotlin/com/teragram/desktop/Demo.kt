package com.teragram.desktop

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.teragram.core.drive.DriveState
import com.teragram.core.drive.Node
import com.teragram.ui.app.AppPlatform
import com.teragram.ui.app.Section
import com.teragram.ui.app.SetupScreen
import com.teragram.ui.app.Shell
import com.teragram.ui.demo.DemoApp
import com.teragram.ui.demo.DemoData
import com.teragram.ui.demo.DemoDrive
import com.teragram.ui.demo.DemoTransfers
import com.teragram.ui.theme.Appearance
import com.teragram.ui.theme.TeragramTheme
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

/** Platform hooks that do nothing, for the demo and the renderer. */
private class DemoPlatform(override val isDesktop: Boolean) : AppPlatform {
    override fun pickFiles(onPicked: (files: List<File>, deleteAfterUpload: Boolean) -> Unit) {}
    override val pickFolder: ((onPicked: (File) -> Unit) -> Unit)? = if (isDesktop) { _ -> } else null
    override fun play(node: Node) {}
    override fun openDownloaded(location: String) {}
    override fun showDownloads() {}
    override fun openLink(url: String) {}
    override val appVersion = APP_VERSION
}

/** `./gradlew :app-desktop:demo` — the whole app on sample data, no Telegram account needed. */
fun demoMain() = application {
    val app = remember { DemoApp() }
    val drive = remember { DemoDrive() }
    val transfers = remember { DemoTransfers() }
    Window(onCloseRequest = ::exitApplication, title = "Teragram (demo data)", state = rememberWindowState(size = DpSize(1180.dp, 760.dp))) {
        // Dark only, as Space (D-037).
        TeragramTheme(Appearance.Dark) { Shell(app, drive, transfers, DemoPlatform(true)) }
    }
}

object DemoMain {
    @JvmStatic fun main(args: Array<String>) {
        if (System.getProperty("os.name").lowercase().contains("mac")) MacFonts.skipNamelessFonts()
        demoMain()
    }
}

/**
 * `./gradlew :app-desktop:screens` — renders every screen with sample data to PNGs, in the dark
 * Space look (D-037), at desktop and phone sizes, for design review (RULES.md §5: unslop, break-ui, review).
 */
object RenderScreens {
    private data class Size(val name: String, val widthDp: Int, val heightDp: Int, val desktop: Boolean)

    @JvmStatic
    fun main(args: Array<String>) {
        val out = File(args.firstOrNull() ?: "build/screens").apply { mkdirs() }
        val sizes = listOf(Size("desktop", 1280, 800, true), Size("narrow", 960, 600, true), Size("tablet", 768, 1024, false), Size("phone", 412, 915, false))
        val themes = listOf(Appearance.Dark to "dark")
        for (size in sizes) for ((appearance, theme) in themes) {
            for (section in listOf(Section.Home, Section.Drive, Section.Media, Section.Photos, Section.Transfers, Section.Trash, Section.Settings)) {
                render(File(out, "${size.name}-$theme-${section.name.lowercase()}.png"), size, appearance) {
                    Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(size.desktop), initialSection = section)
                }
            }
            render(File(out, "${size.name}-$theme-drive-docs.png"), size, appearance) {
                Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(size.desktop), initialSection = Section.Drive, initialFolder = "docs")
            }
            render(File(out, "${size.name}-$theme-search.png"), size, appearance) {
                Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(size.desktop), initialSection = Section.Home, initialSearch = "a")
            }
            render(File(out, "${size.name}-$theme-drive-empty.png"), size, appearance) {
                Shell(DemoApp(), DemoDrive(DriveState()), DemoTransfers(emptyList()), DemoPlatform(size.desktop), initialSection = Section.Drive)
            }
            render(File(out, "${size.name}-$theme-setup.png"), size, appearance) { SetupScreen(DemoDrive()) }
            // Drive's detail panel with a file open: a 9 GB film in 5 parts, half watched (break-ui).
            render(File(out, "${size.name}-$theme-drive-detail.png"), size, appearance) {
                Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(size.desktop), initialSection = Section.Drive, initialFolder = "films", initialFocus = "f1")
            }
            // break-ui: 1,234 changes waiting, 128 transfers, a Bengali photo name in the detail panel.
            render(File(out, "${size.name}-$theme-stress.png"), size, appearance) {
                Shell(DemoApp(), DemoDrive(pendingOps = 1234), DemoTransfers(DemoData.manyTransfers()), DemoPlatform(size.desktop), initialSection = Section.Drive, initialFolder = "photos", initialFocus = "p5")
            }
            render(File(out, "${size.name}-$theme-vault-locked.png"), size, appearance) {
                Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(size.desktop), initialSection = Section.Drive, initialFolder = "vault")
            }
            render(File(out, "${size.name}-$theme-vault-open.png"), size, appearance) {
                Shell(DemoApp(), DemoDrive(vaultOpen = true), DemoTransfers(), DemoPlatform(size.desktop), initialSection = Section.Drive, initialFolder = "vault", initialFocus = "v2")
            }
            // The photo viewer on the middle of three photos, so both arrows show (owner, 2026-12-16).
            render(File(out, "${size.name}-$theme-photo-viewer.png"), size, appearance) {
                Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(size.desktop), initialSection = Section.Drive, initialFolder = "trip", initialPreview = listOf("p1", "p2", "p3"))
            }
            render(File(out, "${size.name}-$theme-drive-detail-long.png"), size, appearance) {
                Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(size.desktop), initialSection = Section.Drive, initialFolder = "docs", initialFocus = "d3")
            }
        }
        // The whole Settings page in one tall image, to review the lower sections.
        for ((appearance, theme) in themes) {
            render(File(out, "tall-$theme-home.png"), Size("tall", 1280, 2200, true), appearance) {
                Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(true), initialSection = Section.Home)
            }
            render(File(out, "phone-tall-$theme-home.png"), Size("phonetall", 412, 1700, false), appearance) {
                Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(false), initialSection = Section.Home)
            }
            // D-047: Settings shows one category at a time; render the busier ones.
            for (page in listOf("Playback", "Storage", "Import", "Updates", "About")) {
                com.teragram.ui.screens.SettingsLink.open = page
                render(File(out, "desktop-$theme-settings-${page.lowercase()}.png"), Size("desktop", 1280, 800, true), appearance) {
                    Shell(DemoApp(updateAvailable = true), DemoDrive(), DemoTransfers(), DemoPlatform(true), initialSection = Section.Settings)
                }
            }
        }
        // The Mac menu bar icon (D-051) at its real size, 22 pt at 2x, black as macOS receives it.
        render(File(out, "menubar-icon.png"), Size("menubar", 22, 22, true), Appearance.Dark) {
            androidx.compose.foundation.Image(MenuBarMark(), null, androidx.compose.ui.Modifier.fillMaxSize())
        }
        // break-ui for Home: worst-case names and sizes, an empty Drive, and a Drive with one of everything.
        val homeData = listOf("worst" to { DemoData.worstState() }, "empty" to { DriveState() }, "one" to { DemoData.oneState() })
        for ((data, state) in homeData) for ((appearance, theme) in themes) {
            render(File(out, "tall-$theme-home-$data.png"), Size("tall", 1280, 2200, true), appearance) {
                Shell(DemoApp(), DemoDrive(state()), DemoTransfers(emptyList()), DemoPlatform(true), initialSection = Section.Home)
            }
            render(File(out, "phone-tall-$theme-home-$data.png"), Size("phonetall", 412, 1700, false), appearance) {
                Shell(DemoApp(), DemoDrive(state()), DemoTransfers(emptyList()), DemoPlatform(false), initialSection = Section.Home)
            }
        }
        render(File(out, "desktop-dark-media-worst.png"), sizes.first { it.name == "desktop" }, Appearance.Dark) {
            Shell(DemoApp(), DemoDrive(DemoData.worstState(), videoFrames = false), DemoTransfers(emptyList()), DemoPlatform(true), initialSection = Section.Media)
        }
        // D-040: the Movies channel still empty, and the channel picker.
        render(File(out, "desktop-dark-media-library-empty.png"), sizes.first { it.name == "desktop" }, Appearance.Dark) {
            Shell(DemoApp(), DemoDrive(DemoData.oneState().apply(com.teragram.core.drive.LoggedOp(900, com.teragram.core.drive.Op.CreateFolder("mv", "root", "Movies", chat = -1001, post = true, lib = true)))), DemoTransfers(emptyList()), DemoPlatform(true), initialSection = Section.Media)
        }
        render(File(out, "desktop-dark-import-folders.png"), sizes.first { it.name == "desktop" }, Appearance.Dark) {
            Shell(DemoApp(), DemoDrive(), DemoTransfers(emptyList()), DemoPlatform(true), initialSection = Section.Media, initialLinkChannel = true, linkMultiple = true)
        }
        render(File(out, "desktop-dark-delete-folder.png"), sizes.first { it.name == "desktop" }, Appearance.Dark) {
            Shell(DemoApp(), DemoDrive(), DemoTransfers(emptyList()), DemoPlatform(true), initialSection = Section.Drive, initialDelete = "films" to false)
        }
        for (size in listOf("desktop", "phone")) render(File(out, "$size-dark-media-link.png"), sizes.first { it.name == size }, Appearance.Dark) {
            Shell(DemoApp(), DemoDrive(), DemoTransfers(emptyList()), DemoPlatform(size == "desktop"), initialSection = Section.Media, initialLinkChannel = true)
        }
        render(File(out, "narrow-dark-home-worst.png"), sizes.first { it.name == "narrow" }, Appearance.Dark) {
            Shell(DemoApp(), DemoDrive(DemoData.worstState()), DemoTransfers(emptyList()), DemoPlatform(true), initialSection = Section.Home)
        }
        render(File(out, "phone-dark-text200-home-worst.png"), sizes.first { it.name == "phone" }, Appearance.Dark, fontScale = 2f) {
            Shell(DemoApp(), DemoDrive(DemoData.worstState()), DemoTransfers(emptyList()), DemoPlatform(false), initialSection = Section.Home)
        }
        // Largest text (WCAG 1.4.4): the system font size at 200% on a phone and a narrow desktop window.
        for (size in sizes.filter { it.name != "desktop" }) for (section in listOf(Section.Home, Section.Drive, Section.Settings)) {
            render(File(out, "${size.name}-dark-text200-${section.name.lowercase()}.png"), size, Appearance.Dark, fontScale = 2f) {
                Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(size.desktop), initialSection = section)
            }
        }
        render(File(out, "narrow-dark-text200-detail.png"), sizes.first { it.name == "desktop" }, Appearance.Dark, fontScale = 2f) {
            Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(true), initialSection = Section.Drive, initialFolder = "films", initialFocus = "f1")
        }
        println("Rendered ${out.listFiles()?.size ?: 0} screens to ${out.absolutePath}")
        kotlin.system.exitProcess(0)
    }

    private fun render(file: File, size: Size, appearance: Appearance, fontScale: Float = 1f, content: @Composable () -> Unit) {
        val density = 2f
        ImageComposeScene((size.widthDp * density).toInt(), (size.heightDp * density).toInt(), Density(density, fontScale)) {
            TeragramTheme(appearance) { content() }
        }.use { scene ->
            var t = 0L
            repeat(6) { scene.render(t); t += 100_000_000L; Thread.sleep(40) }
            val image = scene.render(t)
            file.writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }
}
