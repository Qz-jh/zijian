package zijian.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import zijian.app.model.CardContent
import zijian.app.model.CardStyle

@Composable
fun CardPreview(
    style: CardStyle,
    content: CardContent,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer(cacheSize = 256)
    val shape = RoundedCornerShape((style.corner * 100).toInt().coerceIn(0, 50))
    Box(
        modifier
            .then(
                if (style.shadow) Modifier.shadow(20.dp, shape, clip = false)
                else Modifier
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCard(style, content, measurer)
        }
    }
}