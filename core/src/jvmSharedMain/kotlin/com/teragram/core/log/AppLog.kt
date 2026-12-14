package com.teragram.core.log

import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * The app's own log (APP-3), kept on this device only: a small rolling file the user can export
 * from Settings. Call sites log events with ids and counts, never file names, phone numbers,
 * codes, passphrases or keys (RULES.md §3); [scrub] is a second line of defence for free text
 * such as exception messages.
 */
object AppLog {
    private const val MAX_BYTES = 1_000_000L
    private val time = DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC)
    @Volatile private var file: File? = null

    fun init(dir: File) {
        dir.mkdirs()
        file = File(dir, "teragram.log")
    }

    fun info(tag: String, message: String) = write("I", tag, message)
    fun warn(tag: String, message: String) = write("W", tag, message)

    /** Logs a failure by its type and a scrubbed message; the stack trace keeps only class and method names. */
    fun error(tag: String, message: String, e: Throwable? = null) {
        val detail = e?.let { t ->
            " | ${t.javaClass.simpleName}: ${scrub(t.message.orEmpty())}" +
                t.stackTrace.take(8).joinToString("") { "\n    at ${it.className}.${it.methodName}:${it.lineNumber}" }
        }.orEmpty()
        write("E", tag, message + detail)
    }

    @Synchronized
    private fun write(level: String, tag: String, message: String) {
        val f = file ?: return
        runCatching {
            if (f.length() > MAX_BYTES) {
                val old = File(f.parentFile, "teragram.1.log")
                old.delete()
                f.renameTo(old)
            }
            f.appendText("${time.format(Instant.now())} $level $tag: ${scrub(message)}\n")
        }
    }

    /** Both log files, oldest first, for export. */
    fun export(): String = listOfNotNull(file?.parentFile?.let { File(it, "teragram.1.log") }, file)
        .filter { it.isFile }.joinToString("") { runCatching { it.readText() }.getOrDefault("") }

    private val longDigits = Regex("""\+?\d[\d\s-]{6,}\d""")
    private val tokens = Regex("""[A-Za-z0-9+/_=-]{32,}""")
    private val quoted = Regex("""[“"«'][^“”"«»']{1,300}[”"»']""")
    private val paths = Regex("""(?:[A-Za-z]:\\|/)(?:[^\s/\\]+[/\\])+[^\s/\\]*""")

    /** Removes what could identify a person or their files from free text. */
    fun scrub(text: String): String = text
        .replace(quoted, "\"…\"")
        .replace(paths, "<path>")
        .replace(tokens, "<redacted>")
        .replace(longDigits, "<number>")
        .take(2_000)
}
