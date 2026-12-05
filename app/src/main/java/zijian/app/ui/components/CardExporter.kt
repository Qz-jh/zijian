package zijian.app.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import zijian.app.model.CardContent
import zijian.app.model.CardStyle
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object CardExporter {

    /** 与预览完全同源的高分辨率渲染：宽度任意，密度随宽度缩放。 */
    fun renderBitmap(
        style: CardStyle,
        content: CardContent,
        resolver: FontFamily.Resolver,
        widthPx: Int = 1440
    ): Bitmap {
        val heightPx = (widthPx / style.ratio.aspect).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        bitmap.setHasAlpha(true)
        bitmap.eraseColor(android.graphics.Color.TRANSPARENT)
        val androidCanvas = android.graphics.Canvas(bitmap)
        val exportDensity = Density(widthPx / 360f, 1f)
        val measurer = TextMeasurer(resolver, exportDensity, LayoutDirection.Ltr, cacheSize = 128)
        CanvasDrawScope().draw(
            density = exportDensity,
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(androidCanvas),
            size = androidx.compose.ui.geometry.Size(widthPx.toFloat(), heightPx.toFloat())
        ) {
            drawCard(style, content, measurer)
        }
        return bitmap
    }

    suspend fun saveToGallery(context: Context, bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val name = "字笺_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date()) + ".png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/字笺")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("无法创建相册条目")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) error("写入图片失败")
                } ?: error("无法打开输出流")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                "已保存到相册 · Pictures/字笺"
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "字笺")
                dir.mkdirs()
                val file = File(dir, name)
                FileOutputStream(file).use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) error("写入图片失败")
                }
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/png"), null)
                "已保存到 ${file.absolutePath}"
            }
        }
    }

    suspend fun share(context: Context, bitmap: Bitmap): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "cards")
            dir.mkdirs()
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "zijian_card.png")
            FileOutputStream(file).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) error("写入图片失败")
            }
            val uri: Uri = FileProvider.getUriForFile(context, "zijian.app.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }
}