package zijian.app.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import zijian.app.model.AlignKind
import zijian.app.model.BackgroundKind
import zijian.app.model.CardContent
import zijian.app.model.CardStyle
import zijian.app.model.CharStyle
import zijian.app.model.Decoration
import zijian.app.ui.theme.FontCatalog
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * 卡片统一渲染引擎：预览 Canvas 与高分辨率导出共用同一 DrawScope 逻辑，
 * 所有尺寸以 360 设计宽为基准（unit = width / 360），保证任意分辨率下观感一致。
 */
fun DrawScope.drawCard(
    style: CardStyle,
    content: CardContent,
    measurer: TextMeasurer
) {
    val content = if (content.lunarDate) {
        content.copy(dateText = zijian.app.domain.LunarCalendar.formatToday())
    } else {
        content
    }
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val unit = w / 360f
    val radius = style.corner * w

    val bg1 = Color(style.colorBg1)
    val bg2 = Color(style.colorBg2)
    val textColor = Color(style.colorText)
    val subColor = Color(style.colorSub)
    val accent = Color(style.colorAccent)
    val fontFamily = FontCatalog.of(style.font)

    val cardPath = Path().apply {
        addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(radius)))
    }

    clipPath(cardPath) {
        drawBackground(style, bg1, bg2, accent, subColor, unit)

        val padL = style.paddingLeft * w
        val padR = style.paddingRight * w
        val padT = style.paddingTop * w
        val padB = style.paddingBottom * w
        // 边框、角标等需左右对称的锚点取平均留白
        val pad = (padL + padR) / 2f
        val hasQuote = Decoration.QUOTE in style.decorations
        val hasPostmark = Decoration.POSTMARK in style.decorations
        val hasSeal = Decoration.SEAL in style.decorations
        val sealChar = style.sealText.ifBlank {
            content.signature.trim().firstOrNull()?.toString() ?: "笺"
        }
        val hasDivider = Decoration.DIVIDER in style.decorations
        val hasFooter = !style.vertical && (content.signature.isNotBlank() || content.showDate)

        val topExtra = (if (hasQuote) 20f else 0f) * unit + (if (hasPostmark) 8f else 0f) * unit
        val footerH = if (hasFooter) {
            26f * unit + (if (hasDivider) 12f else 0f) * unit
        } else {
            0f
        }
        val area = Rect(padL, padT + topExtra, w - padR, h - padB - footerH)

        drawDecoBehind(style, area, bg2, subColor, accent, unit)

        if (area.width > unit * 10 && area.height > unit * 10) {
            if (content.text.isBlank()) {
                drawPlaceholder(area, subColor, fontFamily, unit, measurer)
            } else if (style.vertical) {
                drawVerticalText(
                    style, content, area, textColor, subColor, accent, fontFamily, unit, measurer,
                    hasSeal, hasDivider
                )
            } else {
                drawHorizontalText(style, content.text, content.charStyles, area, textColor, fontFamily, unit, measurer)
            }
        }

        if (hasDivider && !style.vertical) {
            val y = area.bottom + 8f * unit
            drawLine(
                color = accent.copy(alpha = 0.8f),
                start = Offset(w / 2 - 20f * unit, y),
                end = Offset(w / 2 + 20f * unit, y),
                strokeWidth = 1.4f * unit
            )
        }

        if (hasFooter) {
            drawFooter(style, content, area, subColor, fontFamily, unit, measurer, hasSeal)
        }

        if (Decoration.BORDER in style.decorations) {
            val inset = pad * 0.42f
            drawRoundRect(
                color = accent.copy(alpha = 0.55f),
                topLeft = Offset(inset, inset),
                size = Size(w - inset * 2, h - inset * 2),
                cornerRadius = CornerRadius(max(radius - inset, 0f)),
                style = Stroke(width = 1.1f * unit)
            )
        }
        if (Decoration.CORNERS in style.decorations) {
            drawCornerMarks(pad * 0.55f, 12f * unit, accent, 2f * unit, w, h)
        }
        if (hasQuote) {
            val quoteX = padL * 0.75f + if (style.vertical && content.showDate) 14f * unit else 0f
            val quoteLayout = measurer.measure(
                AnnotatedString("“"),
                TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontSize = spOf(64f * unit),
                    color = accent.copy(alpha = 0.28f)
                )
            )
            drawText(quoteLayout, topLeft = Offset(quoteX, padT * 0.35f))
        }
        if (hasPostmark) {
            drawPostmark(content.dateText, w - padR * 0.85f, padT * 0.85f, 17f * unit, subColor, fontFamily, unit, measurer)
        }
        if (hasSeal && !style.sealFree && !style.vertical) {
            drawSeal(sealChar, area.right, h - padB, 21f * unit, accent, unit, measurer)
        }
        if (Decoration.TAPE in style.decorations) {
            drawTape(bg2, accent, unit, w)
        }
        if (hasSeal && style.sealFree) {
            val sz = 21f * unit
            drawSeal(
                sealChar,
                style.sealPosX * w + sz / 2,
                style.sealPosY * h + sz / 2,
                sz, accent, unit, measurer
            )
        }
    }
}

private fun DrawScope.spOf(px: Float) = (px / (this.density * this.fontScale)).sp

/** 文艺装饰层：绘于背景之上、文字之下，保持正文可读。 */
private fun DrawScope.drawDecoBehind(
    style: CardStyle,
    area: Rect,
    bg2: Color,
    sub: Color,
    accent: Color,
    unit: Float
) {
    val w = size.width
    val h = size.height
    val random = Random(style.bgSeed + 17)
    val decs = style.decorations

    if (Decoration.MANUSCRIPT in decs) {
        val cell = 26f * unit
        val ink = sub.copy(alpha = 0.12f)
        var x = area.left
        while (x <= area.right) {
            drawLine(ink, Offset(x, area.top), Offset(x, area.bottom), 0.7f * unit)
            x += cell
        }
        var y = area.top
        while (y <= area.bottom) {
            drawLine(ink, Offset(area.left, y), Offset(area.right, y), 0.7f * unit)
            y += cell
        }
    }

    if (Decoration.INKDROP in decs) {
        repeat(5) {
            val cornerX = if (random.nextBoolean()) random.nextFloat() * w * 0.3f else w - random.nextFloat() * w * 0.3f
            val cornerY = if (random.nextBoolean()) random.nextFloat() * h * 0.3f else h - random.nextFloat() * h * 0.3f
            val r = (18f + random.nextFloat() * 28f) * unit
            val ink = if (random.nextBoolean()) bg2 else accent
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ink.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(cornerX, cornerY),
                    radius = r
                ),
                radius = r,
                center = Offset(cornerX, cornerY)
            )
        }
    }

    if (Decoration.RIPPLE in decs) {
        val cx = if (random.nextBoolean()) w * 0.82f else w * 0.18f
        val cy = if (random.nextBoolean()) h * 0.8f else h * 0.2f
        for (i in 0..3) {
            drawCircle(
                color = sub.copy(alpha = 0.24f - i * 0.05f),
                radius = (10f + i * 10f) * unit,
                center = Offset(cx, cy),
                style = Stroke(width = 1f * unit)
            )
        }
    }

    if (Decoration.BRANCH in decs) {
        val x0 = w * 0.06f
        val y0 = h * 0.94f
        val x1 = w * 0.34f
        val y1 = h * 0.56f
        val branch = Path().apply {
            moveTo(x0, y0)
            quadraticBezierTo(w * 0.12f, h * 0.74f, x1, y1)
            moveTo(w * 0.16f, h * 0.78f)
            quadraticBezierTo(w * 0.24f, h * 0.72f, w * 0.3f, h * 0.74f)
            moveTo(w * 0.22f, h * 0.68f)
            quadraticBezierTo(w * 0.26f, h * 0.6f, w * 0.24f, h * 0.55f)
        }
        drawPath(branch, sub.copy(alpha = 0.55f), style = Stroke(width = 1.6f * unit))
        val blossoms = listOf(
            Offset(x1, y1), Offset(w * 0.3f, h * 0.74f), Offset(w * 0.24f, h * 0.55f),
            Offset(w * 0.2f, h * 0.7f), Offset(w * 0.27f, h * 0.63f), Offset(w * 0.14f, h * 0.82f)
        )
        blossoms.forEachIndexed { i, p ->
            val r = (2.2f + random.nextFloat() * 1.6f) * unit
            drawCircle(accent.copy(alpha = 0.5f), r, p)
            if (i % 2 == 0) drawCircle(accent.copy(alpha = 0.75f), r * 0.4f, p)
        }
    }

    if (Decoration.PETALS in decs) {
        val pinks = listOf(PlumPink, Color(0xFFF2A0B5), Color(0xFFF7C6D3))
        repeat(18) {
            val px = random.nextFloat() * w
            val py = random.nextFloat() * h
            val pw = (3.5f + random.nextFloat() * 4f) * unit
            val ph = pw * (0.6f + random.nextFloat() * 0.3f)
            val ang = random.nextFloat() * 360f
            val c = pinks[random.nextInt(pinks.size)]
            rotate(ang, Offset(px, py)) {
                drawOval(c.copy(alpha = 0.25f + random.nextFloat() * 0.3f), Offset(px - pw / 2, py - ph / 2), Size(pw, ph))
            }
        }
    }

    if (Decoration.FIREFLY in decs) {
        // 流萤作背景点缀：数量少、光色微暖偏黄绿、亮度低，不抢正文
        val glow = Color(0xFFD9E8A8)
        val core = Color(0xFFF3F6CE)
        repeat(6) {
            val px = random.nextFloat() * w
            val py = random.nextFloat() * h
            val halo = (3f + random.nextFloat() * 2.5f) * unit
            val strength = 0.5f + random.nextFloat() * 0.5f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.14f * strength), Color.Transparent),
                    center = Offset(px, py),
                    radius = halo
                ),
                radius = halo,
                center = Offset(px, py)
            )
            drawCircle(core.copy(alpha = 0.38f * strength), (0.7f + random.nextFloat() * 0.4f) * unit, Offset(px, py))
        }
    }

    // ---- 四季意象 ----
    val seed = style.bgSeed
    if (Decoration.RAIN in decs) drawRain(unit, sub, Random(seed + 101))
    if (Decoration.WILLOWLEAF in decs) drawWillowLeaf(unit, w, h, Random(seed + 103))
    if (Decoration.PEACH in decs) drawPeach(unit, w, h, Random(seed + 104))
    if (Decoration.LOTUS in decs) drawLotus(bg2, unit, w, h)
    if (Decoration.MAPLE in decs) drawMaple(unit, w, h, Random(seed + 106))
    if (Decoration.GINKGO in decs) drawGinkgo(unit, w, h, Random(seed + 107))
    if (Decoration.MOON in decs) drawMoon(unit, w, h)
    if (Decoration.WANE in decs) drawWane(unit, w, h)
    if (Decoration.GOOSE in decs) drawGeese(sub, unit, w, h, Random(seed + 110))
    if (Decoration.SNOW in decs) drawSnow(unit, w, h, Random(seed + 111))
    if (Decoration.PLUM in decs) drawPlum(sub, unit, w, h, Random(seed + 112))
    if (Decoration.BOAT in decs) drawBoat(sub, unit, w, h, Random(seed + 113))
    if (Decoration.MIST in decs) drawMist(sub, unit, w, h, Random(seed + 114))
    if (Decoration.ANGLING in decs) drawAngling(sub, unit, w, h, Random(seed + 116))

    // ---- 国风意象 ----
    if (Decoration.CLOUD in decs) drawCloud(sub, unit, w, h, Random(seed + 121))
    if (Decoration.FAN in decs) drawFan(sub, bg2, unit, w, h)
    if (Decoration.LANTERN in decs) drawLantern(sub, unit, w, h, Random(seed + 123))
    if (Decoration.KNOT in decs) drawKnot(accent, unit, w, h)
    if (Decoration.LANDSCAPE in decs) drawLandscape(sub, unit, w, h, Random(seed + 125))
    if (Decoration.SURF in decs) drawSurf(accent, sub, unit, w, h)

    // ---- 田园生灵 ----
    if (Decoration.BIRD in decs) drawBird(sub, unit, w, h, Random(seed + 141))
    if (Decoration.KOI in decs) drawKoi(unit, w, h, Random(seed + 142))
    if (Decoration.CAT in decs) drawCat(sub, unit, w, h)
    if (Decoration.DOG in decs) drawDog(sub, unit, w, h)
    if (Decoration.CHRYSANTHEMUM in decs) drawChrysanthemum(sub, unit, w, h, Random(seed + 151))
    if (Decoration.EAVE in decs) drawEave(sub, unit, w, h, Random(seed + 147))
    if (Decoration.BRIDGE in decs) drawBridge(sub, unit, w, h, Random(seed + 148))
    if (Decoration.REED in decs) drawReed(sub, unit, w, h, Random(seed + 149))

    // ---- 天光意象 ----
    if (Decoration.SUN in decs) drawSun(unit, w, h)
    if (Decoration.SUNGLOW in decs) drawSun(unit, w, h, SunsetWarm)
    if (Decoration.SUNSET in decs) drawSunset(unit, w, h)
    if (Decoration.GLOWCLOUD in decs) drawGlowCloud(unit, w, h, Random(seed + 152))
    if (Decoration.DAWN in decs) drawDawn(unit, w, h)
    if (Decoration.STARS in decs) drawStars(unit, w, h, Random(seed + 154))

    // ---- 雅集意象 ----
    if (Decoration.QIN in decs) drawQin(sub, unit, w, h)
    if (Decoration.QI in decs) drawQi(sub, unit, w, h)
    if (Decoration.SHU in decs) drawShu(sub, unit, w, h)
    if (Decoration.HUA in decs) drawHua(sub, unit, w, h)
    if (Decoration.JIAN in decs) drawJian(sub, unit, w, h)
    if (Decoration.TEA in decs) drawTea(sub, unit, w, h)
}

