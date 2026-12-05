package zijian.app.ui.components

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.random.Random

/**
 * 渐变抖动贴图。
 *
 * Compose/Skia 画渐变时不做 dither，8bit 合成到屏幕后，缓变区会析出一圈圈等高线：
 * 预览尺寸下每级色阶只隔几个像素，看着像"背景脏、有一条条脏线"；
 * 导出 1440px 时每级色阶铺得更开，反而没那么显眼。这就是"高清图反而看不出来"的原因。
 *
 * 叠一张 64×64、白黑各半、alpha≈1.6%（等效 ±0.5 级色阶）的噪声贴图，把台阶打散成颗粒：
 * 预览里色带消失，高清导出时颗粒只有 1px、低于人眼分辨，等于看不见。
 */
internal object GradientNoise {
    private const val SIZE = 64

    // 白/黑各半、alpha = 2/255：在深色底上约挪动 ±1 级色阶，浅色底上更轻，
    // 刚好把 8bit 的台阶打散，又不会把底色整体提亮或显颗粒。
    private const val ALPHA = 2

    val brush: ShaderBrush by lazy {
        val random = Random(20260101)
        val pixels = IntArray(SIZE * SIZE)
        for (i in pixels.indices) {
            pixels[i] = if (random.nextBoolean()) {
                (ALPHA shl 24) or 0x00FFFFFF
            } else {
                ALPHA shl 24
            }
        }
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
}

/** 只在渐变类背景上叠抖动：平涂的纯色、点阵、网格不需要，加了反而显颗粒。 */
internal fun DrawScope.drawGradientDither() {
    drawRect(GradientNoise.brush)
}
