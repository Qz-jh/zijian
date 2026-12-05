package zijian.app.domain

import zijian.app.data.ThemePresets
import zijian.app.model.AlignKind
import zijian.app.model.BackgroundKind
import zijian.app.model.CardStyle
import zijian.app.model.Decoration
import zijian.app.model.FontKind
import kotlin.random.Random

object StyleRandomizer {

    /** 以随机预设为底，抖动背景/字体/装饰与色相，保证文字对比度。 */
    fun randomize(current: CardStyle, seed: Int = Random.nextInt()): CardStyle {
        val random = Random(seed)
        val base = ThemePresets.all[random.nextInt(ThemePresets.all.size)].style
        val hueShift = random.nextInt(-70, 71).toFloat()
        var bg1 = ColorUtil.rotateHue(base.colorBg1, hueShift)
        var bg2 = ColorUtil.rotateHue(base.colorBg2, hueShift + random.nextInt(-25, 26))
        val accent = ColorUtil.randomVivid(random)
        val dark = ColorUtil.isDark(bg1)
        val text = if (dark) 0xFFF2EDE2 else 0xFF26221C
        val sub = ColorUtil.mix(text, bg1, 0.45f)
        if (random.nextInt(4) == 0) {
            bg1 = ColorUtil.mix(bg1, accent, 0.12f)
            bg2 = ColorUtil.mix(bg2, accent, 0.2f)
        }
        val decorationPool = Decoration.entries.toList()
        val decorations = decorationPool
            .filter { random.nextFloat() < 0.38f }
            .toSet()
            .ifEmpty { setOf(decorationPool[random.nextInt(decorationPool.size)]) }
        return base.copy(
            presetId = null,
            ratio = current.ratio,
            bgSeed = random.nextInt(1, 9999),
            bgAngle = random.nextInt(0, 360).toFloat(),
            colorBg1 = bg1,
            colorBg2 = bg2,
            colorText = text,
            colorSub = sub,
            colorAccent = accent,
            font = FontKind.entries[random.nextInt(FontKind.entries.size)],
            fontSize = 18f + random.nextInt(7),
            lineHeight = 1.5f + random.nextInt(6) * 0.1f,
            letterSpacing = random.nextInt(0, 4).toFloat(),
            align = if (random.nextInt(3) == 0) AlignKind.LEFT else AlignKind.CENTER,
            vertical = base.vertical && random.nextBoolean(),
            corner = random.nextInt(0, 8) * 0.01f,
            decorations = decorations
        )
    }
}