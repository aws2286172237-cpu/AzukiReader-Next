package io.legado.app.feature.bookshelf.ring

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 「杂志海报风 3D 悬浮书卡环」书架。
 *
 * 三层空间穿插：
 *  1. 背景：当前书的巨幅窄高书名（纵向拉伸），底部与书卡环重叠；
 *  2. 中景：略带斜角的细椭圆轨道，拆成后半弧 / 前半弧两段，视觉上穿进穿出；
 *  3. 前景：沿倾斜椭圆排布的杂志风实体书卡，按深度缩放、偏转、排序。
 *
 * 纯原生 Compose 实现，不依赖任何 3D 引擎；颜色全部取自 [MaterialTheme]，
 * 因此在浅色 / 深色主题下都会自动跟随阅读器本身的配色。
 */

/** 书卡环的数据载体。与业务实体解耦，接入时做一次 map 即可。 */
data class RingBook(
    val id: String,
    val title: String,
    val author: String,
    /** 封面地址，可为空（空时画占位渐变）。 */
    val coverUrl: String? = null,
    /** 阅读进度 0f..1f。 */
    val progress: Float = 0f,
    /** 左下角小标签，例如「共 128 章」「已读完」。 */
    val chapterLabel: String = "",
)

private val CardWidth = 116.dp
private val CardHeight = 166.dp
private val HeaderRatio = .32f

/** 轨道半径：横向拉得很开，纵向压得很扁，形成俯视椭圆。 */
private val RadiusX = 148.dp
private val RadiusY = 34.dp

/** 同时可见的卡片数（焦点两侧各 3 张，共 7 张）。 */
private const val VisibleEachSide = 3

private const val CameraDistanceFactor = 20f

