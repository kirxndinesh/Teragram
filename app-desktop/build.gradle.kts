import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin { jvmToolchain(21) }

val hostOs: String = System.getProperty("os.name").lowercase()
val mpvRuntime = when {
    hostOs.contains("mac") -> libs.mediamp.runtime.macos.arm64
    hostOs.contains("win") -> libs.mediamp.runtime.windows.x64
    else -> libs.mediamp.runtime.linux.x64
}

dependencies {
    implementation(project(":ui"))
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.mediamp.api)
    implementation(libs.mediamp.mpv)
    runtimeOnly(mpvRuntime)
    implementation(libs.appdirs)
    implementation(libs.jna)
    implementation(libs.jna.platform)
    // PDF preview (PRV-4): renders pages to images; Apache-2.0.
    implementation(libs.pdfbox)
    testImplementation(kotlin("test"))
}

// Native smoke test (TDLib + libmpv load on this machine). -Pmedia=<file> to also test playback.
tasks.register<JavaExec>("smoke") {
    group = "verification"
    mainClass.set("com.teragram.desktop.SmokeKt")
    classpath = sourceSets["main"].runtimeClasspath
    providers.gradleProperty("media").orNull?.let { args(it) }
}

// The whole app on sample data, no Telegram account needed.
tasks.register<JavaExec>("demo") {
    group = "application"
    mainClass.set("com.teragram.desktop.DemoMain")
    classpath = sourceSets["main"].runtimeClasspath
}

// Renders every screen to PNGs (light/dark, desktop/phone) for design review.
tasks.register<JavaExec>("screens") {
    group = "verification"
    mainClass.set("com.teragram.desktop.RenderScreens")
    classpath = sourceSets["main"].runtimeClasspath
    args(layout.buildDirectory.dir("screens").get().asFile.absolutePath)
    jvmArgs("-Djava.awt.headless=true")
}

// Makes every app icon from the brand masters in ../brand/masters (brand/render-masters.sh draws
// them from the owner's SVGs). Run after changing the brand art, then `iconutil -c icns icons/teragram.iconset`.
tasks.register<JavaExec>("icons") {
    group = "build"
    mainClass.set("com.teragram.desktop.RenderIcons")
    classpath = sourceSets["main"].runtimeClasspath
    args(
        rootProject.file("brand/masters").absolutePath,
        file("icons").absolutePath,
        file("src/main/resources").absolutePath,
        rootProject.file("app-android/src/main/res").absolutePath,
        rootProject.file("webapp/public").absolutePath,
        rootProject.file("ui/src/commonMain/composeResources/drawable").absolutePath,
    )
    jvmArgs("-Djava.awt.headless=true")
}

compose.desktop {
    application {
        mainClass = "com.teragram.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi)
            packageName = "Teragram"
            // macOS and Windows installers need a major version of 1 or more; the app shows APP_VERSION.
            packageVersion = providers.gradleProperty("teragram.version").get().substringBefore('-')
            description = "Your files, backed up to Telegram"
            vendor = "Kiran Dinesh"
            macOS {
                bundleID = "com.teragram.drive"
                iconFile.set(project.file("icons/teragram.icns"))
            }
            linux { iconFile.set(project.file("icons/teragram.png")) }
            windows {
                menuGroup = "Teragram"
                iconFile.set(project.file("icons/teragram.ico"))
                // Stable forever: Windows uses it to upgrade installs in place.
                upgradeUuid = "6f6b1e64-2f0e-4a4e-9a3b-7c1d2e5f8a90"
            }
        }
    }
}

// D-069: read-only list of the Teragram channels in the signed-in account. Quit the app first.
tasks.register<JavaExec>("driveDoctor") {
    group = "verification"
    mainClass.set("com.teragram.desktop.tools.DriveDoctorKt")
    providers.gradleProperty("part").orNull?.let { args(it) }
    providers.gradleProperty("links").orNull?.let { args("links", it) }
    classpath = sourceSets["main"].runtimeClasspath
}