private fun DrawScope.drawBackground(
    style: CardStyle,
    bg1: Color,
    bg2: Color,
    accent: Color,
    sub: Color,
    unit: Float
) {
    val w = size.width
    val h = size.height
    when (style.background) {
        BackgroundKind.SOLID -> drawRect(bg1)

        BackgroundKind.GRADIENT -> {
            val rad = style.bgAngle * PI.toFloat() / 180f
            val dx = cos(rad)
            val dy = sin(rad)
            val proj = (abs(dx) * w + abs(dy) * h) / 2f
            val center = Offset(w / 2, h / 2)
            drawRect(
                Brush.linearGradient(
                    colors = listOf(bg1, bg2),
                    start = center - Offset(dx * proj, dy * proj),
                    end = center + Offset(dx * proj, dy * proj)
                )
            )
        }

        BackgroundKind.GLOW -> {
            drawRect(bg1)
            val rad = style.bgAngle * PI.toFloat() / 180f
            val dx = cos(rad)
            val dy = sin(rad)
            val c1 = Offset(w / 2 + dx * w * 0.32f, h / 2 + dy * h * 0.32f)
            val c2 = Offset(w / 2 - dx * w * 0.3f, h / 2 - dy * h * 0.3f)
            drawRect(
                Brush.radialGradient(
                    colors = listOf(bg2.copy(alpha = 0.75f), Color.Transparent),
                    center = c1,
                    radius = w * 0.95f
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                    center = c2,
                    radius = w * 0.7f
                )
            )
        }

        BackgroundKind.PAPER -> {
            val paperEnd = Color(zijian.app.domain.ColorUtil.mix(style.colorBg1, style.colorBg2, 0.55f))
            drawRect(
                Brush.linearGradient(
                    colors = listOf(bg1, paperEnd),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )
            val random = Random(style.bgSeed)
            val speckles = (w * h / (unit * unit) / 700f).toInt().coerceIn(60, 900)
            repeat(speckles) {
                val x = random.nextFloat() * w
                val y = random.nextFloat() * h
                val r = (0.3f + random.nextFloat() * 0.9f) * unit
                drawCircle(
                    color = if (random.nextBoolean()) sub.copy(alpha = 0.05f + random.nextFloat() * 0.07f)
                    else bg2.copy(alpha = 0.1f + random.nextFloat() * 0.12f),
                    radius = r,
                    center = Offset(x, y)
                )
            }
            repeat(14) {
                val x = random.nextFloat() * w
                val y = random.nextFloat() * h
                val len = (6f + random.nextFloat() * 16f) * unit
                val ang = random.nextFloat() * PI.toFloat()
                drawLine(
                    color = sub.copy(alpha = 0.06f),
                    start = Offset(x, y),
                    end = Offset(x + cos(ang) * len, y + sin(ang) * len),
                    strokeWidth = 0.6f * unit
                )
            }
        }

        BackgroundKind.DOTS -> {
            drawRect(bg1)
            val step = 18f * unit
            val dotR = 1.7f * unit
            var row = 0
            var y = step / 2
            while (y < h) {
                var x = if (row % 2 == 0) step / 2 else step
                while (x < w) {
                    drawCircle(bg2.copy(alpha = 0.75f), dotR, Offset(x, y))
                    x += step
                }
                y += step
                row++
            }
        }

        BackgroundKind.GRID -> {
            drawRect(bg1)
            val step = 24f * unit
            val stroke = 0.8f * unit
            var x = step
            while (x < w) {
                drawLine(bg2.copy(alpha = 0.6f), Offset(x, 0f), Offset(x, h), stroke)
                x += step
            }
            var y = step
            while (y < h) {
                drawLine(bg2.copy(alpha = 0.6f), Offset(0f, y), Offset(w, y), stroke)
                y += step
            }
        }

        BackgroundKind.STARS -> {
            drawRect(
                Brush.linearGradient(
                    colors = listOf(bg1, bg2),
                    start = Offset.Zero,
                    end = Offset(0f, h)
                )
            )
            val random = Random(style.bgSeed)
            repeat(110) {
                val x = random.nextFloat() * w
                val y = random.nextFloat() * h
                val r = (0.4f + random.nextFloat() * 1.4f) * unit
                val a = 0.25f + random.nextFloat() * 0.75f
                val color = if (random.nextInt(6) == 0) accent.copy(alpha = a) else Color.White.copy(alpha = a)
                drawCircle(color, r, Offset(x, y))
                if (r > 1.4f * unit) {
                    val len = r * 3.2f
                    drawLine(color.copy(alpha = a * 0.5f), Offset(x - len, y), Offset(x + len, y), 0.5f * unit)
                    drawLine(color.copy(alpha = a * 0.5f), Offset(x, y - len), Offset(x, y + len), 0.5f * unit)
                }
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(w * 0.78f, h * 0.18f),
                    radius = 34f * unit
                ),
                radius = 34f * unit,
                center = Offset(w * 0.78f, h * 0.18f)
            )
            drawCircle(accent.copy(alpha = 0.9f), 9f * unit, Offset(w * 0.78f, h * 0.18f))
        }

        BackgroundKind.WAVES -> {
            drawRect(bg1)
            for (layer in 0..3) {
                val baseY = h * (0.60f + 0.10f * layer)
                val amp = (7f + layer * 3f) * unit
                val phase = layer * 1.3f
                val path = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, baseY)
                    var x = 0f
                    while (x <= w) {
                        val y = baseY + sin(x / w * 2f * PI.toFloat() * 1.5f + phase) * amp
                        lineTo(x, y)
                        x += 4f * unit
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(path, bg2.copy(alpha = 0.22f + 0.2f * layer))
            }
        }

        BackgroundKind.MOUNTAINS -> {
            val skyEnd = Color(zijian.app.domain.ColorUtil.mix(style.colorBg1, style.colorBg2, 0.25f))
            drawRect(
                Brush.linearGradient(
                    colors = listOf(bg1, skyEnd),
                    start = Offset.Zero,
                    end = Offset(0f, h)
                )
            )
            drawCircle(accent.copy(alpha = 0.85f), 15f * unit, Offset(w * 0.72f, h * 0.22f))
            val random = Random(style.bgSeed)
            for (layer in 0..2) {
                val baseY = h * (0.66f + 0.11f * layer)
                val amp = (26f - layer * 6f) * unit
                val path = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, baseY)
                    val segments = 5 + layer
                    for (i in 0..segments) {
                        val x = w * i / segments
                        val peakY = baseY - random.nextFloat() * amp
                        val midX = w * (i - 0.5f) / segments
                        if (i > 0) lineTo(midX, baseY - random.nextFloat() * amp * 0.4f)
                        lineTo(x, peakY)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(path, bg2.copy(alpha = 0.3f + 0.3f * layer))
            }
        }

        BackgroundKind.LETTER -> {
            drawRect(
                Brush.linearGradient(
                    colors = listOf(bg1, Color(zijian.app.domain.ColorUtil.mix(style.colorBg1, style.colorBg2, 0.35f))),
                    start = Offset.Zero,
                    end = Offset(0f, h)
                )
            )
            // 朱丝栏整体左移并略加宽，去掉左侧竖栏线
            val left = w * 0.10f
            val right = w * 0.90f
            val step = 22f * unit
            var y = h * 0.16f
            while (y < h * 0.92f) {
                drawLine(accent.copy(alpha = 0.16f), Offset(left, y), Offset(right, y), 0.8f * unit)
                y += step
            }
            drawLine(accent.copy(alpha = 0.35f), Offset(left, h * 0.1f), Offset(right, h * 0.1f), 1.2f * unit)
            drawLine(accent.copy(alpha = 0.2f), Offset(left, h * 0.1f + 2.5f * unit), Offset(right, h * 0.1f + 2.5f * unit), 0.7f * unit)
        }

        BackgroundKind.FILM -> {
            drawRect(bg1)
            val random = Random(style.bgSeed)
            repeat(220) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.02f + random.nextFloat() * 0.03f),
                    radius = (0.3f + random.nextFloat() * 0.7f) * unit,
                    center = Offset(random.nextFloat() * w, random.nextFloat() * h)
                )
            }
            val stripH = 15f * unit
            val holeW = 9f * unit
            val holeH = 6.5f * unit
            val step = 19f * unit
            for (top in listOf(true, false)) {
                val y0 = if (top) 0f else h - stripH
                drawRect(Color.Black.copy(alpha = 0.55f), topLeft = Offset(0f, y0), size = Size(w, stripH))
                var x = step / 2
                while (x + holeW < w) {
                    drawRoundRect(
                        color = bg1.copy(alpha = 0.92f),
                        topLeft = Offset(x, y0 + (stripH - holeH) / 2),
                        size = Size(holeW, holeH),
                        cornerRadius = CornerRadius(1.5f * unit)
                    )
                    x += step
                }
            }
            drawRect(
                color = accent.copy(alpha = 0.35f),
                topLeft = Offset(6f * unit, stripH + 4f * unit),
                size = Size(w - 12f * unit, h - stripH * 2 - 8f * unit),
                style = Stroke(width = 0.8f * unit)
            )
        }
    }
    // 缓变背景补一层 1LSB 抖动，消掉预览里的色阶"脏线"（纯色/点阵/网格不加）
    if (style.background in DitherBackgrounds) drawGradientDither()
}

/** 会出缓变色阶、需要抖动的背景：线性渐变与径向晕染两类。 */
private val DitherBackgrounds = setOf(
    BackgroundKind.GRADIENT,
    BackgroundKind.GLOW,
    BackgroundKind.PAPER,
    BackgroundKind.STARS,
    BackgroundKind.MOUNTAINS,
    BackgroundKind.LETTER
)

