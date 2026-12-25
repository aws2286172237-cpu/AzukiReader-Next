package io.legado.app.feature.bookshelf.archive

import io.legado.app.domain.model.settings.hasBackgroundImage

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil3.SingletonImageLoader
import coil3.asDrawable
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import io.legado.app.feature.bookshelf.ring.RingBook
import io.legado.app.ui.theme.LegadoTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign

/**
 * 两种新增书架展示风格（数据复用 [RingBook]，封面由调用方渲染）：
 * - [WineRedBigCoverShelf]「见山大封面」：整页只在正中显示 1 本立体书（左右不露出相邻书），
 *   左右拖动 / 甩动切换：按参考录屏前 1 秒——当前书保持朝前、整本随手指平移出屏，
 *   相邻书从同侧略带转角滑入正中、说明文字随书平移；新书居中后自动播放一次「书本转身」
 *   （绕竖轴转向书页断面再转回，首次进入也播放，拖动会打断）。
 *   书名 + 作者·进度 + 玻璃「继续阅读」胶囊 + 页点；不再有「全部藏书」入口，整页只有这一本书。
 *   排版 1:1 取自「见山」(Jianshan-Offline) 的 .rail / .caption / .dots / .glass：
 *   封面宽 `clamp(76px, min(54vw, (100vh - 432px) / 1.44), 250px)`、高 = 宽 × 1.44、
 *   圆角 4/9/9/4、阴影 `0 16px 25px -8px #13293d42, 0 2px 5px #11223327`；
 *   标题 25px 粗体、胶囊高 46px/min-width 144px、圆形按钮 44px、页点 5px/选中 16px。
 *   文字按见山的 px 定尺（dp → sp），不受系统字体缩放影响；整页背景由调用方按 [rememberCoverAura]
 *   的主色绘制（见山 shelfTint 的 --sky/--aura/--fade）。
 * - [MangaHeroShelf]「漫画书架」：仿 KiokuYomi 书架——通栏封面 hero + 居中文字 + 页点，
 *   下方同一封面的模糊暗底上放「热门 / 更多」横滑封面行。
 */

@Composable
private fun ShelfEmptyPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "书架还是空的",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                "添加书籍后会显示在这里",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
            )
        }
    }
}

