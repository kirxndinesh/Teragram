package com.teragram.core.offline

import com.teragram.core.store.JsonStore
import com.teragram.core.telegram.restrictToOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * This device's offline copies (OFF-2). Kept in the account's own folder, not in Telegram's
 * cache, so cache trimming (OFF-1) never touches them. Files are stored under their node id, so
 * no file names from the user's Drive appear on disk; sign-out deletes the whole account folder.
 */
class OfflineStore(accountDir: File) {
    private val root = File(accountDir, "offline").restrictToOwner()
    private val filesDir = File(root, "files").also { it.mkdirs() }
    private val pinStore = JsonStore(File(root, "pins.json"), SetSerializer(String.serializer())) { emptySet() }

    private val _pins = MutableStateFlow(pinStore.read())
    /** Node ids the user pinned on this device (files or folders). */
    val pins: StateFlow<Set<String>> = _pins.asStateFlow()

    private val _present = MutableStateFlow(scan())
    /** File node ids with a copy on this device. */
    val present: StateFlow<Set<String>> = _present.asStateFlow()

    @Synchronized
    fun setPinned(nodeId: String, pinned: Boolean) {
        val next = if (pinned) _pins.value + nodeId else _pins.value - nodeId
        if (next == _pins.value) return
        _pins.value = next
        pinStore.write(next)
    }

    /** The offline copy of [nodeId], if it's here and has the expected size. */
    fun fileFor(nodeId: String, expectedSize: Long): File? =
        if (!isSafe(nodeId)) null else File(filesDir, nodeId).takeIf { it.isFile && it.length() == expectedSize }

    /** Takes a verified download as the offline copy of [nodeId] (moved, not copied). */
    @Synchronized
    fun adopt(nodeId: String, verified: File): File {
        require(isSafe(nodeId)) { "Bad node id" }
        val target = File(filesDir, nodeId)
        try {
            Files.move(verified.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (e: java.nio.file.AtomicMoveNotSupportedException) {
            Files.move(verified.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        _present.value = _present.value + nodeId
        return target
    }

    @Synchronized
    fun drop(nodeId: String) {
        if (isSafe(nodeId)) File(filesDir, nodeId).delete()
        _present.value = _present.value - nodeId
    }

    fun totalBytes(): Long = filesDir.listFiles()?.sumOf { it.length() } ?: 0

    /** Removes every offline copy and pin on this device. */
    @Synchronized
    fun clear() {
        filesDir.listFiles()?.forEach { it.delete() }
        _present.value = emptySet()
        _pins.value = emptySet()
        pinStore.write(emptySet())
    }

    private fun scan(): Set<String> = filesDir.listFiles()?.filter { it.isFile && isSafe(it.name) }?.map { it.name }?.toSet().orEmpty()

    companion object {
        /**
         * Node ids come from the user's own manifest but are still treated as untrusted: only
         * ASCII letters, digits, '-' and '_' reach the file system, so an id can't leave the folder.
         */
        fun isSafe(nodeId: String): Boolean =
            nodeId.isNotEmpty() && nodeId.length <= 64 && nodeId.all { (it in 'a'..'z') || (it in 'A'..'Z') || (it in '0'..'9') || it == '-' || it == '_' }
    }
}