@Composable
fun MagazineBookRingShelf(
    books: List<RingBook>,
    modifier: Modifier = Modifier,
    onBookClick: (RingBook) -> Unit,
    /** 自定义封面渲染。接阅读器时可传 CoilBookCover；默认画一个渐变占位，保证零依赖可编译。 */
    cover: @Composable (RingBook, Modifier) -> Unit = { book, coverModifier ->
        DefaultCoverPlaceholder(book, coverModifier)
    },
    /** 是否允许自动微浮。用户按住拖动时会自动暂停。 */
    autoPlay: Boolean = true,
) {
    if (books.isEmpty()) return

    val count = books.size
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // rotation 用「浮点索引」表示：整数=正对焦点的书，小数=转场中间态。
    val rotation = remember(books.size) { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }

    // 自动微浮：只做极小幅度的正弦摆动，不改变吸附位置。
    val floatTransition = rememberInfiniteTransition(label = "ring-float")
    val floatPhase by floatTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
        ),
        label = "ring-float-phase",
    )

    val focusIndex = ((rotation.value % count) + count).toInt() % count
    val current = books[focusIndex]

    /** 一次拖动的手感基准：每拖过 [OneCardDragPx] 像素就翻一张。 */
    val pxPerCard = with(density) { 96.dp.toPx() }

    fun snapTo(index: Float) {
        scope.launch {
            val target = index.roundToInt().toFloat()
            if (abs(target - index) > .001f) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            rotation.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(360.dp)
            .pointerInput(count) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragging = true
                        scope.launch { rotation.stop() }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        scope.launch {
                            rotation.snapTo(rotation.value - dragAmount / pxPerCard)
                        }
                    },
                    onDragEnd = {
                        dragging = false
                        snapTo(rotation.value)
                    },
                    onDragCancel = {
                        dragging = false
                        snapTo(rotation.value)
                    },
                )
            },
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val radiusXPx = with(density) { RadiusX.toPx() }
        val radiusYPx = with(density) { RadiusY.toPx() }
        val cardWPx = with(density) { CardWidth.toPx() }
        val cardHPx = with(density) { CardHeight.toPx() }
        // 椭圆形轨道中心略偏下，给上方巨幅书名留出空间。
        val centerX = widthPx / 2f
        val centerY = heightPx * .60f
        val tiltDeg = -12f
        val tiltRad = tiltDeg * PI.toFloat() / 180f
        val liveRotation = rotation.value +
            if (autoPlay && !dragging) sin(floatPhase) * .035f else 0f

        PosterBackdrop(
            title = current.title,
            focusProgress = rotation.value - rotation.value.roundToInt(),
            modifier = Modifier.fillMaxSize(),
        )

        Canvas_Orbit(
            centerX = centerX,
            centerY = centerY,
            radiusX = radiusXPx,
            radiusY = radiusYPx,
            tiltRad = tiltRad,
            modifier = Modifier.fillMaxSize(),
        )

        // 卡片：只画焦点两侧各 VisibleEachSide 张，总共最多 7 张。
        for (offsetIndex in -VisibleEachSide..VisibleEachSide) {
            val slot = focusIndex + offsetIndex
            val book = books[((slot % count) + count) % count]
            // 以焦点为 0 度基准向两侧展开，再 +PI/2 让焦点落在俯视椭圆的最下方（正前方）。
            // depth = (sin(a)+1)/2 在 a=PI/2 处取 1，正好是 C 位。
            val a = (offsetIndex - (liveRotation - focusIndex)) *
                (2f * PI.toFloat() / count) + PI.toFloat() / 2f

            // 俯视椭圆：cos 控制横向，sin 控制纵深（前方 y 为正=屏幕下方）。
            // 取负号让索引增大时向右走，符合右滑翻下一本的直觉。
            val rawX = -radiusXPx * cos(a)
            val rawY = radiusYPx * sin(a)
            // 轨道整体倾斜
            val ringX = rawX * cos(tiltRad) - rawY * sin(tiltRad)
            val ringY = rawX * sin(tiltRad) + rawY * cos(tiltRad)

            // depth：正前方 1f，最后排 0f
            val depth = ((sin(a) + 1f) / 2f).coerceIn(0f, 1f)
            val scale = lerpF(.65f, 1.08f, depth)
            val alpha = lerpF(.55f, 1f, depth)
            val rotateY = -cos(a) * 22f
            val rotateZ = -cos(a) * 8f

            val left = centerX + ringX - cardWPx / 2f
            val top = centerY + ringY - cardHPx / 2f

            BookCard(
                book = book,
                cover = cover,
                modifier = Modifier
                    .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                    .zIndex(depth * 100f)
                    .graphicsLayer {
                        this.alpha = alpha
                        scaleX = scale
                        scaleY = scale
                        rotationY = rotateY
                        rotationZ = rotateZ
                        cameraDistance = CameraDistanceFactor * density.density
                    }
                    .clickable(enabled = depth > .85f) { onBookClick(book) },
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* 背景层：巨幅书名                                                     */
/* ------------------------------------------------------------------ */

@Composable
private fun PosterBackdrop(
    title: String,
    focusProgress: Float,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val len = title.length
    // 2~6 字撑满，7 字起逐步缩小，12 字以上允许两行。
    val fontSize = when {
        len <= 3 -> 92.sp
        len <= 5 -> 78.sp
        len <= 7 -> 62.sp
        len <= 10 -> 50.sp
        else -> 42.sp
    }
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Text(
            text = title,
            color = colors.primary.copy(alpha = .16f),
            fontSize = fontSize,
            lineHeight = fontSize * 1.06f,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = if (len > 10) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 26.dp, start = 12.dp, end = 12.dp)
                .graphicsLayer {
                    scaleY = 1.38f
                    // 切书时的轻微视差：按小数进度横向位移
                    translationX = focusProgress * 42f
                },
        )
    }
}

/* ------------------------------------------------------------------ */
/* 中景层：倾斜椭圆轨道（后半弧 / 前半弧分层）                            */
/* ------------------------------------------------------------------ */

