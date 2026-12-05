package zijian.app.data

import org.json.JSONObject
import zijian.app.domain.ColorUtil
import zijian.app.model.BackgroundKind
import zijian.app.model.CardStyle
import zijian.app.model.Decoration
import zijian.app.model.FontKind

object AiThemeParser {

    /** 将 AI 返回的 JSON 主题解析为应用到当前样式上的新样式；失败返回 null。 */
    fun parse(raw: String, current: CardStyle): CardStyle? = runCatching {
        val cleaned = raw.trim()
            .removePrefix("```json").removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        require(start >= 0 && end > start) { "未找到 JSON" }
        val json = JSONObject(cleaned.substring(start, end + 1))

        fun color(key: String, fallback: Long): Long =
            json.optString(key).takeIf { it.isNotBlank() }
                ?.let { ColorUtil.parseHex(it) }
                ?: fallback

        val bg1 = color("bg1", current.colorBg1)
        val bg2 = color("bg2", current.colorBg2)
        var text = color("text", current.colorText)
        var sub = color("sub", current.colorSub)
        val accent = color("accent", current.colorAccent)

        // 对比度兜底：AI 给出的文字色若与背景过近则强制反转
        if (kotlin.math.abs(ColorUtil.luminance(text) - ColorUtil.luminance(bg1)) < 0.3f) {
            text = if (ColorUtil.isDark(bg1)) 0xFFF2EDE2 else 0xFF26221C
            sub = ColorUtil.mix(text, bg1, 0.45f)
        }

        val background = BackgroundKind.entries.firstOrNull {
            it.name.equals(json.optString("background"), ignoreCase = true)
        } ?: current.background
        val font = FontKind.entries.firstOrNull {
            it.name.equals(json.optString("font"), ignoreCase = true)
        } ?: current.font
        val decorations = json.optJSONArray("decorations")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                Decoration.entries.firstOrNull { it.name.equals(arr.optString(i), ignoreCase = true) }
            }.toSet()
        } ?: current.decorations

        current.copy(
            presetId = null,
            background = background,
            colorBg1 = bg1,
            colorBg2 = bg2,
            colorText = text,
            colorSub = sub,
            colorAccent = accent,
            font = font,
            vertical = json.optBoolean("vertical", current.vertical),
            decorations = decorations
        )
    }.getOrNull()
}