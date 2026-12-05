package zijian.app.domain

import zijian.app.model.CharStyle

enum class RichAttr { BOLD, ITALIC, UNDERLINE, STRIKE, EMPHASIS }

object RichText {

    fun at(styles: Map<Int, CharStyle>, i: Int): CharStyle = styles[i] ?: CharStyle()

    private fun CharStyle.flag(attr: RichAttr): Boolean = when (attr) {
        RichAttr.BOLD -> bold
        RichAttr.ITALIC -> italic
        RichAttr.UNDERLINE -> underline
        RichAttr.STRIKE -> strike
        RichAttr.EMPHASIS -> emphasis
    }

    private fun CharStyle.withFlag(attr: RichAttr, on: Boolean): CharStyle = when (attr) {
        RichAttr.BOLD -> copy(bold = on)
        RichAttr.ITALIC -> copy(italic = on)
        RichAttr.UNDERLINE -> copy(underline = on)
        RichAttr.STRIKE -> copy(strike = on)
        RichAttr.EMPHASIS -> copy(emphasis = on)
    }

    fun hasAttr(styles: Map<Int, CharStyle>, start: Int, end: Int, attr: RichAttr): Boolean =
        end > start && (start until end).all { at(styles, it).flag(attr) }

    /** 选区内全部已有则取消，否则统一加上。 */
    fun toggleAttr(styles: Map<Int, CharStyle>, start: Int, end: Int, attr: RichAttr): Map<Int, CharStyle> {
        if (end <= start) return styles
        val on = !hasAttr(styles, start, end, attr)
        val m = styles.toMutableMap()
        for (i in start until end) {
            val next = at(m, i).withFlag(attr, on)
            if (next == CharStyle()) m.remove(i) else m[i] = next
        }
        return m
    }

    fun setColor(styles: Map<Int, CharStyle>, start: Int, end: Int, color: Long?): Map<Int, CharStyle> =
        transform(styles, start, end) { it.copy(color = color) }

    fun setHighlight(styles: Map<Int, CharStyle>, start: Int, end: Int, color: Long?): Map<Int, CharStyle> =
        transform(styles, start, end) { it.copy(highlight = color) }

    fun setScale(styles: Map<Int, CharStyle>, start: Int, end: Int, scale: Float): Map<Int, CharStyle> =
        transform(styles, start, end) { it.copy(scale = scale) }

    fun uniformScale(styles: Map<Int, CharStyle>, start: Int, end: Int): Float? {
        if (end <= start) return null
        val first = at(styles, start).scale
        return if ((start until end).all { at(styles, it).scale == first }) first else null
    }

    fun nextScale(styles: Map<Int, CharStyle>, start: Int, end: Int): Float =
        when (uniformScale(styles, start, end)) {
            1f -> 1.25f
            1.25f -> 1.5f
            else -> 1f
        }

    fun uniformColor(styles: Map<Int, CharStyle>, start: Int, end: Int): Long? {
        if (end <= start) return null
        val first = at(styles, start).color
        return if (first != null && (start until end).all { at(styles, it).color == first }) first else null
    }

    fun uniformHighlight(styles: Map<Int, CharStyle>, start: Int, end: Int): Long? {
        if (end <= start) return null
        val first = at(styles, start).highlight
        return if (first != null && (start until end).all { at(styles, it).highlight == first }) first else null
    }

    fun clearRange(styles: Map<Int, CharStyle>, start: Int, end: Int): Map<Int, CharStyle> =
        styles.filterKeys { it < start || it >= end }

    private fun transform(
        styles: Map<Int, CharStyle>,
        start: Int,
        end: Int,
        op: (CharStyle) -> CharStyle
    ): Map<Int, CharStyle> {
        if (end <= start) return styles
        val m = styles.toMutableMap()
        for (i in start until end) {
            val next = op(at(m, i))
            if (next == CharStyle()) m.remove(i) else m[i] = next
        }
        return m
    }

    /** 文本编辑后按最长公共前后缀重映射字符索引：插入/删除/替换区间外的样式跟随移位，被替换区间丢弃。 */
    fun remapOnEdit(old: String, new: String, styles: Map<Int, CharStyle>): Map<Int, CharStyle> {
        if (old == new || styles.isEmpty()) return styles
        val oldLen = old.length
        val newLen = new.length
        val minLen = minOf(oldLen, newLen)
        var p = 0
        while (p < minLen && old[p] == new[p]) p++
        var s = 0
        while (s < minLen - p && old[oldLen - 1 - s] == new[newLen - 1 - s]) s++
        val delta = newLen - oldLen
        val result = HashMap<Int, CharStyle>()
        for ((i, style) in styles) {
            when {
                i >= oldLen -> Unit
                i < p -> result[i] = style
                i >= oldLen - s -> result[i + delta] = style
            }
        }
        return result
    }
}