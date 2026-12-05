package zijian.app.data

import zijian.app.model.AlignKind
import zijian.app.model.BackgroundKind
import zijian.app.model.CardRatio
import zijian.app.model.CardStyle
import zijian.app.model.Decoration
import zijian.app.model.FontKind
import zijian.app.model.ThemePreset

object ThemePresets {

    val all: List<ThemePreset> = listOf(
        ThemePreset(
            "xuanzhi", "宣纸墨韵", "竖排文楷 · 朱砂印章",
            CardStyle(
                ratio = CardRatio.POSTCARD, background = BackgroundKind.PAPER,
                colorBg1 = 0xFFF5EFE2, colorBg2 = 0xFFE2D5BC,
                colorText = 0xFF2B2620, colorSub = 0xFF8A7F6C, colorAccent = 0xFFC8402F,
                font = FontKind.KAI, fontSize = 22f, lineHeight = 1.9f, letterSpacing = 2f,
                vertical = true, padding = 0.14f, corner = 0.01f,
                decorations = setOf(Decoration.SEAL, Decoration.CORNERS)
            )
        ),
        ThemePreset(
            "dusk", "暮色四合", "紫霞渐变 · 衬线引号",
            CardStyle(
                background = BackgroundKind.GRADIENT, bgAngle = 160f,
                colorBg1 = 0xFF3A2359, colorBg2 = 0xFFE0705A,
                colorText = 0xFFFFF3E4, colorSub = 0xFFF0D3B8, colorAccent = 0xFFFFC46B,
                font = FontKind.SERIF, fontSize = 21f, lineHeight = 1.8f, letterSpacing = 1f,
                corner = 0.04f, decorations = setOf(Decoration.QUOTE, Decoration.DIVIDER)
            )
        ),
        ThemePreset(
            "neon", "暗夜霓虹", "深空晕染 · 电光青",
            CardStyle(
                background = BackgroundKind.GLOW,
                colorBg1 = 0xFF0B0E1A, colorBg2 = 0xFF3B1E6E,
                colorText = 0xFFEAF6FF, colorSub = 0xFF7A86A8, colorAccent = 0xFF22D3EE,
                font = FontKind.DISPLAY, fontSize = 22f, lineHeight = 1.6f, letterSpacing = 2f,
                corner = 0.06f, decorations = setOf(Decoration.BORDER, Decoration.CORNERS)
            )
        ),
        ThemePreset(
            "celadon", "青瓷雨过", "天青渐变 · 温润宋体",
            CardStyle(
                background = BackgroundKind.GRADIENT, bgAngle = 180f,
                colorBg1 = 0xFFE3EFE9, colorBg2 = 0xFFB7D4C8,
                colorText = 0xFF2F4F43, colorSub = 0xFF6E8B80, colorAccent = 0xFF3F7D6E,
                font = FontKind.SERIF, fontSize = 20f, lineHeight = 1.8f, letterSpacing = 1f,
                corner = 0.05f, decorations = setOf(Decoration.BORDER, Decoration.DIVIDER)
            )
        ),
        ThemePreset(
            "sakura", "樱吹雪", "樱粉渐变 · 和纸胶带",
            CardStyle(
                background = BackgroundKind.GRADIENT, bgAngle = 135f,
                colorBg1 = 0xFFFFF1F4, colorBg2 = 0xFFF8CFDA,
                colorText = 0xFF6B3A44, colorSub = 0xFFB07A85, colorAccent = 0xFFE56B8C,
                font = FontKind.KAI, fontSize = 20f, lineHeight = 1.8f, letterSpacing = 1f,
                corner = 0.06f, decorations = setOf(Decoration.QUOTE, Decoration.TAPE)
            )
        ),
        ThemePreset(
            "film", "复古胶片", "暗房颗粒 · 等宽字",
            CardStyle(
                background = BackgroundKind.FILM,
                colorBg1 = 0xFF201D18, colorBg2 = 0xFF2E2921,
                colorText = 0xFFF0E6D2, colorSub = 0xFFA89B82, colorAccent = 0xFFD9A441,
                font = FontKind.MONO, fontSize = 18f, lineHeight = 1.7f, letterSpacing = 1f,
                corner = 0f, padding = 0.14f,
                decorations = setOf(Decoration.BORDER)
            )
        ),
        ThemePreset(
            "minimal", "极简留白", "纯白纸面 · 左对齐",
            CardStyle(
                background = BackgroundKind.SOLID,
                colorBg1 = 0xFFFFFFFF, colorBg2 = 0xFFF2F2F2,
                colorText = 0xFF1A1A1A, colorSub = 0xFF9A9A9A, colorAccent = 0xFF1A1A1A,
                font = FontKind.SANS, fontSize = 19f, lineHeight = 1.7f, letterSpacing = 0f,
                align = AlignKind.LEFT, padding = 0.16f, corner = 0f,
                decorations = setOf(Decoration.DIVIDER)
            )
        ),
        ThemePreset(
            "stars", "星垂平野", "深蓝天幕 · 金色邮戳",
            CardStyle(
                background = BackgroundKind.STARS, bgSeed = 42,
                colorBg1 = 0xFF0E1230, colorBg2 = 0xFF1B2450,
                colorText = 0xFFE8ECFF, colorSub = 0xFF8B93C4, colorAccent = 0xFFF5D76E,
                font = FontKind.SERIF, fontSize = 20f, lineHeight = 1.8f, letterSpacing = 1f,
                corner = 0.04f, decorations = setOf(Decoration.POSTMARK)
            )
        ),
        ThemePreset(
            "sunnote", "暖阳便签", "暖黄手账 · 胶带固定",
            CardStyle(
                background = BackgroundKind.SOLID,
                colorBg1 = 0xFFFFE9A8, colorBg2 = 0xFFF5D98A,
                colorText = 0xFF5C4A1E, colorSub = 0xFFA08B4C, colorAccent = 0xFFC8402F,
                font = FontKind.KAI, fontSize = 20f, lineHeight = 1.8f, letterSpacing = 1f,
                align = AlignKind.LEFT, corner = 0.02f,
                decorations = setOf(Decoration.TAPE)
            )
        ),
        ThemePreset(
            "mountains", "山海之间", "层峦剪影 · 落日印章",
            CardStyle(
                background = BackgroundKind.MOUNTAINS, bgSeed = 11,
                colorBg1 = 0xFFEAF2F4, colorBg2 = 0xFF2E5E6E,
                colorText = 0xFF1F3A44, colorSub = 0xFF5E7A84, colorAccent = 0xFFC8402F,
                font = FontKind.SERIF, fontSize = 20f, lineHeight = 1.8f, letterSpacing = 1f,
                corner = 0.03f, decorations = setOf(Decoration.SEAL)
            )
        ),
        ThemePreset(
            "inkdark", "墨夜金声", "玄色底 · 鎏金角标",
            CardStyle(
                background = BackgroundKind.SOLID,
                colorBg1 = 0xFF191714, colorBg2 = 0xFF24211C,
                colorText = 0xFFE9DFC8, colorSub = 0xFF8F8672, colorAccent = 0xFFD9A441,
                font = FontKind.SERIF, fontSize = 21f, lineHeight = 1.9f, letterSpacing = 3f,
                corner = 0.02f, decorations = setOf(Decoration.CORNERS, Decoration.BORDER)
            )
        ),
        ThemePreset(
            "waves", "海雾晨波", "浅滩波浪 · 清爽黑体",
            CardStyle(
                background = BackgroundKind.WAVES,
                colorBg1 = 0xFFF2F7F9, colorBg2 = 0xFF7FB6C9,
                colorText = 0xFF23485A, colorSub = 0xFF6C8B99, colorAccent = 0xFF2E7D9A,
                font = FontKind.SANS, fontSize = 19f, lineHeight = 1.7f, letterSpacing = 0f,
                corner = 0.05f, decorations = setOf(Decoration.DIVIDER)
            )
        ),
        ThemePreset(
            "morandi", "莫兰迪", "灰调波点 · 哑光边框",
            CardStyle(
                background = BackgroundKind.DOTS,
                colorBg1 = 0xFFE8E2DA, colorBg2 = 0xFFC9BFB4,
                colorText = 0xFF4A443C, colorSub = 0xFF94897C, colorAccent = 0xFFA98467,
                font = FontKind.SANS, fontSize = 19f, lineHeight = 1.7f, letterSpacing = 0f,
                corner = 0.06f, decorations = setOf(Decoration.BORDER)
            )
        ),
        ThemePreset(
            "pop", "电光波普", "撞色渐变 · 大号引号",
            CardStyle(
                background = BackgroundKind.GRADIENT, bgAngle = 45f,
                colorBg1 = 0xFFFF5C8A, colorBg2 = 0xFF7C4DFF,
                colorText = 0xFFFFFFFF, colorSub = 0xFFFFD9E8, colorAccent = 0xFFFFE14D,
                font = FontKind.DISPLAY, fontSize = 22f, lineHeight = 1.6f, letterSpacing = 1f,
                corner = 0.08f, decorations = setOf(Decoration.QUOTE)
            )
        )
    )

    fun byId(id: String?): ThemePreset? = all.firstOrNull { it.id == id }

    const val SAMPLE_TEXT = "山川异域\n风月同天"
}