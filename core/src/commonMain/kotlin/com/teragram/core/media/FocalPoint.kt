package com.teragram.core.media

/**
 * Where a photo's subject is, so a crop can keep it in view instead of cutting to the middle
 * (owner, D-049: "show the main areas of the photos… face or the subject in the middle").
 *
 * No model and no network: skin-coloured detail counts most (faces), then detail in general
 * (edges), with a gentle pull toward the middle so a busy corner doesn't win over a person.
 * Returns (x, y), each 0..1 of the picture's width and height.
 */
object FocalPoint {
    /** Below this share of skin-coloured detail, there's no person to aim at. */
    private const val SKIN_SHARE = 0.015

    fun of(argb: IntArray, width: Int, height: Int): Pair<Float, Float> {
        if (width < 3 || height < 3 || argb.size < width * height) return 0.5f to 0.5f
        val luma = FloatArray(width * height)
        val skin = BooleanArray(width * height)
        for (i in 0 until width * height) {
            val p = argb[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            luma[i] = 0.299f * r + 0.587f * g + 0.114f * b
            // ITU-R BT.601 chroma; the usual skin box covers every skin tone, light to dark.
            val cb = 128 - 0.168736f * r - 0.331264f * g + 0.5f * b
            val cr = 128 + 0.5f * r - 0.418688f * g - 0.081312f * b
            skin[i] = cb in 77f..127f && cr in 133f..173f && luma[i] > 40f
        }
        var sum = 0.0; var sx = 0.0; var sy = 0.0
        var skinSum = 0.0; var kx = 0.0; var ky = 0.0
        val skinRows = ArrayList<Int>()
        for (y in 1 until height - 1) for (x in 1 until width - 1) {
            val i = y * width + x
            val edge = kotlin.math.abs(luma[i + 1] - luma[i - 1]) + kotlin.math.abs(luma[i + width] - luma[i - width])
            // Pull toward the middle: 1 at the centre, 0.5 at the corners.
            val dx = (x.toFloat() / width - 0.5f) * 2
            val dy = (y.toFloat() / height - 0.5f) * 2
            val prior = 1f - 0.25f * (dx * dx + dy * dy)
            val w = (edge + 1f) * prior
            sum += w; sx += w * x; sy += w * y
            if (skin[i]) {
                val k = (edge + 8f) * prior
                skinSum += k; kx += k * x; ky += k * y
                skinRows += y
            }
        }
        val skinShare = skinRows.size.toDouble() / ((width - 2) * (height - 2))
        if (skinShare >= SKIN_SHARE && skinSum > 0) {
            // Faces sit at the top of the skin they belong to (necks, arms and hands are lower).
            skinRows.sort()
            val upper = skinRows[skinRows.size / 4]
            val fy = (ky / skinSum + upper) / 2
            return (kx / skinSum / width).toFloat().coerceIn(0f, 1f) to (fy / height).toFloat().coerceIn(0f, 1f)
        }
        if (sum <= 0) return 0.5f to 0.5f
        return (sx / sum / width).toFloat().coerceIn(0f, 1f) to (sy / sum / height).toFloat().coerceIn(0f, 1f)
    }
}
