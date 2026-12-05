import zijian.app.data.ThemePresets
import zijian.app.domain.ColorUtil
import zijian.app.domain.LunarCalendar
import zijian.app.domain.RichAttr
import zijian.app.domain.RichText
import zijian.app.domain.StyleRandomizer
import zijian.app.model.CardStyle
import zijian.app.model.CharStyle
import zijian.app.model.ContentCodec
import zijian.app.model.StyleCodec
import kotlin.math.abs
import kotlin.random.Random

fun check(name: String, condition: Boolean) {
    if (!condition) error("FAIL: $name")
    println("PASS: $name")
}

fun main() {
    check("预设数量 14", ThemePresets.all.size == 14)
    check("预设 id 唯一", ThemePresets.all.map { it.id }.toSet().size == ThemePresets.all.size)
    check("预设颜色均不透明", ThemePresets.all.all { p ->
        listOf(p.style.colorBg1, p.style.colorBg2, p.style.colorText, p.style.colorSub, p.style.colorAccent)
            .all { (it ushr 24) == 0xFFL }
    })

    ThemePresets.all.forEach { preset ->
        val decoded = StyleCodec.decode(StyleCodec.encode(preset.style))
        check("序列化往返 · ${preset.name}", decoded == preset.style)
    }
    val sealStyle = ThemePresets.all.first().style.copy(sealText = "李白")
    check("印文序列化往返", StyleCodec.decode(StyleCodec.encode(sealStyle)) == sealStyle)
    check("印文截断两字", StyleCodec.decode(StyleCodec.encode(sealStyle.copy(sealText = "白居易")))?.sealText == "白居")
    val sealPosStyle = sealStyle.copy(sealFree = true, sealPosX = 0.3f, sealPosY = 0.7f)
    check("印位自由往返", StyleCodec.decode(StyleCodec.encode(sealPosStyle)) == sealPosStyle)
    check("印位越界钳制", StyleCodec.decode(StyleCodec.encode(sealStyle.copy(sealPosX = 2f)))?.sealPosX == 0.95f)

    val random = Random(2026)
    repeat(50) {
        val style = StyleRandomizer.randomize(CardStyle(), random.nextInt())
        val decoded = StyleCodec.decode(StyleCodec.encode(style))
        if (decoded != style) error("FAIL: 随机样式序列化往返")
    }
    println("PASS: 随机样式序列化往返 x50")

    check("hex 解析", ColorUtil.parseHex("#C8402F") == 0xFFC8402FL)
    check("hex 解析 8 位", ColorUtil.parseHex("#80C8402F") == 0x80C8402FL)
    check("hex 非法返回 null", ColorUtil.parseHex("xyz") == null)
    check("hex 输出", ColorUtil.toHex(0xFFC8402FL) == "#C8402F")
    check("明度排序", ColorUtil.luminance(0xFFFFFFFFL) > ColorUtil.luminance(0xFF000000L))
    check("深色判定", ColorUtil.isDark(0xFF0E1230L) && !ColorUtil.isDark(0xFFF5EFE2L))
    check("mix 端点", ColorUtil.mix(0xFF000000L, 0xFFFFFFFFL, 0f) == 0xFF000000L &&
        ColorUtil.mix(0xFF000000L, 0xFFFFFFFFL, 1f) == 0xFFFFFFFFL)
    check("mix 中点", ColorUtil.mix(0xFF000000L, 0xFFFFFFFFL, 0.5f) == 0xFF808080L)
    val hueId = ColorUtil.rotateHue(0xFFC8402FL, 360f)
    check("色相旋转 360 还原", abs(((hueId shr 16) and 0xFF) - ((0xFFC8402FL shr 16) and 0xFF)) <= 1)
    check("alpha 设置", (ColorUtil.alpha(0xFFC8402FL, 0.5f) ushr 24) == 128L)

    repeat(300) {
        val style = StyleRandomizer.randomize(CardStyle(), random.nextInt())
        val diff = abs(ColorUtil.luminance(style.colorText) - ColorUtil.luminance(style.colorBg1))
        if (diff < 0.3f) error("FAIL: 随机搭配对比度不足 diff=$diff")
        if (style.decorations.isEmpty()) error("FAIL: 随机装饰为空")
        if (style.presetId != null) error("FAIL: 随机搭配应标记为自定义")
    }
    println("PASS: 随机搭配对比度/装饰/自定义标记 x300")

    check("损坏数据回退默认", StyleCodec.decode("garbage") == CardStyle())
    val partial = StyleCodec.decode("ratio=SQUARE\nfont=SERIF")
    check("部分字段解码", partial != null && partial.ratio.name == "SQUARE" && partial.font.name == "SERIF")
    val badEnum = StyleCodec.decode("ratio=NOPE\nbackground=FAKE")
    check("非法枚举回退默认", badEnum != null && badEnum.ratio == CardStyle().ratio)

    // ---- 逐字富文本 ----
    val bold = CharStyle(bold = true)
    val under = CharStyle(underline = true)
    val red = CharStyle(color = 0xFFC8402FL)
    val rich = mapOf(0 to bold, 2 to under, 4 to red)
    check(
        "插入移位",
        RichText.remapOnEdit("abcde", "axbcde", rich) == mapOf(0 to bold, 3 to under, 5 to red)
    )
    check(
        "删除移位",
        RichText.remapOnEdit("abcde", "abde", rich) == mapOf(0 to bold, 3 to red)
    )
    check(
        "替换丢弃",
        RichText.remapOnEdit("abcde", "abXde", rich) == mapOf(0 to bold, 4 to red)
    )
    check("无变化保持", RichText.remapOnEdit("abcde", "abcde", rich) == rich)
    check("空样式保持", RichText.remapOnEdit("abc", "xyz", emptyMap()) == emptyMap<Int, CharStyle>())
    check(
        "全量替换清空",
        RichText.remapOnEdit("abc", "xyz", rich).isEmpty()
    )

    var m = emptyMap<Int, CharStyle>()
    m = RichText.toggleAttr(m, 0, 3, RichAttr.BOLD)
    check("批量加粗", RichText.hasAttr(m, 0, 3, RichAttr.BOLD) && m.size == 3)
    m = RichText.toggleAttr(m, 0, 3, RichAttr.BOLD)
    check("再次切换还原为空", m.isEmpty())
    m = RichText.toggleAttr(m, 0, 1, RichAttr.ITALIC)
    m = RichText.toggleAttr(m, 0, 3, RichAttr.ITALIC)
    check("部分已有则补齐", RichText.hasAttr(m, 0, 3, RichAttr.ITALIC))
    m = RichText.setColor(m, 1, 3, 0xFFD9A441L)
    check("区间上色", RichText.uniformColor(m, 1, 3) == 0xFFD9A441L)
    check("混色返回 null", RichText.uniformColor(m, 0, 3) == null)
    m = RichText.setColor(m, 1, 3, null)
    check("清除颜色后仅保留斜体", m[1] == CharStyle(italic = true) && m[2] == CharStyle(italic = true))
    check("字号循环", RichText.nextScale(m, 0, 3) == 1.25f)
    m = RichText.setScale(m, 0, 3, 1.25f)
    check("字号循环二", RichText.nextScale(m, 0, 3) == 1.5f)
    m = RichText.setScale(m, 0, 3, 1.5f)
    check("字号循环归一", RichText.nextScale(m, 0, 3) == 1f)
    m = RichText.clearRange(m, 0, 2)
    check("区间清除", m.keys == setOf(2))

    val codecStyles = mapOf(
        0 to CharStyle(bold = true, italic = true, color = 0xFFC8402FL),
        3 to CharStyle(underline = true, strike = true, emphasis = true, highlight = 0xFFFFE9A8L, scale = 1.5f),
        7 to CharStyle(scale = 1.25f)
    )
    check("富文本序列化往返", ContentCodec.decode(ContentCodec.encode(codecStyles)) == codecStyles)
    check("空富文本编码", ContentCodec.encode(emptyMap()) == "" && ContentCodec.decode("").isEmpty())
    check("损坏富文本条目忽略", ContentCodec.decode("x:bad;0:B|−|−|1;99999999999:U|-|-|1").let {
        it[0] == CharStyle(bold = true)
    })

    // ---- HSV 调色盘 ----
    check("HSV 原色", ColorUtil.hsvToArgb(0f, 1f, 1f) == 0xFFFF0000L &&
        ColorUtil.hsvToArgb(120f, 1f, 1f) == 0xFF00FF00L &&
        ColorUtil.hsvToArgb(240f, 1f, 1f) == 0xFF0000FFL)
    check("HSV 白与黑", ColorUtil.hsvToArgb(0f, 0f, 1f) == 0xFFFFFFFFL &&
        ColorUtil.hsvToArgb(200f, 1f, 0f) == 0xFF000000L)
    val hsvSamples = listOf(0xFFC8402FL, 0xFFF5EFE2L, 0xFF2B2620L, 0xFF808080L, 0xFF22D3EEL, 0xFFD9A441L)
    hsvSamples.forEach { c ->
        val hsv = ColorUtil.rgbToHsv(c)
        val back = ColorUtil.hsvToArgb(hsv[0], hsv[1], hsv[2])
        val drift = maxOf(
            abs(((back shr 16) and 0xFF) - ((c shr 16) and 0xFF)),
            abs(((back shr 8) and 0xFF) - ((c shr 8) and 0xFF)),
            abs((back and 0xFF) - (c and 0xFF))
        )
        if (drift > 1) error("FAIL: HSV 往返漂移 $drift for ${ColorUtil.toHex(c)}")
    }
    println("PASS: HSV 往返 x${hsvSamples.size}")
    check("输入解析 hex", ColorUtil.parseColorInput("#C8402F") == 0xFFC8402FL)
    check("输入解析 rgb()", ColorUtil.parseColorInput("rgb(200, 64, 47)") == 0xFFC8402FL)
    check("输入解析大写 RGB", ColorUtil.parseColorInput("RGB(200,64,47)") == 0xFFC8402FL)
    check("输入解析裸逗号", ColorUtil.parseColorInput("200,64,47") == 0xFFC8402FL)
    check("输入解析非法", ColorUtil.parseColorInput("xyz") == null &&
        ColorUtil.parseColorInput("rgb(300,0,0)") == null &&
        ColorUtil.parseColorInput("#12") == null)
    check("rgb 字符串", ColorUtil.toRgbString(0xFFC8402FL) == "rgb(200, 64, 47)")

    // ---- 农历换算 ----
    val spring2024 = LunarCalendar.of(java.time.LocalDate.of(2024, 2, 10))
    check("农历 2024 春节", spring2024.year == 2024 && spring2024.month == 1 && spring2024.day == 1 &&
        spring2024.ganZhi == "甲辰" && !spring2024.isLeap)
    val spring2025 = LunarCalendar.of(java.time.LocalDate.of(2025, 1, 29))
    check("农历 2025 春节", spring2025.ganZhi == "乙巳" && spring2025.month == 1 && spring2025.day == 1)
    val spring2026 = LunarCalendar.of(java.time.LocalDate.of(2026, 2, 17))
    check("农历 2026 春节", spring2026.ganZhi == "丙午" && spring2026.month == 1 && spring2026.day == 1)
    val leap2025 = LunarCalendar.of(java.time.LocalDate.of(2025, 7, 25))
    check("农历 2025 闰六月初一", leap2025.isLeap && leap2025.month == 6 && leap2025.day == 1 && leap2025.ganZhi == "乙巳")
    val base1900 = LunarCalendar.of(java.time.LocalDate.of(1900, 1, 31))
    check("农历基准日", base1900.ganZhi == "庚子" && base1900.month == 1 && base1900.day == 1)
    val today = LunarCalendar.of(java.time.LocalDate.of(2026, 11, 18))
    check("农历今日结构", today.year == 2026 && today.ganZhi == "丙午" &&
        today.month in 1..12 && today.day in 1..30)
    check("农历格式", today.format().contains("丙午年·") && today.format().isNotEmpty())
    var lunarOk = true
    var d = java.time.LocalDate.of(2024, 1, 1)
    repeat(800) {
        val l = LunarCalendar.of(d)
        if (l.month !in 1..12 || l.day !in 1..30) lunarOk = false
        d = d.plusDays(1)
    }
    check("农历连续 800 日合法", lunarOk)

    println("ALL CHECKS PASSED")
}