package io.legado.app.feature.bookshelf.archive

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.appPressScale
import io.legado.app.ui.theme.resolveFlatBarSurfaceColor
import io.legado.app.ui.theme.resolvePageSurfaceBackgroundColor
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import splitties.init.appCtx
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp

/**
 * 书架顶部展示风格：
 * - [Archive3D]：3D 立体书架
 * - [CurvedSpineArc]：弧形 3D 书脊书架（两侧弧面纵深退远，正中旋正 90° 展露封面）
 * - [TurbineBookDial]：3D 曲面圆柱画廊（模式 C，仿 Experiments Hub）
 * - [CoverFlowFlip]：3D CoverFlow 唱片墙 + 点击 180° 翻转（模式 B，仿 SPINDLE）
 * - [DualMarquee]：双排反向无缝位移书封
 * - [PolaroidStack]：凌乱实体叠书（左右滑动循环切书，后方书原地不动）
 * - [MagazineRing]：3D 倾斜轨道环形轮播（模式 A，仿 OPEN FOLIO）
 */
enum class BookshelfShowcaseStyle(val key: String) {
    Archive3D("3d"),
    CurvedSpineArc("curved_arc"),
    TurbineBookDial("turbine_dial"),
    CoverFlowFlip("cover_flow"),
    DualMarquee("marquee"),
    PolaroidStack("polaroid"),
    MagazineRing("ring"),

    /** 见山大封面：整页背景随封面主色渐变 + 单本大封面居中（可左右滑切换）+ 继续阅读，整页只有这一本书。 */
    WineRedBigCover("wine_red"),

    /** 漫画书架（仿 KiokuYomi）：通栏封面 hero + 居中文字 + 页点 + 模糊暗底「热门」横滑封面行。 */
    MangaHero("manga_hero");

    companion object {
        fun fromKey(key: String?): BookshelfShowcaseStyle = when (key) {
            // 旧的「封面模糊」「漫画轮播」已合并为「漫画书架」，老偏好值直接映射过去。
            "featured_blur", "manga_carousel" -> MangaHero
            else -> entries.firstOrNull { it.key == key } ?: Archive3D
        }
    }
}

/**
 * 书架分栏展示风格持久化（仅在「书架布局」弹窗中配置）：
 * 「分栏显示书籍数量」与「书架轮播/位移无限循环」直接共用 BookshelfSettings 中的配置。
 */
object BookshelfShowcaseStore {
    private const val PREF_NAME = "bookshelf_showcase_prefs"
    private const val KEY_USE_MARQUEE = "use_marquee_shelf"
    private const val KEY_SHELF_STYLE = "shelf_showcase_style"
    private const val KEY_AUTO_MOTION = "shelf_auto_motion_enabled"

