package zijian.app.model

/** 纯 Kotlin 行式序列化，便于持久化与 JVM 自检。 */
object StyleCodec {

    fun encode(s: CardStyle): String = buildString {
        appendLine("presetId=${s.presetId ?: ""}")
        appendLine("ratio=${s.ratio.name}")
        appendLine("background=${s.background.name}")
        appendLine("bgSeed=${s.bgSeed}")
        appendLine("bgAngle=${s.bgAngle}")
        appendLine("colorBg1=${s.colorBg1}")
        appendLine("colorBg2=${s.colorBg2}")
        appendLine("colorText=${s.colorText}")
        appendLine("colorSub=${s.colorSub}")
        appendLine("colorAccent=${s.colorAccent}")
        appendLine("font=${s.font.name}")
        appendLine("fontSize=${s.fontSize}")
        appendLine("lineHeight=${s.lineHeight}")
        appendLine("letterSpacing=${s.letterSpacing}")
        appendLine("textShift=${s.textShift}")
        appendLine("align=${s.align.name}")
        appendLine("vertical=${s.vertical}")
        appendLine("padding=${s.padding}")
        appendLine("paddingLeft=${s.paddingLeft}")
        appendLine("paddingRight=${s.paddingRight}")
        appendLine("paddingTop=${s.paddingTop}")
        appendLine("paddingBottom=${s.paddingBottom}")
        appendLine("corner=${s.corner}")
        appendLine("shadow=${s.shadow}")
        appendLine("sealText=${s.sealText}")
        appendLine("sealFree=${s.sealFree}")
        appendLine("sealPosX=${s.sealPosX}")
        appendLine("sealPosY=${s.sealPosY}")
        append("decorations=${s.decorations.joinToString(",") { it.name }}")
    }

    fun decode(raw: String): CardStyle? = runCatching {
        val map = raw.lines()
            .filter { it.contains('=') }
            .associate { it.substringBefore('=') to it.substringAfter('=') }
        val d = CardStyle()
        CardStyle(
            presetId = map["presetId"]?.takeIf { it.isNotEmpty() },
            ratio = enumOrDefault(map["ratio"], d.ratio),
            background = enumOrDefault(map["background"], d.background),
            bgSeed = map["bgSeed"]?.toIntOrNull() ?: d.bgSeed,
            bgAngle = map["bgAngle"]?.toFloatOrNull() ?: d.bgAngle,
            colorBg1 = map["colorBg1"]?.toLongOrNull() ?: d.colorBg1,
            colorBg2 = map["colorBg2"]?.toLongOrNull() ?: d.colorBg2,
            colorText = map["colorText"]?.toLongOrNull() ?: d.colorText,
            colorSub = map["colorSub"]?.toLongOrNull() ?: d.colorSub,
            colorAccent = map["colorAccent"]?.toLongOrNull() ?: d.colorAccent,
            font = enumOrDefault(map["font"], d.font),
            fontSize = map["fontSize"]?.toFloatOrNull() ?: d.fontSize,
            lineHeight = map["lineHeight"]?.toFloatOrNull() ?: d.lineHeight,
            letterSpacing = map["letterSpacing"]?.toFloatOrNull() ?: d.letterSpacing,
            textShift = map["textShift"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: d.textShift,
            align = enumOrDefault(map["align"], d.align),
            vertical = map["vertical"]?.toBooleanStrictOrNull() ?: d.vertical,
            padding = map["padding"]?.toFloatOrNull() ?: d.padding,
            paddingLeft = map["paddingLeft"]?.toFloatOrNull() ?: (map["padding"]?.toFloatOrNull() ?: d.paddingLeft),
            paddingRight = map["paddingRight"]?.toFloatOrNull() ?: (map["padding"]?.toFloatOrNull() ?: d.paddingRight),
            paddingTop = map["paddingTop"]?.toFloatOrNull() ?: (map["padding"]?.toFloatOrNull() ?: d.paddingTop),
            paddingBottom = map["paddingBottom"]?.toFloatOrNull() ?: (map["padding"]?.toFloatOrNull() ?: d.paddingBottom),
            corner = map["corner"]?.toFloatOrNull() ?: d.corner,
            shadow = map["shadow"]?.toBooleanStrictOrNull() ?: d.shadow,
            sealText = (map["sealText"] ?: "").take(2),
            sealFree = map["sealFree"]?.toBooleanStrictOrNull() ?: d.sealFree,
            sealPosX = map["sealPosX"]?.toFloatOrNull()?.coerceIn(0.05f, 0.95f) ?: d.sealPosX,
            sealPosY = map["sealPosY"]?.toFloatOrNull()?.coerceIn(0.05f, 0.95f) ?: d.sealPosY,
            decorations = map["decorations"]
                ?.split(",")
                ?.mapNotNull { name -> Decoration.entries.firstOrNull { it.name == name } }
                ?.toSet()
                ?: d.decorations
        )
    }.getOrNull()

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}