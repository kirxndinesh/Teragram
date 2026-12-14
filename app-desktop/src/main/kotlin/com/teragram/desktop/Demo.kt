package com.teragram.desktop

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
        val appearance = when (app.settings.value.appearance) { "light" -> Appearance.Light; "dark" -> Appearance.Dark; else -> Appearance.System }
        TeragramTheme(appearance) { Shell(app, drive, transfers, DemoPlatform(true)) }
    }
}

object DemoMain {
    @JvmStatic fun main(args: Array<String>) = demoMain()
}

/**
 * `./gradlew :app-desktop:screens` — renders every screen with sample data to PNGs, in light and
 * dark, at desktop and phone sizes, for design review (RULES.md §5: unslop, break-ui, review).
 */
object RenderScreens {
    private data class Size(val name: String, val widthDp: Int, val heightDp: Int, val desktop: Boolean)

    @JvmStatic
    fun main(args: Array<String>) {
        val out = File(args.firstOrNull() ?: "build/screens").apply { mkdirs() }
        val sizes = listOf(Size("desktop", 1280, 800, true), Size("narrow", 960, 600, true), Size("tablet", 768, 1024, false), Size("phone", 412, 915, false))
        val themes = listOf(Appearance.Light to "light", Appearance.Dark to "dark")
        for (size in sizes) for ((appearance, theme) in themes) {
            for (section in listOf(Section.Home, Section.Drive, Section.Media, Section.Photos, Section.Transfers, Section.Trash, Section.Settings)) {
                render(File(out, "${size.name}-$theme-${section.name.lowercase()}.png"), size, appearance) {
                    Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(size.desktop), initialSection = section)
                }
            }
            render(File(out, "${size.name}-$theme-drive-docs.png"), size, appearance) {
                Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(size.desktop), initialSection = Section.Drive, initialFolder = "docs")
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
            render(File(out, "tall-$theme-settings.png"), Size("tall", 1280, 3300, true), appearance) {
                Shell(DemoApp(updateAvailable = true), DemoDrive(), DemoTransfers(), DemoPlatform(true), initialSection = Section.Settings)
            }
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
        render(File(out, "narrow-light-home-worst.png"), sizes.first { it.name == "narrow" }, Appearance.Light) {
            Shell(DemoApp(), DemoDrive(DemoData.worstState()), DemoTransfers(emptyList()), DemoPlatform(true), initialSection = Section.Home)
        }
        render(File(out, "phone-light-text200-home-worst.png"), sizes.first { it.name == "phone" }, Appearance.Light, fontScale = 2f) {
            Shell(DemoApp(), DemoDrive(DemoData.worstState()), DemoTransfers(emptyList()), DemoPlatform(false), initialSection = Section.Home)
        }
        // Largest text (WCAG 1.4.4): the system font size at 200% on a phone and a narrow desktop window.
        for (size in sizes.filter { it.name != "desktop" }) for (section in listOf(Section.Home, Section.Drive, Section.Settings)) {
            render(File(out, "${size.name}-light-text200-${section.name.lowercase()}.png"), size, Appearance.Light, fontScale = 2f) {
                Shell(DemoApp(), DemoDrive(), DemoTransfers(), DemoPlatform(size.desktop), initialSection = section)
            }
        }
        render(File(out, "narrow-light-text200-detail.png"), sizes.first { it.name == "desktop" }, Appearance.Light, fontScale = 2f) {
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