    private val prefs by lazy {
        appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    private fun readInitialStyle(): BookshelfShowcaseStyle = runCatching {
        val savedKey = prefs.getString(KEY_SHELF_STYLE, null)
        if (savedKey != null) {
            BookshelfShowcaseStyle.fromKey(savedKey)
        } else if (prefs.getBoolean(KEY_USE_MARQUEE, false)) {
            BookshelfShowcaseStyle.DualMarquee
        } else {
            BookshelfShowcaseStyle.Archive3D
        }
    }.getOrDefault(BookshelfShowcaseStyle.Archive3D)

    private fun readInitialAutoMotion(): Boolean = runCatching {
        prefs.getBoolean(KEY_AUTO_MOTION, true)
    }.getOrDefault(true)

    private val _style = MutableStateFlow(readInitialStyle())
    val style: StateFlow<BookshelfShowcaseStyle> = _style.asStateFlow()

    private val _autoMotionEnabled = MutableStateFlow(readInitialAutoMotion())
    val autoMotionEnabled: StateFlow<Boolean> = _autoMotionEnabled.asStateFlow()

    private val _useMarqueeShelf = MutableStateFlow(_style.value == BookshelfShowcaseStyle.DualMarquee)
    val useMarqueeShelf: StateFlow<Boolean> = _useMarqueeShelf.asStateFlow()

    private val _useRingShelf = MutableStateFlow(_style.value == BookshelfShowcaseStyle.MagazineRing)
    val useRingShelf: StateFlow<Boolean> = _useRingShelf.asStateFlow()

    fun setStyle(newStyle: BookshelfShowcaseStyle) {
        if (_style.value == newStyle) return
        _style.value = newStyle
        _useMarqueeShelf.value = (newStyle == BookshelfShowcaseStyle.DualMarquee)
        _useRingShelf.value = (newStyle == BookshelfShowcaseStyle.MagazineRing)
        runCatching {
            prefs.edit()
                .putString(KEY_SHELF_STYLE, newStyle.key)
                .putBoolean(KEY_USE_MARQUEE, newStyle == BookshelfShowcaseStyle.DualMarquee)
                .apply()
        }
    }

    fun setAutoMotionEnabled(enabled: Boolean) {
        if (_autoMotionEnabled.value == enabled) return
        _autoMotionEnabled.value = enabled
        runCatching {
            prefs.edit().putBoolean(KEY_AUTO_MOTION, enabled).apply()
        }
    }

    fun setUseMarqueeShelf(enabled: Boolean) {
        setStyle(if (enabled) BookshelfShowcaseStyle.DualMarquee else BookshelfShowcaseStyle.Archive3D)
    }
}

/**
 * 全宽 0dp 贴边「双排反向无缝位移书封」组件（对齐参考图一的大气舒展排版）：
 * - 自动抵消任意父级水平边距，实现真正贴齐手机屏幕物理最左/最右边缘的 0dp 全宽流动；
 * - 顶部留出舒适呼吸空间（32dp），书封进一步放大至 132dp × 182dp（圆角 14dp + 柔和投影，横距 14dp / 排距 14dp）；
 * - 无论开启还是关闭「无限循环」，始终保持「上排一直匀速向左流动、下排一直匀速向右流动」：
 *   - 开启「无限循环」：书少时自动重复拼接铺满全宽，首尾紧密衔接、源源不断；
 *   - 关闭「无限循环」：仅保留实际书籍数量（不重复复制），同样上排一直匀速向左穿梭、下排一直匀速向右穿梭。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DualMarqueeBookshelfCard(
    count: Int,
    title: (Int) -> String,
    subtitle: (Int) -> String,
    infiniteLoop: Boolean,
    onOpen: (Int) -> Unit,
    onLongOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
    autoAnimate: Boolean = true,
    collapseProgress: Float = 0f,
    @Suppress("UNUSED_PARAMETER") fullBleedHorizontalPadding: Dp = 0.dp,
    cover: @Composable (Int, Modifier) -> Unit,
) {
    if (count <= 0) return

    val flatUi = LocalFlatUiEnabled.current
    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val windowWidthPx = windowSize.width
    val pageFadeColor = if (flatUi) resolveFlatBarSurfaceColor() else resolvePageSurfaceBackgroundColor()
    val p = collapseProgress.coerceIn(0f, 1f)
    val topBreathPad = lerp(18.dp, 6.dp, p)
    val bottomBreathPad = lerp(22.dp, 10.dp, p)

    // 自动精确拓展至物理屏宽（0dp 贴边），彻底消除外层 contentPadding 带来的左右硬切白边
    val physicalFullWidthModifier = Modifier.layout { measurable, constraints ->
        val targetWidth = if (windowWidthPx > 0 && constraints.hasBoundedWidth && windowWidthPx > constraints.maxWidth) {
            windowWidthPx
        } else {
            constraints.maxWidth
        }
        val extraEachSide = ((targetWidth - constraints.maxWidth) / 2).coerceAtLeast(0)
        val placeable = measurable.measure(
            constraints.copy(minWidth = targetWidth, maxWidth = targetWidth)
        )
        layout(constraints.maxWidth, placeable.height) {
            placeable.placeRelative(x = -extraEachSide, y = 0)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(physicalFullWidthModifier)
            .padding(top = topBreathPad, bottom = bottomBreathPad),
    ) {
        if (count == 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                AppText(
                    text = "In Progress",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = LegadoTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                val shape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(194.dp)
                        .then(
                            if (!flatUi) {
                                Modifier.shadow(
                                    elevation = 10.dp,
                                    shape = shape,
                                    clip = false,
                                    ambientColor = Color.Black.copy(alpha = 0.13f),
                                    spotColor = Color.Black.copy(alpha = 0.13f),
                                )
                            } else Modifier
                        )
                        .clip(shape)
                        .combinedClickable(
                            onClick = { onOpen(0) },
                            onLongClick = { onLongOpen(0) },
                        ),
                ) {
                    cover(0, Modifier.fillMaxSize())
                }
                Spacer(modifier = Modifier.height(12.dp))
                AppText(
                    text = title(0),
                    style = LegadoTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = LegadoTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = subtitle(0)
                if (sub.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    AppText(
                        text = sub,
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            val topIndices = remember(count, infiniteLoop) {
                if (infiniteLoop) {
                    (0 until count).toList()
                } else {
                    (0 until count).filter { it % 2 == 0 }
                }
            }
            val bottomIndices = remember(count, infiniteLoop) {
                if (infiniteLoop) {
                    val shift = (count / 2).coerceAtLeast(1)
                    List(count) { idx -> (idx + shift) % count }
                } else {
                    (0 until count).filter { it % 2 == 1 }
                }
            }

            // 对齐图 6 杂志编辑质感：上排「In Progress」（可手动左滑/右滑 + 自动左移），下排「Next Up」（可手动右滑/左滑 + 自动右移）
            val itemWidth = lerp(132.dp, 102.dp, p)
            val itemHeight = lerp(188.dp, 144.dp, p)
            val itemGap = lerp(14.dp, 10.dp, p)
            val cornerRadius = lerp(12.dp, 10.dp, p)
            val headingTopSp = androidx.compose.ui.unit.lerp(24.sp, 18.sp, p)
            val headingNextSp = androidx.compose.ui.unit.lerp(19.sp, 15.sp, p)

            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                AppText(
                    text = "In Progress",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = headingTopSp,
                    color = LegadoTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = lerp(10.dp, 6.dp, p)),
                )
                InteractiveMarqueeCoverRow(
                    indices = topIndices,
                    itemWidth = itemWidth,
                    itemHeight = itemHeight,
                    gap = itemGap,
                    cornerRadius = cornerRadius,
                    infiniteLoop = infiniteLoop,
                    autoAnimate = autoAnimate,
                    defaultMoveLeft = true,
                    speedDpPerSec = 22f,
                    pageFadeColor = pageFadeColor,
                    flatUi = flatUi,
                    onOpen = onOpen,
                    onLongOpen = onLongOpen,
                    cover = cover,
                )

                Spacer(modifier = Modifier.height(lerp(18.dp, 10.dp, p)))

                AppText(
                    text = "Next Up",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = headingNextSp,
                    color = LegadoTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = lerp(10.dp, 6.dp, p)),
                )
                InteractiveMarqueeCoverRow(
                    indices = bottomIndices,
                    itemWidth = itemWidth,
                    itemHeight = itemHeight,
                    gap = itemGap,
                    cornerRadius = cornerRadius,
                    infiniteLoop = infiniteLoop,
                    autoAnimate = autoAnimate,
                    defaultMoveLeft = false,
                    speedDpPerSec = 20f,
                    pageFadeColor = pageFadeColor,
                    flatUi = flatUi,
                    onOpen = onOpen,
                    onLongOpen = onLongOpen,
                    cover = cover,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InteractiveMarqueeCoverRow(
    indices: List<Int>,
    itemWidth: Dp,
    itemHeight: Dp,
    gap: Dp,
    cornerRadius: Dp,
    infiniteLoop: Boolean,
    autoAnimate: Boolean,
    defaultMoveLeft: Boolean,
    speedDpPerSec: Float,
    pageFadeColor: Color,
    flatUi: Boolean,
    onOpen: (Int) -> Unit,
    onLongOpen: (Int) -> Unit,
    cover: @Composable (Int, Modifier) -> Unit,
) {
    if (indices.isEmpty()) return

    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val startPaddingPx = with(density) { 20.dp.toPx() }
    val stepDp = itemWidth + gap
    val stepPx = with(density) { stepDp.toPx() }.coerceAtLeast(1f)
    val speedPx = with(density) { speedDpPerSec.dp.toPx() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(itemHeight + 12.dp)
            .clipToBounds(),
        contentAlignment = Alignment.CenterStart,
    ) {
        val viewportWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)

        val minUnitsInCycle = (ceil((viewportWidthPx / stepPx).toDouble()).toInt() + 2)
            .coerceAtLeast(indices.size)
        val repeatsPerCycle = if (infiniteLoop) {
            ceil(minUnitsInCycle.toDouble() / indices.size).toInt().coerceAtLeast(1)
        } else 1
        val singleCycle = remember(indices, repeatsPerCycle) {
            List(indices.size * repeatsPerCycle) { i -> indices[i % indices.size] }
        }
        val cycleWidthPx = (singleCycle.size * stepPx).coerceAtLeast(1f)
        val totalItems = remember(singleCycle, infiniteLoop) {
            if (infiniteLoop) singleCycle + singleCycle else singleCycle
        }
        val contentWidthPx = (singleCycle.size * stepPx - with(density) { gap.toPx() }).coerceAtLeast(1f)

        // 手动拖拽 + 惯性衰减 + 自动位移共用同一个 px 偏移状态（仅在 graphicsLayer 读取，零重组）：
        // - 第 1 排（defaultMoveLeft = true）：自然左齐排布，可自由往左滑看后续书，开启自动动画时平滑向左流动；
        // - 第 2 排（defaultMoveLeft = false）：自然左齐/右展排布，可自由往右滑看更多书，开启自动动画时平滑向右流动。
        val minBoundPx = if (infiniteLoop) -Float.MAX_VALUE else {
            (viewportWidthPx - startPaddingPx - contentWidthPx).coerceAtMost(startPaddingPx)
        }
        val maxBoundPx = if (infiniteLoop) Float.MAX_VALUE else startPaddingPx

        val scrollOffsetState = remember(indices.size, infiniteLoop, defaultMoveLeft) {
            mutableFloatStateOf(
                if (infiniteLoop) {
                    if (defaultMoveLeft) startPaddingPx else -cycleWidthPx + startPaddingPx
                } else {
                    // 非循环态：上排默认靠左起步可往左滑；下排若有超出内容则略微偏左方便直接往右滑出
                    if (defaultMoveLeft) startPaddingPx else minBoundPx
                }
            )
        }
        var isDragging by remember { mutableStateOf(false) }
        val flingJob = remember { arrayOfNulls<Job>(1) }

        fun wrapOrClamp(raw: Float): Float {
            if (infiniteLoop) {
                var v = raw % cycleWidthPx
                if (v > 0f) v -= cycleWidthPx
                return v
            }
            return raw.coerceIn(minBoundPx, maxBoundPx)
        }

        // 仅当开启自动动画且页面处于 RESUMED 前台时推进帧时钟，关闭开关或切 Tab 彻底零帧耗时
        LaunchedEffect(lifecycleOwner, autoAnimate, infiniteLoop, defaultMoveLeft, cycleWidthPx) {
            if (!autoAnimate) return@LaunchedEffect
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                var lastNanos = 0L
                while (true) {
                    withFrameNanos { frameNanos ->
                        if (lastNanos != 0L && !isDragging && flingJob[0]?.isActive != true) {
                            val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                            val dir = if (defaultMoveLeft) -1f else 1f
                            if (infiniteLoop) {
                                scrollOffsetState.floatValue = wrapOrClamp(scrollOffsetState.floatValue + dir * speedPx * dt)
                            } else {
                                val next = scrollOffsetState.floatValue + dir * speedPx * dt
                                scrollOffsetState.floatValue = when {
                                    defaultMoveLeft && next < minBoundPx -> maxBoundPx
                                    !defaultMoveLeft && next > maxBoundPx -> minBoundPx
                                    else -> next
                                }
                            }
                        }
                        lastNanos = frameNanos
                    }
                }
            }
        }

        val draggableState = remember(cycleWidthPx, infiniteLoop, minBoundPx, maxBoundPx) {
            DraggableState { deltaPx ->
                flingJob[0]?.cancel()
                scrollOffsetState.floatValue = wrapOrClamp(scrollOffsetState.floatValue + deltaPx)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = {
                        flingJob[0]?.cancel()
                        isDragging = true
                    },
                    onDragStopped = { velocityPx ->
                        isDragging = false
                        if (abs(velocityPx) > 80f) {
                            flingJob[0]?.cancel()
                            flingJob[0] = scope.launch {
                                var v = velocityPx.coerceIn(-4200f, 4200f)
                                var prev = 0L
                                while (abs(v) > 25f) {
                                    val now = withFrameNanos { it }
                                    if (prev != 0L) {
                                        val dt = ((now - prev) / 1_000_000_000f).coerceIn(0.002f, 0.032f)
                                        val next = wrapOrClamp(scrollOffsetState.floatValue + v * dt)
                                        scrollOffsetState.floatValue = next
                                        if (!infiniteLoop && (next <= minBoundPx + 0.5f || next >= maxBoundPx - 0.5f)) {
                                            break
                                        }
                                        v *= exp(-4.8f * dt)
                                    }
                                    prev = now
                                }
                            }
                        }
                    },
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier
                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                    .graphicsLayer {
                        translationX = scrollOffsetState.floatValue
                    },
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                totalItems.forEach { bookIdx ->
                    MarqueeBookCoverTile(
                        bookIdx = bookIdx,
                        width = itemWidth,
                        height = itemHeight,
                        cornerRadius = cornerRadius,
                        flatUi = flatUi,
                        onOpen = onOpen,
                        onLongOpen = onLongOpen,
                        cover = cover,
                    )
                }
            }

            // 物理屏幕最左右边缘 14dp 柔和背景色渐变羽化
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(14.dp)
                    .height(itemHeight + 8.dp)
                    .background(
                        Brush.horizontalGradient(
                            0f to pageFadeColor.copy(alpha = 0.85f),
                            1f to pageFadeColor.copy(alpha = 0f),
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(14.dp)
                    .height(itemHeight + 8.dp)
                    .background(
                        Brush.horizontalGradient(
                            0f to pageFadeColor.copy(alpha = 0f),
                            1f to pageFadeColor.copy(alpha = 0.85f),
                        )
                    )
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MarqueeBookCoverTile(
    bookIdx: Int,
    width: Dp,
    height: Dp,
    cornerRadius: Dp,
    flatUi: Boolean,
    onOpen: (Int) -> Unit,
    onLongOpen: (Int) -> Unit,
    cover: @Composable (Int, Modifier) -> Unit,
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .appPressScale(interactionSource)
            .then(
                if (!flatUi) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.13f),
                        spotColor = Color.Black.copy(alpha = 0.13f),
                    )
                } else Modifier
            )
            .clip(shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onOpen(bookIdx) },
                onLongClick = { onLongOpen(bookIdx) },
            ),
    ) {
        cover(bookIdx, Modifier.fillMaxSize())
    }
}
