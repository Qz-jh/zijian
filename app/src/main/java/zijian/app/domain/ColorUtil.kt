package zijian.app.domain

import kotlin.math.roundToInt
import kotlin.random.Random

object ColorUtil {

    fun parseHex(hex: String): Long? {
        val h = hex.trim().removePrefix("#")
        val v = h.toLongOrNull(16) ?: return null
        return when (h.length) {
            6 -> 0xFF000000L or v
            8 -> v
            else -> null
        }
    }

    fun toHex(argb: Long): String = "#%06X".format(argb and 0xFFFFFFL)

    fun alpha(argb: Long, a: Float): Long =
        (argb and 0xFFFFFFL) or ((a.coerceIn(0f, 1f) * 255).roundToInt().toLong() shl 24)

    fun luminance(argb: Long): Float {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    fun isDark(argb: Long): Boolean = luminance(argb) < 0.45f

    fun mix(a: Long, b: Long, t: Float): Long {
        val k = t.coerceIn(0f, 1f)
        fun ch(shift: Int): Long {
            val x = (a shr shift) and 0xFF
            val y = (b shr shift) and 0xFF
            return (x + (y - x) * k).roundToInt().toLong()
        }
        return 0xFF000000L or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** HSV 色相旋转，保持饱和度与明度，返回不透明 ARGB。 */
    fun rotateHue(argb: Long, degrees: Float): Long {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        var h = when {
            delta == 0f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * ((b - r) / delta + 2f)
            else -> 60f * ((r - g) / delta + 4f)
        }
        if (h < 0) h += 360f
        val s = if (max == 0f) 0f else delta / max
        h = (h + degrees) % 360f
        if (h < 0) h += 360f
        val c = max * s
        val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
        val m = max - c
        val (r1, g1, b1) = when ((h / 60f).toInt()) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun pack(v: Float) = ((v + m) * 255).roundToInt().toLong().coerceIn(0, 255)
        return 0xFF000000L or (pack(r1) shl 16) or (pack(g1) shl 8) or pack(b1)
    }

    fun randomVivid(random: Random): Long {
        val h = random.nextInt(360)
        val s = 0.62f + random.nextFloat() * 0.3f
        val v = 0.72f + random.nextFloat() * 0.24f
        return hsvToArgb(h.toFloat(), s, v)
    }

    /** HSV → 不透明 ARGB。h∈[0,360)，s/v∈[0,1]。 */
    fun hsvToArgb(h: Float, s: Float, v: Float): Long {
        val hh = ((h % 360f) + 360f) % 360f
        val ss = s.coerceIn(0f, 1f)
        val vv = v.coerceIn(0f, 1f)
        val c = vv * ss
        val x = c * (1f - kotlin.math.abs((hh / 60f) % 2f - 1f))
        val m = vv - c
        val (r, g, b) = when ((hh / 60f).toInt()) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun pack(f: Float) = ((f + m) * 255).roundToInt().toLong().coerceIn(0, 255)
        return 0xFF000000L or (pack(r) shl 16) or (pack(g) shl 8) or pack(b)
    }

    /** ARGB → [h, s, v]。 */
    fun rgbToHsv(argb: Long): FloatArray {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        var h = when {
            delta == 0f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * ((b - r) / delta + 2f)
            else -> 60f * ((r - g) / delta + 4f)
        }
        if (h < 0) h += 360f
        val s = if (max == 0f) 0f else delta / max
        return floatArrayOf(h, s, max)
    }

    /** 手动取色输入：#RRGGBB / #RRGGBBAA / rgb(r,g,b) / r,g,b。 */
    fun parseColorInput(raw: String): Long? {
        val t = raw.trim()
        if (t.startsWith("#")) return parseHex(t)
        val rgbMatch = Regex(
            "^rgb\\s*\\(\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*\\)$",
            RegexOption.IGNORE_CASE
        ).matchEntire(t)
        val nums = rgbMatch?.groupValues?.drop(1)
            ?: t.split(",").map { it.trim() }.takeIf { it.size == 3 }
        ?: return null
        val vals = nums.map { it.toIntOrNull() ?: return null }
        if (vals.any { it !in 0..255 }) return null
        return 0xFF000000L or (vals[0].toLong() shl 16) or (vals[1].toLong() shl 8) or vals[2].toLong()
    }

    fun toRgbString(argb: Long): String =
        "rgb(${(argb shr 16) and 0xFF}, ${(argb shr 8) and 0xFF}, ${argb and 0xFF})"
}