/** 见山 .readRing：19px 进度环，描边跟随正文色。 */
@Composable
private fun ReadRing(percent: Float, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(19.dp)) {
        val stroke = 2.dp.toPx()
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(stroke / 2f, stroke / 2f)
        drawArc(
            color = tint.copy(alpha = 0.16f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(stroke),
        )
        drawArc(
            color = tint.copy(alpha = 0.8f),
            startAngle = -90f,
            sweepAngle = 360f * percent.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

/**
 * 见山 .dots：高 14px、间距 5px；点 5×5 圆角 4，选中项横向拉长到 16px；
 * 超过 9 本时改为「n / 总数」文字（12px）。
 */
@Composable
private fun ShelfDots(count: Int, current: Int, dark: Boolean, sub: Color, modifier: Modifier = Modifier) {
    if (count <= 1) return
    val dotIdle = if (dark) Color(0x40FFFFFF) else Color(0x3323374A)
    val dotActive = if (dark) Color(0xBCFFFFFF) else Color(0xAA23374A)
    val subSize = with(LocalDensity.current) { 12.dp.toSp() }
    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (count > 9) {
            Text("${current + 1} / $count", color = sub, fontSize = subSize)
        } else {
            repeat(count) { i ->
                val width by animateDpAsState(if (i == current) 16.dp else 5.dp, tween(220), label = "dot")
                Box(
                    Modifier
                        .width(width)
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (i == current) dotActive else dotIdle)
                )
            }
        }
    }
}

/**
 * 见山立体书模型（按参考录屏）：正面封面 + 右侧书页断面 + 左侧书脊，三个面共用封面两侧的竖直折线，
 * 绕竖轴 [angleDeg] 转动时按真实透视展开侧面（负值右缘朝向观察者 → 露书页；正值左缘朝向观察者 → 露书脊）。
 * Compose graphicsLayer 的 rotationY 正值使右侧退远，负值使右侧靠近。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookModel3D(
    angleDeg: Float,
    coverWidth: Dp,
    coverHeight: Dp,
    thickness: Dp,
    spineColor: Color,
    pagesColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    cover: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val dark = LegadoTheme.isDark
    val camPx = 12f * density.density
    val coverPx = with(density) { coverWidth.toPx() }
    val cosA = cos(Math.toRadians(angleDeg.toDouble())).toFloat()
    // 封面绕靠近观察者那一侧的折线旋转，再整体平移，让书的视觉中心始终停在原处
    val showPages = angleDeg <= 0f
    val shiftPx = (if (showPages) -1f else 1f) * coverPx * 0.5f * (1f - cosA)
    val coverShape = RoundedCornerShape(4.dp, 9.dp, 9.dp, 4.dp)
    val sideShade = if (dark) Color.Black.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.16f)
    val spineDark = if (dark) Color.Black.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.26f)
    val spineLight = Color.White.copy(alpha = if (dark) 0.08f else 0.22f)

    Box(modifier) {
        if (showPages) {
            // 右侧书页断面：以封面右缘为折线，与封面成 90°，封面右缘靠近时自然露出
            Box(
                Modifier
                    .offset(x = thickness + coverWidth)
                    .width(thickness)
                    .fillMaxHeight()
                    .graphicsLayer {
                        rotationY = angleDeg + 90f
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        cameraDistance = camPx
                        translationX = shiftPx
                    }
                    .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                    .background(pagesColor),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.horizontalGradient(
                            0f to sideShade,
                            0.22f to Color.Transparent,
                            0.8f to Color.Transparent,
                            1f to sideShade.copy(alpha = sideShade.alpha * 0.6f),
                        )
                    )
                    // 页纹：极细的横向暗线
                    val step = 3.dp.toPx()
                    val lineColor = Color.Black.copy(alpha = if (dark) 0.18f else 0.08f)
                    var y = step
                    while (y < size.height) {
                        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += step
                    }
                }
            }
        } else {
            // 左侧书脊：以封面左缘为折线，颜色取封面主色
            Box(
                Modifier
                    .offset(x = 0.dp)
                    .width(thickness)
                    .fillMaxHeight()
                    .graphicsLayer {
                        rotationY = angleDeg - 90f
                        transformOrigin = TransformOrigin(1f, 0.5f)
                        cameraDistance = camPx
                        translationX = shiftPx
                    }
                    .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp))
                    .background(spineColor),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.horizontalGradient(
                            0f to spineDark,
                            0.16f to Color.Transparent,
                            0.5f to spineLight,
                            0.86f to Color.Transparent,
                            1f to spineDark,
                        )
                    )
                }
                // 书脊折痕微光（靠封面一侧）
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(1.5.dp)
                        .background(Color.White.copy(alpha = if (dark) 0.18f else 0.45f))
                )
            }
        }
        // 正面封面
        Box(
            Modifier
                .offset(x = thickness)
                .width(coverWidth)
                .height(coverHeight)
                .graphicsLayer {
                    rotationY = angleDeg
                    transformOrigin = TransformOrigin(if (showPages) 1f else 0f, 0.5f)
                    cameraDistance = camPx
                    translationX = shiftPx
                }
                .shadow(
                    elevation = 16.dp,
                    shape = coverShape,
                    clip = false,
                    ambientColor = Color(0x27112233),
                    spotColor = Color(0x4213293D),
                )
                .clip(coverShape)
                .border(1.dp, Color(0x0D223344), coverShape)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        ) {
            cover(Modifier.fillMaxSize())
            // 见山 .cover:after：左侧 9% 的书脊光影（暗边 → 亮脊 → 淡暗 → 消失）。
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(coverWidth * 0.09f)
                    .background(
                        Brush.horizontalGradient(
                            0f to Color.Black.copy(alpha = 0.27f),
                            0.22f to Color.Transparent,
                            0.33f to Color.White.copy(alpha = 0.2f),
                            0.55f to Color.Black.copy(alpha = 0.07f),
                            1f to Color.Transparent,
                        )
                    )
            )
        }
    }
}

/**
 * 见山 pigment()：按色相分 24 桶统计「彩度加权」主色，再做邻桶平滑，
 * 最后把结果归一化到 90..220 的中间调，避免整页被纯黑/纯白封面带偏。
 */
private fun pigmentOf(bitmap: Bitmap): Color? {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val bins = Array(24) { FloatArray(4) }
    for (p in pixels) {
        val a = (p ushr 24) and 0xFF
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        val hi = maxOf(r, g, b)
        val lo = minOf(r, g, b)
        val chroma = hi - lo
        // 透明、过暗、近灰的像素不参与取色
        if (a <= 185 || hi <= 36 || chroma <= 15) continue
        val hue = when (hi) {
            r -> (g - b).toFloat() / chroma
            g -> 2f + (b - r).toFloat() / chroma
            else -> 4f + (r - g).toFloat() / chroma
        }
        val index = ((Math.round(hue * 4f + 24f)) % 24 + 24) % 24
        val bin = bins[index]
        bin[0] += r * chroma
        bin[1] += g * chroma
        bin[2] += b * chroma
        bin[3] += chroma.toFloat()
    }
    var best: FloatArray? = null
    var bestWeight = 0f
    for (i in 0 until 24) {
        val prev = bins[(i + 23) % 24]
        val next = bins[(i + 1) % 24]
        val smoothed = FloatArray(4) { j -> bins[i][j] + 0.45f * (prev[j] + next[j]) }
        if (smoothed[3] > bestWeight) {
            bestWeight = smoothed[3]
            best = smoothed
        }
    }
    val bin = best ?: return null
    if (bin[3] < 240f) return null
    val rgb = floatArrayOf(bin[0] / bin[3], bin[1] / bin[3], bin[2] / bin[3])
    val lo = rgb.min()
    val range = maxOf(35f, rgb.max() - lo)
    val channels = rgb.map { (90 + 130 * (it - lo) / range).toInt().coerceIn(0, 255) }
    return Color(channels[0], channels[1], channels[2])
}

private val coverAuraCache = LruCache<String, Color>(128)

/** 加载封面缩略图并提取主色（见山 prepareColor）。 */
@Composable
internal fun rememberCoverAura(coverUrl: String?): Color? {
    val context = LocalContext.current
    var color by remember(coverUrl) {
        mutableStateOf(coverUrl?.takeIf { it.isNotBlank() }?.let { coverAuraCache.get(it) })
    }
    LaunchedEffect(coverUrl) {
        val key = coverUrl?.takeIf { it.isNotBlank() }
        if (key == null) {
            color = null
            return@LaunchedEffect
        }
        coverAuraCache.get(key)?.let { cached ->
            color = cached
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(key)
                    .size(72, 72)
                    .allowHardware(false)
                    .build()
                val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult
                    ?: return@runCatching null
                val bitmap = result.image.asDrawable(context.resources).toBitmap(72, 72)
                pigmentOf(bitmap)
            }.getOrNull()
        }
        if (extracted != null) {
            coverAuraCache.put(key, extracted)
            color = extracted
        }
    }
    return color
}

/** 见山 .onShelf .glass / --lens-*：玻璃按钮的渐变底、顶部高光与描边色。 */
private class ShelfGlass(val top: Color, val base: Color, val glint: Color, val edge: Color)

