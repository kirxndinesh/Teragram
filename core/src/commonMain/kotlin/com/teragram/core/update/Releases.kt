package com.teragram.core.update

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** A semantic version, "1.2.3" or "v1.2.3-beta.1" (pre-releases sort before their release). */
data class SemVer(val major: Int, val minor: Int, val patch: Int, val pre: String = "") : Comparable<SemVer> {
    override fun compareTo(other: SemVer): Int = compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch }).takeIf { it != 0 }
        ?: when {
            pre == other.pre -> 0
            pre.isEmpty() -> 1
            other.pre.isEmpty() -> -1
            else -> comparePre(pre, other.pre)
        }

    override fun toString() = "$major.$minor.$patch" + if (pre.isNotEmpty()) "-$pre" else ""

    companion object {
        private val pattern = Regex("""^v?(\d{1,6})\.(\d{1,6})\.(\d{1,6})(?:-([0-9A-Za-z.-]{1,40}))?(?:\+[0-9A-Za-z.-]{1,40})?$""")

        fun parse(text: String): SemVer? = pattern.matchEntire(text.trim())?.destructured?.let { (a, b, c, p) ->
            SemVer(a.toInt(), b.toInt(), c.toInt(), p)
        }

        private fun comparePre(a: String, b: String): Int {
            val x = a.split('.')
            val y = b.split('.')
            for (i in 0 until minOf(x.size, y.size)) {
                val nx = x[i].toIntOrNull()
                val ny = y[i].toIntOrNull()
                val c = when {
                    nx != null && ny != null -> nx.compareTo(ny)
                    nx != null -> -1
                    ny != null -> 1
                    else -> x[i].compareTo(y[i])
                }
                if (c != 0) return c
            }
            return x.size.compareTo(y.size)
        }
    }
}

/** A published release, as much as the update notice needs. */
@Serializable
data class ReleaseInfo(val version: String, val pageUrl: String, val notes: String)

object Releases {
    private val json = Json { ignoreUnknownKeys = true }
    private val repoPattern = Regex("^[A-Za-z0-9_.-]{1,39}/[A-Za-z0-9_.-]{1,100}$")

    /**
     * The newer release in GitHub's "latest release" JSON, or null if it isn't newer, is a draft or
     * pre-release, or doesn't look right. The page link must be a release page of [repo] on
     * github.com: the app opens nothing else (untrusted input).
     */
    fun newerRelease(body: String, repo: String, current: String): ReleaseInfo? {
        val obj = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
        fun str(k: String) = (obj[k]?.jsonPrimitive)?.contentOrNull
        fun bool(k: String) = (obj[k]?.jsonPrimitive)?.booleanOrNull ?: false
        if (bool("draft") || bool("prerelease")) return null
        val tag = str("tag_name") ?: return null
        val latest = SemVer.parse(tag) ?: return null
        val mine = SemVer.parse(current) ?: return null
        if (latest <= mine) return null
        // The link is built here from the repo and a tag that parsed as a version, never taken from
        // the response: a path like ".../releases/../../attacker/..." can't sneak through.
        if (!repoPattern.matches(repo)) return null
        val page = "https://github.com/$repo/releases/tag/$tag"
        val notes = str("body").orEmpty().take(2_000)
        return ReleaseInfo(latest.toString(), page, notes)
    }
}