@Composable
private fun Canvas_Orbit(
    centerX: Float,
    centerY: Float,
    radiusX: Float,
    radiusY: Float,
    tiltRad: Float,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    androidx.compose.foundation.Canvas(modifier) {
        val w = radiusX * 2f
        val h = radiusY * 2f
        val topLeft = Offset(centerX - radiusX, centerY - radiusY)
        val size = Size(w, h)
        rotate(degrees = tiltRad * 180f / PI.toFloat(), pivot = Offset(centerX, centerY)) {
            // 后半弧（上半圈）：画在书名之上、书卡之下，稍淡
            drawArc(
                color = accent.copy(alpha = .20f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = size,
                style = Stroke(width = 1.4.dp.toPx()),
            )
            // 前半弧（下半圈）：更实一些，形成穿进穿出的层次
            drawArc(
                color = accent.copy(alpha = .42f),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = size,
                style = Stroke(width = 1.8.dp.toPx()),
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* 前景层：杂志风实体书卡                                               */
/* ------------------------------------------------------------------ */

@Composable
private fun BookCard(
    book: RingBook,
    cover: @Composable (RingBook, Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .width(CardWidth)
            .height(CardHeight)
            .shadow(elevation = 14.dp, shape = shape, clip = false)
            .clip(shape)
            .background(colors.surface),
    ) {
        // 上半：深色卡片头（书名 / 作者 / 进度胶囊）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(HeaderRatio)
                .background(
                    Brush.verticalGradient(
                        listOf(colors.primary, colors.primary.copy(alpha = .82f)),
                    )
                )
                .padding(horizontal = 8.dp, vertical = 7.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = book.title,
                    color = colors.onPrimary,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(4.dp))
                ProgressPill(progress = book.progress)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = book.author,
                color = colors.onPrimary.copy(alpha = .78f),
                fontSize = 8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // 下半：浅色卡身 + 3:4 封面 + 章节标签
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f - HeaderRatio)
                .background(colors.surfaceContainerLowest)
                .padding(7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            cover(
                book,
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp)),
            )
            if (book.chapterLabel.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = book.chapterLabel,
                    color = colors.onSurfaceVariant,
                    fontSize = 8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start,
                )
            }
        }
    }
}

@Composable
private fun ProgressPill(progress: Float) {
    val colors = MaterialTheme.colorScheme
    val pct = (progress.coerceIn(0f, 1f) * 100).roundToInt()
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(colors.onPrimary.copy(alpha = .22f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = "$pct%",
            color = colors.onPrimary,
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** 零依赖占位封面：接阅读器时用 CoilBookCover 替换。 */
@Composable
private fun DefaultCoverPlaceholder(book: RingBook, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    // 用书名 hash 生成一个稳定的柔和渐变，避免所有占位长得一样。
    val seed = (book.title.hashCode().toLong() and 0xFFFF).toFloat() / 0xFFFF
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(
                    colors.primary.copy(alpha = .18f + seed * .18f),
                    colors.tertiary.copy(alpha = .12f + (1f - seed) * .2f),
                ),
            )
        ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = book.title.take(1),
            color = colors.onSurfaceVariant.copy(alpha = .5f),
            fontSize = 28.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

private fun lerpF(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction.coerceIn(0f, 1f)

/* ------------------------------------------------------------------ */
/* 预览                                                               */
/* ------------------------------------------------------------------ */

private val PreviewBooks = listOf(
    RingBook("1", "雪中悍刀行", "烽火戏诸侯", null, .64f, "共 1024 章"),
    RingBook("2", "诡秘之主", "爱潜水的乌贼", null, .31f, "共 1394 章"),
    RingBook("3", "克莱恩", "乌贼", null, .88f, "已读完"),
    RingBook("4", "长夜余火", "爱潜水的乌贼", null, .12f, "共 788 章"),
    RingBook("5", "赤心巡天", "情何以甚", null, .55f, "共 2100 章"),
    RingBook("6", "牧神记", "宅猪", null, .07f, "共 1633 章"),
    RingBook("7", "大道朝天", "猫腻", null, .42f, "共 900 章"),
)

@Preview(showBackground = true, widthDp = 400, heightDp = 460)
@Composable
private fun MagazineBookRingShelfPreview() {
    MaterialTheme {
        MagazineBookRingShelf(
            books = PreviewBooks,
            onBookClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 460)
@Composable
private fun MagazineBookRingShelfDarkPreview() {
    MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme()) {
        MagazineBookRingShelf(
            books = PreviewBooks,
            onBookClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
