package com.teragram.core.media

/** A file name read as a TV episode (MED-7). */
data class Episode(val show: String, val season: Int, val episode: Int)

/**
 * Recognises episode names locally (no online lookups):
 * `Show.Name.S02E04.1080p.mkv`, `Show Name - 2x04.mp4`, `Show Name Season 2 Episode 4.mkv`.
 */
object EpisodeParser {
    private val patterns = listOf(
        Regex("""^(.*?)[\s._\-\[(]*[Ss](\d{1,2})[\s._-]*[Ee](\d{1,3})(?!\d)"""),
        Regex("""^(.*?)[\s._\-\[(]+(\d{1,2})x(\d{1,3})(?!\d)"""),
        Regex("""^(.*?)[\s._\-]*[Ss]eason[\s._-]*(\d{1,2})[\s._-]*[Ee]pisode[\s._-]*(\d{1,3})""", RegexOption.IGNORE_CASE),
    )

    fun parse(fileName: String): Episode? {
        val base = fileName.substringBeforeLast('.')
        for (p in patterns) {
            val m = p.find(base) ?: continue
            val show = cleanShow(m.groupValues[1])
            val season = m.groupValues[2].toIntOrNull() ?: continue
            val episode = m.groupValues[3].toIntOrNull() ?: continue
            if (show.isEmpty() || episode == 0) continue
            return Episode(show, season, episode)
        }
        return null
    }

    /** "the.office.us" → "The Office Us"; "[Group] Show" → "Show". */
    fun cleanShow(raw: String): String {
        val noTags = raw.replace(Regex("""\[[^\]]*]"""), " ").replace(Regex("""\([^)]*\)"""), " ")
        val words = noTags.replace('.', ' ').replace('_', ' ').replace(Regex("""\s+-\s*$"""), "")
            .trim().trimEnd('-').trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return words.joinToString(" ") { w -> if (w.all { it.isUpperCase() || !it.isLetter() } && w.length <= 4) w else w.replaceFirstChar { it.uppercase() } }
    }

    /** Year in a film name, like "Arrival (2016)" or "Arrival.2016.1080p" (shown in the Media view). */
    fun year(fileName: String): Int? = Regex("""(?<!\d)(19[2-9]\d|20[0-4]\d)(?!\d)""").find(fileName)?.value?.toIntOrNull()

    /** A tidy title for a film file: "Arrival.2016.1080p.BluRay.mkv" → "Arrival". */
    fun filmTitle(fileName: String): String {
        val base = fileName.substringBeforeLast('.')
        val cut = Regex("""[\s._(\[]+(19[2-9]\d|20[0-4]\d|2160p|1080p|720p|480p|4k|bluray|web-?dl|webrip|hdtv|x264|x265|h264|h265|hevc)\b""", RegexOption.IGNORE_CASE)
            .find(base)?.range?.first ?: base.length
        // Leading dashes and dots ("- Anchakkallakokkan") are left over from uploaders' prefixes.
        return cleanShow(base.substring(0, cut)).trimStart('-', '–', '.', '_', ' ').ifEmpty { base }
    }
}
