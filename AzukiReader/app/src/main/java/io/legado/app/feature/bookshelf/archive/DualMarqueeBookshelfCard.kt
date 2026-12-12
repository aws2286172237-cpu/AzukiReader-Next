package io.legado.app.feature.bookshelf.archive

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.runtime.remember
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.legado.app.ui.theme.appPressScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.resolveFlatBarSurfaceColor
import io.legado.app.ui.theme.resolvePageSurfaceBackgroundColor
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import splitties.init.appCtx
import kotlin.math.ceil

/**
 * 书架分栏展示样式持久化开关（仅在「书架布局」弹窗中配置）：
 * - false：显示 3D 立体书架
 * - true：在书架上方区域替代 3D 书架展示「双排反向无缝位移书封」
 *
 * 「分栏显示书籍数量」与「书架轮播/位移无限循环」直接共用 BookshelfSettings 中的配置，对两者同时生效。
 */
object BookshelfShowcaseStore {
    private const val PREF_NAME = "bookshelf_showcase_prefs"
    private const val KEY_USE_MARQUEE = "use_marquee_shelf"

    private val prefs by lazy {
        appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    private val _useMarqueeShelf = MutableStateFlow(
        runCatching { prefs.getBoolean(KEY_USE_MARQUEE, false) }.getOrDefault(false)
    )
    val useMarqueeShelf: StateFlow<Boolean> = _useMarqueeShelf.asStateFlow()

    fun setUseMarqueeShelf(enabled: Boolean) {
        if (_useMarqueeShelf.value == enabled) return
        _useMarqueeShelf.value = enabled
        runCatching { prefs.edit().putBoolean(KEY_USE_MARQUEE, enabled).apply() }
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
    collapseProgress: Float = 0f,
    @Suppress("UNUSED_PARAMETER") fullBleedHorizontalPadding: Dp = 0.dp,
    cover: @Composable (Int, Modifier) -> Unit,
) {
    if (count <= 0) return

    val flatUi = LocalFlatUiEnabled.current
    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val windowWidthPx = windowSize.width
    val windowHeightDp = with(density) { windowSize.height.toDp() }
    val pageFadeColor = if (flatUi) resolveFlatBarSurfaceColor() else resolvePageSurfaceBackgroundColor()
    val p = collapseProgress.coerceIn(0f, 1f)
    // 静止态（图 2）：在 LazyColumn 无限高约束下两排保持等高完整竖版（绝不被压扁），
    // 动态底部留白把「书籍列表」推到屏外下方，保证底栏背后纯净空白；
    // 第 1 段上滑收缩（图 3）：收紧为 3 本紧凑双排，拉起「书籍列表」；
    // 第 2 段继续上滑（图 4）：整个双排随列表平滑滚出顶部，铺满完整书籍列表。
    val topBreathPad = lerp(34.dp, 6.dp, p)
    val idleBottomBreathPad = if (windowHeightDp > 0.dp) {
        (windowHeightDp - 610.dp).coerceIn(180.dp, 310.dp)
    } else {
        220.dp
    }
    val bottomBreathPad = lerp(idleBottomBreathPad, 12.dp, p)

    // 自动精确拓展至物理屏宽（0dp 贴边），彻底消除网格/列表外层 contentPadding 带来的左右硬切白边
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
            // 仅 1 本书：大气居中单本展示
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val shape = RoundedCornerShape(15.dp)
                Box(
                    modifier = Modifier
                        .width(148.dp)
                        .height(204.dp)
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
                Spacer(modifier = Modifier.height(14.dp))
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

            // 仅在当前书架 Tab 处于 RESUMED 前台可见状态时推进帧时钟，切换去其他 Tab 自动休眠 0 功耗；
            // 且通过 lambda 延迟到 graphicsLayer 绘制阶段读取，实现真正的 120Hz 零重组丝滑滚动。
            val lifecycleOwner = LocalLifecycleOwner.current
            val elapsedSecondsState = remember(count, infiniteLoop) { mutableFloatStateOf(0f) }
            LaunchedEffect(lifecycleOwner, count, infiniteLoop) {
                lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    var lastNanos = 0L
                    while (true) {
                        withFrameNanos { frameNanos ->
                            if (lastNanos != 0L) {
                                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                elapsedSecondsState.floatValue += dt
                            }
                            lastNanos = frameNanos
                        }
                    }
                }
            }
            val elapsedSecondsProvider: () -> Float = remember(elapsedSecondsState) {
                { elapsedSecondsState.floatValue }
            }

            // 静止首屏态：170dp × 234dp 大气居中；
            // 上滑收缩到上一版位置后锁定吸顶（110dp × 152dp），下方书籍列表在其正下方自由滚动。
            val itemWidth = lerp(170.dp, 110.dp, p)
            val itemHeight = lerp(234.dp, 152.dp, p)
            val itemGap = lerp(15.dp, 11.dp, p)
            val rowGap = lerp(15.dp, 10.dp, p)
            val cornerRadius = lerp(16.dp, 12.dp, p)
            val staggerOffsetDp = (itemWidth.value + itemGap.value) / 2f
            val totalStageHeight = itemHeight * 2 + rowGap + 24.dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(rowGap),
                ) {
                    MarqueeCoverRow(
                        indices = topIndices,
                        itemWidth = itemWidth,
                        itemHeight = itemHeight,
                        gap = itemGap,
                        cornerRadius = cornerRadius,
                        infiniteLoop = infiniteLoop,
                        moveLeft = true,
                        speedDpPerSec = 28f,
                        initialPhaseDp = 0f,
                        elapsedSecondsProvider = elapsedSecondsProvider,
                        flatUi = flatUi,
                        onOpen = onOpen,
                        onLongOpen = onLongOpen,
                        cover = cover,
                    )
                    MarqueeCoverRow(
                        indices = bottomIndices,
                        itemWidth = itemWidth,
                        itemHeight = itemHeight,
                        gap = itemGap,
                        cornerRadius = cornerRadius,
                        infiniteLoop = infiniteLoop,
                        moveLeft = false,
                        speedDpPerSec = 26f,
                        initialPhaseDp = staggerOffsetDp,
                        elapsedSecondsProvider = elapsedSecondsProvider,
                        flatUi = flatUi,
                        onOpen = onOpen,
                        onLongOpen = onLongOpen,
                        cover = cover,
                    )
                }

                // 物理屏幕最左右边缘 18dp 柔和背景色渐变羽化
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(18.dp)
                        .height(totalStageHeight)
                        .background(
                            Brush.horizontalGradient(
                                0f to pageFadeColor.copy(alpha = 0.88f),
                                1f to pageFadeColor.copy(alpha = 0f),
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(18.dp)
                        .height(totalStageHeight)
                        .background(
                            Brush.horizontalGradient(
                                0f to pageFadeColor.copy(alpha = 0f),
                                1f to pageFadeColor.copy(alpha = 0.88f),
                            )
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MarqueeCoverRow(
    indices: List<Int>,
    itemWidth: Dp,
    itemHeight: Dp,
    gap: Dp,
    cornerRadius: Dp,
    infiniteLoop: Boolean,
    moveLeft: Boolean,
    speedDpPerSec: Float,
    initialPhaseDp: Float,
    elapsedSecondsProvider: () -> Float,
    flatUi: Boolean,
    onOpen: (Int) -> Unit,
    onLongOpen: (Int) -> Unit,
    cover: @Composable (Int, Modifier) -> Unit,
) {
    if (indices.isEmpty()) return

    val density = LocalDensity.current
    val stepDp = itemWidth + gap
    val stepPx = with(density) { stepDp.toPx() }.coerceAtLeast(1f)
    val speedPx = with(density) { speedDpPerSec.dp.toPx() }
    val initialPhasePx = with(density) { initialPhaseDp.dp.toPx() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(itemHeight + 8.dp)
            .clipToBounds(),
        contentAlignment = Alignment.CenterStart,
    ) {
        val viewportWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)

        if (infiniteLoop) {
            // 开启无限循环：重复拼接铺满整屏 + 双周期无缝模运算，纯 graphicsLayer 阶段驱动零重组
            val minUnitsInCycle = (ceil((viewportWidthPx / stepPx).toDouble()).toInt() + 2)
                .coerceAtLeast(indices.size)
            val repeatsPerCycle = ceil(minUnitsInCycle.toDouble() / indices.size).toInt().coerceAtLeast(1)
            val singleCycle = remember(indices, repeatsPerCycle) {
                List(indices.size * repeatsPerCycle) { i -> indices[i % indices.size] }
            }
            val cycleWidthPx = (singleCycle.size * stepPx).coerceAtLeast(1f)
            val totalItems = remember(singleCycle) { singleCycle + singleCycle }

            Row(
                modifier = Modifier
                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                    .graphicsLayer {
                        val rawOffset = ((elapsedSecondsProvider() * speedPx) + initialPhasePx) % cycleWidthPx
                        translationX = if (moveLeft) -rawOffset else rawOffset - cycleWidthPx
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
        } else {
            // 关闭无限循环：绝不重复拷贝封面，纯 graphicsLayer 单向穿梭零重组
            val contentWidthPx = (indices.size * stepPx - with(density) { gap.toPx() }).coerceAtLeast(1f)
            val travelSpanPx = (viewportWidthPx + contentWidthPx).coerceAtLeast(1f)
            val startPhasePx = if (moveLeft) {
                ((viewportWidthPx + contentWidthPx) * 0.48f)
            } else {
                ((viewportWidthPx + contentWidthPx) * 0.52f)
            }

            Row(
                modifier = Modifier
                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                    .graphicsLayer {
                        val progress = ((elapsedSecondsProvider() * speedPx) + startPhasePx) % travelSpanPx
                        translationX = if (moveLeft) {
                            viewportWidthPx - progress
                        } else {
                            -contentWidthPx + progress
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                indices.forEach { bookIdx ->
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
