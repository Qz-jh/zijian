package zijian.app.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zijian.app.model.CardContent
import zijian.app.model.CardStyle
import kotlin.math.roundToInt

/**
 * 预设缩略图位图缓存。
 *
 * 主题面板此前每个格子都是一个完整 [CardPreview]：每次滚动都会重新进入
 * 一次矢量绘制 + 逐字排版，并把整张卡片的绘制指令重放一遍。预设本身是静态内容，
 * 这里一次性把卡片栅格化成位图（后台线程），之后滚动只是一次 drawImage。
 */
object PresetThumbCache {

    private const val THUMB_W = 288
    private const val THUMB_ASPECT = 0.78f // 与列表里卡片容器的宽高比一致

    private val cache = object : LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    fun cached(key: String): ImageBitmap? = cache.get(key)

    suspend fun load(
        key: String,
        style: CardStyle,
        content: CardContent,
        resolver: FontFamily.Resolver
    ): ImageBitmap {
        cached(key)?.let { return it }
        val image = withContext(Dispatchers.Default) { render(style, content, resolver) }
        cache.put(key, image)
        return image
    }

    private fun render(style: CardStyle, content: CardContent, resolver: FontFamily.Resolver): ImageBitmap {
        val w = THUMB_W
        val h = (w / THUMB_ASPECT).roundToInt()
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val density = Density(w / 360f, 1f)
        val measurer = TextMeasurer(resolver, density, LayoutDirection.Ltr, cacheSize = 48)
        CanvasDrawScope().draw(
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(android.graphics.Canvas(bitmap)),
            size = androidx.compose.ui.geometry.Size(w.toFloat(), h.toFloat())
        ) {
            drawCard(style, content, measurer)
        }
        return bitmap.asImageBitmap()
    }
}

/** 主题格子的缩略图：先给底色占位，位图就绪后直接贴图，不再逐帧矢量重绘。 */
@Composable
fun PresetThumb(
    key: String,
    style: CardStyle,
    content: CardContent,
    modifier: Modifier = Modifier
) {
    val resolver = LocalFontFamilyResolver.current
    var image by remember(key) { mutableStateOf(PresetThumbCache.cached(key)) }
    LaunchedEffect(key) {
        if (image == null) {
            image = PresetThumbCache.load(key, style, content, resolver)
        }
    }
    Box(modifier.background(Color(style.colorBg1))) {
        image?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )
        }
    }
}
