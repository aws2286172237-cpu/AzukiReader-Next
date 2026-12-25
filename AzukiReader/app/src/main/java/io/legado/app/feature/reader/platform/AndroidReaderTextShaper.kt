package io.legado.app.feature.reader.platform

import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.text.TextPaint
import androidx.core.net.toUri
import io.legado.app.feature.reader.core.layout.GlyphClusters
import io.legado.app.feature.reader.core.layout.ReaderFontBounds
import io.legado.app.feature.reader.core.layout.ReaderFontLineMetrics
import io.legado.app.feature.reader.core.layout.ReaderTextShaper
import io.legado.app.feature.reader.core.layout.clusterGlyphs
import io.legado.app.feature.reader.core.model.ReaderTextStyle
import io.legado.app.utils.validFontLeading
import splitties.init.appCtx
import java.io.File

object ReaderAndroidPaintFactory {
    /** 进程级字体缓存：同一 path/weight/italic/family 只做一次磁盘读取与解析。 */
    private val typefaceCache = java.util.concurrent.ConcurrentHashMap<String, Typeface>()
    private val customBaseCache = java.util.concurrent.ConcurrentHashMap<String, Typeface>()
    private val variableFontCache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    fun create(style: ReaderTextStyle): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = style.colorArgb
            textSize = style.fontSizePx
            val hasCustomFont = style.fontPath.isNotBlank() && loadCustomBaseTypeface(style.fontPath) != null
            val isVariableCustomFont = hasCustomFont && isVariableFont(style.fontPath)
            typeface = loadTypeface(style.fontPath, style.fontWeight, false, style.fontFamily)
            // Match the reader's synthetic italic; don't substitute another font's italic face.
            textSkewX = if (style.italic) -0.25f else 0f
            isLinearText = style.linearText
            isStrikeThruText = style.strikeThrough
            isUnderlineText = style.nativeUnderline
            if (hasCustomFont && !isVariableCustomFont) {
                // 静态自定义 TTF/OTF（无 fvar 表）在部分 ROM 上调用 setFontVariationSettings
                // 或 Typeface.create(base, weight) 会静默回落系统默认黑体，改用 fakeBold 保字形。
                isFakeBoldText = style.fontWeight >= 600
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                // 对照旧 View `ChapterProvider`：只有显式字重（100..900，映射后落在
                // bold/light 档位）才写 `wght`；`400` 在本仓库语义是"未设置/常规"
                // （见 LegacyReaderStyleRangeMapper 的 400 约定），旧版此时完全不动
                // Paint，强写 `wght 400` 会把字体自带的默认实例（如 500）改细。
                style.fontWeight.takeIf { it != 400 }
                    ?.let { setFontVariationSettings("'wght' $it") }
            }
            style.shadow?.let { setShadowLayer(it.radiusPx, it.dxPx, it.dyPx, it.colorArgb) }
        }

    fun createTextPaint(style: ReaderTextStyle): TextPaint = TextPaint(create(style))

    /** 行盒基线偏移：行高已排除异常 leading（见 PaintExtensions.validFontLeading）。 */
    fun baselineOffset(paint: Paint): Float = paint.fontMetrics.let { paint.validFontLeading - it.ascent }

    private fun loadCustomBaseTypeface(path: String): Typeface? {
        if (path.isBlank()) return null
        customBaseCache[path]?.let { return it }
        val loaded = runCatching {
            when {
                path.startsWith("asset://", ignoreCase = true) -> {
                    val assetPath = path.removePrefix("asset://").removePrefix("/")
                    Typeface.createFromAsset(appCtx.assets, assetPath)
                }
                path.startsWith("content://", ignoreCase = true) ->
                    appCtx.contentResolver.openFileDescriptor(path.toUri(), "r")?.use {
                        Typeface.Builder(it.fileDescriptor).build()
                    }
                // 应用私有字体目录里的字体 uri 是 file:// 形式，直接交给 File(path) 会被
                // 当成不存在的相对路径，选中字体后静默回落默认字体。
                path.startsWith("file://", ignoreCase = true) -> {
                    val decoded = path.toUri().path
                    val file = decoded?.let(::File)?.takeIf(File::isFile)
                        ?: File(path.removePrefix("file://")).takeIf(File::isFile)
                    file?.let { Typeface.Builder(it).build() }
                }
                File(path).isFile -> Typeface.Builder(File(path)).build()
                else -> null
            }
        }.getOrNull()
        if (loaded != null) {
            customBaseCache[path] = loaded
        }
        return loaded
    }

    private fun isVariableFont(path: String): Boolean {
        if (path.isBlank()) return false
        variableFontCache[path]?.let { return it }
        val hasFvar = runCatching {
            val stream = when {
                path.startsWith("asset://", ignoreCase = true) ->
                    appCtx.assets.open(path.removePrefix("asset://").removePrefix("/"))
                path.startsWith("content://", ignoreCase = true) ->
                    appCtx.contentResolver.openInputStream(path.toUri())
                path.startsWith("file://", ignoreCase = true) -> {
                    val decoded = path.toUri().path
                    val file = decoded?.let(::File)?.takeIf(File::isFile)
                        ?: File(path.removePrefix("file://")).takeIf(File::isFile)
                    file?.inputStream()
                }
                File(path).isFile -> File(path).inputStream()
                else -> null
            } ?: return@runCatching false
            stream.use { input ->
                val header = ByteArray(12)
                if (input.read(header) < 12) return@use false
                val numTables = ((header[4].toInt() and 0xFF) shl 8) or (header[5].toInt() and 0xFF)
                val record = ByteArray(16)
                for (i in 0 until numTables.coerceAtMost(256)) {
                    if (input.read(record) < 16) break
                    if (record[0] == 'f'.code.toByte() &&
                        record[1] == 'v'.code.toByte() &&
                        record[2] == 'a'.code.toByte() &&
                        record[3] == 'r'.code.toByte()
                    ) {
                        return@use true
                    }
                }
                false
            }
        }.getOrDefault(false)
        variableFontCache[path] = hasFvar
        return hasFvar
    }

    fun loadTypeface(path: String, weight: Int, italic: Boolean, family: String = "sans-serif"): Typeface {
        val key = "$path|$weight|$italic|$family"
        typefaceCache[key]?.let { return it }
        val customBase = loadCustomBaseTypeface(path)
        if (customBase != null && !isVariableFont(path)) {
            // 静态自定义字体（如仓耳今楷、空山楷、方正精楷）直接返回原 Typeface，
            // 避免 Typeface.create(base, weight, italic) 在部分设备/非 400 weightClass 字体上回落系统黑体。
            typefaceCache[key] = customBase
            return customBase
        }
        val base = customBase ?: Typeface.create(family, Typeface.NORMAL)
        val typeface = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(base, weight.coerceIn(1, 1000), italic)
        } else {
            val typefaceStyle = when {
                weight >= 600 && italic -> Typeface.BOLD_ITALIC
                weight >= 600 -> Typeface.BOLD
                italic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            Typeface.create(base, typefaceStyle)
        }
        typefaceCache[key] = typeface
        return typeface
    }
}

/** Android shaping boundary. The paint must match the paint used by ReaderCanvasSurface. */
class AndroidReaderTextShaper(paint: TextPaint) : ReaderTextShaper {
    // Pagination inserts the gap between clusters. Do not include it again in glyph widths.
    private val paint = TextPaint(paint).apply { letterSpacing = 0f }
    override val fontBounds = this.paint.fontMetrics.let { ReaderFontBounds(it.top, it.bottom, it.descent) }
    override val fontLineMetrics = this.paint.fontMetrics.let {
        // 行盒高度与 utils/PaintExtensions.textHeight 同规则：异常 leading 不计入
        //（如方正新楷体声明 leading≈1em，原样计入会让行高翻倍、空隙全在字形上方）
        val height = it.descent - it.ascent + this.paint.validFontLeading
        ReaderFontLineMetrics(
            heightPx = height,
            baselineOffsetPx = height - it.descent,
            ascentPx = -it.ascent,
            descentPx = it.descent,
        )
    }

    override fun shape(text: String): GlyphClusters {
        if (text.isEmpty()) return GlyphClusters(emptyList(), FloatArray(0))
        val widths = FloatArray(text.length)
        paint.getTextWidths(text, widths)
        return clusterGlyphs(text, widths)
    }
}
