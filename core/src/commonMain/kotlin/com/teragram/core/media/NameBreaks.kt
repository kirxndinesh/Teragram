package com.teragram.core.media

/**
 * File names on two-line tiles break where a person would (owner, 2026-12-16): a name like
 * "FontPack-3-0-2.zip" has no break opportunity the line breaker accepts (a hyphen before a digit
 * isn't one), so it was cut mid-extension (".z" / "ip"). Invisible zero-width spaces mark the
 * places a name may break; the text drawn is otherwise unchanged.
 */
object NameBreaks {
    const val ZERO_WIDTH_SPACE = '​'

    /** Space-free stretches this long or shorter wrap at the spaces around them, so they get no marks. */
    const val LONG_RUN = 16

    /**
     * [name] with break points after - and _, before each dot (so ".zip" stays whole), and inside
     * camelCase, but only in stretches without spaces longer than [LONG_RUN]: "Brand guide 2026.ai"
     * still breaks at its spaces, never leaving ".ai" alone on a line.
     */
    fun wrappable(name: String): String {
        if (name.length <= LONG_RUN) return name
        return Regex("\\S+").replace(name) { m -> if (m.value.length > LONG_RUN) marked(m.value) else m.value }
    }

    private fun marked(name: String): String {
        val out = StringBuilder(name.length + 8)
        for (i in name.indices) {
            val c = name[i]
            val prev = if (i > 0) name[i - 1] else null
            val breakBefore = prev != null && prev != ZERO_WIDTH_SPACE && !prev.isWhitespace() &&
                ((c == '.' && prev != '.' && prev != '-' && prev != '_') || (c.isUpperCase() && prev.isLowerCase()))
            if (breakBefore) out.append(ZERO_WIDTH_SPACE)
            out.append(c)
            val next = if (i < name.lastIndex) name[i + 1] else null
            if ((c == '-' || c == '_') && next != null && !next.isWhitespace() && next != c) out.append(ZERO_WIDTH_SPACE)
        }
        return out.toString()
    }
}