private fun DrawScope.drawPlaceholder(
    area: Rect,
    sub: Color,
    fontFamily: FontFamily,
    unit: Float,
    measurer: TextMeasurer
) {
    val layout = measurer.measure(
        AnnotatedString("文字将在这里呈现"),
        TextStyle(
            fontFamily = fontFamily,
            fontSize = spOf(14f * unit),
            color = sub.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
    )
    drawText(
        layout,
        topLeft = Offset(
            area.center.x - layout.size.width / 2f,
            area.center.y - layout.size.height / 2f
        )
    )
}

private fun DrawScope.textStyle(
    fontFamily: FontFamily,
    fontPx: Float,
    style: CardStyle,
    color: Color,
    unit: Float,
    align: TextAlign
) = TextStyle(
    fontFamily = fontFamily,
    fontSize = spOf(fontPx),
    lineHeight = spOf(fontPx * style.lineHeight),
    letterSpacing = spOf(style.letterSpacing * unit),
    color = color,
    textAlign = align
)

private fun DrawScope.charSpanStyle(cs: CharStyle, fontPx: Float): SpanStyle {
    val decs = ArrayList<TextDecoration>(2)
    if (cs.underline) decs.add(TextDecoration.Underline)
    if (cs.strike) decs.add(TextDecoration.LineThrough)
    return SpanStyle(
        fontWeight = if (cs.bold) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (cs.italic) FontStyle.Italic else FontStyle.Normal,
        textDecoration = if (decs.isEmpty()) TextDecoration.None else TextDecoration.combine(decs),
        color = cs.color?.let { Color(it) } ?: Color.Unspecified,
        fontSize = if (cs.scale != 1f) spOf(fontPx * cs.scale) else TextUnit.Unspecified,
        background = cs.highlight?.let { Color(it) } ?: Color.Unspecified
    )
}

private fun DrawScope.drawHorizontalText(
    style: CardStyle,
    text: String,
    charStyles: Map<Int, CharStyle>,
    area: Rect,
    color: Color,
    fontFamily: FontFamily,
    unit: Float,
    measurer: TextMeasurer
) {
    val align = if (style.align == AlignKind.CENTER) TextAlign.Center else TextAlign.Left
    val maxWidth = area.width.toInt().coerceAtLeast(1)
    val anyEmphasis = charStyles.any { (i, cs) -> cs.emphasis && i < text.length }
    val fitHeight = area.height - if (anyEmphasis) 5f * unit else 0f
    var fontPx = style.fontSize * unit
    var layout: TextLayoutResult
    var guard = 0
    while (true) {
        val annotated = buildAnnotatedString {
            text.forEachIndexed { i, c ->
                append(c)
                val cs = charStyles[i]
                if (cs != null && cs != CharStyle()) {
                    addStyle(charSpanStyle(cs, fontPx), length - 1, length)
                }
            }
        }
        layout = measurer.measure(
            annotated,
            textStyle(fontFamily, fontPx, style, color, unit, align),
            constraints = Constraints(maxWidth = maxWidth)
        )
        if (layout.size.height <= fitHeight || fontPx <= 7f * unit || guard++ > 40) break
        fontPx *= 0.94f
    }
    val x = if (style.align == AlignKind.CENTER) {
        area.left + (area.width - layout.size.width) / 2f
    } else {
        area.left
    }
    // 起始位置：0 → 顶部，1 → 底部，0.5 → 居中
    val shift = style.textShift.coerceIn(0f, 1f)
    val freeY = (area.height - layout.size.height).coerceAtLeast(0f)
    val y = area.top + freeY * shift
    drawText(layout, topLeft = Offset(x, y))
    if (anyEmphasis) {
        charStyles.forEach { (i, cs) ->
            if (cs.emphasis && i < text.length) {
                val box = layout.getBoundingBox(i)
                if (box.width > 0f) {
                    drawCircle(
                        cs.color?.let { Color(it) } ?: color,
                        1.25f * unit,
                        Offset(x + box.center.x, y + box.bottom + 2.6f * unit)
                    )
                }
            }
        }
    }
}

/** 竖排可断列的标点：句读之后换列，避免标点落到列首。 */
private const val VERTICAL_BREAKS = "，。、；：？！）」』”"

/**
 * 竖排装列：优先在句读之后断列，并把各列长度拉匀。
 *
 * 原来按固定字数硬切，常把句子切成「明月不 / 谙离恨苦」，标点还会落在列首；
 * 这里先在标点之后取候选切点，再在容量上限内挑列长最均匀的一组，
 * 没有合适切点时才退回硬切，保证一定装得下。
 */
private fun verticalColumns(text: String, capacity: Int): List<List<Pair<Int, Char>>> {
    if (text.contains('\n')) return columnsWithLineBreaks(text, capacity)
    val glyphs = ArrayList<Pair<Int, Char>>(text.length)
    text.forEachIndexed { i, c -> glyphs.add(i to c) }
    if (glyphs.isEmpty()) return listOf(emptyList())
    val breaks = ArrayList<Int>()
    var n = 0
    text.forEach { c ->
        n++
        if (c in VERTICAL_BREAKS) breaks.add(n)
    }
    val lengths = balancedColumnLengths(glyphs.size, breaks, capacity)
    var start = 0
    return lengths.map { len ->
        val col = glyphs.subList(start, start + len).toList()
        start += len
        col
    }
}

/** 保留手动换行：换行处强制断列，与旧行为一致。 */
private fun columnsWithLineBreaks(text: String, capacity: Int): List<List<Pair<Int, Char>>> {
    val cols = ArrayList<MutableList<Pair<Int, Char>>>()
    var current = ArrayList<Pair<Int, Char>>()
    text.forEachIndexed { i, c ->
        if (c == '\n') {
            cols.add(current)
            current = ArrayList()
        } else {
            current.add(i to c)
            if (current.size == capacity) {
                cols.add(current)
                current = ArrayList()
            }
        }
    }
    if (current.isNotEmpty()) cols.add(current)
    return if (cols.isEmpty()) listOf(emptyList()) else cols
}

/** 在候选切点里挑列长最均匀的一组；均分点附近没有标点时可硬切。 */
private fun balancedColumnLengths(total: Int, breakPoints: List<Int>, cap: Int): List<Int> {
    if (total <= cap || cap < 1) return listOf(total)
    val points = breakPoints.filter { it in 1 until total }.sorted()
    val minCols = (total + cap - 1) / cap
    var best: List<Int>? = null
    var bestScore = Float.MAX_VALUE
    for (target in minCols..(minCols + 1)) {
        val avg = total.toFloat() / target
        var start = 0
        var score = 0f
        var ok = true
        val lengths = ArrayList<Int>(target)
        for (k in 1 until target) {
            val ideal = (total.toFloat() * k / target).toInt()
            val minCut = max(start + 2, total - (target - k) * cap)
            val maxCut = min(start + cap, total - (target - k) * 2)
            if (minCut > maxCut) {
                ok = false
                break
            }
            val atBreak = points.filter { it in minCut..maxCut }.minByOrNull { abs(it - ideal) }
            val cut = atBreak ?: ideal.coerceIn(minCut, maxCut)
            // 硬切（不落在句读处）扣分：宁肯列短一点，也别把句子切断
            if (atBreak == null) score += 3.5f
            val len = cut - start
            score += (len - avg).let { it * it }
            lengths.add(len)
            start = cut
        }
        if (!ok) continue
        val last = total - start
        if (last <= 0 || last > cap) continue
        score += (last - avg).let { it * it }
        lengths.add(last)
        if (score < bestScore) {
            bestScore = score
            best = lengths.toList()
        }
    }
    return best ?: hardColumnLengths(total, cap)
}

private fun hardColumnLengths(total: Int, cap: Int): List<Int> {
    val out = ArrayList<Int>()
    var left = total
    while (left > 0) {
        val step = min(left, cap)
        out.add(step)
        left -= step
    }
    return if (out.isEmpty()) listOf(total) else out
}

private fun DrawScope.drawVerticalText(
    style: CardStyle,
    content: CardContent,
    area: Rect,
    color: Color,
    sub: Color,
    accent: Color,
    fontFamily: FontFamily,
    unit: Float,
    measurer: TextMeasurer,
    hasSeal: Boolean,
    hasDivider: Boolean
) {
    val text = content.text
    val charStyles = content.charStyles
    val signature = content.signature.trim()
    val w = size.width
    val h = size.height
    val padL = style.paddingLeft * w
    val padT = style.paddingTop * w
    val padB = style.paddingBottom * w
    var fontPx = style.fontSize * unit
    var columns: List<List<Pair<Int, Char>>>
    var cellH: Float
    var pitch: Float
    var guard = 0
    while (true) {
        cellH = fontPx * 1.12f
        pitch = fontPx * style.lineHeight
        val sigReserve = if (signature.isNotEmpty()) fontPx * 1.0f else 0f
        val capacity = max(1, floor(area.height / cellH).toInt())
        columns = verticalColumns(text, capacity)
        if (columns.size * pitch + sigReserve <= area.width || fontPx <= 7f * unit || guard++ > 40) break
        fontPx *= 0.94f
    }

    val layouts = HashMap<Int, TextLayoutResult>()
    fun layoutFor(i: Int, c: Char): TextLayoutResult = layouts.getOrPut(i) {
        val cs = charStyles[i] ?: CharStyle()
        measurer.measure(
            AnnotatedString(c.toString()),
            TextStyle(
                fontFamily = fontFamily,
                fontSize = spOf(fontPx * cs.scale),
                color = cs.color?.let { Color(it) } ?: color,
                fontWeight = if (cs.bold) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (cs.italic) FontStyle.Italic else FontStyle.Normal,
                background = cs.highlight?.let { Color(it) } ?: Color.Unspecified
            )
        )
    }

    // 起始位置（竖排）：0 → 最右（近纸边，符合从右至左起笔），1 → 最左，0.5 → 居中
    val shift = style.textShift.coerceIn(0f, 1f)
    val bodyWidth = pitch * columns.size
    val freeX = (area.width - bodyWidth).coerceAtLeast(0f)
    val bodyShift = freeX * shift
    val punctuation = "，。、；：？！）」』”"
    columns.forEachIndexed { col, column ->
        val cx = area.right - pitch * (col + 0.5f) - bodyShift
        column.forEachIndexed { row, (gi, c) ->
            if (c == ' ') return@forEachIndexed
            val cs = charStyles[gi] ?: CharStyle()
            val cy = area.top + cellH * (row + 0.5f)
            val layout = layoutFor(gi, c)
            var dx = 0f
            var dy = 0f
            if (c in punctuation) {
                dx = cellH * 0.22f
                dy = -cellH * 0.22f
            }
            val px = cx + dx
            val py = cy + dy
            drawText(
                layout,
                topLeft = Offset(px - layout.size.width / 2f, py - layout.size.height / 2f)
            )
            val ink = cs.color?.let { Color(it) } ?: color
            val half = layout.size.height / 2f
            if (cs.underline) {
                drawLine(
                    ink,
                    Offset(px + cellH * 0.36f, py - half),
                    Offset(px + cellH * 0.36f, py + half),
                    1.1f * unit
                )
            }
            if (cs.strike) {
                drawLine(ink, Offset(px, py - half), Offset(px, py + half), 1.1f * unit)
            }
            if (cs.emphasis) {
                val dotX = px + cellH * (if (cs.underline) 0.5f else 0.42f)
                drawCircle(ink, 1.25f * unit, Offset(dotX, py))
            }
        }
    }

    // 落款：竖排小字锚定纸面左下，破折号作竖线居款上，印章钤于款下。
    val textLeftEdge = area.right - bodyWidth - bodyShift
    var sigTop = area.bottom
    if (signature.isNotEmpty()) {
        val sigX = area.left + fontPx * 0.5f
        val sealSize = 18f * unit
        val sealSpace = if (hasSeal && !style.sealFree) sealSize * 1.3f else 0f
        var sigFontPx = fontPx * 0.62f
        val fitDenom = 1.92f + signature.length * 1.2f
        if (sigFontPx * fitDenom + sealSpace > area.height && area.height > sealSpace) {
            sigFontPx = (area.height - sealSpace) / fitDenom
        }
        val sigCell = sigFontPx * 1.2f
        val dashLen = sigFontPx * 1.92f
        val totalH = dashLen + signature.length * sigCell + sealSpace
        val startY = (area.bottom - totalH).coerceAtLeast(area.top)
        sigTop = startY
        drawLine(
            color = sub,
            start = Offset(sigX, startY + sigFontPx * 0.2f),
            end = Offset(sigX, startY + dashLen - sigFontPx * 0.2f),
            strokeWidth = 1.3f * unit
        )
        val charsTop = startY + dashLen
        signature.forEachIndexed { j, c ->
            val layout = measurer.measure(
                AnnotatedString(c.toString()),
                TextStyle(fontFamily = fontFamily, fontSize = spOf(sigFontPx), color = sub)
            )
            drawText(
                layout,
                topLeft = Offset(
                    sigX - layout.size.width / 2f,
                    charsTop + sigCell * (j + 0.5f) - layout.size.height / 2f
                )
            )
        }
        if (hasSeal && !style.sealFree) {
            val sealBottom = (charsTop + signature.length * sigCell + sealSize * 1.15f)
                .coerceAtMost(h - padB * 0.4f)
            drawSeal(
                style.sealText.ifBlank { signature.firstOrNull()?.toString() ?: "笺" },
                sigX + sealSize / 2, sealBottom, sealSize, accent, unit, measurer
            )
        }
    } else if (hasSeal && !style.sealFree) {
        drawSeal(style.sealText, area.left + 21f * unit, h - padB * 0.6f, 21f * unit, accent, unit, measurer)
    }

    // 日期：竖排时作左上角竖写题款（旋转 90°），避让角标装饰与左下落款区。
    if (content.showDate && content.dateText.isNotBlank()) {
        val dx = padL * 0.62f
        val dy = padT * 0.5f + if (Decoration.CORNERS in style.decorations) 14f * unit else 0f
        val avail = (sigTop - 10f * unit - dy).coerceAtLeast(20f * unit)
        var dateFontPx = 8.5f * unit
        fun measureDate(px: Float) = measurer.measure(
            AnnotatedString(content.dateText),
            TextStyle(
                fontFamily = fontFamily,
                fontSize = spOf(px),
                color = sub.copy(alpha = 0.85f),
                letterSpacing = spOf(0.8f * unit)
            )
        )
        var dateLayout = measureDate(dateFontPx)
        if (dateLayout.size.width > avail && dateLayout.size.width > 0f) {
            dateFontPx = (dateFontPx * avail / dateLayout.size.width).coerceAtLeast(4.5f * unit)
            dateLayout = measureDate(dateFontPx)
        }
        rotate(90f, Offset(dx, dy)) {
            drawText(dateLayout, topLeft = Offset(dx, dy - dateLayout.size.height / 2f))
        }
    }

    // 分隔线：竖排时作正文与落款之间的短竖线，长度与横排分隔线相当。
    if (hasDivider) {
        val lineX = if (signature.isNotEmpty()) {
            (area.left + fontPx + textLeftEdge) / 2f
        } else {
            textLeftEdge - fontPx * 0.5f
        }
        val cy = area.center.y
        drawLine(
            color = accent.copy(alpha = 0.65f),
            start = Offset(lineX, cy - 20f * unit),
            end = Offset(lineX, cy + 20f * unit),
            strokeWidth = 1.2f * unit
        )
    }
}

private fun DrawScope.drawFooter(
    style: CardStyle,
    content: CardContent,
    area: Rect,
    sub: Color,
    fontFamily: FontFamily,
    unit: Float,
    measurer: TextMeasurer,
    hasSeal: Boolean
) {
    val y = area.bottom + (if (Decoration.DIVIDER in style.decorations) 14f else 6f) * unit
    val smallPx = 11.5f * unit
    val tinyPx = 9.5f * unit
    if (content.showDate && content.dateText.isNotBlank()) {
        val dateLayout = measurer.measure(
            AnnotatedString(content.dateText),
            TextStyle(fontFamily = fontFamily, fontSize = spOf(tinyPx), color = sub.copy(alpha = 0.85f), letterSpacing = spOf(unit))
        )
        drawText(dateLayout, topLeft = Offset(area.left, y + (smallPx - tinyPx) * 0.4f))
    }
    if (!style.vertical && content.signature.isNotBlank()) {
        val sigLayout = measurer.measure(
            AnnotatedString("—— ${content.signature}"),
            TextStyle(fontFamily = fontFamily, fontSize = spOf(smallPx), color = sub)
        )
        val sealAtRight = hasSeal && !style.sealFree
        val rightEdge = if (sealAtRight) area.right - 28f * unit else area.right
        drawText(sigLayout, topLeft = Offset(rightEdge - sigLayout.size.width, y))
    }
}

private fun DrawScope.drawCornerMarks(inset: Float, len: Float, color: Color, stroke: Float, w: Float, h: Float) {
    val c = color.copy(alpha = 0.9f)
    val corners = listOf(
        Offset(inset, inset) to listOf(Offset(inset + len, inset), Offset(inset, inset + len)),
        Offset(w - inset, inset) to listOf(Offset(w - inset - len, inset), Offset(w - inset, inset + len)),
        Offset(inset, h - inset) to listOf(Offset(inset + len, h - inset), Offset(inset, h - inset - len)),
        Offset(w - inset, h - inset) to listOf(Offset(w - inset - len, h - inset), Offset(w - inset, h - inset - len))
    )
    corners.forEach { (origin, ends) ->
        ends.forEach { end -> drawLine(c, origin, end, stroke) }
    }
}

private fun DrawScope.drawPostmark(
    dateText: String,
    cx: Float,
    cy: Float,
    r: Float,
    sub: Color,
    fontFamily: FontFamily,
    unit: Float,
    measurer: TextMeasurer
) {
    val ink = sub.copy(alpha = 0.75f)
    drawCircle(ink, r, Offset(cx, cy), style = Stroke(width = 1.2f * unit))
    drawCircle(ink.copy(alpha = 0.5f), r * 0.82f, Offset(cx, cy), style = Stroke(width = 0.6f * unit))
    val parts = dateText.split(".", "-", "/", "·").filter { it.isNotBlank() }
    val lines = when {
        parts.size >= 3 -> listOf(parts[0], parts[1] + "." + parts[2])
        parts.size == 2 -> parts
        dateText.isNotBlank() -> listOf(dateText.take(8))
        else -> listOf("字笺")
    }
    val fontPx = 6.5f * unit
    lines.forEachIndexed { i, line ->
        val layout = measurer.measure(
            AnnotatedString(line),
            TextStyle(fontFamily = fontFamily, fontSize = spOf(fontPx), color = ink)
        )
        val totalH = lines.size * fontPx * 1.3f
        drawText(
            layout,
            topLeft = Offset(
                cx - layout.size.width / 2f,
                cy - totalH / 2f + i * fontPx * 1.3f
            )
        )
    }
    for (i in 0..2) {
        val y = cy - 6f * unit + i * 6f * unit
        val path = Path().apply {
            moveTo(cx - r - 26f * unit, y)
            var x = cx - r - 26f * unit
            while (x < cx - r - 3f * unit) {
                quadraticBezierTo(x + 3f * unit, y - 2.5f * unit, x + 6f * unit, y)
                x += 6f * unit
            }
        }
        drawPath(path, ink.copy(alpha = 0.6f), style = Stroke(width = 0.9f * unit))
    }
}

private fun DrawScope.drawSeal(
    sealText: String,
    right: Float,
    bottom: Float,
    sizePx: Float,
    accent: Color,
    unit: Float,
    measurer: TextMeasurer
) {
    val cx = right - sizePx / 2
    val cy = bottom - sizePx / 2
    val chars = sealText.ifBlank { "笺" }.take(2)
    rotate(-4f, Offset(cx, cy)) {
        drawRoundRect(
            color = accent.copy(alpha = 0.92f),
            topLeft = Offset(cx - sizePx / 2, cy - sizePx / 2),
            size = Size(sizePx, sizePx),
            cornerRadius = CornerRadius(3f * unit)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.5f),
            topLeft = Offset(cx - sizePx / 2 + 2f * unit, cy - sizePx / 2 + 2f * unit),
            size = Size(sizePx - 4f * unit, sizePx - 4f * unit),
            cornerRadius = CornerRadius(2f * unit),
            style = Stroke(width = 0.7f * unit)
        )
        if (chars.length == 1) {
            val layout = measurer.measure(
                AnnotatedString(chars),
                TextStyle(
                    fontFamily = FontCatalog.of(zijian.app.model.FontKind.KAI),
                    fontSize = spOf(sizePx * 0.62f),
                    color = Color.White
                )
            )
            drawText(
                layout,
                topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f)
            )
        } else {
            chars.forEachIndexed { i, c ->
                val layout = measurer.measure(
                    AnnotatedString(c.toString()),
                    TextStyle(
                        fontFamily = FontCatalog.of(zijian.app.model.FontKind.KAI),
                        fontSize = spOf(sizePx * 0.4f),
                        color = Color.White
                    )
                )
                val oy = cy + (if (i == 0) -sizePx * 0.22f else sizePx * 0.22f)
                drawText(
                    layout,
                    topLeft = Offset(cx - layout.size.width / 2f, oy - layout.size.height / 2f)
                )
            }
        }
    }
}

