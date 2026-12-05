package zijian.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** 应用工作台双主题：深色「墨案」与浅色「宣纸」，跟随系统切换。卡片自身配色不受影响。 */
data class ZiJianPalette(
    val background: Color,
    val surface: Color,
    val surface2: Color,
    val outline: Color,
    val text: Color,
    val muted: Color,
    val cinnabar: Color,
    val cinnabarDeep: Color,
    val gold: Color,
    val jade: Color,
    val workbenchDot: Color
)

private val DarkPalette = ZiJianPalette(
    background = Color(0xFF14161F),
    surface = Color(0xFF1C202C),
    surface2 = Color(0xFF252A39),
    outline = Color(0xFF343A4D),
    text = Color(0xFFEFE7D6),
    muted = Color(0xFF9C95A6),
    cinnabar = Color(0xFFE05A47),
    cinnabarDeep = Color(0xFFC8402F),
    gold = Color(0xFFD9A441),
    jade = Color(0xFF6FA08C),
    workbenchDot = Color(0x09FFFFFF)
)

private val LightPalette = ZiJianPalette(
    background = Color(0xFFF3EDE1),
    surface = Color(0xFFFBF8F1),
    surface2 = Color(0xFFEFE8D9),
    outline = Color(0xFFD9D0BD),
    text = Color(0xFF2B2620),
    muted = Color(0xFF7A7060),
    cinnabar = Color(0xFFC8402F),
    cinnabarDeep = Color(0xFFB23A2A),
    gold = Color(0xFF8A6A1F),
    jade = Color(0xFF3F7D6E),
    workbenchDot = Color(0x0D2B2620)
)

val LocalZiJianPalette = staticCompositionLocalOf { DarkPalette }

val InkBackground: Color @Composable get() = LocalZiJianPalette.current.background
val InkSurface: Color @Composable get() = LocalZiJianPalette.current.surface
val InkSurface2: Color @Composable get() = LocalZiJianPalette.current.surface2
val InkOutline: Color @Composable get() = LocalZiJianPalette.current.outline
val PaperCream: Color @Composable get() = LocalZiJianPalette.current.text
val MutedText: Color @Composable get() = LocalZiJianPalette.current.muted
val Cinnabar: Color @Composable get() = LocalZiJianPalette.current.cinnabar
val CinnabarDeep: Color @Composable get() = LocalZiJianPalette.current.cinnabarDeep
val GoldLeaf: Color @Composable get() = LocalZiJianPalette.current.gold
val Jade: Color @Composable get() = LocalZiJianPalette.current.jade
val WorkbenchDot: Color @Composable get() = LocalZiJianPalette.current.workbenchDot

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFE05A47),
    onPrimary = Color(0xFFFFF6F0),
    primaryContainer = Color(0xFFC8402F),
    onPrimaryContainer = Color(0xFFFFE3D9),
    secondary = Color(0xFFD9A441),
    onSecondary = Color(0xFF2A1F08),
    secondaryContainer = Color(0xFF4A3A1A),
    onSecondaryContainer = Color(0xFFF5DFAE),
    tertiary = Color(0xFF6FA08C),
    onTertiary = Color(0xFF0E241C),
    background = Color(0xFF14161F),
    onBackground = Color(0xFFEFE7D6),
    surface = Color(0xFF1C202C),
    onSurface = Color(0xFFEFE7D6),
    surfaceVariant = Color(0xFF252A39),
    onSurfaceVariant = Color(0xFF9C95A6),
    outline = Color(0xFF343A4D),
    outlineVariant = Color(0xFF2A2F3F),
    error = Color(0xFFFF8A7A),
    onError = Color(0xFF3A0F08)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFFC8402F),
    onPrimary = Color(0xFFFFF6F0),
    primaryContainer = Color(0xFFF6DDD4),
    onPrimaryContainer = Color(0xFF7A2A1C),
    secondary = Color(0xFF8A6A1F),
    onSecondary = Color(0xFFFFF8EC),
    secondaryContainer = Color(0xFFF0E3C2),
    onSecondaryContainer = Color(0xFF5C4A1E),
    tertiary = Color(0xFF3F7D6E),
    onTertiary = Color(0xFFF2FAF6),
    background = Color(0xFFF3EDE1),
    onBackground = Color(0xFF2B2620),
    surface = Color(0xFFFBF8F1),
    onSurface = Color(0xFF2B2620),
    surfaceVariant = Color(0xFFEFE8D9),
    onSurfaceVariant = Color(0xFF7A7060),
    outline = Color(0xFFD9D0BD),
    outlineVariant = Color(0xFFE5DECE),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFF6F0)
)

private val ZiJianTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontCatalog.kai,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = 2.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontCatalog.kai,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        letterSpacing = 1.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun ZiJianTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalZiJianPalette provides if (darkTheme) DarkPalette else LightPalette
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = ZiJianTypography,
            content = content
        )
    }
}