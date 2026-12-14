package com.teragram.ui.demo

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.Deflater
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Made-up pictures for the demo and the screenshot renderer: soft landscape-like scenes in
 * varied shapes, drawn here (no stock photos, nothing to license), so layouts that depend on real
 * thumbnails can be seen and reviewed.
 */
object DemoImages {
    private class Palette(val skyTop: Int, val skyBottom: Int, val sun: Int, val far: Int, val near: Int)

    private val palettes = listOf(
        Palette(0x9FC5E8, 0xF6D7B0, 0xFFF1C9, 0x6D8FA3, 0x3E5A66),
        Palette(0xF2B5A0, 0xFBE3C6, 0xFFF4DE, 0xC07A6B, 0x7A4A45),
        Palette(0x2E3A59, 0x8A6B8F, 0xF4C27A, 0x4B3F5E, 0x241E33),
        Palette(0xBFD8C8, 0xF3EFD9, 0xFFFFFF, 0x7FA88E, 0x4C6E5B),
        Palette(0xE8D5F0, 0xFBEFEA, 0xFFFFFF, 0xA894B8, 0x6C5A7C),
        Palette(0x7FB3D5, 0xD6EAF8, 0xFFFFFF, 0x2E6F95, 0x1B3B57),
        Palette(0xF7C873, 0xF9E7B9, 0xFFFDF0, 0xB9874A, 0x6E4E2A),
    )

    /** Width and height (thumbnail-sized) for a demo file: a few photo and video shapes. */
    fun shape(id: String, video: Boolean): Pair<Int, Int> {
        val h = abs(id.hashCode())
        return if (video) listOf(320 to 180, 320 to 180, 320 to 240)[h % 3]
        else listOf(320 to 400, 320 to 427, 320 to 320, 320 to 240, 320 to 480, 320 to 213)[h % 6]
    }

    private val dir by lazy { File(System.getProperty("java.io.tmpdir"), "teragram-demo-images").apply { mkdirs() } }

    /** The picture for [seed] as a PNG file (made once, then reused). */
    fun file(seed: Int, w: Int, h: Int): File {
        val f = File(dir, "$seed-${w}x$h.png")
        if (!f.isFile) f.writeBytes(png(seed, w, h))
        return f
    }

    private fun mix(a: Int, b: Int, t: Double): Int {
        val k = t.coerceIn(0.0, 1.0)
        fun ch(s: Int) = (((a shr s) and 0xff) * (1 - k) + ((b shr s) and 0xff) * k).toInt()
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    fun png(seed: Int, w: Int, h: Int): ByteArray {
        val p = palettes[abs(seed) % palettes.size]
        val sunX = 0.25 + (abs(seed / 7) % 50) / 100.0
        val sunY = 0.22 + (abs(seed / 13) % 20) / 100.0
        val phase = (abs(seed) % 628) / 100.0
        val raw = ByteArray((w * 3 + 1) * h)
        var i = 0
        for (y in 0 until h) {
            raw[i++] = 0
            val fy = y.toDouble() / h
            for (x in 0 until w) {
                val fx = x.toDouble() / w
                var c = mix(p.skyTop, p.skyBottom, fy * 1.3)
                val d = sqrt((fx - sunX) * (fx - sunX) * (w.toDouble() / h) * (w.toDouble() / h) + (fy - sunY) * (fy - sunY))
                if (d < 0.09) c = p.sun else if (d < 0.22) c = mix(p.sun, c, (d - 0.09) / 0.13)
                val farLine = 0.58 + 0.06 * sin(fx * 5.0 + phase)
                val nearLine = 0.74 + 0.07 * sin(fx * 3.1 + phase * 1.7)
                if (fy > farLine) c = mix(p.far, p.near, (fy - farLine) * 1.5)
                if (fy > nearLine) c = mix(p.near, 0x101418, (fy - nearLine) * 1.2)
                raw[i++] = (c shr 16).toByte(); raw[i++] = (c shr 8).toByte(); raw[i++] = c.toByte()
            }
        }
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 13, 10, 26, 10))
        fun chunk(type: String, data: ByteArray) {
            val d = DataOutputStream(out)
            d.writeInt(data.size)
            val t = type.encodeToByteArray()
            d.write(t); d.write(data)
            d.writeInt(CRC32().apply { update(t); update(data) }.value.toInt())
        }
        val ihdr = ByteArrayOutputStream().also { b -> DataOutputStream(b).apply { writeInt(w); writeInt(h); write(8); write(2); write(0); write(0); write(0) } }.toByteArray()
        chunk("IHDR", ihdr)
        val deflater = Deflater(6).apply { setInput(raw); finish() }
        val z = ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        while (!deflater.finished()) z.write(buf, 0, deflater.deflate(buf))
        chunk("IDAT", z.toByteArray())
        chunk("IEND", ByteArray(0))
        return out.toByteArray()
    }
}