private fun DrawScope.drawTape(bg2: Color, accent: Color, unit: Float, w: Float) {
    val tapeW = 46f * unit
    val tapeH = 13f * unit
    val color = bg2.copy(alpha = 0.65f)
    rotate(-40f, Offset(10f * unit, 10f * unit)) {
        drawRect(color, topLeft = Offset(10f * unit - tapeW / 2, 10f * unit - tapeH / 2), size = Size(tapeW, tapeH))
        drawRect(
            accent.copy(alpha = 0.18f),
            topLeft = Offset(10f * unit - tapeW / 2, 10f * unit - tapeH / 2),
            size = Size(tapeW, tapeH),
            style = Stroke(width = 0.6f * unit)
        )
    }
    rotate(38f, Offset(w - 12f * unit, 12f * unit)) {
        drawRect(color, topLeft = Offset(w - 12f * unit - tapeW / 2, 12f * unit - tapeH / 2), size = Size(tapeW, tapeH))
    }
}

// ==================== 四季意象 ====================

private fun DrawScope.drawRain(unit: Float, sub: Color, random: Random) {
    val w = size.width
    val h = size.height
    val lean = 3.2f * unit
    repeat(44) {
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h * 0.72f
        val len = (7f + random.nextFloat() * 9f) * unit
        val a = 0.09f + random.nextFloat() * 0.1f
        drawLine(sub.copy(alpha = a), Offset(x, y), Offset(x + lean, y + len), 0.8f * unit)
    }
}

private fun DrawScope.drawWillowLeaf(unit: Float, w: Float, h: Float, random: Random) {
    val green = Color(0xFF7FA86B)
    repeat(10) {
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h
        val len = (8f + random.nextFloat() * 5f) * unit
        val ang = random.nextFloat() * 360f * PI.toFloat() / 180f
        drawPath(lancePath(x, y, ang, len, len * 0.16f), green.copy(alpha = 0.4f))
    }
}

private fun DrawScope.drawPeachBlossom(cx: Float, cy: Float, r: Float, unit: Float) {
    val pink = Color(0xFFF2A0B5)
    for (k in 0..4) {
        val ang = (k * 72f - 90f) * PI.toFloat() / 180f
        drawCircle(pink.copy(alpha = 0.55f), r * 0.5f, Offset(cx + cos(ang) * r * 0.7f, cy + sin(ang) * r * 0.7f))
    }
    for (k in 0..5) {
        val ang = (k * 60f) * PI.toFloat() / 180f
        val tx = cx + cos(ang) * r * 0.45f
        val ty = cy + sin(ang) * r * 0.45f
        drawLine(Color(0xFFD9708C).copy(alpha = 0.7f), Offset(cx, cy), Offset(tx, ty), 0.5f * unit)
        drawCircle(Color(0xFFD9708C).copy(alpha = 0.9f), 0.45f * unit, Offset(tx, ty))
    }
    drawCircle(SunGold.copy(alpha = 0.8f), r * 0.15f, Offset(cx, cy))
}

private fun DrawScope.drawPeach(unit: Float, w: Float, h: Float, random: Random) {
    repeat(4) {
        val x = w * (0.1f + random.nextFloat() * 0.8f)
        val y = h * (0.1f + random.nextFloat() * 0.8f)
        drawPeachBlossom(x, y, (2.6f + random.nextFloat() * 2.6f) * unit, unit)
    }
    val green = Color(0xFF7FA86B)
    repeat(5) {
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h
        val ang = random.nextFloat() * 360f * PI.toFloat() / 180f
        drawPath(lancePath(x, y, ang, 8f * unit, 1.6f * unit), green.copy(alpha = 0.4f))
    }
    repeat(4) {
        drawCircle(
            Color(0xFFF2A0B5).copy(alpha = 0.5f),
            (1f + random.nextFloat() * 1.2f) * unit,
            Offset(random.nextFloat() * w, random.nextFloat() * h)
        )
    }
}

private fun lancePath(cx: Float, cy: Float, ang: Float, len: Float, wid: Float): Path {
    val ca = cos(ang)
    val sa = sin(ang)
    val px = -sa
    val py = ca
    val tipX = cx + ca * len
    val tipY = cy + sa * len
    val m1x = cx + ca * len * 0.45f + px * wid
    val m1y = cy + sa * len * 0.45f + py * wid
    val m2x = cx + ca * len * 0.45f - px * wid
    val m2y = cy + sa * len * 0.45f - py * wid
    return Path().apply {
        moveTo(cx, cy)
        quadraticBezierTo(m1x, m1y, tipX, tipY)
        quadraticBezierTo(m2x, m2y, cx, cy)
        close()
    }
}

private val SunGold = Color(0xFFE9B85C)
private val MoonWhite = Color(0xFFF1E7C8)
private val MapleRed = Color(0xFFB54A32)
private val GinkgoGold = Color(0xFFD9A441)
private val ChrysGold = Color(0xFFD2A64A)
private val ChrysCore = Color(0xFFB8822C)
private val PlumPink = Color(0xFFE5798B)
private val LanternRed = Color(0xFFC8402F)

private fun DrawScope.drawSun(unit: Float, w: Float, h: Float, color: Color = SunGold) {
    val cx = w * 0.8f
    val cy = h * 0.16f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.35f), Color.Transparent),
            center = Offset(cx, cy),
            radius = 42f * unit
        ),
        radius = 42f * unit,
        center = Offset(cx, cy)
    )
    drawCircle(color.copy(alpha = 0.8f), 12f * unit, Offset(cx, cy))
}

private fun DrawScope.drawLotus(bg2: Color, unit: Float, w: Float, h: Float) {
    val lx = w * 0.24f
    val ly = h * 0.9f
    val lr = 15f * unit
    drawArc(bg2.copy(alpha = 0.3f), 40f, 300f, true, Offset(lx - lr, ly - lr), Size(lr * 2f, lr * 2f))
    for (k in 0..5) {
        val ang = (40f + k * 50f) * PI.toFloat() / 180f
        drawLine(bg2.copy(alpha = 0.35f), Offset(lx, ly), Offset(lx + cos(ang) * lr * 0.9f, ly + sin(ang) * lr * 0.9f), 0.7f * unit)
    }
    val fx = w * 0.72f
    val fy = h * 0.86f
    for (k in -2..2) {
        rotate(k * 24f, Offset(fx, fy)) {
            drawOval(PlumPink.copy(alpha = 0.45f), Offset(fx - 2.4f * unit, fy - 10f * unit), Size(4.8f * unit, 10f * unit))
        }
    }
    drawCircle(SunGold.copy(alpha = 0.8f), 1.6f * unit, Offset(fx, fy - 1.5f * unit))
    for (k in -1..1) {
        rotate(k * 26f, Offset(w * 0.55f, h * 0.92f)) {
            drawOval(PlumPink.copy(alpha = 0.35f), Offset(w * 0.55f - 1.6f * unit, h * 0.92f - 6.5f * unit), Size(3.2f * unit, 6.5f * unit))
        }
    }
    drawCircle(SunGold.copy(alpha = 0.7f), 1f * unit, Offset(w * 0.55f, h * 0.92f - 1f * unit))
    drawCircle(PlumPink.copy(alpha = 0.4f), 2.2f * unit, Offset(w * 0.86f, h * 0.93f))
}

private fun DrawScope.drawMaple(unit: Float, w: Float, h: Float, random: Random) {
    val cols = listOf(MapleRed, Color(0xFFD08A3E), GinkgoGold)
    repeat(8) {
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h
        val len = (9f + random.nextFloat() * 6f) * unit
        val ang = random.nextFloat() * 360f * PI.toFloat() / 180f
        val c = cols[random.nextInt(cols.size)]
        drawPath(lancePath(x, y, ang, len, len * 0.32f), c.copy(alpha = 0.5f))
        val ca = cos(ang)
        val sa = sin(ang)
        drawLine(c.copy(alpha = 0.6f), Offset(x, y), Offset(x + ca * len * 0.9f, y + sa * len * 0.9f), 0.6f * unit)
        drawLine(c.copy(alpha = 0.5f), Offset(x, y), Offset(x - ca * len * 0.25f, y - sa * len * 0.25f), 0.7f * unit)
    }
}

private fun DrawScope.drawGinkgo(unit: Float, w: Float, h: Float, random: Random) {
    repeat(7) {
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h
        val s = (5f + random.nextFloat() * 3f) * unit
        val rot = random.nextFloat() * 360f
        rotate(rot, Offset(x, y)) {
            drawArc(GinkgoGold.copy(alpha = 0.45f), 185f, 80f, true, Offset(x - s, y - s * 0.8f), Size(2f * s, 1.6f * s))
            drawArc(GinkgoGold.copy(alpha = 0.45f), 275f, 80f, true, Offset(x - s, y - s * 0.8f), Size(2f * s, 1.6f * s))
            drawLine(GinkgoGold.copy(alpha = 0.4f), Offset(x, y), Offset(x, y + s * 0.8f), 0.8f * unit)
        }
    }
}

private fun DrawScope.drawMoon(unit: Float, w: Float, h: Float) {
    val cx = w * 0.82f
    val cy = h * 0.14f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(MoonWhite.copy(alpha = 0.3f), Color.Transparent),
            center = Offset(cx, cy),
            radius = 34f * unit
        ),
        radius = 34f * unit,
        center = Offset(cx, cy)
    )
    drawCircle(MoonWhite.copy(alpha = 0.88f), 10f * unit, Offset(cx, cy))
}

