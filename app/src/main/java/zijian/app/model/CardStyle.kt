package zijian.app.model

enum class CardRatio(val label: String, val w: Int, val h: Int) {
    SQUARE("方形 1:1", 1, 1),
    POSTCARD("明信片 3:4", 3, 4),
    CLASSIC("经典 2:3", 2, 3),
    STORY("竖屏 9:16", 9, 16),
    LANDSCAPE("横幅 4:3", 4, 3),
    WIDE("宽幅 16:9", 16, 9);

    val aspect: Float get() = w.toFloat() / h.toFloat()
}

enum class BackgroundKind(val label: String) {
    SOLID("纯色"),
    GRADIENT("渐变"),
    GLOW("晕染"),
    PAPER("宣纸"),
    DOTS("波点"),
    GRID("网格"),
    STARS("星空"),
    WAVES("海浪"),
    MOUNTAINS("远山"),
    FILM("胶片"),
    LETTER("信纸")
}

enum class FontKind(val label: String) {
    SANS("黑体"),
    SERIF("宋体"),
    KAI("文楷"),
    DISPLAY("得意黑"),
    MONO("等宽")
}

enum class AlignKind(val label: String) {
    LEFT("左对齐"),
    CENTER("居中")
}

enum class DecoGroup { BASE, ART, SEASON, GUOFENG, PASTORAL, SKY, ELEGANCE }

enum class Decoration(val label: String, val group: DecoGroup) {
    BORDER("细边框", DecoGroup.BASE),
    CORNERS("角标", DecoGroup.BASE),
    QUOTE("引号", DecoGroup.BASE),
    SEAL("印章", DecoGroup.BASE),
    DIVIDER("分隔线", DecoGroup.BASE),
    POSTMARK("邮戳", DecoGroup.BASE),
    TAPE("胶带", DecoGroup.BASE),
    PETALS("落花", DecoGroup.SEASON),
    INKDROP("墨晕", DecoGroup.ART),
    BRANCH("折枝", DecoGroup.ART),
    FIREFLY("流萤", DecoGroup.ART),
    RIPPLE("涟漪", DecoGroup.ART),
    MANUSCRIPT("稿纸", DecoGroup.ART),
    RAIN("细雨", DecoGroup.SEASON),
    WILLOWLEAF("柳叶", DecoGroup.SEASON),
    PEACH("桃花", DecoGroup.SEASON),
    LOTUS("荷影", DecoGroup.SEASON),
    MAPLE("落叶", DecoGroup.SEASON),
    GINKGO("银杏", DecoGroup.SEASON),
    MOON("秋月", DecoGroup.SKY),
    WANE("残月", DecoGroup.SKY),
    GOOSE("孤雁", DecoGroup.SEASON),
    SNOW("暮雪", DecoGroup.SEASON),
    PLUM("梅韵", DecoGroup.SEASON),
    BOAT("孤舟", DecoGroup.SEASON),
    MIST("烟霭", DecoGroup.SEASON),
    ANGLING("垂钓", DecoGroup.SEASON),
    CLOUD("云纹", DecoGroup.GUOFENG),
    FAN("折扇", DecoGroup.GUOFENG),
    LANTERN("灯笼", DecoGroup.GUOFENG),
    KNOT("如意结", DecoGroup.GUOFENG),
    LANDSCAPE("山水", DecoGroup.GUOFENG),
    SURF("浪涛", DecoGroup.GUOFENG),
    BIRD("飞鸟", DecoGroup.PASTORAL),
    KOI("锦鲤", DecoGroup.PASTORAL),
    CAT("狸奴", DecoGroup.PASTORAL),
    DOG("柴犬", DecoGroup.PASTORAL),
    CHRYSANTHEMUM("菊花", DecoGroup.PASTORAL),
    EAVE("檐角", DecoGroup.GUOFENG),
    BRIDGE("小桥", DecoGroup.GUOFENG),
    REED("蒹葭", DecoGroup.GUOFENG),
    SUNSET("落日", DecoGroup.SKY),
    GLOWCLOUD("晚霞", DecoGroup.SKY),
    DAWN("朝阳", DecoGroup.SKY),
    SUN("日暖", DecoGroup.SKY),
    SUNGLOW("夕阳", DecoGroup.SKY),
    STARS("星星", DecoGroup.SKY),
    QIN("琴", DecoGroup.ELEGANCE),
    QI("棋", DecoGroup.ELEGANCE),
    SHU("书", DecoGroup.ELEGANCE),
    HUA("画", DecoGroup.ELEGANCE),
    JIAN("剑", DecoGroup.ELEGANCE),
    TEA("茶", DecoGroup.ELEGANCE)
}

/**
 * 卡片全部视觉参数。颜色为 ARGB Long，尺寸以 360 设计宽为基准。
 *
 * 标注 @Immutable 让 Compose 能跳过参数未变化的子树：本类字段全部为不可变值类型，
 * 装饰集合与逐字样式字典都只在整对象替换时更新，从不原地修改。
 */
@androidx.compose.runtime.Immutable
data class CardStyle(
    val presetId: String? = null,
    val ratio: CardRatio = CardRatio.POSTCARD,
    val background: BackgroundKind = BackgroundKind.PAPER,
    val bgSeed: Int = 7,
    val bgAngle: Float = 135f,
    val colorBg1: Long = 0xFFF5EFE2,
    val colorBg2: Long = 0xFFE8DCC8,
    val colorText: Long = 0xFF2B2620,
    val colorSub: Long = 0xFF8A7F6C,
    val colorAccent: Long = 0xFFC8402F,
    val font: FontKind = FontKind.KAI,
    val fontSize: Float = 20f,
    val lineHeight: Float = 1.7f,
    val letterSpacing: Float = 1f,
    /** 正文起始位置：0 = 横排顶部 / 竖排最右，1 = 横排底部 / 竖排最左，0.5 = 居中。 */
    val textShift: Float = 0.5f,
    val align: AlignKind = AlignKind.CENTER,
    val vertical: Boolean = false,
    val padding: Float = 0.12f,
    val paddingLeft: Float = padding,
    val paddingRight: Float = padding,
    val paddingTop: Float = padding,
    val paddingBottom: Float = padding,
    val corner: Float = 0.03f,
    val shadow: Boolean = true,
    val sealText: String = "",
    val sealFree: Boolean = false,
    val sealPosX: Float = 0.85f,
    val sealPosY: Float = 0.85f,
    val decorations: Set<Decoration> = setOf(Decoration.SEAL)
)

/** 单字富文本样式。null 颜色表示继承卡片主色。 */
@androidx.compose.runtime.Immutable
data class CharStyle(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val emphasis: Boolean = false,
    val color: Long? = null,
    val highlight: Long? = null,
    val scale: Float = 1f
)

@androidx.compose.runtime.Immutable
data class CardContent(
    val text: String = "",
    val signature: String = "",
    val showDate: Boolean = false,
    val dateText: String = "",
    val lunarDate: Boolean = false,
    val charStyles: Map<Int, CharStyle> = emptyMap()
)

data class ThemePreset(
    val id: String,
    val name: String,
    val desc: String,
    val style: CardStyle
)