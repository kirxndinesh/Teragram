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
    testImplementation(kotlin("test"))
}

// Native smoke test (TDLib + libmpv load on this machine). -Pmedia=<file> to also test playback.
tasks.register<JavaExec>("smoke") {
    group = "verification"
    mainClass.set("com.teragram.desktop.SmokeKt")
    classpath = sourceSets["main"].runtimeClasspath
    providers.gradleProperty("media").orNull?.let { args(it) }
}

compose.desktop {
    application {
        mainClass = "com.teragram.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi)
            packageName = "Teragram"
            packageVersion = "0.1.0"
            description = "Your files, backed up to Telegram"
            vendor = "Kiran Dinesh"
            macOS { bundleID = "com.teragram.drive" }
            windows {
                menuGroup = "Teragram"
                // Stable forever: Windows uses it to upgrade installs in place.
                upgradeUuid = "6f6b1e64-2f0e-4a4e-9a3b-7c1d2e5f8a90"
            }
        }
    }
}