@Composable
private fun rememberShelfGlass(): ShelfGlass {
    val dark = LegadoTheme.isDark
    return remember(dark) {
        if (dark) {
            ShelfGlass(
                top = Color(0xDD414851),
                base = Color(0xC41A212B),
                glint = Color(0x47FFFFFF),
                edge = Color(0x24FFFFFF),
            )
        } else {
            ShelfGlass(
                top = Color(0xDCFFFFFF),
                base = Color(0x91F1F5FA),
                glint = Color(0xF5FFFFFF),
                edge = Color(0xAFFFFFFF),
            )
        }
    }
}

private fun Modifier.shelfGlass(shape: Shape, glass: ShelfGlass): Modifier = this
    .clip(shape)
    .drawBehind {
        drawRect(
            Brush.linearGradient(
                colors = listOf(glass.top, glass.base),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
        )
        drawRect(
            Brush.radialGradient(
                colors = listOf(glass.glint, Color.Transparent),
                center = Offset(size.width * 0.14f, 0f),
                radius = size.height * 0.9f,
            )
        )
    }
    .border(1.dp, glass.edge, shape)

/** 让通栏内容向左右各溢出 [bleed]（抵消 LazyGrid 的横向 contentPadding），自身仍按原宽度参与布局。 */
internal fun Modifier.horizontalBleed(bleed: Dp): Modifier {
    if (bleed <= 0.dp) return this
    return this.layout { measurable, constraints ->
        val px = bleed.roundToPx()
        val width = (constraints.maxWidth + px * 2).coerceAtLeast(0)
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, placeable.height) { placeable.placeRelative(-px, 0) }
    }
}

/**
 * 主屏内容按 `systemBars ∪ displayCutout` 的横向 inset 留了边（曲面屏 / 两侧有 cutout 的机型左右会露出白边），
 * 返回同一数值作为通栏背景 / hero 的反向出血量，保证贴到屏幕物理边缘。
 */
@Composable
internal fun systemHorizontalBleed(): Dp {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val side = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)
    return with(density) {
        maxOf(side.getLeft(density, layoutDirection), side.getRight(density, layoutDirection)).toDp()
    }
}

