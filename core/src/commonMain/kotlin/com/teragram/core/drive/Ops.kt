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

    @Serializable @SerialName("mkdir")
    data class CreateFolder(override val id: String, val parent: String, val name: String) : Op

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

    /** Final. The Telegram messages are deleted separately, by the device that purged. */
    @Serializable @SerialName("purge")
    data class Purge(override val id: String) : Op
}

/** An op as stored in the Index channel: the message ID gives the order. */
data class LoggedOp(val messageId: Long, val op: Op)
