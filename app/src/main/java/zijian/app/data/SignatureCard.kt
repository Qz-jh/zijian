package zijian.app.data

import zijian.app.model.BackgroundKind
import zijian.app.model.CardContent
import zijian.app.model.CardRatio
import zijian.app.model.CardStyle
import zijian.app.model.Decoration
import zijian.app.model.FontKind

/**
 * 首启默认卡与长按彩蛋：晏殊《蝶恋花》。
 * 配色取词境——黛蓝是未褪的夜（明月不谙离恨苦），雾青晕是残月清辉，
 * 左下一缕朱砂暖晕是「斜光到晓穿朱户」，霜白文字如霜如笺，朱砂印即彩笺本身。
 */
object SignatureCard {

    val style = CardStyle(
        presetId = null,
        ratio = CardRatio.POSTCARD,
        background = BackgroundKind.GLOW,
        bgSeed = 24,
        bgAngle = 315f,
        colorBg1 = 0xFF152238,
        colorBg2 = 0xFF4A6B8A,
        colorText = 0xFFE9EDF2,
        colorSub = 0xFF93A7BC,
        colorAccent = 0xFFD06A52,
        font = FontKind.KAI,
        fontSize = 18f,
        lineHeight = 1.85f,
        letterSpacing = 1.5f,
        // 竖排起笔贴右手边，从右至左读，符合词笺的写法
        textShift = 0f,
        vertical = true,
        // 上下留白 10% 让 20 字长列刚好装下，左右仍留 13% 给落款与纸边
        padding = 0.10f,
        paddingLeft = 0.13f,
        paddingRight = 0.13f,
        corner = 0.015f,
        sealText = "晏殊",
        decorations = setOf(Decoration.SEAL, Decoration.CORNERS, Decoration.DIVIDER)
    )

    val content = CardContent(
        text = "槛菊愁烟兰泣露，罗幕轻寒，燕子双飞去。明月不谙离恨苦，斜光到晓穿朱户。" +
            "昨夜西风凋碧树，独上高楼，望尽天涯路。欲寄彩笺兼尺素，山长水阔知何处。",
        signature = "晏殊"
    )
}