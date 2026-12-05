package zijian.app.model

/** 逐字样式持久化：index:flags|color|highlight|scale;… */
object ContentCodec {

    fun encode(styles: Map<Int, CharStyle>): String =
        styles.entries.sortedBy { it.key }.joinToString(";") { (i, s) ->
            val flags = buildString {
                if (s.bold) append('B')
                if (s.italic) append('I')
                if (s.underline) append('U')
                if (s.strike) append('S')
                if (s.emphasis) append('E')
            }
            "$i:$flags|${s.color ?: "-"}|${s.highlight ?: "-"}|${s.scale}"
        }

    fun decode(raw: String): Map<Int, CharStyle> {
        if (raw.isBlank()) return emptyMap()
        val result = HashMap<Int, CharStyle>()
        raw.split(";").forEach { entry ->
            runCatching {
                val idx = entry.substringBefore(':').toInt()
                val parts = entry.substringAfter(':').split("|")
                if (idx >= 0 && parts.size == 4) {
                    val flags = parts[0]
                    val style = CharStyle(
                        bold = 'B' in flags,
                        italic = 'I' in flags,
                        underline = 'U' in flags,
                        strike = 'S' in flags,
                        emphasis = 'E' in flags,
                        color = parts[1].toLongOrNull(),
                        highlight = parts[2].toLongOrNull(),
                        scale = parts[3].toFloatOrNull()?.coerceIn(0.5f, 3f) ?: 1f
                    )
                    if (style != CharStyle()) result[idx] = style
                }
            }
        }
        return result
    }
}