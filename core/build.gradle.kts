import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
}

// Telegram API credentials come from local.properties (or CI env vars) and are generated into a
// Kotlin object under build/, so they are never committed (RULES.md §3).
val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val tgApiId: String = (localProps.getProperty("TG_API_ID") ?: System.getenv("TG_API_ID") ?: "0").trim()
val tgApiHash: String = (localProps.getProperty("TG_API_HASH") ?: System.getenv("TG_API_HASH") ?: "").trim()

val generatedCredentials = layout.buildDirectory.dir("generated/credentials/kotlin")
val generateCredentials by tasks.registering {
    inputs.property("id", tgApiId)
    inputs.property("hash", tgApiHash)
    outputs.dir(generatedCredentials)
    doLast {
        require(tgApiId.all(Char::isDigit)) { "TG_API_ID must be a number" }
        require(tgApiHash.all { it.isLetterOrDigit() }) { "TG_API_HASH must be alphanumeric" }
        val dir = generatedCredentials.get().asFile.resolve("com/teragram/core/telegram")
        dir.mkdirs()
        dir.resolve("BuildCredentials.kt").writeText(
            """
            |package com.teragram.core.telegram
            |
            |/** Generated from local.properties. Never commit real values. */
            |internal object BuildCredentials {
            |    const val API_ID: Int = $tgApiId
            |    const val API_HASH: String = "$tgApiHash"
            |}
            |""".trimMargin()
        )
    }
}

kotlin {
    jvmToolchain(21)

    // commonMain is pure Kotlin (no JDK, no TDLib). jvmShared is shared by Android and desktop and
    // holds what talks to TDLib or needs the JDK (ARCHITECTURE.md §2).
    applyDefaultHierarchyTemplate {
        common {
            group("jvmShared") {
                withJvm()
                withCompilations { it.target.platformType == org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType.androidJvm }
            }
        }
    }

    android {
        namespace = "com.teragram.core"
        compileSdk = 37
        minSdk = 26
    }
    jvm()

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        val jvmSharedMain by getting {
            // Using the task as the source dir wires the dependency for every compilation.
            kotlin.srcDir(generateCredentials)
            dependencies {
                api(libs.tdl.coroutines)
                implementation(libs.zxing.core)
            }
        }
    }
}
