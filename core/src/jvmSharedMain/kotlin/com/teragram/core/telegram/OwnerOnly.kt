package com.teragram.core.telegram

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

/**
 * Makes [this] directory (and the file or folder itself) readable only by the current user where
 * the file system supports POSIX permissions (macOS, Linux). On Windows, app data under %APPDATA%
 * is already private to the user; on Android, the app's files dir is private to the app.
 */
fun File.restrictToOwner(): File {
    mkdirs()
    runCatching {
        val perms = if (isDirectory) "rwx------" else "rw-------"
        Files.setPosixFilePermissions(toPath(), PosixFilePermissions.fromString(perms))
    }
    return this
}

/** Writes [bytes] to a new file that only the current user can read (owner-only from creation). */
fun File.writeOwnerOnly(bytes: ByteArray) {
    parentFile?.mkdirs()
    val path = toPath()
    Files.deleteIfExists(path)
    val created = runCatching {
        Files.createFile(path, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
    }.isSuccess
    if (!created) Files.createFile(path)
    Files.write(path, bytes)
}
