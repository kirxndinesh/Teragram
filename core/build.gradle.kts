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
// Where release builds look for updates: "owner/repo" on GitHub. Empty = the update check is off.
val tgUpdateRepo: String = (localProps.getProperty("TG_UPDATE_REPO") ?: System.getenv("TG_UPDATE_REPO") ?: "").trim()
// The app's own TMDB key for Media posters (D-053). Empty = each user adds their own key in Settings.
val tmdbApiKey: String = (localProps.getProperty("TMDB_API_KEY") ?: System.getenv("TMDB_API_KEY") ?: "").trim()

val generatedCredentials = layout.buildDirectory.dir("generated/credentials/kotlin")
val teragramVersion: String = providers.gradleProperty("teragram.version").get()
val generateCredentials by tasks.registering {
    inputs.property("id", tgApiId)
    inputs.property("hash", tgApiHash)
    inputs.property("updateRepo", tgUpdateRepo)
    inputs.property("tmdb", tmdbApiKey)
    inputs.property("version", teragramVersion)
    outputs.dir(generatedCredentials)
    doLast {
        require(tgApiId.all(Char::isDigit)) { "TG_API_ID must be a number" }
        require(tgApiHash.all { it.isLetterOrDigit() }) { "TG_API_HASH must be alphanumeric" }
        require(tgUpdateRepo.isEmpty() || Regex("^[A-Za-z0-9_.-]{1,39}/[A-Za-z0-9_.-]{1,100}$").matches(tgUpdateRepo)) { "TG_UPDATE_REPO must be owner/repo" }
        // A v3 key is hex; a v4 read token is a JWT (letters, digits, dots, dashes, underscores).
        require(tmdbApiKey.all { it.isLetterOrDigit() || it in "._-" }) { "TMDB_API_KEY must be a TMDB API key or read access token" }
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
            |    const val UPDATE_REPO: String = "$tgUpdateRepo"
            |    const val TMDB_KEY: String = "$tmdbApiKey"
            |}
            |
            |/** The app's version, from gradle.properties (one source for every platform). */
            |object TeragramVersion {
            |    const val NAME: String = "$teragramVersion"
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
                // Vault (VAULT_FORMAT.md): Argon2id only; AES-GCM and HMAC come from the platform.
                implementation(libs.bouncycastle)
            }
        }
    }
}
