package com.teragram.core.drive

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Where a file's bytes live: one Telegram message per part (ARCHITECTURE.md §4). */
@Serializable
data class PartRef(
    /** Telegram chat holding the message (a Storage channel, or a Source chat for linked files). */
    val chat: Long,
    val msg: Long,
    /** 1-based part number. */
    val n: Int,
    val size: Long,
)

/**
 * One change to the Drive. Every device writes these to the Index channel; replaying them in
 * message-ID order gives the same Drive everywhere (D-005). `id` is the node the op is about.
 *
 * Wire names are short because each op is one Telegram message (≤ 4096 characters).
 */
@Serializable
sealed interface Op {
    val id: String

    /**
     * A folder. With [chat] it is backed by a Telegram channel (D-040): the channel's files show in it,
     * and when [post] is set, uploads into it (and its subfolders) are sent to that channel instead of
     * the Storage channel. [lib] puts its videos in the Media library.
     */
    @Serializable @SerialName("mkdir")
    data class CreateFolder(
        override val id: String,
        val parent: String,
        val name: String,
        val chat: Long = 0,
        val post: Boolean = false,
        val lib: Boolean = false,
    ) : Op

    /** Shows a folder's videos in the Media library, or stops showing them (D-040). */
    @Serializable @SerialName("lib")
    data class Library(override val id: String, val on: Boolean) : Op

    /** How far a photo is turned clockwise for display, 0, 90, 180 or 270 (D-044); the file never changes. */
    @Serializable @SerialName("rot")
    data class Rotate(override val id: String, val degrees: Int) : Op

    @Serializable @SerialName("put")
    data class CreateFile(
        override val id: String,
        val parent: String,
        val name: String,
        val size: Long,
        val mime: String,
        /** Lowercase hex SHA-256 of the whole file; empty if unknown (linked files). */
        val sha256: String = "",
        val parts: List<PartRef>,
        /** True when imported by reference (the original message stays where it was). */
        val linked: Boolean = false,
        /** Milliseconds since the epoch when the file was added. */
        val at: Long = 0,
        /**
         * Vault files only: the file's own key, base64 (VAULT_FORMAT.md §4). Only ever sent inside a
         * [Sealed] op, so Telegram never sees it; [size] and [sha256] describe the plaintext.
         */
        val k: String = "",
    ) : Op

    @Serializable @SerialName("ren")
    data class Rename(override val id: String, val name: String) : Op

    @Serializable @SerialName("mv")
    data class Move(override val id: String, val parent: String) : Op

    @Serializable @SerialName("star")
    data class Star(override val id: String, val on: Boolean) : Op

    @Serializable @SerialName("tags")
    data class SetTags(override val id: String, val tags: List<String>) : Op

    @Serializable @SerialName("trash")
    data class Trash(override val id: String, val at: Long = 0) : Op

    @Serializable @SerialName("restore")
    data class Restore(override val id: String) : Op

    /** Where playback stopped (MED-5), so Continue watching follows you across devices. */
    @Serializable @SerialName("pos")
    data class Position(override val id: String, val ms: Long, val dur: Long, val at: Long) : Op

    /**
     * Several changes in one Index message (imports and folder uploads), so a thousand files don't
     * become a thousand messages. Nested batches are ignored.
     */
    @Serializable @SerialName("batch")
    data class Batch(override val id: String, val ops: List<Op>) : Op

    /**
     * Turns an empty folder into a Vault (VLT-1), or replaces its key slots (a new passphrase).
     * Holds only the Argon2id settings and the two wrapped copies of the master key (VAULT_FORMAT.md §3).
     */
    @Serializable @SerialName("vault")
    data class VaultCreate(
        override val id: String,
        val kdf: VaultKdf,
        val pass: String,
        val recovery: String,
        /** Commitment to the master key; only the first one for a Vault counts (VAULT_FORMAT.md §3). */
        val check: String = "",
    ) : Op

    /** An op about something inside Vault [id], encrypted with that Vault's key (VAULT_FORMAT.md §5). */
    @Serializable @SerialName("sealed")
    data class Sealed(override val id: String, val c: String) : Op

    /** Final. The Telegram messages are deleted separately, by the device that purged. */
    @Serializable @SerialName("purge")
    data class Purge(override val id: String) : Op
}

/** An op as stored in the Index channel: the message ID gives the order. */
data class LoggedOp(val messageId: Long, val op: Op)

/** Argon2id settings of a Vault's passphrase slot (VAULT_FORMAT.md §2). */
@Serializable
data class VaultKdf(val memoryKib: Int, val passes: Int, val parallelism: Int, val salt: String)
