package com.teragram.core.drive

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * How ops and file captions are written into Telegram messages (ARCHITECTURE.md §4.2–4.3).
 * Everything read back is treated as untrusted input: unknown versions, oversized text and
 * malformed JSON are rejected, never thrown.
 */
object Wire {
    const val OP_PREFIX = "#tgo1 "
    const val CAPTION_PREFIX = "#tgr1 "
    /** Telegram's limit for a text message. */
    const val MAX_MESSAGE = 4096
    /** Telegram's limit for a caption (non-Premium). */
    const val MAX_CAPTION = 1024

    private val json = Json {
        classDiscriminator = "op"
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    /** An op's JSON without the prefix (what a Vault seals). */
    fun opJson(op: Op): String = json.encodeToString(Op.serializer(), op)

    /** The op in a Vault's opened JSON, or null. */
    fun opFromJson(text: String): Op? = try {
        json.decodeFromString(Op.serializer(), text)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    /**
     * How big a batch may be before sealing, in UTF-8 bytes of its JSON: base64 grows it by 4/3, and
     * the sealed op's own JSON and the AEAD overhead must still fit in [MAX_MESSAGE] characters.
     */
    const val SEALED_BUDGET = 2_800

    fun encodeOp(op: Op): String {
        val text = OP_PREFIX + json.encodeToString(Op.serializer(), op)
        require(text.length <= MAX_MESSAGE) { "Op too large for one message (${text.length} chars)" }
        return text
    }

    /** The op in an Index-channel message, or null if the message isn't a valid op. */
    fun decodeOp(text: String): Op? {
        if (!text.startsWith(OP_PREFIX) || text.length > MAX_MESSAGE) return null
        return try {
            json.decodeFromString(Op.serializer(), text.substring(OP_PREFIX.length))
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    /**
     * Packs [ops] into as few messages as fit (each ≤ [MAX_MESSAGE] characters). A single op too
     * large for a message on its own is returned alone and will be refused by [encodeOp].
     */
    fun pack(ops: List<Op>, limit: Int = MAX_MESSAGE - 64, measure: (String) -> Int = { it.length }): List<Op> {
        val out = ArrayList<Op>()
        var current = ArrayList<Op>()
        fun flush() {
            if (current.size == 1) out += current[0] else if (current.isNotEmpty()) out += Op.Batch(current[0].id, current)
            current = ArrayList()
        }
        for (op in ops) {
            current += op
            val size = measure(OP_PREFIX + json.encodeToString(Op.serializer(), Op.Batch(current[0].id, current)))
            if (size > limit && current.size > 1) {
                current.removeAt(current.lastIndex)
                flush()
                current += op
            }
        }
        flush()
        return out
    }

    fun encodeSnapshot(state: DriveState): String = json.encodeToString(DriveState.serializer(), state)

    fun decodeSnapshot(text: String): DriveState? = try {
        json.decodeFromString(DriveState.serializer(), text)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}

/**
 * The tag in every stored file's caption. It lets a scan of the Storage channel rebuild each file's
 * identity, parts and name if the manifest is ever lost: `#tgr1 f=<id> p=<n>/<total> h=<hash16> n=<name>`.
 */
data class CaptionTag(val fileId: String, val part: Int, val parts: Int, val hashPrefix: String, val name: String?) {
    fun encode(): String {
        val head = "${Wire.CAPTION_PREFIX}f=$fileId p=$part/$parts" + if (hashPrefix.isNotEmpty()) " h=$hashPrefix" else ""
        if (name.isNullOrEmpty()) return head
        val room = Wire.MAX_CAPTION - head.length - 3
        return if (room > 0) "$head n=${name.take(room)}" else head
    }

    companion object {
        private val ID = Regex("^[a-z0-9]{8,40}$")
        private val HASH = Regex("^[0-9a-f]{0,64}$")

        fun parse(caption: String): CaptionTag? {
            if (!caption.startsWith(Wire.CAPTION_PREFIX) || caption.length > Wire.MAX_CAPTION * 4) return null
            val body = caption.substring(Wire.CAPTION_PREFIX.length)
            val nameAt = body.indexOf(" n=")
            val fields = (if (nameAt >= 0) body.substring(0, nameAt) else body).split(' ')
                .mapNotNull { f -> f.indexOf('=').takeIf { it > 0 }?.let { f.substring(0, it) to f.substring(it + 1) } }
                .toMap()
            val id = fields["f"]?.takeIf(ID::matches) ?: return null
            val (part, total) = fields["p"]?.split('/')?.mapNotNull(String::toIntOrNull)?.takeIf { it.size == 2 } ?: return null
            if (part < 1 || total < 1 || part > total || total > 10_000) return null
            val hash = fields["h"].orEmpty().takeIf(HASH::matches) ?: return null
            val name = if (nameAt >= 0) body.substring(nameAt + 3).takeIf { it.isNotEmpty() } else null
            return CaptionTag(id, part, total, hash, name)
        }
    }
}