private fun DrawScope.drawWane(unit: Float, w: Float, h: Float) {
    val cx = w * 0.84f
    val cy = h * 0.15f
    val r = 10f * unit
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(MoonWhite.copy(alpha = 0.2f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 3f
        ),
        radius = r * 3f,
        center = Offset(cx, cy)
    )
    translate(cx, cy) {
        val cres = Path().apply {
            val steps = 24
            for (i in 0..steps) {
                val ang = (-90f + 180f * i / steps) * PI.toFloat() / 180f
                val px = cos(ang) * r
                val py = sin(ang) * r
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            quadraticBezierTo(r * 0.45f, r * 0.4f, r * 0.42f, 0f)
            quadraticBezierTo(r * 0.45f, -r * 0.4f, 0f, -r)
            close()
        }
        drawPath(cres, MoonWhite.copy(alpha = 0.85f))
    }
}

private fun DrawScope.drawGeese(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    val startX = w * (0.12f + random.nextFloat() * 0.3f)
    val startY = h * (0.12f + random.nextFloat() * 0.15f)
    val step = 13f * unit
    repeat(5) { i ->
        val x = startX + i * step
        val y = startY + abs(i - 2f) * step * 0.45f
        val s = 2.6f * unit
        drawLine(sub.copy(alpha = 0.5f), Offset(x - s, y), Offset(x, y - s * 0.6f), 1.2f * unit)
        drawLine(sub.copy(alpha = 0.5f), Offset(x, y - s * 0.6f), Offset(x + s, y), 1.2f * unit)
    }
}

private fun DrawScope.drawSnow(unit: Float, w: Float, h: Float, random: Random) {
    repeat(22) {
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h
        drawCircle(
            Color.White.copy(alpha = 0.2f + random.nextFloat() * 0.35f),
            (0.7f + random.nextFloat() * 1.3f) * unit,
            Offset(x, y)
        )
    }
    repeat(2) {
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h * 0.8f
        val r = 2.6f * unit
        for (k in 0..2) {
            val ang = k * PI.toFloat() / 3f
            drawLine(
                Color.White.copy(alpha = 0.45f),
                Offset(x - cos(ang) * r, y - sin(ang) * r),
                Offset(x + cos(ang) * r, y + sin(ang) * r),
                0.8f * unit
            )
        }
    }
}

private fun DrawScope.drawPlumBlossom(cx: Float, cy: Float, r: Float, unit: Float) {
    for (k in 0..4) {
        val ang = (k * 72f - 90f) * PI.toFloat() / 180f
        drawCircle(PlumPink.copy(alpha = 0.5f), r * 0.52f, Offset(cx + cos(ang) * r * 0.72f, cy + sin(ang) * r * 0.72f))
    }
    for (k in 0..5) {
        val ang = (k * 60f) * PI.toFloat() / 180f
        val tx = cx + cos(ang) * r * 0.5f
        val ty = cy + sin(ang) * r * 0.5f
        drawLine(SunGold.copy(alpha = 0.7f), Offset(cx, cy), Offset(tx, ty), 0.6f * unit)
        drawCircle(SunGold.copy(alpha = 0.9f), 0.5f * unit, Offset(tx, ty))
    }
    drawCircle(SunGold.copy(alpha = 0.85f), r * 0.16f, Offset(cx, cy))
}

private fun DrawScope.drawPlum(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    repeat(5) {
        val x = w * (0.08f + random.nextFloat() * 0.84f)
        val y = h * (0.08f + random.nextFloat() * 0.84f)
        drawPlumBlossom(x, y, (2.6f + random.nextFloat() * 2.6f) * unit, unit)
    }
    repeat(6) {
        drawCircle(
            PlumPink.copy(alpha = 0.55f),
            (1.2f + random.nextFloat() * 1.2f) * unit,
            Offset(random.nextFloat() * w, random.nextFloat() * h)
        )
    }
}

private fun DrawScope.drawBoat(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    val ink = sub.copy(alpha = 0.5f)
    val waterY = h * 0.84f
    val cx = w * (0.3f + random.nextFloat() * 0.4f)
    val bw = 34f * unit
    for (i in 0..2) {
        val my = waterY - (10f + i * 7f) * unit
        val mw = w * (0.4f + random.nextFloat() * 0.35f)
        val mx = random.nextFloat() * (w - mw)
        drawRoundRect(Color.White.copy(alpha = 0.05f), Offset(mx, my), Size(mw, 3f * unit), CornerRadius(1.5f * unit))
    }
    val hull = Path().apply {
        moveTo(cx - bw, waterY - 3f * unit)
        quadraticBezierTo(cx, waterY + 4f * unit, cx + bw, waterY - 3f * unit)
        quadraticBezierTo(cx + bw * 0.8f, waterY - 1f * unit, cx + bw * 0.6f, waterY - 1.5f * unit)
        lineTo(cx - bw * 0.6f, waterY - 1.5f * unit)
        quadraticBezierTo(cx - bw * 0.8f, waterY - 1f * unit, cx - bw, waterY - 3f * unit)
        close()
    }
    drawPath(hull, ink.copy(alpha = 0.55f))
    val canopy = Path().apply {
        moveTo(cx - bw * 0.35f, waterY - 2f * unit)
        quadraticBezierTo(cx, waterY - 12f * unit, cx + bw * 0.35f, waterY - 2f * unit)
        close()
    }
    drawPath(canopy, ink.copy(alpha = 0.35f))
    drawCircle(ink.copy(alpha = 0.6f), 1.6f * unit, Offset(cx + bw * 0.6f, waterY - 6f * unit))
    drawLine(ink.copy(alpha = 0.5f), Offset(cx + bw * 0.6f, waterY - 5f * unit), Offset(cx + bw * 0.6f, waterY - 2f * unit), 1.2f * unit)
    drawLine(ink.copy(alpha = 0.4f), Offset(cx + bw * 0.7f, waterY - 8f * unit), Offset(cx + bw * 1.1f, waterY + 2f * unit), 0.9f * unit)
    val refl = Path().apply {
        moveTo(cx - bw * 0.7f, waterY + 5f * unit)
        quadraticBezierTo(cx, waterY + 9f * unit, cx + bw * 0.7f, waterY + 5f * unit)
    }
    drawPath(refl, ink.copy(alpha = 0.15f), style = Stroke(1.1f * unit))
    for (i in 0..1) {
        val wy = waterY + (6f + i * 5f) * unit
        drawLine(ink.copy(alpha = 0.2f - i * 0.07f), Offset(w * 0.1f, wy), Offset(w * 0.9f, wy), 0.9f * unit)
    }
}

private fun DrawScope.drawMist(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    repeat(4) {
        val y = h * (0.25f + random.nextFloat() * 0.58f)
        val bw = w * (0.4f + random.nextFloat() * 0.4f)
        val bx = random.nextFloat() * (w - bw)
        drawRoundRect(
            sub.copy(alpha = 0.05f + random.nextFloat() * 0.04f),
            Offset(bx, y), Size(bw, 4.5f * unit), CornerRadius(2.25f * unit)
        )
    }
}

// ==================== 国风意象 ====================

private fun DrawScope.drawCloud(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    val ink = sub.copy(alpha = 0.45f)
    val stroke = Stroke(width = 1.3f * unit, cap = StrokeCap.Round)
    val bx = w * 0.16f
    val by = h * (0.16f + random.nextFloat() * 0.06f)
    val barW = w * (0.4f + random.nextFloat() * 0.14f)
    val barH = 7f * unit
    val capR = barH / 2
    val scroll = Path().apply {
        moveTo(bx + barW, by)
        lineTo(bx + capR, by)
        quadraticBezierTo(bx, by, bx, by + capR)
        quadraticBezierTo(bx, by + barH, bx + capR, by + barH)
        lineTo(bx + barW * 0.82f, by + barH)
    }
    drawPath(scroll, ink, style = stroke)
    for (cluster in 0..1) {
        val ccx = bx + barW * (0.3f + cluster * 0.4f)
        for (k in 0..3) {
            val r = (6f - k * 1.4f) * unit
            drawArc(ink, 180f, 180f, false, Offset(ccx - r, by - r), Size(r * 2f, r * 2f), style = stroke)
        }
    }
    drawLine(ink, Offset(bx - barW * 0.25f, by + barH + 4f * unit), Offset(bx + barW * 0.9f, by + barH + 4f * unit), 1.2f * unit)
}

private fun DrawScope.drawFan(sub: Color, bg2: Color, unit: Float, w: Float, h: Float) {
    val cx = w * 0.8f
    val cy = h * 0.86f
    val r = 22f * unit
    drawArc(bg2.copy(alpha = 0.2f), -150f, 120f, true, Offset(cx - r, cy - r), Size(r * 2f, r * 2f))
    drawArc(sub.copy(alpha = 0.5f), -150f, 120f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(1.2f * unit))
    var a = -150f
    while (a <= -30f) {
        val rad = a * PI.toFloat() / 180f
        val guard = (a == -150f || a == -30f)
        drawLine(
            sub.copy(alpha = if (guard) 0.5f else 0.22f),
            Offset(cx, cy), Offset(cx + cos(rad) * r, cy + sin(rad) * r),
            (if (guard) 1.4f else 0.7f) * unit
        )
        a += 15f
    }
    drawCircle(sub.copy(alpha = 0.6f), 1.6f * unit, Offset(cx, cy))
}

private fun DrawScope.drawLantern(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    // 三盏灯笼散落卡面：圆纱灯、六角宫灯、竖长筒灯各一盏，三款造型互不重复
    repeat(3) { idx ->
        val cx = w * (0.12f + random.nextFloat() * 0.76f)
        val cy = h * (0.12f + random.nextFloat() * 0.6f)
        val k = 0.82f + random.nextFloat() * 0.36f
        // 朝向随机倾斜，收在小角度，穗子始终下垂
        val tilt = (random.nextFloat() - 0.5f) * 32f
        val style = idx % 3
        translate(cx, cy) {
            rotate(tilt) {
                when (style) {
                    0 -> lanternRound(sub, unit * k)
                    1 -> lanternHex(sub, unit * k)
                    else -> lanternSquare(sub, unit * k)
                }
            }
        }
    }
}

/** 样式一：圆纱灯——鼓腹圆身、顶箍底箍、三道经线、提梁与短流苏。 */
private fun DrawScope.lanternRound(sub: Color, u: Float) {
    val rw = 8.6f * u
    val rh = 9.6f * u
    // 提梁与钩环
    drawLine(sub.copy(alpha = 0.4f), Offset(0f, -rh - 5.6f * u), Offset(0f, -rh - 1.2f * u), 0.7f * u, cap = StrokeCap.Round)
    drawArc(sub.copy(alpha = 0.45f), 0f, 300f, false, Offset(-1.5f * u, -rh - 8.6f * u), Size(3f * u, 3f * u), style = Stroke(0.6f * u))
    // 灯身
    drawOval(LanternRed.copy(alpha = 0.4f), Offset(-rw, -rh), Size(rw * 2f, rh * 2f))
    drawOval(LanternRed.copy(alpha = 0.52f), Offset(-rw, -rh), Size(rw * 2f, rh * 2f), style = Stroke(0.9f * u))
    // 顶箍 / 底箍
    drawRoundRect(sub.copy(alpha = 0.5f), Offset(-rw * 0.58f, -rh - 1.3f * u), Size(rw * 1.16f, 2.1f * u), CornerRadius(0.7f * u))
    drawRoundRect(sub.copy(alpha = 0.5f), Offset(-rw * 0.46f, rh - 1.1f * u), Size(rw * 0.92f, 1.9f * u), CornerRadius(0.6f * u))
    // 经线：中间直、两侧内收
    for (i in -1..1) {
        val x = i * rw * 0.5f
        val bow = i * 1.6f * u
        val rib = Path().apply {
            moveTo(x, -rh + 1.6f * u)
            quadraticBezierTo(x + bow, 0f, x, rh - 1.6f * u)
        }
        drawPath(rib, sub.copy(alpha = 0.22f), style = Stroke(0.65f * u))
    }
    // 流苏
    drawLine(LanternRed.copy(alpha = 0.5f), Offset(0f, rh + 0.6f * u), Offset(0f, rh + 4.4f * u), 0.7f * u)
    drawCircle(sub.copy(alpha = 0.4f), 0.6f * u, Offset(0f, rh + 4.8f * u))
    for (i in -1..1) {
        val tail = Path().apply {
            moveTo(0f, rh + 5.2f * u)
            quadraticBezierTo(i * 1.6f * u, rh + 6.6f * u, i * 1.1f * u, rh + 8.2f * u)
        }
        drawPath(tail, LanternRed.copy(alpha = 0.35f), style = Stroke(0.5f * u, cap = StrokeCap.Round))
    }
}

/** 样式二：六角宫灯——飞檐顶盖、带竖棱的灯箱、底盖与三缕穗。 */
private fun DrawScope.lanternHex(sub: Color, u: Float) {
    val tw = 7.4f * u
    val bh = 8.6f * u
    // 提梁与钩环
    drawLine(sub.copy(alpha = 0.4f), Offset(0f, -bh - 9.4f * u), Offset(0f, -bh - 6.6f * u), 0.7f * u, cap = StrokeCap.Round)
    drawArc(sub.copy(alpha = 0.45f), 0f, 300f, false, Offset(-1.5f * u, -bh - 11.9f * u), Size(3f * u, 3f * u), style = Stroke(0.6f * u))
    // 飞檐顶盖
    val roof = Path().apply {
        moveTo(-tw * 0.86f, -bh - 6f * u)
        lineTo(-tw * 1.42f, -bh - 2.2f * u)
        quadraticBezierTo(-tw * 1.5f, -bh - 1.1f * u, -tw * 1.2f, -bh - 1.2f * u)
        lineTo(-tw * 1.1f, -bh - 1.2f * u)
        lineTo(-tw * 1.1f, -bh - 0.3f * u)
        lineTo(tw * 1.1f, -bh - 0.3f * u)
        lineTo(tw * 1.1f, -bh - 1.2f * u)
        lineTo(tw * 1.2f, -bh - 1.2f * u)
        quadraticBezierTo(tw * 1.5f, -bh - 1.1f * u, tw * 1.42f, -bh - 2.2f * u)
        lineTo(tw * 0.86f, -bh - 6f * u)
        close()
    }
    drawPath(roof, sub.copy(alpha = 0.1f))
    drawPath(roof, sub.copy(alpha = 0.5f), style = Stroke(0.8f * u))
    // 檐脊描一道暖金，和圆纱灯拉开辨识度
    drawLine(SunGold.copy(alpha = 0.4f), Offset(-tw * 0.86f, -bh - 6f * u), Offset(tw * 0.86f, -bh - 6f * u), 0.7f * u)
    drawCircle(SunGold.copy(alpha = 0.45f), 0.5f * u, Offset(-tw * 1.31f, -bh - 1.5f * u))
    drawCircle(SunGold.copy(alpha = 0.45f), 0.5f * u, Offset(tw * 1.31f, -bh - 1.5f * u))
    // 灯箱：上略收下略放
    val box = Path().apply {
        moveTo(-tw, -bh)
        lineTo(tw, -bh)
        lineTo(tw * 0.92f, bh)
        lineTo(-tw * 0.92f, bh)
        close()
    }
    drawPath(box, LanternRed.copy(alpha = 0.4f))
    drawPath(box, LanternRed.copy(alpha = 0.52f), style = Stroke(0.85f * u))
    // 竖棱五道（含两侧面转折）
    for (i in -2..2) {
        val t = i / 2f
        val xt = tw * t
        val xb = tw * 0.92f * t
        drawLine(sub.copy(alpha = 0.24f), Offset(xt, -bh + 0.6f * u), Offset(xb, bh - 0.5f * u), 0.6f * u)
    }
    // 底盖
    drawRoundRect(sub.copy(alpha = 0.5f), Offset(-tw * 0.94f, bh - 0.9f * u), Size(tw * 1.88f, 1.8f * u), CornerRadius(0.5f * u))
    // 三缕穗
    drawCircle(sub.copy(alpha = 0.4f), 0.55f * u, Offset(0f, bh + 1.4f * u))
    for (i in -1..1) {
        val tail = Path().apply {
            moveTo(0f, bh + 1.8f * u)
            quadraticBezierTo(i * 1.8f * u, bh + 3.4f * u, i * 1.2f * u, bh + 5.6f * u)
        }
        drawPath(tail, LanternRed.copy(alpha = 0.35f), style = Stroke(0.5f * u, cap = StrokeCap.Round))
    }
}

/** 样式三：方形宫灯——正方灯箱、回纹双线边框、中心菱形团花、方顶盖与底托，轮廓方正，与前两款区分明显。 */
private fun DrawScope.lanternSquare(sub: Color, u: Float) {
    val sw = 8.2f * u
    // 提梁与钩环
    drawLine(sub.copy(alpha = 0.4f), Offset(0f, -sw - 5.6f * u), Offset(0f, -sw - 1.2f * u), 0.7f * u, cap = StrokeCap.Round)
    drawArc(sub.copy(alpha = 0.45f), 0f, 300f, false, Offset(-1.5f * u, -sw - 8.6f * u), Size(3f * u, 3f * u), style = Stroke(0.6f * u))
    // 方顶盖（带檐板与两端装饰点）
    drawRect(sub.copy(alpha = 0.14f), Offset(-sw * 1.2f, -sw - 3.4f * u), Size(sw * 2.4f, 2.6f * u))
    drawRect(sub.copy(alpha = 0.5f), Offset(-sw * 1.2f, -sw - 3.4f * u), Size(sw * 2.4f, 2.6f * u), style = Stroke(0.8f * u))
    for (i in listOf(-1f, 1f)) {
        drawCircle(sub.copy(alpha = 0.4f), 0.55f * u, Offset(i * sw * 1.22f, -sw - 2.1f * u))
    }
    // 灯箱：正方
    drawRect(LanternRed.copy(alpha = 0.38f), Offset(-sw, -sw), Size(sw * 2f, sw * 2f))
    drawRect(LanternRed.copy(alpha = 0.52f), Offset(-sw, -sw), Size(sw * 2f, sw * 2f), style = Stroke(0.9f * u))
    // 回纹双线内框
    val inset = 1.8f * u
    drawRect(
        sub.copy(alpha = 0.3f),
        Offset(-sw + inset, -sw + inset),
        Size((sw - inset) * 2f, (sw - inset) * 2f),
        style = Stroke(0.55f * u)
    )
    // 中心菱形团花 + 金蕊
    val d = sw * 0.42f
    val diamond = Path().apply {
        moveTo(0f, -d)
        lineTo(d, 0f)
        lineTo(0f, d)
        lineTo(-d, 0f)
        close()
    }
    drawPath(diamond, sub.copy(alpha = 0.3f), style = Stroke(0.55f * u))
    drawCircle(SunGold.copy(alpha = 0.4f), d * 0.32f, Offset(0f, 0f))
    // 底托与主穗
    drawRect(sub.copy(alpha = 0.5f), Offset(-sw * 0.86f, sw - 0.4f * u), Size(sw * 1.72f, 1.8f * u))
    drawCircle(sub.copy(alpha = 0.4f), 0.55f * u, Offset(0f, sw + 2.2f * u))
    for (i in -1..1) {
        val tail = Path().apply {
            moveTo(0f, sw + 2.6f * u)
            quadraticBezierTo(i * 1.6f * u, sw + 4.6f * u, i * 1.2f * u, sw + 7.2f * u)
        }
        drawPath(tail, LanternRed.copy(alpha = 0.35f), style = Stroke(0.5f * u, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawKnot(accent: Color, unit: Float, w: Float, h: Float) {
    val cx = w * 0.15f
    val cy = h * 0.8f
    val s = 9f * unit
    rotate(45f, Offset(cx, cy)) {
        drawRect(accent.copy(alpha = 0.5f), Offset(cx - s, cy - s), Size(s * 2f, s * 2f), style = Stroke(width = 1.4f * unit))
        drawRect(accent.copy(alpha = 0.3f), Offset(cx - s * 0.55f, cy - s * 0.55f), Size(s * 1.1f, s * 1.1f), style = Stroke(width = 1.1f * unit))
    }
    drawCircle(accent.copy(alpha = 0.45f), 2f * unit, Offset(cx, cy))
    for (k in -1..1) {
        drawLine(
            accent.copy(alpha = 0.4f),
            Offset(cx + k * 2.5f * unit, cy + s * 1.5f),
            Offset(cx + k * 3.5f * unit, cy + s * 1.5f + 7f * unit),
            0.9f * unit
        )
    }
}

private fun DrawScope.drawLandscape(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    val baseY = h * 0.86f
    val peaks = Path().apply {
        moveTo(w * 0.08f, baseY)
        val n = 4
        for (i in 0 until n) {
            val px = w * (0.08f + 0.84f * (i + 0.5f) / n)
            val ph = (8f + random.nextFloat() * 14f) * unit
            lineTo(px, baseY - ph)
            lineTo(w * (0.08f + 0.84f * (i + 1f) / n), baseY - ph * 0.25f)
        }
        lineTo(w * 0.92f, baseY)
        close()
    }
    drawPath(peaks, sub.copy(alpha = 0.2f))
    for (i in 0..2) {
        val wy = baseY + (3f + i * 4f) * unit
        val water = Path().apply {
            moveTo(w * 0.1f, wy)
            var x = w * 0.1f
            while (x < w * 0.9f) {
                quadraticBezierTo(x + 6f * unit, wy - 1.6f * unit, x + 12f * unit, wy)
                x += 12f * unit
            }
        }
        drawPath(water, sub.copy(alpha = 0.25f - i * 0.07f), style = Stroke(width = 0.9f * unit))
    }
}

private fun DrawScope.drawSurf(accent: Color, sub: Color, unit: Float, w: Float, h: Float) {
    val ink = sub.copy(alpha = 0.4f)
    val bx = w * 0.7f
    val by = h * 0.9f
    val body = Path().apply {
        moveTo(w * 0.4f, by + 4f * unit)
        quadraticBezierTo(bx - 6f * unit, by - 2f * unit, bx, by - 14f * unit)
        quadraticBezierTo(bx + 2f * unit, by - 20f * unit, bx + 8f * unit, by - 18f * unit)
    }
    drawPath(body, ink, style = Stroke(1.6f * unit, cap = StrokeCap.Round))
    val spiral = Path().apply {
        var first = true
        var t = 0f
        while (t <= 1f) {
            val r = 6f * unit * (1f - 0.8f * t)
            val ang = t * 2.2f * PI.toFloat() + PI.toFloat()
            val px = bx + 8f * unit + cos(ang) * r
            val py = by - 18f * unit + sin(ang) * r
            if (first) { moveTo(px, py); first = false } else lineTo(px, py)
            t += 0.05f
        }
    }
    drawPath(spiral, ink, style = Stroke(1.3f * unit, cap = StrokeCap.Round))
    drawCircle(Color.White.copy(alpha = 0.4f), 1.4f * unit, Offset(bx + 12f * unit, by - 14f * unit))
    drawCircle(Color.White.copy(alpha = 0.3f), 1f * unit, Offset(bx + 15f * unit, by - 10f * unit))
    drawCircle(Color.White.copy(alpha = 0.25f), 0.8f * unit, Offset(bx + 10f * unit, by - 8f * unit))
    drawLine(ink.copy(alpha = 0.3f), Offset(w * 0.35f, by + 4f * unit), Offset(w * 0.9f, by + 4f * unit), 1f * unit)
}

// ==================== 田园生灵 ====================

private val KoiRed = Color(0xFFD06A52)

private fun DrawScope.drawBird(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    val ink = sub.copy(alpha = 0.55f)
    repeat(3) { i ->
        val cx = w * (0.2f + random.nextFloat() * 0.6f)
        val cy = h * (0.12f + random.nextFloat() * 0.3f)
        val s = (5f + random.nextFloat() * 6f) * unit
        val bird = Path().apply {
            moveTo(-s, -s * 0.4f)
            quadraticBezierTo(-s * 0.4f, -s * 0.05f, 0f, 0f)
            quadraticBezierTo(s * 0.4f, -s * 0.05f, s, -s * 0.4f)
            quadraticBezierTo(s * 0.45f, s * 0.12f, 0f, s * 0.2f)
            quadraticBezierTo(-s * 0.45f, s * 0.12f, -s, -s * 0.4f)
            close()
        }
        translate(cx, cy) { rotate((random.nextFloat() - 0.5f) * 20f) { drawPath(bird, ink) } }
    }
}

private fun DrawScope.drawKoi(unit: Float, w: Float, h: Float, random: Random) {
    val cx = w * (0.25f + random.nextFloat() * 0.5f)
    val cy = h * (0.74f + random.nextFloat() * 0.16f)
    val tilt = (random.nextFloat() - 0.5f) * 40f
    translate(cx, cy) {
        rotate(tilt) {
            drawOval(
                KoiRed.copy(alpha = 0.55f),
                Offset(-10f * unit, -3.6f * unit),
                Size(20f * unit, 7.2f * unit)
            )
            val tail = Path().apply {
                moveTo(9f * unit, 0f)
                quadraticBezierTo(13f * unit, -1f * unit, 15f * unit, -4f * unit)
                quadraticBezierTo(13.5f * unit, 0f, 15f * unit, 4f * unit)
                quadraticBezierTo(13f * unit, 1f * unit, 9f * unit, 0f)
                close()
            }
            drawPath(tail, KoiRed.copy(alpha = 0.4f))
            drawCircle(Color.White.copy(alpha = 0.6f), 1.6f * unit, Offset(-2f * unit, -0.8f * unit))
            drawCircle(Color.White.copy(alpha = 0.5f), 1.1f * unit, Offset(3f * unit, 0.6f * unit))
            drawCircle(Color(0xFF2B2620).copy(alpha = 0.7f), 0.6f * unit, Offset(-8.2f * unit, -0.6f * unit))
        }
    }
    val ripple = Path().apply {
        moveTo(cx - 16f * unit, cy - 6f * unit)
        quadraticBezierTo(cx - 10f * unit, cy - 8f * unit, cx - 4f * unit, cy - 6f * unit)
        quadraticBezierTo(cx + 2f * unit, cy - 4f * unit, cx + 8f * unit, cy - 6f * unit)
    }
    drawPath(ripple, Color.White.copy(alpha = 0.25f), style = Stroke(width = 0.8f * unit, cap = StrokeCap.Round))
}

private fun DrawScope.drawCat(sub: Color, unit: Float, w: Float, h: Float) {
    val cx = w * 0.78f
    val cy = h * 0.86f
    val ink = sub.copy(alpha = 0.45f)
    drawOval(ink.copy(alpha = 0.28f), Offset(cx - 13f * unit, cy - 7f * unit), Size(26f * unit, 11f * unit))
    drawCircle(ink.copy(alpha = 0.4f), 5.2f * unit, Offset(cx - 9f * unit, cy - 3.5f * unit))
    val ears = Path().apply {
        moveTo(cx - 13f * unit, cy - 6.5f * unit)
        lineTo(cx - 11.5f * unit, cy - 10f * unit)
        lineTo(cx - 9.5f * unit, cy - 7.2f * unit)
        moveTo(cx - 8.2f * unit, cy - 7.2f * unit)
        lineTo(cx - 6.5f * unit, cy - 10f * unit)
        lineTo(cx - 5.2f * unit, cy - 6.5f * unit)
    }
    drawPath(ears, ink, style = Stroke(width = 1.2f * unit, cap = StrokeCap.Round))
    val tail = Path().apply {
        moveTo(cx + 12f * unit, cy - 1f * unit)
        quadraticBezierTo(cx + 4f * unit, cy + 7f * unit, cx - 4f * unit, cy + 3.5f * unit)
    }
    drawPath(tail, ink, style = Stroke(width = 1.6f * unit, cap = StrokeCap.Round))
    drawArc(
        ink, 20f, 140f, false,
        Offset(cx - 12f * unit, cy - 5.5f * unit), Size(6f * unit, 4f * unit),
        style = Stroke(width = 0.8f * unit)
    )
}

private fun DrawScope.drawDog(sub: Color, unit: Float, w: Float, h: Float) {
    val cx = w * 0.2f
    val cy = h * 0.86f
    val ink = sub.copy(alpha = 0.45f)
    drawRoundRect(
        ink.copy(alpha = 0.3f),
        Offset(cx - 9f * unit, cy - 8f * unit), Size(18f * unit, 8f * unit),
        CornerRadius(3f * unit)
    )
    drawCircle(ink.copy(alpha = 0.4f), 4.5f * unit, Offset(cx + 10f * unit, cy - 9f * unit))
    val muzzle = Path().apply {
        moveTo(cx + 13.5f * unit, cy - 9.5f * unit)
        lineTo(cx + 16.5f * unit, cy - 8f * unit)
        lineTo(cx + 13.5f * unit, cy - 7f * unit)
        close()
    }
    drawPath(muzzle, ink.copy(alpha = 0.4f))
    val ear = Path().apply {
        moveTo(cx + 9f * unit, cy - 12.5f * unit)
        quadraticBezierTo(cx + 7f * unit, cy - 11f * unit, cx + 8f * unit, cy - 8.5f * unit)
    }
    drawPath(ear, ink, style = Stroke(width = 1.2f * unit, cap = StrokeCap.Round))
    for (k in 0..3) {
        val lx = cx - 6.5f * unit + k * 4.6f * unit
        drawLine(ink, Offset(lx, cy), Offset(lx, cy + 4f * unit), 1.2f * unit)
    }
    val tail = Path().apply {
        moveTo(cx - 9f * unit, cy - 7f * unit)
        quadraticBezierTo(cx - 13f * unit, cy - 9f * unit, cx - 12.5f * unit, cy - 13f * unit)
    }
    drawPath(tail, ink, style = Stroke(width = 1.3f * unit, cap = StrokeCap.Round))
}

/** 秋菊：与梅韵、桃花同法，散点式在卡面各处点缀重瓣菊与飘瓣，不做成一条枝上的图标。 */
private fun DrawScope.drawChrysanthemum(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    // 五朵菊花随机散落，大小、朝向各异
    repeat(5) {
        val x = w * (0.1f + random.nextFloat() * 0.8f)
        val y = h * (0.1f + random.nextFloat() * 0.8f)
        chrysanthemumBloom(x, y, (3.2f + random.nextFloat() * 2.6f) * unit, unit, random.nextFloat() * 72f)
    }
    // 零散飘落的花瓣
    repeat(7) {
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h
        val ang = random.nextFloat() * 360f * PI.toFloat() / 180f
        val len = (2.4f + random.nextFloat() * 2.2f) * unit
        val ca = cos(ang)
        val sa = sin(ang)
        val petal = Path().apply {
            moveTo(x, y)
            quadraticBezierTo(
                x + ca * len * 0.55f - sa * len * 0.26f,
                y + sa * len * 0.55f + ca * len * 0.26f,
                x + ca * len, y + sa * len
            )
            quadraticBezierTo(
                x + ca * len * 0.55f - sa * len * 0.04f,
                y + sa * len * 0.55f + ca * len * 0.04f,
                x - ca * len * 0.1f, y - sa * len * 0.1f
            )
        }
        drawPath(petal, ChrysGold.copy(alpha = 0.28f + random.nextFloat() * 0.14f), style = Stroke(0.45f * unit, cap = StrokeCap.Round))
    }
    // 碎金蕊点
    repeat(4) {
        drawCircle(ChrysGold.copy(alpha = 0.35f), (0.9f + random.nextFloat() * 1.1f) * unit, Offset(random.nextFloat() * w, random.nextFloat() * h))
    }
}

/** 一朵重瓣菊：三层花瓣由长到短逐层收，瓣端微卷，中心一点金蕊。 */
private fun DrawScope.chrysanthemumBloom(cx: Float, cy: Float, r: Float, unit: Float, phase: Float) {
    for (layer in 0..2) {
        val count = when (layer) {
            0 -> 11
            1 -> 8
            else -> 5
        }
        val lr = r * (1f - layer * 0.3f)
        for (k in 0 until count) {
            val a = (phase + (if (layer == 1) 180f / count else 0f) + 360f * k / count) * PI.toFloat() / 180f
            val ca = cos(a)
            val sa = sin(a)
            val tipX = cx + ca * lr
            val tipY = cy + sa * lr
            val hookX = tipX - sa * lr * 0.22f
            val hookY = tipY + ca * lr * 0.22f
            val petal = Path().apply {
                moveTo(cx + ca * r * 0.12f, cy + sa * r * 0.12f)
                quadraticBezierTo(
                    cx + ca * lr * 0.62f - sa * lr * 0.2f,
                    cy + sa * lr * 0.62f + ca * lr * 0.2f,
                    tipX, tipY
                )
                quadraticBezierTo(
                    tipX - ca * lr * 0.1f,
                    tipY - sa * lr * 0.1f,
                    hookX, hookY
                )
            }
            drawPath(
                petal,
                ChrysGold.copy(alpha = 0.4f + layer * 0.12f),
                style = Stroke(0.45f * unit, cap = StrokeCap.Round)
            )
        }
    }
    drawCircle(ChrysCore.copy(alpha = 0.8f), r * 0.14f, Offset(cx, cy))
}

private fun DrawScope.eaveStroke(x0: Float, y0: Float, len: Float, post: Float, ink: Color, unit: Float) {
    val lower = Path().apply {
        moveTo(x0, y0)
        lineTo(x0 + len * 0.72f, y0)
        quadraticBezierTo(x0 + len * 0.88f, y0 - 0.5f * unit, x0 + len * 0.94f, y0 - 3.5f * unit)
        quadraticBezierTo(x0 + len * 0.99f, y0 - 1.5f * unit, x0 + len * 1.04f, y0 - 0.5f * unit)
    }
    drawPath(lower, ink, style = Stroke(1.6f * unit, cap = StrokeCap.Round))
    val upper = Path().apply {
        moveTo(x0 + len * 0.12f, y0 - 3.5f * unit)
        lineTo(x0 + len * 0.7f, y0 - 3.5f * unit)
        quadraticBezierTo(x0 + len * 0.86f, y0 - 4f * unit, x0 + len * 0.94f, y0 - 3.5f * unit)
    }
    drawPath(upper, ink, style = Stroke(1.4f * unit, cap = StrokeCap.Round))
    drawLine(ink, Offset(x0 + len * 0.8f, y0), Offset(x0 + len * 0.8f, y0 + post), 1.4f * unit)
}

private fun DrawScope.drawEave(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    val ink = sub.copy(alpha = 0.5f)
    eaveStroke(w * 0.16f, h * 0.2f, w * 0.42f, h * 0.14f, ink, unit)
    eaveStroke(w * 0.5f, h * 0.4f, w * 0.3f, h * 0.1f, ink.copy(alpha = 0.4f), unit)
    eaveStroke(w * 0.18f, h * 0.6f, w * 0.36f, h * 0.12f, ink.copy(alpha = 0.35f), unit)
}

private fun DrawScope.drawBridge(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    val ink = sub.copy(alpha = 0.5f)
    val waterY = h * 0.84f
    val x0 = w * 0.12f
    val x1 = w * 0.88f
    val rise = 10f * unit
    val deckY = waterY - 4f * unit
    val railY = waterY - 9f * unit
    fun qy(t: Float, base: Float): Float {
        val it1 = 1 - t
        return it1 * it1 * base + 2 * it1 * t * (base - rise) + t * t * base
    }
    val deck = Path().apply {
        moveTo(x0, deckY)
        quadraticBezierTo(w * 0.5f, deckY - rise, x1, deckY)
    }
    drawPath(deck, ink, style = Stroke(2f * unit, cap = StrokeCap.Round))
    val rail = Path().apply {
        moveTo(x0, railY)
        quadraticBezierTo(w * 0.5f, railY - rise, x1, railY)
    }
    drawPath(rail, ink.copy(alpha = 0.4f), style = Stroke(1.1f * unit))
    val n = 9
    for (i in 0..n) {
        val t = i / n.toFloat()
        val px = x0 + (x1 - x0) * t
        drawLine(ink.copy(alpha = 0.35f), Offset(px, qy(t, deckY)), Offset(px, qy(t, railY)), 0.9f * unit)
    }
    for (cx in listOf(w * 0.32f, w * 0.68f)) {
        val r = 9f * unit
        drawArc(ink.copy(alpha = 0.4f), 180f, 180f, false, Offset(cx - r, waterY - r), Size(r * 2f, r * 2f), style = Stroke(1.4f * unit))
    }
    drawLine(ink.copy(alpha = 0.35f), Offset(w * 0.06f, waterY), Offset(w * 0.94f, waterY), 1.2f * unit)
    val refl = Path().apply {
        moveTo(x0, waterY + 4f * unit)
        quadraticBezierTo(w * 0.5f, waterY + 4f * unit + rise * 0.6f, x1, waterY + 4f * unit)
    }
    drawPath(refl, ink.copy(alpha = 0.15f), style = Stroke(1.2f * unit))
}

private fun DrawScope.drawReed(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    val baseY = h * 0.92f
    val left = random.nextBoolean()
    // 向画面内侧收，给左右下角的落款与印章让出位置
    val cx0 = if (left) w * 0.28f else w * 0.72f
    val dir = if (left) 1f else -1f
    val stem = sub.copy(alpha = 0.45f)
    val plume = Color(0xFFD8CDBA).copy(alpha = 0.5f)
    val n = 6
    for (i in 0 until n) {
        val x = cx0 + dir * (i * 6f * unit) + (random.nextFloat() - 0.5f) * 4f * unit
        val topY = baseY - h * (0.16f + random.nextFloat() * 0.14f)
        val sway = dir * (4f + random.nextFloat() * 8f) * unit
        val stalk = Path().apply {
            moveTo(x, baseY)
            quadraticBezierTo(x + sway * 0.3f, (baseY + topY) / 2f, x + sway, topY)
        }
        drawPath(stalk, stem, style = Stroke(1.1f * unit, cap = StrokeCap.Round))
        val px = x + sway
        for (b in -2..2) {
            val ang = (-90f + b * 16f + dir * 8f) * PI.toFloat() / 180f
            drawPath(lancePath(px, topY, ang, (7f + random.nextFloat() * 4f) * unit, 1.3f * unit), plume)
        }
        val ly = baseY - (baseY - topY) * 0.45f
        val lx = x + sway * 0.2f
        drawPath(lancePath(lx, ly, (90f - dir * 45f) * PI.toFloat() / 180f, 12f * unit, 1.6f * unit), stem.copy(alpha = 0.3f))
    }
    drawLine(sub.copy(alpha = 0.25f), Offset(cx0 - dir * 10f * unit, baseY), Offset(cx0 + dir * 40f * unit, baseY), 1f * unit)
}

// ==================== 天光意象 ====================

private val SunsetWarm = Color(0xFFE0704A)

private fun DrawScope.drawSunset(unit: Float, w: Float, h: Float) {
    val hy = h * 0.8f
    val cx = w * 0.66f
    val r = 16f * unit
    drawCircle(
        brush = Brush.radialGradient(listOf(SunsetWarm.copy(alpha = 0.35f), Color.Transparent), center = Offset(cx, hy), radius = r * 3.2f),
        radius = r * 3.2f, center = Offset(cx, hy)
    )
    drawArc(SunsetWarm.copy(alpha = 0.8f), 180f, 180f, true, Offset(cx - r, hy - r), Size(r * 2f, r * 2f))
    drawLine(SunsetWarm.copy(alpha = 0.5f), Offset(w * 0.1f, hy), Offset(w * 0.9f, hy), 1.4f * unit)
    for (i in 0..2) {
        drawLine(
            SunsetWarm.copy(alpha = 0.3f - i * 0.08f),
            Offset(cx - (8f - i * 2f) * unit, hy + (4f + i * 4f) * unit),
            Offset(cx + (8f - i * 2f) * unit, hy + (4f + i * 4f) * unit),
            1f * unit
        )
    }
}

private fun DrawScope.drawGlowCloud(unit: Float, w: Float, h: Float, random: Random) {
    val cols = listOf(Color(0xFFE88A6A), Color(0xFFD9708C), Color(0xFF9A6BB0))
    repeat(5) { i ->
        val y = h * (0.12f + i * 0.07f) + random.nextFloat() * 6f * unit
        val bw = w * (0.5f + random.nextFloat() * 0.4f)
        val bx = random.nextFloat() * (w - bw)
        drawRoundRect(
            cols[i % 3].copy(alpha = 0.16f + random.nextFloat() * 0.1f),
            Offset(bx, y), Size(bw, (3f + random.nextFloat() * 3f) * unit), CornerRadius(3f * unit)
        )
    }
}

private fun DrawScope.drawDawn(unit: Float, w: Float, h: Float) {
    val cx = w * 0.3f
    val hy = h * 0.78f
    val r = 12f * unit
    drawCircle(
        brush = Brush.radialGradient(listOf(SunGold.copy(alpha = 0.4f), Color.Transparent), center = Offset(cx, hy), radius = r * 3.5f),
        radius = r * 3.5f, center = Offset(cx, hy)
    )
    drawArc(SunGold.copy(alpha = 0.85f), 180f, 180f, true, Offset(cx - r, hy - r), Size(r * 2f, r * 2f))
    for (i in 0..6) {
        val ang = (180f + i * 30f) * PI.toFloat() / 180f
        drawLine(
            SunGold.copy(alpha = 0.45f),
            Offset(cx + cos(ang) * r * 1.4f, hy + sin(ang) * r * 1.4f),
            Offset(cx + cos(ang) * r * 2.2f, hy + sin(ang) * r * 2.2f),
            1.2f * unit
        )
    }
    drawLine(SunGold.copy(alpha = 0.4f), Offset(w * 0.08f, hy), Offset(w * 0.92f, hy), 1.2f * unit)
}

private fun DrawScope.drawStars(unit: Float, w: Float, h: Float, random: Random) {
    repeat(16) {
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h * 0.7f
        drawCircle(Color.White.copy(alpha = 0.3f + random.nextFloat() * 0.4f), (0.6f + random.nextFloat() * 1f) * unit, Offset(x, y))
    }
    repeat(4) {
        val x = random.nextFloat() * w
        val y = random.nextFloat() * h * 0.6f
        val r = (2f + random.nextFloat() * 1.5f) * unit
        val c = if (random.nextBoolean()) SunGold else Color.White
        drawLine(c.copy(alpha = 0.6f), Offset(x - r, y), Offset(x + r, y), 0.8f * unit)
        drawLine(c.copy(alpha = 0.6f), Offset(x, y - r), Offset(x, y + r), 0.8f * unit)
        drawCircle(c.copy(alpha = 0.8f), 0.7f * unit, Offset(x, y))
    }
}

// ==================== 流水 / 垂钓 ====================

private fun DrawScope.drawAngling(sub: Color, unit: Float, w: Float, h: Float, random: Random) {
    val ink = sub.copy(alpha = 0.5f)
    val bankY = h * 0.8f
    val bx = w * (0.14f + random.nextFloat() * 0.08f)
    drawLine(ink.copy(alpha = 0.35f), Offset(w * 0.1f, bankY), Offset(w * 0.32f, bankY), 1.2f * unit)
    drawCircle(ink, 2f * unit, Offset(bx, bankY - 9f * unit))
    val body = Path().apply {
        moveTo(bx, bankY - 7f * unit)
        quadraticBezierTo(bx - 2f * unit, bankY - 3f * unit, bx - 1f * unit, bankY)
    }
    drawPath(body, ink, style = Stroke(1.6f * unit, cap = StrokeCap.Round))
    val fx = bx + w * 0.26f
    val rod = Path().apply {
        moveTo(bx + 1f * unit, bankY - 6f * unit)
        quadraticBezierTo(bx + w * 0.14f, bankY - 12f * unit, fx, bankY - 8f * unit)
    }
    drawPath(rod, ink.copy(alpha = 0.45f), style = Stroke(1.1f * unit, cap = StrokeCap.Round))
    drawLine(ink.copy(alpha = 0.4f), Offset(fx, bankY - 8f * unit), Offset(fx, bankY + 2f * unit), 0.7f * unit)
    drawCircle(ink, 1f * unit, Offset(fx, bankY + 2f * unit))
    for (k in 0..1) {
        drawOval(
            ink.copy(alpha = 0.3f - k * 0.1f),
            Offset(fx - (4f + k * 3f) * unit, bankY + 2f * unit - 1.5f * unit),
            Size((8f + k * 6f) * unit, 3f * unit),
            style = Stroke(0.8f * unit)
        )
    }
}

// ==================== 雅集 · 琴棋书画剑茶 ====================

private fun DrawScope.drawQin(sub: Color, unit: Float, w: Float, h: Float) {
    val ink = sub.copy(alpha = 0.5f)
    val cx = w * 0.5f
    val cy = h * 0.8f
    val len = w * 0.46f
    val x0 = cx - len / 2
    val headH = 7.4f * unit
    val tailH = 6.0f * unit
    rotate(-4f, Offset(cx, cy)) {
        // 仲尼式琴体：宽头窄尾，项腰内收
        val body = Path().apply {
            moveTo(x0, cy - headH)
            lineTo(x0 + len * 0.62f, cy - headH * 0.92f)
            quadraticBezierTo(x0 + len * 0.7f, cy - headH * 0.55f, x0 + len * 0.78f, cy - tailH * 1.15f)
            quadraticBezierTo(x0 + len * 0.9f, cy - tailH * 1.05f, x0 + len, cy - tailH)
            lineTo(x0 + len, cy + tailH)
            quadraticBezierTo(x0 + len * 0.9f, cy + tailH * 1.05f, x0 + len * 0.78f, cy + tailH * 1.15f)
            quadraticBezierTo(x0 + len * 0.7f, cy + headH * 0.55f, x0 + len * 0.62f, cy + headH * 0.92f)
            lineTo(x0, cy + headH)
            close()
        }
        drawPath(body, ink.copy(alpha = 0.08f))
        drawPath(body, ink, style = Stroke(1.2f * unit))
        // 岳山
        drawLine(ink, Offset(x0 + len * 0.07f, cy - headH * 0.9f), Offset(x0 + len * 0.07f, cy + headH * 0.9f), 1.4f * unit)
        // 七弦：自岳山向龙龈微微收拢
        for (s in 0..6) {
            val t = (s + 0.5f) / 7f
            val sy0 = cy - headH * 0.8f + t * headH * 1.6f
            val sy1 = cy - tailH * 0.75f + t * tailH * 1.5f
            drawLine(ink.copy(alpha = 0.3f), Offset(x0 + len * 0.08f, sy0), Offset(x0 + len * 0.97f, sy1), 0.45f * unit)
        }
        // 十三徽：按泛音位沿上缘排布
        val hui = listOf(0.125f, 0.167f, 0.2f, 0.25f, 0.333f, 0.4f, 0.5f, 0.6f, 0.667f, 0.75f, 0.8f, 0.833f, 0.875f)
        hui.forEach { f ->
            val hx = x0 + len * (0.08f + 0.89f * f)
            val edgeY = cy - (headH + (tailH - headH) * f) * 0.72f
            drawCircle(ink.copy(alpha = 0.55f), 0.55f * unit, Offset(hx, edgeY))
        }
        // 雁足
        drawLine(ink.copy(alpha = 0.45f), Offset(x0 + len * 0.3f, cy + headH * 0.95f), Offset(x0 + len * 0.3f, cy + headH + 1.8f * unit), 1f * unit)
        drawLine(ink.copy(alpha = 0.45f), Offset(x0 + len * 0.72f, cy + tailH * 1.1f), Offset(x0 + len * 0.72f, cy + tailH * 1.1f + 1.8f * unit), 1f * unit)
        // 轸穗垂于琴头
        drawCircle(ink.copy(alpha = 0.4f), 0.8f * unit, Offset(x0 + len * 0.03f, cy + headH + 1.2f * unit))
        val tassel = Path().apply {
            moveTo(x0 + len * 0.03f, cy + headH + 1.6f * unit)
            quadraticBezierTo(x0 - 2f * unit, cy + headH + 5f * unit, x0 + 1f * unit, cy + headH + 9f * unit)
        }
        drawPath(tassel, ink.copy(alpha = 0.35f), style = Stroke(0.7f * unit, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawQi(sub: Color, unit: Float, w: Float, h: Float) {
    val ink = sub.copy(alpha = 0.4f)
    val s = 36f * unit
    val x0 = w * 0.64f
    val y0 = h * 0.66f
    rotate(-3f, Offset(x0 + s / 2, y0 + s / 2)) {
        // 棋盘底与边框
        drawRect(sub.copy(alpha = 0.06f), Offset(x0 - 2f * unit, y0 - 2f * unit), Size(s + 4f * unit, s + 4f * unit))
        drawRect(ink.copy(alpha = 0.5f), Offset(x0 - 2f * unit, y0 - 2f * unit), Size(s + 4f * unit, s + 4f * unit), style = Stroke(1f * unit))
        for (i in 0..6) {
            val t = i / 6f
            drawLine(ink, Offset(x0 + s * t, y0), Offset(x0 + s * t, y0 + s), 0.5f * unit)
            drawLine(ink, Offset(x0, y0 + s * t), Offset(x0 + s, y0 + s * t), 0.5f * unit)
        }
        // 星位
        listOf(0.25f to 0.25f, 0.75f to 0.25f, 0.5f to 0.5f, 0.25f to 0.75f, 0.75f to 0.75f).forEach { (fx, fy) ->
            drawCircle(ink.copy(alpha = 0.6f), 0.5f * unit, Offset(x0 + s * fx, y0 + s * fy))
        }
        // 黑子带高光、白子带描边，交错成对弈之势
        val r = 2.1f * unit
        listOf(0.25f to 0.25f, 0.5f to 0.5f, 0.75f to 0.5f, 0.5f to 0.75f).forEach { (fx, fy) ->
            val c = Offset(x0 + s * fx, y0 + s * fy)
            drawCircle(sub.copy(alpha = 0.75f), r, c)
            drawCircle(Color.White.copy(alpha = 0.25f), r * 0.3f, Offset(c.x - r * 0.3f, c.y - r * 0.3f))
        }
        listOf(0.5f to 0.25f, 0.25f to 0.5f, 0.75f to 0.25f, 0.75f to 0.75f).forEach { (fx, fy) ->
            val c = Offset(x0 + s * fx, y0 + s * fy)
            drawCircle(Color.White.copy(alpha = 0.8f), r, c)
            drawCircle(ink.copy(alpha = 0.45f), r, c, style = Stroke(0.5f * unit))
        }
        // 棋罐：罐口微敞，露出黑白二子
        val bx = x0 - 8f * unit
        val by = y0 + s * 0.8f
        val bowl = Path().apply {
            moveTo(bx - 4.5f * unit, by - 3f * unit)
            quadraticBezierTo(bx - 4.5f * unit, by + 3.5f * unit, bx, by + 3.5f * unit)
            quadraticBezierTo(bx + 4.5f * unit, by + 3.5f * unit, bx + 4.5f * unit, by - 3f * unit)
        }
        drawPath(bowl, ink.copy(alpha = 0.55f), style = Stroke(1f * unit))
        drawOval(ink.copy(alpha = 0.5f), Offset(bx - 4.5f * unit, by - 4.2f * unit), Size(9f * unit, 2.4f * unit), style = Stroke(0.8f * unit))
        drawCircle(sub.copy(alpha = 0.6f), 1.1f * unit, Offset(bx - 1.5f * unit, by - 3.2f * unit))
        drawCircle(Color.White.copy(alpha = 0.7f), 1.1f * unit, Offset(bx + 1.2f * unit, by - 3.4f * unit))
    }
}

private fun DrawScope.drawShu(sub: Color, unit: Float, w: Float, h: Float) {
    val ink = sub.copy(alpha = 0.5f)
    val x0 = w * 0.16f
    val y0 = h * 0.82f
    val bw = 34f * unit
    val bh = 4.2f * unit
    // 三册线装书错落叠放：订线、题签、书口页纹
    for (b in 0..2) {
        val ox = x0 + b * 1.8f * unit
        val oy = y0 - b * (bh + 0.8f * unit)
        drawRect(sub.copy(alpha = 0.05f), Offset(ox, oy), Size(bw, bh))
        drawRect(ink, Offset(ox, oy), Size(bw, bh), style = Stroke(0.9f * unit))
        drawLine(ink.copy(alpha = 0.3f), Offset(ox + bw - 1.2f * unit, oy + 0.8f * unit), Offset(ox + bw - 1.2f * unit, oy + bh - 0.8f * unit), 0.4f * unit)
        for (k in 0..3) {
            val sx = ox + 2f * unit + k * 1.4f * unit
            drawLine(ink.copy(alpha = 0.45f), Offset(sx, oy + 0.5f * unit), Offset(sx, oy + bh - 0.5f * unit), 0.4f * unit)
        }
        drawRect(ink.copy(alpha = 0.4f), Offset(ox + bw * 0.62f, oy + 0.7f * unit), Size(bw * 0.2f, bh - 1.4f * unit), style = Stroke(0.5f * unit))
    }
    // 一轴半展手卷斜倚书侧：卷杆、轴头、卷面字行
    val sx = x0 + bw + 4f * unit
    val sy = y0 + bh
    rotate(-12f, Offset(sx, sy)) {
        drawRoundRect(ink.copy(alpha = 0.45f), Offset(sx, sy - 26f * unit), Size(4.5f * unit, 26f * unit), CornerRadius(2.2f * unit), style = Stroke(0.9f * unit))
        drawLine(ink.copy(alpha = 0.5f), Offset(sx + 2.25f * unit, sy - 28f * unit), Offset(sx + 2.25f * unit, sy - 26f * unit), 0.8f * unit)
        drawLine(ink.copy(alpha = 0.5f), Offset(sx + 2.25f * unit, sy), Offset(sx + 2.25f * unit, sy + 2f * unit), 0.8f * unit)
        val paper = Path().apply {
            moveTo(sx + 4.5f * unit, sy - 25f * unit)
            quadraticBezierTo(sx + 12f * unit, sy - 24f * unit, sx + 16f * unit, sy - 20f * unit)
            lineTo(sx + 16f * unit, sy - 2f * unit)
            quadraticBezierTo(sx + 10f * unit, sy - 1f * unit, sx + 4.5f * unit, sy - 1f * unit)
            close()
        }
        drawPath(paper, sub.copy(alpha = 0.05f))
        drawPath(paper, ink.copy(alpha = 0.35f), style = Stroke(0.7f * unit))
        for (c in 0..2) {
            drawLine(ink.copy(alpha = 0.3f), Offset(sx + (7f + c * 3f) * unit, sy - 21f * unit + c * unit), Offset(sx + (7f + c * 3f) * unit, sy - 5f * unit), 0.5f * unit)
        }
    }
}

private fun DrawScope.drawHua(sub: Color, unit: Float, w: Float, h: Float) {
    val ink = sub.copy(alpha = 0.5f)
    val sw = 26f * unit
    val sh = 40f * unit
    val x0 = w * 0.74f
    val y0 = h * 0.14f
    // 挂绳与天杆
    drawLine(ink.copy(alpha = 0.4f), Offset(x0 + sw / 2, y0 - 6f * unit), Offset(x0 + 1f * unit, y0), 0.6f * unit)
    drawLine(ink.copy(alpha = 0.4f), Offset(x0 + sw / 2, y0 - 6f * unit), Offset(x0 + sw - 1f * unit, y0), 0.6f * unit)
    drawCircle(ink.copy(alpha = 0.5f), 0.7f * unit, Offset(x0 + sw / 2, y0 - 6f * unit))
    drawLine(ink, Offset(x0 - 2f * unit, y0), Offset(x0 + sw + 2f * unit, y0), 1.6f * unit)
    // 绫边与画心
    drawRect(sub.copy(alpha = 0.05f), Offset(x0, y0), Size(sw, sh))
    drawRect(ink.copy(alpha = 0.45f), Offset(x0, y0), Size(sw, sh), style = Stroke(0.9f * unit))
    val ix = x0 + 2.5f * unit
    val iy = y0 + 3.5f * unit
    val iw = sw - 5f * unit
    val ih = sh - 7f * unit
    drawRect(ink.copy(alpha = 0.3f), Offset(ix, iy), Size(iw, ih), style = Stroke(0.5f * unit))
    // 画心：远山近岭、雾带、孤舟
    val far = Path().apply {
        moveTo(ix + 1f * unit, iy + ih * 0.42f)
        quadraticBezierTo(ix + iw * 0.3f, iy + ih * 0.2f, ix + iw * 0.5f, iy + ih * 0.4f)
        quadraticBezierTo(ix + iw * 0.7f, iy + ih * 0.26f, ix + iw - 1f * unit, iy + ih * 0.44f)
    }
    drawPath(far, ink.copy(alpha = 0.3f), style = Stroke(0.6f * unit))
    val near = Path().apply {
        moveTo(ix + 1f * unit, iy + ih * 0.72f)
        quadraticBezierTo(ix + iw * 0.25f, iy + ih * 0.5f, ix + iw * 0.45f, iy + ih * 0.7f)
        quadraticBezierTo(ix + iw * 0.6f, iy + ih * 0.6f, ix + iw - 1f * unit, iy + ih * 0.74f)
    }
    drawPath(near, ink.copy(alpha = 0.45f), style = Stroke(0.7f * unit))
    drawLine(ink.copy(alpha = 0.2f), Offset(ix + 2f * unit, iy + ih * 0.55f), Offset(ix + iw - 2f * unit, iy + ih * 0.55f), 0.8f * unit)
    val boat = Path().apply {
        moveTo(ix + iw * 0.55f, iy + ih * 0.86f)
        quadraticBezierTo(ix + iw * 0.65f, iy + ih * 0.9f, ix + iw * 0.75f, iy + ih * 0.86f)
    }
    drawPath(boat, ink.copy(alpha = 0.45f), style = Stroke(0.6f * unit))
    // 题款与钤印
    for (c in 0..2) {
        drawLine(ink.copy(alpha = 0.35f), Offset(ix + iw - 2.2f * unit, iy + 2f * unit + c * 1.6f * unit), Offset(ix + iw - 2.2f * unit, iy + 2.9f * unit + c * 1.6f * unit), 0.5f * unit)
    }
    drawRect(ink.copy(alpha = 0.5f), Offset(ix + iw - 3f * unit, iy + 7.5f * unit), Size(1.6f * unit, 1.6f * unit))
    // 地轴与轴头
    drawLine(ink, Offset(x0 - 3f * unit, y0 + sh), Offset(x0 + sw + 3f * unit, y0 + sh), 2f * unit)
    drawCircle(ink.copy(alpha = 0.6f), 1.1f * unit, Offset(x0 - 3f * unit, y0 + sh))
    drawCircle(ink.copy(alpha = 0.6f), 1.1f * unit, Offset(x0 + sw + 3f * unit, y0 + sh))
}

private fun DrawScope.drawJian(sub: Color, unit: Float, w: Float, h: Float) {
    val ink = sub.copy(alpha = 0.5f)
    val cx = w * 0.26f
    val cy = h * 0.3f
    rotate(35f, Offset(cx, cy)) {
        // 剑身：起锋收腰，中起剑脊
        val blade = Path().apply {
            moveTo(cx, cy - 32f * unit)
            quadraticBezierTo(cx + 1.9f * unit, cy - 24f * unit, cx + 1.7f * unit, cy - 2f * unit)
            lineTo(cx + 1.5f * unit, cy + 6f * unit)
            lineTo(cx - 1.5f * unit, cy + 6f * unit)
            lineTo(cx - 1.7f * unit, cy - 2f * unit)
            quadraticBezierTo(cx - 1.9f * unit, cy - 24f * unit, cx, cy - 32f * unit)
            close()
        }
        drawPath(blade, ink.copy(alpha = 0.12f))
        drawPath(blade, ink.copy(alpha = 0.5f), style = Stroke(0.8f * unit))
        drawLine(ink.copy(alpha = 0.4f), Offset(cx, cy - 30f * unit), Offset(cx, cy + 5f * unit), 0.5f * unit)
        // 剑格：如意云头形
        val guard = Path().apply {
            moveTo(cx - 5.5f * unit, cy + 6f * unit)
            quadraticBezierTo(cx - 3f * unit, cy + 4.6f * unit, cx, cy + 5.4f * unit)
            quadraticBezierTo(cx + 3f * unit, cy + 4.6f * unit, cx + 5.5f * unit, cy + 6f * unit)
            quadraticBezierTo(cx + 3f * unit, cy + 7.8f * unit, cx, cy + 7f * unit)
            quadraticBezierTo(cx - 3f * unit, cy + 7.8f * unit, cx - 5.5f * unit, cy + 6f * unit)
            close()
        }
        drawPath(guard, ink.copy(alpha = 0.55f))
        // 剑柄缠绳
        drawRect(ink.copy(alpha = 0.4f), Offset(cx - 1.3f * unit, cy + 7f * unit), Size(2.6f * unit, 9f * unit))
        for (k in 0..3) {
            val gy = cy + (8f + k * 2f) * unit
            drawLine(sub.copy(alpha = 0.5f), Offset(cx - 1.3f * unit, gy), Offset(cx + 1.3f * unit, gy + 1.2f * unit), 0.4f * unit)
        }
        // 剑首圆环与穗结
        drawCircle(ink.copy(alpha = 0.55f), 1.7f * unit, Offset(cx, cy + 17f * unit), style = Stroke(0.9f * unit))
        drawCircle(ink.copy(alpha = 0.5f), 0.8f * unit, Offset(cx, cy + 19.5f * unit))
        // 剑穗三缕流苏
        for (k in -1..1) {
            val t = Path().apply {
                moveTo(cx, cy + 20f * unit)
                quadraticBezierTo(cx + k * 3f * unit + 2f * unit, cy + 25f * unit, cx + k * 2.4f * unit + 1f * unit, cy + 30f * unit)
            }
            drawPath(t, ink.copy(alpha = 0.35f), style = Stroke(0.6f * unit, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawTea(sub: Color, unit: Float, w: Float, h: Float) {
    val ink = sub.copy(alpha = 0.5f)
    val cx = w * 0.74f
    val cy = h * 0.8f
    // 茶盘双线
    drawLine(ink.copy(alpha = 0.35f), Offset(cx - 16f * unit, cy + 5f * unit), Offset(cx + 12f * unit, cy + 5f * unit), 1f * unit)
    drawLine(ink.copy(alpha = 0.2f), Offset(cx - 14f * unit, cy + 6.5f * unit), Offset(cx + 10f * unit, cy + 6.5f * unit), 0.6f * unit)
    // 壶身
    drawOval(ink.copy(alpha = 0.1f), Offset(cx - 6.5f * unit, cy - 3.5f * unit), Size(13f * unit, 8.5f * unit))
    drawOval(ink, Offset(cx - 6.5f * unit, cy - 3.5f * unit), Size(13f * unit, 8.5f * unit), style = Stroke(1.1f * unit))
    // 壶盖与钮
    drawArc(ink.copy(alpha = 0.5f), 180f, 180f, false, Offset(cx - 3.5f * unit, cy - 5.5f * unit), Size(7f * unit, 4f * unit), style = Stroke(0.8f * unit))
    drawCircle(ink.copy(alpha = 0.55f), 0.8f * unit, Offset(cx, cy - 5.5f * unit))
    // 壶嘴
    val spout = Path().apply {
        moveTo(cx - 6f * unit, cy)
        quadraticBezierTo(cx - 10f * unit, cy - 1f * unit, cx - 10.5f * unit, cy - 4f * unit)
    }
    drawPath(spout, ink, style = Stroke(1.1f * unit, cap = StrokeCap.Round))
    // 壶把
    val handle = Path().apply {
        moveTo(cx + 6f * unit, cy - 1.5f * unit)
        quadraticBezierTo(cx + 11f * unit, cy - 2f * unit, cx + 9.5f * unit, cy + 2.5f * unit)
        quadraticBezierTo(cx + 8.5f * unit, cy + 4f * unit, cx + 5.5f * unit, cy + 3f * unit)
    }
    drawPath(handle, ink.copy(alpha = 0.5f), style = Stroke(1f * unit, cap = StrokeCap.Round))
    // 品茗杯
    val cupX = cx - 12f * unit
    drawArc(ink.copy(alpha = 0.5f), 0f, 180f, false, Offset(cupX - 2.5f * unit, cy + 1f * unit), Size(5f * unit, 3.5f * unit), style = Stroke(0.9f * unit))
    drawLine(ink.copy(alpha = 0.5f), Offset(cupX - 2.5f * unit, cy + 1f * unit), Offset(cupX + 2.5f * unit, cy + 1f * unit), 0.7f * unit)
    // 茶烟三缕，错落上升
    for (k in listOf(-1f, 0f, 1f)) {
        val steam = Path().apply {
            moveTo(cx + k * 1.5f * unit, cy - 7f * unit)
            quadraticBezierTo(cx + k * 1.5f * unit + 2f * unit, cy - 11f * unit, cx + k * 2.5f * unit, cy - 15f * unit)
            quadraticBezierTo(cx + k * 2.5f * unit - 1.5f * unit, cy - 18f * unit, cx + k * 3f * unit, cy - 21f * unit)
        }
        drawPath(steam, ink.copy(alpha = 0.2f), style = Stroke(0.7f * unit, cap = StrokeCap.Round))
    }
}