package zijian.app.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import zijian.app.R
import zijian.app.model.FontKind

object FontCatalog {
    val kai = FontFamily(Font(R.font.lxgw_wenkai))
    val display = FontFamily(Font(R.font.smiley_sans))

    fun of(kind: FontKind): FontFamily = when (kind) {
        FontKind.SANS -> FontFamily.SansSerif
        FontKind.SERIF -> FontFamily.Serif
        FontKind.KAI -> kai
        FontKind.DISPLAY -> display
        FontKind.MONO -> FontFamily.Monospace
    }
}