/** 见山 .caption：标题 + 进度环、作者·进度、玻璃「继续阅读」胶囊 + 圆形更多按钮。 */
@Composable
private fun WineCaption(
    book: RingBook,
    onRead: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    alignStart: Boolean = false,
) {
    val density = LocalDensity.current
    val glass = rememberShelfGlass()
    val fg = MaterialTheme.colorScheme.onSurface
    val sub = MaterialTheme.colorScheme.onSurfaceVariant
    // 见山是 px 定尺的展示书架：字号按 dp 换算，不随系统字体缩放变化，保证与参考图 1:1。
    val titleSize = with(density) { (if (compact) 20.dp else 25.dp).toSp() }
    val titleLine = with(density) { (if (compact) 27.dp else 36.dp).toSp() }
    val subSize = with(density) { (if (compact) 12.dp else 13.dp).toSp() }
    val subLine = with(density) { (if (compact) 18.dp else 21.dp).toSp() }
    val pillSize = with(density) { (if (compact) 13.dp else 14.dp).toSp() }
    val percent = (book.progress.coerceIn(0f, 1f) * 100f).toInt()
    val line = listOfNotNull(book.author.takeIf { it.isNotBlank() }, "已读 $percent%").joinToString(" · ")
    val hAlign = if (alignStart) Alignment.Start else Alignment.CenterHorizontally
    val rowPad = if (alignStart) 0.dp else 29.dp
    val subPad = if (alignStart) 0.dp else 24.dp
    val btnHeight = if (compact) 40.dp else 46.dp
    val moreSize = if (compact) 40.dp else 44.dp
    Column(modifier, horizontalAlignment = hAlign) {
        Row(
            modifier = Modifier.padding(horizontal = rowPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(
                text = book.title,
                color = fg,
                fontSize = titleSize,
                lineHeight = titleLine,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            ReadRing(percent = book.progress, tint = fg)
        }
        Text(
            text = line,
            color = sub,
            fontSize = subSize,
            lineHeight = subLine,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = subPad),
        )

        Spacer(Modifier.height(if (compact) 10.dp else 6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .height(btnHeight)
                    .widthIn(min = if (compact) 128.dp else 144.dp)
                    .shelfGlass(RoundedCornerShape(40.dp), glass)
                    .clickable(onClick = onRead)
                    .padding(horizontal = if (compact) 16.dp else 19.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    if (book.progress > 0f) "继续阅读" else "开始阅读",
                    color = fg,
                    fontSize = pillSize,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Box(
                modifier = Modifier
                    .size(moreSize)
                    .shelfGlass(CircleShape, glass)
                    .clickable(onClick = onMore),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.MoreHoriz,
                    contentDescription = "书籍管理",
                    tint = fg,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WineRedBigCoverShelf(
    books: List<RingBook>,
    onBookClick: (RingBook) -> Unit,
    onBookLongClick: ((RingBook) -> Unit)? = null,
    cover: @Composable (RingBook, Modifier) -> Unit,
    modifier: Modifier = Modifier,
    /** 顶栏 / 悬浮底栏占位：整本书在二者之间垂直居中，整页不再有其他内容。 */
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    /** 当前封面主色回调，用于驱动整页背景（见山 shelfTint 的 --aura）。 */
    onAuraChanged: (Color?) -> Unit = {},
) {
    if (books.isEmpty()) {
        ShelfEmptyPlaceholder(modifier)
        return
    }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dark = LegadoTheme.isDark
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp
    val sub = MaterialTheme.colorScheme.onSurfaceVariant
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp && configuration.screenHeightDp < 540
    val freeHeight = (screenHeight - topInset - bottomInset).coerceAtLeast(160.dp)

    // 竖屏沿用见山原比例；横屏空间扁平，改走左右双栏陈列，封面按可用视口高度舒适放大、右侧放书名与按钮不撞底栏
    val coverWidth = if (isLandscape) {
        ((freeHeight * 0.80f) / 1.44f).coerceIn(92.dp, 152.dp)
    } else {
        minOf(screenWidth * 0.54f, (screenHeight - 432.dp) / 1.44f).coerceIn(76.dp, 250.dp)
    }
    val coverHeight = coverWidth * 1.44f
    val thickness = coverWidth * 0.11f
    val railHeight = if (isLandscape) coverHeight + 18.dp else coverHeight + 55.dp

    // 切书进度：0 = 当前书居中；>0 正切到下一本；<0 切到上一本。
    val progress = remember { Animatable(0f) }
    var current by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var dragPage by remember { mutableFloatStateOf(0f) }
    val index = current.coerceIn(0, books.lastIndex)
    val latestIndex by rememberUpdatedState(index)
    val page: Float = if (dragging) dragPage else progress.value
    val a = abs(page)
    val dir = sign(page)
    // 手指滑过一本书宽即完成一次切换；出屏 / 入屏位移按屏宽取，保证整本书滑出画面、再从画外滑入。
    val travelPx = with(density) { coverWidth.toPx() }
    val flingPx = with(density) { 900.dp.toPx() }
    val screenPx = with(density) { screenWidth.toPx() }
    val outPx = if (isLandscape) with(density) { (coverWidth * 1.65f).toPx() } else screenPx * 0.78f
    val inPx = if (isLandscape) with(density) { (coverWidth * 1.55f).toPx() } else screenPx * 0.72f
    val book = books[index]
    val neighborIndex = index + if (page > 0f) 1 else -1
    val neighbor = books.getOrNull(neighborIndex)
    val restAngle = 10f

    fun settle(velocity: Float) {
        val p = if (dragging) dragPage else progress.value
        dragging = false
        val at = latestIndex
        val hasNext = at < books.lastIndex
        val hasPrev = at > 0
        val commit = (abs(p) >= 0.32f || abs(velocity) > flingPx) && (p > 0f && hasNext || p < 0f && hasPrev)
        val target = when {
            !commit -> 0f
            p > 0f -> 1f
            else -> -1f
        }
        scope.launch {
            progress.snapTo(p)
            progress.animateTo(
                target,
                tween(if (commit) 340 else 260, easing = FastOutSlowInEasing),
            )
            if (commit) {
                current = (at + if (p > 0f) 1 else -1).coerceIn(0, books.lastIndex)
                progress.snapTo(0f)
            }
        }
    }

    // 见山 prepareColor：从封面取主色，驱动整页背景与书脊色。
    val aura = rememberCoverAura(book.coverUrl)
    LaunchedEffect(aura) { onAuraChanged(aura) }
    val spineColor = aura ?: if (dark) Color(0xFF3B4550) else Color(0xFF5B6B7A)
    val pagesColor = if (dark) Color(0xFFD8D0C2) else Color(0xFFF6F0E6)

    val captionMoving = dragging || a > 0.001f
    val captionAlpha = remember { Animatable(1f) }
    LaunchedEffect(captionMoving) {
        if (captionMoving) {
            captionAlpha.animateTo(0f, tween(90, easing = LinearEasing))
        } else {
            captionAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        }
    }
    val dragGestureModifier = Modifier.pointerInput(books.size, travelPx) {
        var tracker = VelocityTracker()
        detectHorizontalDragGestures(
            onDragStart = {
                tracker = VelocityTracker()
                dragging = true
                dragPage = progress.value
            },
            onDragEnd = { settle(tracker.calculateVelocity().x) },
            onDragCancel = { settle(0f) },
        ) { change, amount ->
            change.consume()
            tracker.addPosition(change.uptimeMillis, change.position)
            val inc = -amount / travelPx
            val at = latestIndex
            val blocked = inc > 0f && at >= books.lastIndex || inc < 0f && at <= 0
            dragPage = (dragPage + if (blocked) inc * 0.18f else inc).coerceIn(-1f, 1f)
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = freeHeight),
        contentAlignment = Alignment.Center,
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(dragGestureModifier)
                    .padding(horizontal = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(coverWidth + thickness * 2 + 52.dp)
                        .height(railHeight)
                        .clipToBounds(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .width(coverWidth + thickness * 2)
                            .height(coverHeight)
                            .graphicsLayer {
                                translationX = -dir * outPx * a
                                alpha = 1f - 0.9f * ((a - 0.7f) / 0.3f).coerceIn(0f, 1f)
                            },
                    ) {
                        BookModel3D(
                            angleDeg = restAngle * (1f - a) - 8f * a,
                            coverWidth = coverWidth,
                            coverHeight = coverHeight,
                            thickness = thickness,
                            spineColor = spineColor,
                            pagesColor = pagesColor,
                            onClick = { onBookClick(book) },
                            onLongClick = onBookLongClick?.let { cb -> { cb(book) } },
                            cover = { m -> cover(book, m) },
                        )
                    }
                    if (a > 0.001f && neighbor != null) {
                        Box(
                            Modifier
                                .width(coverWidth + thickness * 2)
                                .height(coverHeight)
                                .graphicsLayer {
                                    translationX = dir * inPx * (1f - a)
                                    alpha = (a / 0.3f).coerceIn(0f, 1f)
                                },
                        ) {
                            BookModel3D(
                                angleDeg = dir * 26f * (1f - a),
                                coverWidth = coverWidth,
                                coverHeight = coverHeight,
                                thickness = thickness,
                                spineColor = spineColor,
                                pagesColor = pagesColor,
                                onClick = {},
                                onLongClick = null,
                                cover = { m -> cover(neighbor, m) },
                            )
                        }
                    }
                }
                Spacer(Modifier.width(24.dp))
                Column(
                    modifier = Modifier.widthIn(min = 200.dp, max = 360.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center,
                ) {
                    key(index) {
                        WineCaption(
                            book = book,
                            onRead = { onBookClick(book) },
                            onMore = { onBookLongClick?.invoke(book) },
                            compact = true,
                            alignStart = true,
                            modifier = Modifier.graphicsLayer { alpha = captionAlpha.value },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    ShelfDots(count = books.size, current = index, dark = dark, sub = sub)
                }
            }
        } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 见山 .rail：封面在轨道内垂直居中，上留 31px；整条轨道都是横向拖动的手势区。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(railHeight)
                    .then(dragGestureModifier),
                contentAlignment = Alignment.Center,
            ) {
                // 当前书：按参考录屏前 1 秒——保持朝前、整本随手指平移出屏，只在离开画面前略微淡出。
                Box(
                    Modifier
                        .width(coverWidth + thickness * 2)
                        .height(coverHeight)
                        .graphicsLayer {
                            translationX = -dir * outPx * a
                            alpha = 1f - 0.9f * ((a - 0.7f) / 0.3f).coerceIn(0f, 1f)
                        },
                ) {
                    BookModel3D(
                        angleDeg = restAngle * (1f - a) - 8f * a,
                        coverWidth = coverWidth,
                        coverHeight = coverHeight,
                        thickness = thickness,
                        spineColor = spineColor,
                        pagesColor = pagesColor,
                        onClick = { onBookClick(book) },
                        onLongClick = onBookLongClick?.let { cb -> { cb(book) } },
                        cover = { m -> cover(book, m) },
                    )
                }

                // 相邻书：从同侧略带转角滑入，越靠近正中越转正；静止时完全不显示。
                if (a > 0.001f && neighbor != null) {
                    Box(
                        Modifier
                            .width(coverWidth + thickness * 2)
                            .height(coverHeight)
                            .graphicsLayer {
                                translationX = dir * inPx * (1f - a)
                                alpha = (a / 0.3f).coerceIn(0f, 1f)
                            },
                    ) {
                        BookModel3D(
                            angleDeg = dir * 26f * (1f - a),
                            coverWidth = coverWidth,
                            coverHeight = coverHeight,
                            thickness = thickness,
                            spineColor = spineColor,
                            pagesColor = pagesColor,
                            onClick = {},
                            onLongClick = null,
                            cover = { m -> cover(neighbor, m) },
                        )
                    }
                }
            }

            // 见山 .caption：说明文字固定居中、不跟书平移——拖动 / 吸附动画中原地快速渐隐，
            // 吸附到新书后再原地渐显；内容绑定已吸附的 index，连滑不会残留旧书名。
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                key(index) {
                    WineCaption(
                        book = book,
                        onRead = { onBookClick(book) },
                        onMore = { onBookLongClick?.invoke(book) },
                        modifier = Modifier.graphicsLayer { alpha = captionAlpha.value },
                    )
                }
            }

            // 见山 .dots：胶囊下方 16px，页点随当前书切换
            Spacer(Modifier.height(16.dp))
            ShelfDots(count = books.size, current = index, dark = dark, sub = sub)
        }
        }
    }
}
/**
 * 漫画书架页点（仿 KiokuYomi）：5px 圆点、间距 12px，选中项拉长为 9×6px 胶囊；超过 9 本显示「n / 总数」。
 * 颜色跟随文字带所在底色（封面取色色板的 onSurface）。
 */
@Composable
private fun MangaDots(count: Int, current: Int, color: Color, modifier: Modifier = Modifier) {
    if (count <= 1) return
    val density = LocalDensity.current
    val textSize = with(density) { 12.dp.toSp() }
    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (count > 9) {
            Text("${current + 1} / $count", color = color.copy(alpha = 0.72f), fontSize = textSize)
        } else {
            repeat(count) { i ->
                val active = i == current
                Box(
                    Modifier
                        .size(width = if (active) 9.dp else 5.dp, height = if (active) 6.dp else 5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color.copy(alpha = if (active) 0.95f else 0.4f))
                )
            }
        }
    }
}

/**
 * hero 封面轻度锐化（unsharp mask）：8 邻域均值作为模糊底，用「原图 − 模糊」的差值按 strength 加回边缘。
 * 只用于放大后发虚的小图封面（源站多为 400px 宽），不改变色调。
 */
private const val HERO_SHARPEN_AGSL = """
    uniform shader content;
    uniform float radius;
    uniform float strength;
    half4 main(float2 p) {
        half4 c = content.eval(p);
        half4 blur = (
            content.eval(p + float2(radius, 0.0)) +
            content.eval(p - float2(radius, 0.0)) +
            content.eval(p + float2(0.0, radius)) +
            content.eval(p - float2(0.0, radius))
        ) * 0.25;
        half3 rgb = clamp(c.rgb + (c.rgb - blur.rgb) * strength, half3(0.0), half3(1.0));
        return half4(rgb, c.a);
    }
"""

/**
 * 「漫画书架」（仿 KiokuYomi 书架，参考图）—— 第 7 版：背景复用「书籍简介页」BookInfoBackdrop 的方案。
 * 1. 封面按 1.31:1 铺满 hero 区（Crop，顶到状态栏、贴边），上半部完全清晰、不压黑、不模糊。
 * 2. 封面下半部用「简介页同款」渐变柔和过渡到「封面取色」的主题 surface：
 *    取色 / 色板与简介页 BookInfoColorTheme 完全同一套（rememberImageSeedColor → rememberThemeOverride）。
 *    按 hero 高度 H 定比例：封面清晰到 0.38H；书名 / 简介后方保持 0.62→0.90 的半透明 surface
 *    （封面隐约透出，不像「半截书」）；到 hero 底边才完全变成 surface。没有模糊层、没有压暗层。
 * 3. 书名、作者·进度、简介、页点都放在轮播页内部：**随封面一起平移**（不再渐隐渐显）。
 * 4. 「书架 / 更多」+ 横滑封面行落在 surface 上（onSurface / onSurfaceVariant）。
 *    书架整块高度 = hero + 书架区内容（不再撑满首屏，书籍列表紧跟其后，不留大片空白），
 *    底部最后 22dp 由 surface 渐变到透明，与页面底色柔和衔接，不出现颜色分层。
 * 5. 全宽贴边：主屏按 systemBars ∪ displayCutout 的横向 inset 留边，书架按同值反向出血。
 * 6. 下拉时整块下移，通过 [onTopChanged] 把块顶在窗口中的 y 回传，调用方据此把顶栏切回深色字；
 *    同时通过 [onSurfaceChanged] 回传取色 surface，调用方把下拉露出的区域（含状态栏条）填成同色，不再分层。
 * 7. 第 8 版：hero 封面层做轻度 unsharp mask 锐化，缓解源站小图（约 400px 宽）铺满后发虚。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MangaHeroShelf(
    books: List<RingBook>,
    onBookClick: (RingBook) -> Unit,
    onBookLongClick: ((RingBook) -> Unit)? = null,
    /** 全宽大图封面（Crop 铺满），与小封面渲染可不同。 */
    heroCover: @Composable (RingBook, Modifier) -> Unit,
    cover: @Composable (RingBook, Modifier) -> Unit,
    modifier: Modifier = Modifier,
    /** 网格分支下 LazyGrid 有横向 contentPadding，传同值让通栏封面贴边。 */
    horizontalBleed: Dp = 0.dp,
    /** 点击「更多」：由调用方滚动到下方书籍列表。 */
    onShowAll: () -> Unit = {},
    /** 当前封面主色回调，供调用方使用。 */
    onAuraChanged: (Color?) -> Unit = {},
    /** 封面取色色板（与书籍简介页同源）；返回 null 时退回当前主题色板。 */
    heroTheme: @Composable (RingBook) -> ColorScheme? = { null },
    /** 书架块顶边在窗口中的 y（px），下拉时随之变化，供顶栏切换内容颜色。 */
    onTopChanged: (Float) -> Unit = {},
    /** 当前书取色 surface（已做 400ms 插值）：调用方用它把下拉露出的区域填成同一色，整块不再分层。 */
    onSurfaceChanged: (Color) -> Unit = {},
) {
    if (books.isEmpty()) {
        ShelfEmptyPlaceholder(modifier)
        return
    }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { books.size })
    // 「书架」区配色跟随「已吸附」的页：滑动过程中 currentPage 会提前翻页，用它会闪成邻书色板。
    val current = books[pagerState.settledPage.coerceIn(0, books.lastIndex)]

    // 主屏横向留边（systemBars ∪ displayCutout）的反向出血，消掉封面两侧白边。
    val systemBleed = systemHorizontalBleed()
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp || configuration.screenHeightDp < 520
    val screenHeight = configuration.screenHeightDp.dp

    // 1:1 电影海报沉浸溶色比例（参考图 4 / 图 5）：竖屏海报占 58%~62% 屏高，横屏按视口高度紧凑定尺
    val heroHeight = if (isLandscape) {
        (screenHeight * 0.56f).coerceIn(184.dp, 260.dp)
    } else {
        (screenWidth * 1.32f).coerceIn(440.dp, screenHeight * 0.62f)
    }
    val sidePadding = 16.dp
    val hotGap = 12.dp
    val hotCoverWidth = if (isLandscape) {
        (screenHeight * 0.25f).coerceIn(86.dp, 112.dp)
    } else {
        ((screenWidth - sidePadding * 2 - hotGap * 2) * 0.305f).coerceIn(96.dp, 126.dp)
    }
    val hotCoverHeight = hotCoverWidth * 1.34f
    // 「继续阅读」区高：标题行 36dp + 12dp + 封面 + 8dp + 书名 17dp + 作者 15dp + 底部柔化尾 26dp
    val shelfBottom = 26.dp
    val shelfHeight = 36.dp + 12.dp + hotCoverHeight + 8.dp + 17.dp + 15.dp + shelfBottom

    // 文字按 dp 定尺，不受系统字体缩放影响
    val titleSize = with(density) { (if (isLandscape) 20.dp else 26.dp).toSp() }
    val titleLine = with(density) { (if (isLandscape) 26.dp else 34.dp).toSp() }
    val metaSize = with(density) { 12.5.dp.toSp() }
    val metaLine = with(density) { 18.dp.toSp() }
    val introSize = with(density) { 12.5.dp.toSp() }
    val introLine = with(density) { 18.5.dp.toSp() }
    val sectionSize = with(density) { 18.dp.toSp() }
    val moreSize = with(density) { 13.dp.toSp() }
    val hotTitleSize = with(density) { 12.5.dp.toSp() }
    val hotSubSize = with(density) { 11.dp.toSp() }

    // 1:1 沉浸溶色基底：浅色模式融入柔和封面主色（如图 5 暖杏溶色），深色模式走电影级深石板色（如图 4）
    val isDark = LegadoTheme.isDark
    val fallbackScheme = MaterialTheme.colorScheme
    fun resolveAmbientSurface(cs: ColorScheme): Color = if (isDark) {
        lerp(cs.surface, cs.surfaceContainer, 0.48f)
    } else {
        lerp(cs.surface, cs.primaryContainer, 0.36f)
    }
    val scheme = heroTheme(current) ?: fallbackScheme
    val colorTween = tween<Color>(420, easing = FastOutSlowInEasing)
    val onSurface by animateColorAsState(scheme.onSurface, colorTween, label = "mangaOnSurface")
    val onSurfaceVariant by animateColorAsState(scheme.onSurfaceVariant, colorTween, label = "mangaOnSurfaceVariant")
    val ambientSurface by animateColorAsState(resolveAmbientSurface(scheme), colorTween, label = "mangaAmbientSurface")
    LaunchedEffect(ambientSurface) { onSurfaceChanged(ambientSurface) }

    // 轻度 AGSL 锐化：提升源站小封面的清晰度而不过度生硬
    val heroSharpen = remember {
        if (Build.VERSION.SDK_INT >= 33) try {
            RuntimeShader(HERO_SHARPEN_AGSL).apply {
                setFloatUniform("radius", 2.0f)
                setFloatUniform("strength", 0.36f)
            }
        } catch (_: Throwable) {
            null
        } else null
    }
    val heroRenderEffect = remember(heroSharpen) {
        heroSharpen?.let {
            android.graphics.RenderEffect.createRuntimeShaderEffect(it, "content").asComposeRenderEffect()
        }
    }
    val heroSharpenModifier = remember(heroRenderEffect) {
        if (heroRenderEffect != null) {
            Modifier.graphicsLayer { renderEffect = heroRenderEffect }
        } else Modifier
    }

    val appThemeSettings = io.legado.app.ui.theme.LocalAppUiConfiguration.current.theme
    val hasCustomWallpaper = !LegadoTheme.isEInk && (
        appThemeSettings.hasBackgroundImage(isDark) ||
            io.legado.app.ui.theme.LocalAppBackgroundRendered.current
    )
    val wallpaperSurfaceAlpha = if (hasCustomWallpaper) {
        (appThemeSettings.containerOpacity.coerceIn(25, 88) / 100f).coerceIn(0.38f, 0.76f)
    } else 1f
    // MainScreen 已全屏边到边绘制（含横屏挖孔侧），此处仅抵消网格自身横向 padding，前景内容统一留出挖孔安全边距
    val appliedBleed = horizontalBleed
    val contentSidePadding = sidePadding + systemBleed
    val effectiveHeroHeight = when {
        hasCustomWallpaper && isLandscape -> (screenHeight * 0.42f).coerceIn(144.dp, 176.dp)
        hasCustomWallpaper -> 236.dp
        else -> heroHeight
    }
    val effectiveBoxHeight = effectiveHeroHeight + shelfHeight

    // 整块无壁纸漫画书架连续溶色底：从海报下沿一路无缝延展到「继续阅读」区底部，最后 24dp 柔滑融出，零接缝零露边
    val continuousShelfBgModifier = if (!hasCustomWallpaper) {
        val totalPx = with(density) { effectiveBoxHeight.toPx() }.coerceAtLeast(1f)
        val tailStartFrac = ((totalPx - with(density) { shelfBottom.toPx() }) / totalPx).coerceIn(0.75f, 0.98f)
        Modifier.drawWithCache {
            val bgBrush = Brush.verticalGradient(
                0f to ambientSurface,
                tailStartFrac to ambientSurface,
                1f to ambientSurface.copy(alpha = 0f),
            )
            onDrawBehind { drawRect(bgBrush) }
        }
    } else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .horizontalBleed(appliedBleed)
            .onGloballyPositioned { onTopChanged(it.positionInWindow().y) }
            .height(effectiveBoxHeight)
            .then(continuousShelfBgModifier),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(effectiveHeroHeight),
            beyondViewportPageCount = 1,
        ) { page ->
            val book = books[page.coerceIn(0, books.lastIndex)]
            val pageScheme = heroTheme(book) ?: fallbackScheme
            val pageAmbient by animateColorAsState(resolveAmbientSurface(pageScheme), colorTween, label = "mangaPageAmbient")
            if (hasCustomWallpaper) {
                val glassBg = LegadoTheme.colorScheme.surfaceContainer.copy(alpha = wallpaperSurfaceAlpha)
                val glassShape = RoundedCornerShape(if (isLandscape) 18.dp else 22.dp)
                val cardThumbW = if (isLandscape) 82.dp else 106.dp
                val cardThumbH = if (isLandscape) 114.dp else 148.dp
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(effectiveHeroHeight)
                        .padding(horizontal = contentSidePadding, vertical = if (isLandscape) 4.dp else 8.dp)
                        .clip(glassShape)
                        .background(glassBg)
                        .border(
                            0.7.dp,
                            Color.White.copy(alpha = if (isDark) 0.18f else 0.38f),
                            glassShape,
                        )
                        .combinedClickable(
                            onClick = { onBookClick(book) },
                            onLongClick = { onBookLongClick?.invoke(book) },
                        )
                        .padding(horizontal = 16.dp, vertical = if (isLandscape) 10.dp else 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(cardThumbW)
                                .height(cardThumbH)
                                .clip(RoundedCornerShape(if (isLandscape) 10.dp else 12.dp))
                        ) {
                            cover(book, Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.width(if (isLandscape) 14.dp else 16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = book.title,
                                color = LegadoTheme.colorScheme.onSurface,
                                fontSize = with(density) { (if (isLandscape) 17.dp else 20.dp).toSp() },
                                lineHeight = with(density) { (if (isLandscape) 22.dp else 26.dp).toSp() },
                                fontWeight = FontWeight.Bold,
                                maxLines = if (isLandscape) 1 else 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val percent = (book.progress.coerceIn(0f, 1f) * 100f).toInt()
                            val meta = listOfNotNull(book.author.takeIf { it.isNotBlank() }, "已读 $percent%")
                                .joinToString(" · ")
                            if (meta.isNotEmpty()) {
                                Spacer(Modifier.height(if (isLandscape) 4.dp else 6.dp))
                                Text(
                                    text = meta,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                    fontSize = metaSize,
                                    lineHeight = metaLine,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (book.intro.isNotBlank()) {
                                Spacer(Modifier.height(if (isLandscape) 4.dp else 6.dp))
                                Text(
                                    text = book.intro.trim(),
                                    color = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f),
                                    fontSize = introSize,
                                    lineHeight = introLine,
                                    maxLines = if (isLandscape) 2 else 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(if (isLandscape) 8.dp else 10.dp))
                            MangaDots(
                                count = books.size,
                                current = page,
                                color = LegadoTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            } else {
                // 1:1 电影海报沉浸式 Hero（图 4 / 图 5）：满版海报 + 顶部护字微暗晕 + 底部 8 阶平滑溶色（底边 100% 实色零露边）
                Box(
                    Modifier
                        .fillMaxSize()
                        .combinedClickable(
                            onClick = { onBookClick(book) },
                            onLongClick = { onBookLongClick?.invoke(book) },
                        )
                ) {
                    heroCover(
                        book,
                        Modifier
                            .fillMaxSize()
                            .then(heroSharpenModifier),
                    )
                    // 顶部轻柔暗晕：保证浅色封面下顶栏白色「书架」与按钮依然清晰精致
                    // 底部 8 阶立方平滑溶色：40% 以下自然融进 pageAmbient，100% 实色衔接下方区，彻底消除旧版底部蓝条断层
                    val cinemaScrimBrush = remember(pageAmbient) {
                        Brush.verticalGradient(
                            0.00f to Color.Black.copy(alpha = 0.40f),
                            0.12f to Color.Black.copy(alpha = 0.16f),
                            0.24f to Color.Transparent,
                            0.40f to Color.Transparent,
                            0.52f to pageAmbient.copy(alpha = 0.16f),
                            0.64f to pageAmbient.copy(alpha = 0.46f),
                            0.76f to pageAmbient.copy(alpha = 0.78f),
                            0.87f to pageAmbient.copy(alpha = 0.94f),
                            0.95f to pageAmbient,
                            1.00f to pageAmbient,
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                onDrawBehind { drawRect(cinemaScrimBrush) }
                            }
                    )
                    // 海报底部居中信息区：书名 → 作者·进度 → 简介 → 页点（1:1 对齐图 4 / 图 5 呼吸节奏）
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(
                                start = contentSidePadding + 10.dp,
                                end = contentSidePadding + 10.dp,
                                bottom = if (isLandscape) 10.dp else 16.dp,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = book.title,
                            color = pageScheme.onSurface,
                            fontSize = titleSize,
                            lineHeight = titleLine,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = if (isLandscape) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val percent = (book.progress.coerceIn(0f, 1f) * 100f).toInt()
                        val meta = listOfNotNull(book.author.takeIf { it.isNotBlank() }, "已读 $percent%")
                            .joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Spacer(Modifier.height(if (isLandscape) 4.dp else 6.dp))
                            Text(
                                text = meta,
                                color = pageScheme.onSurface.copy(alpha = 0.80f),
                                fontSize = metaSize,
                                lineHeight = metaLine,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (book.intro.isNotBlank()) {
                            Spacer(Modifier.height(if (isLandscape) 4.dp else 8.dp))
                            Text(
                                text = book.intro.trim(),
                                color = pageScheme.onSurfaceVariant.copy(alpha = 0.90f),
                                fontSize = introSize,
                                lineHeight = introLine,
                                textAlign = TextAlign.Center,
                                maxLines = if (isLandscape) 1 else 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (books.size > 1) {
                            Spacer(Modifier.height(if (isLandscape) 10.dp else 14.dp))
                            MangaDots(
                                count = books.size,
                                current = page,
                                color = pageScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // 「继续阅读 / 书架」区：与上方海报共享同一连续溶色基底，无白框无接缝（对齐图 4 / 图 5）
        val shelfTextColor = if (hasCustomWallpaper) LegadoTheme.colorScheme.onSurface else onSurface
        val shelfSubColor = if (hasCustomWallpaper) LegadoTheme.colorScheme.onSurfaceVariant else onSurfaceVariant
        Column(
            Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .offset(y = effectiveHeroHeight),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = contentSidePadding, end = contentSidePadding, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (hasCustomWallpaper) "书架精选" else "继续阅读",
                    color = shelfTextColor,
                    fontSize = sectionSize,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onShowAll)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (hasCustomWallpaper) "更多" else "${books.size}",
                        color = shelfSubColor,
                        fontSize = moreSize,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "查看全部书籍",
                        tint = shelfSubColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = contentSidePadding),
                horizontalArrangement = Arrangement.spacedBy(hotGap),
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(books, key = { _, b -> b.id }) { index, book ->
                    val cardShape = RoundedCornerShape(12.dp)
                    val progressRatio = book.progress.coerceIn(0f, 1f)
                    val progressPct = (progressRatio * 100f).toInt()
                    Column(Modifier.width(hotCoverWidth)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(hotCoverHeight)
                                .clip(cardShape)
                                .border(
                                    0.6.dp,
                                    if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                                    cardShape,
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (index == pagerState.settledPage) {
                                            onBookClick(book)
                                        } else {
                                            scope.launch { pagerState.animateScrollToPage(index) }
                                        }
                                    },
                                    onLongClick = { onBookLongClick?.invoke(book) },
                                )
                        ) {
                            cover(book, Modifier.fillMaxSize())
                            // 卡片底部微暗渐变 + 阅读进度条（1:1 复刻图 5 卡片底栏进度细节）
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            0.55f to Color.Black.copy(alpha = 0.42f),
                                            1f to Color.Black.copy(alpha = 0.74f),
                                        )
                                    )
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "已读 $progressPct%",
                                        color = Color.White.copy(alpha = 0.92f),
                                        fontSize = with(density) { 10.dp.toSp() },
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(2.2.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.28f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progressRatio.coerceAtLeast(0.04f))
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.92f))
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = book.title,
                            color = shelfTextColor.copy(alpha = 0.95f),
                            fontSize = hotTitleSize,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (book.author.isNotBlank()) {
                            Text(
                                text = book.author,
                                color = shelfSubColor.copy(alpha = 0.80f),
                                fontSize = hotSubSize,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(shelfBottom))
        }
    }
}
