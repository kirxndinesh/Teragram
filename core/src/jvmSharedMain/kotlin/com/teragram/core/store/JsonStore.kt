package com.teragram.core.store

import com.teragram.core.telegram.writeOwnerOnly
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * One value saved as a JSON file, written atomically (temp file + rename) and owner-only, so a
 * crash mid-write never leaves a half-written file (D-019: JSON files before a database).
 */
class JsonStore<T>(
    private val file: File,
    private val serializer: KSerializer<T>,
    private val default: () -> T,
) {
    @Synchronized
    fun read(): T {
        if (!file.exists()) return default()
        return runCatching { json.decodeFromString(serializer, file.readText()) }.getOrElse {
            // Keep the unreadable file for diagnosis, start fresh.
            runCatching { file.renameTo(File(file.parentFile, file.name + ".corrupt")) }
            default()
        }
    }

    @Synchronized
    fun write(value: T) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeOwnerOnly(json.encodeToString(serializer, value).toByteArray())
        runCatching {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }.getOrElse {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    companion object {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            classDiscriminator = "op"
        }
    }
}
