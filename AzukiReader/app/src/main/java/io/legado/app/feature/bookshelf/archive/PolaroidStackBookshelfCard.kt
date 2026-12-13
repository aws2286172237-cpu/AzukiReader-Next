package io.legado.app.feature.bookshelf.archive

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

/**
 * 画廊级拍立得卡片散落多层级位姿（按绝对槽位 slotId 固定不变）：
 * - 纵向上刻意铺开「上层(-38..-30dp) / 中层(-4..+4dp) / 下层(+32..+38dp)」三层立体层次，
 *   配合左右 ±82dp 舒展错落，彻底填满展示框内上下四角，不再出现大块尴尬留白；
 * - 偏转角控制在优雅画廊区间（-11°..+10.5°），与参考视频 DraggableCard 质感对齐；
 * - 甩走顶卡后，后方所有卡片 slotId 保持不变，纹丝不动、零抖动跳位。
 */
private data class GalleryPolaroidPose(
    val rotationDeg: Float,
    val offsetXDp: Float,
    val offsetYDp: Float,
    val scale: Float,
)

private val GALLERY_POLAROID_POSES = listOf(
    GalleryPolaroidPose(rotationDeg = -3.2f,  offsetXDp = 0f,    offsetYDp = -4f,   scale = 1.00f),
    GalleryPolaroidPose(rotationDeg = -9.0f,  offsetXDp = -68f,  offsetYDp = -34f,  scale = 0.96f),
    GalleryPolaroidPose(rotationDeg = 8.2f,   offsetXDp = 68f,   offsetYDp = 34f,   scale = 0.97f),
    GalleryPolaroidPose(rotationDeg = 7.4f,   offsetXDp = 62f,   offsetYDp = -32f,  scale = 0.95f),
    GalleryPolaroidPose(rotationDeg = -7.8f,  offsetXDp = -64f,  offsetYDp = 34f,   scale = 0.96f),
    GalleryPolaroidPose(rotationDeg = 4.2f,   offsetXDp = 14f,   offsetYDp = -38f,  scale = 0.94f),
    GalleryPolaroidPose(rotationDeg = -5.2f,  offsetXDp = -14f,  offsetYDp = 38f,   scale = 0.95f),
    GalleryPolaroidPose(rotationDeg = -10.8f, offsetXDp = -82f,  offsetYDp = 2f,    scale = 0.94f),
    GalleryPolaroidPose(rotationDeg = 10.2f,  offsetXDp = 82f,   offsetYDp = -4f,   scale = 0.94f),
)

private fun galleryPoseForSlot(slotId: Int): GalleryPolaroidPose {
    val safeIdx = ((slotId % GALLERY_POLAROID_POSES.size) + GALLERY_POLAROID_POSES.size) % GALLERY_POLAROID_POSES.size
    return GALLERY_POLAROID_POSES[safeIdx]
}

/**
 * 3D 拍立得画廊叠放书架（对标参考视频 DraggableCard 动效与画廊层次）：
 * - 上/中/下三层纵深错落排布，充实紧凑、无大片无效留白；
 * - 每张卡为高质感拍立得画框（纯净圆角书封 + 底部居中书名印字 + 多层立体投影，背景卡清晰不发糊）；
 * - 顶卡支持 2D 自由拖拽 + 实时真 3D 透视倾角（rotationX / rotationY / rotationZ）+ 惯性飞出与弹簧回弹，
 *   纯纵向滑动则顺畅交还父级书架列表，绝不卡住滚动，也不误触 HorizontalPager 翻页。
 */
@Composable
fun PolaroidStackBookshelfCard(
    count: Int,
    title: (Int) -> String,
    subtitle: (Int) -> String,
    infiniteLoop: Boolean,
    onOpen: (Int) -> Unit,
    onLongOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
    cover: @Composable (Int, Modifier) -> Unit,
) {
    if (count <= 0) return

    val flatUi = LocalFlatUiEnabled.current
    val darkTheme = isSystemInDarkTheme()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var topStep by rememberSaveable(count) { mutableIntStateOf(0) }
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    val topExitAlpha = remember { Animatable(1f) }
    val activeJobHolder = remember { arrayOfNulls<Job>(1) }

    val topBookIdx = ((topStep % count) + count) % count
    val visibleStackSize = remember(count, infiniteLoop) {
        if (infiniteLoop) {
            if (count == 1) 1 else count.coerceAtLeast(8).coerceAtMost(9)
        } else {
            count.coerceIn(1, 9)
        }
    }

    val visibleSlots = remember(topStep, count, visibleStackSize) {
        (visibleStackSize - 1 downTo 0).map { depth ->
            val slotId = topStep + depth
            val bookIdx = ((slotId % count) + count) % count
            Triple(depth, slotId, bookIdx)
        }
    }

    val cardWidth = 164.dp
    val cardHeight = 232.dp
    val cardWidthPx = with(density) { cardWidth.toPx() }.coerceAtLeast(1f)
    val cardHeightPx = with(density) { cardHeight.toPx() }.coerceAtLeast(1f)
    val thresholdPx = with(density) { 62.dp.toPx() }
    val flingVelocityPx = with(density) { 520.dp.toPx() }
    val throwDistancePx = with(density) { 380.dp.toPx() }

    val pagerGuard = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset = Offset(x = available.x, y = 0f)

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                Velocity(x = available.x, y = 0f)
        }
    }

    fun settleOrTossTopCard(vx: Float, vy: Float) {
        activeJobHolder[0]?.cancel()
        if (count <= 1) {
            activeJobHolder[0] = scope.launch {
                launch { dragX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 420f)) }
                launch { dragY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 420f)) }
            }
            return
        }
        val cx = dragX.value
        val cy = dragY.value
        val dist = hypot(cx, cy)
        val speed = hypot(vx, vy)
        val shouldToss = dist >= thresholdPx || speed >= flingVelocityPx

        if (shouldToss) {
            val dirX = when {
                abs(vx) >= flingVelocityPx * 0.55f -> if (vx >= 0f) 1f else -1f
                abs(cx) > 6f -> if (cx >= 0f) 1f else -1f
                else -> 1f
            }
            val throwTargetX = dirX * throwDistancePx
            val throwTargetY = (cy + vy * 0.14f).coerceIn(-throwDistancePx * 0.45f, throwDistancePx * 0.45f)
            activeJobHolder[0] = scope.launch {
                haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                launch {
                    topExitAlpha.animateTo(0.18f, tween(155, easing = FastOutSlowInEasing))
                }
                launch {
                    dragY.animateTo(throwTargetY, tween(165, easing = FastOutSlowInEasing))
                }
                dragX.animateTo(throwTargetX, tween(165, easing = FastOutSlowInEasing))
                topStep += 1
                dragX.snapTo(0f)
                dragY.snapTo(0f)
                topExitAlpha.snapTo(1f)
            }
        } else {
            activeJobHolder[0] = scope.launch {
                launch { dragX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 420f)) }
                launch { dragY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 420f)) }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 充实多层级拍立得画廊舞台：紧凑留白、饱满上下层次、2D 拖拽真 3D 倾角交互
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(322.dp)
                .nestedScroll(pagerGuard)
                .pointerInput(count, topBookIdx) {
                    detectTapGestures(
                        onTap = { onOpen(topBookIdx) },
                        onLongPress = { onLongOpen(topBookIdx) },
                    )
                }
                .pointerInput(count, thresholdPx) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val pointerId = down.id
                        var totalX = 0f
                        var totalY = 0f
                        var lockedCardDrag = false
                        var rejectedToParent = false
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (change.changedToUpIgnoreConsumed()) {
                                if (lockedCardDrag) {
                                    change.consume()
                                    val velocity = tracker.calculateVelocity()
                                    settleOrTossTopCard(velocity.x, velocity.y)
                                }
                                break
                            }
                            val delta = change.positionChange()
                            if (delta == Offset.Zero) continue
                            tracker.addPosition(change.uptimeMillis, change.position)

                            if (!lockedCardDrag && !rejectedToParent) {
                                totalX += delta.x
                                totalY += delta.y
                                val absX = abs(totalX)
                                val absY = abs(totalY)
                                if (absX > touchSlop || absY > touchSlop) {
                                    // 横向/斜向拖牌由拍立得接管（支持自由 2D 拖拽+3D 倾斜），纯纵向滑动顺畅交还书架列表
                                    if (absX >= absY * 0.58f) {
                                        lockedCardDrag = true
                                        activeJobHolder[0]?.cancel()
                                    } else {
                                        rejectedToParent = true
                                    }
                                }
                            }

                            if (lockedCardDrag) {
                                change.consume()
                                val dx = delta.x
                                val dy = delta.y
                                scope.launch {
                                    if (topExitAlpha.value != 1f) topExitAlpha.snapTo(1f)
                                    val damp = if (count <= 1) 0.25f else 1f
                                    dragX.snapTo(dragX.value + dx * damp)
                                    dragY.snapTo((dragY.value + dy * 0.72f * damp).coerceIn(-120f, 120f))
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            visibleSlots.forEach { (depth, slotId, bookIdx) ->
                key(slotId) {
                    val pose = remember(slotId) { galleryPoseForSlot(slotId) }
                    val isTop = (depth == 0)
                    val bookTitle = title(bookIdx)

                    val enterAlpha = remember(slotId) {
                        Animatable(if (depth == visibleStackSize - 1 && topStep > 0) 0f else 1f)
                    }
                    LaunchedEffect(slotId) {
                        if (enterAlpha.value < 1f) {
                            enterAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
                        }
                    }

                    // 保持后方所有卡片清晰锐利（对标视频不发糊），仅随层级叠加克制的纵深压暗层次
                    val depthDimAlpha = (depth * 0.022f).coerceIn(0f, 0.14f)

                    GalleryPolaroidCardFrame(
                        title = bookTitle,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        depth = depth,
                        isTop = isTop,
                        depthDimAlpha = depthDimAlpha,
                        flatUi = flatUi,
                        darkTheme = darkTheme,
                        modifier = Modifier
                            .zIndex((visibleStackSize - depth).toFloat())
                            .graphicsLayer {
                                cameraDistance = 14f * density.density
                                val baseXPx = pose.offsetXDp.dp.toPx()
                                val baseYPx = pose.offsetYDp.dp.toPx()

                                if (isTop) {
                                    val dx = dragX.value
                                    val dy = dragY.value
                                    val lift = (hypot(dx, dy) / cardWidthPx * 0.045f).coerceAtMost(0.05f)
                                    translationX = baseXPx + dx
                                    translationY = baseYPx + dy
                                    rotationY = ((dx / cardWidthPx) * 20f).coerceIn(-24f, 24f)
                                    rotationX = ((-dy / cardHeightPx) * 18f).coerceIn(-20f, 20f)
                                    rotationZ = pose.rotationDeg + (dx / cardWidthPx) * 14f
                                    scaleX = pose.scale + lift
                                    scaleY = pose.scale + lift
                                    alpha = topExitAlpha.value * enterAlpha.value
                                } else {
                                    // 后方所有卡严格稳停在原位，零晃动、零跳位
                                    translationX = baseXPx
                                    translationY = baseYPx
                                    rotationX = 0f
                                    rotationY = 0f
                                    rotationZ = pose.rotationDeg
                                    scaleX = pose.scale
                                    scaleY = pose.scale
                                    alpha = enterAlpha.value
                                }
                            },
                    ) { mod ->
                        cover(bookIdx, mod)
                    }
                }
            }
        }

        // 紧凑衔接到统一中间书籍信息条（减少多余留白）
        val safeTopIdx = topBookIdx.coerceIn(0, count - 1)
        BookshelfShowcaseInfoBar(
            title = title(safeTopIdx),
            subtitle = subtitle(safeTopIdx),
            activeIndex = safeTopIdx,
            totalCount = count,
            canPrevious = count > 1 && (infiniteLoop || topStep > 0),
            canNext = count > 1 && (infiniteLoop || topStep < count - 1),
            onPrevious = {
                activeJobHolder[0]?.cancel()
                topStep = if (infiniteLoop) topStep - 1 else (topStep - 1).coerceAtLeast(0)
                haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            },
            onNext = {
                activeJobHolder[0]?.cancel()
                topStep = if (infiniteLoop) topStep + 1 else (topStep + 1).coerceAtMost(count - 1)
                haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            },
            onClick = { onOpen(safeTopIdx) },
            topPadding = 12.dp,
            bottomPadding = 2.dp,
        )
    }
}

/**
 * 画廊级拍立得卡片外观（对标参考视频 DraggableCard）：
 * 纯净白/深灰质感相纸框 + 满铺高清封面 + 底部居中单行书名印字 + 细腻环境斜角高光与多层投影。
 */
@Composable
private fun GalleryPolaroidCardFrame(
    title: String,
    cardWidth: Dp,
    cardHeight: Dp,
    depth: Int,
    isTop: Boolean,
    depthDimAlpha: Float,
    flatUi: Boolean,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    cover: @Composable (Modifier) -> Unit,
) {
    val frameShape = remember { RoundedCornerShape(8.dp) }
    val photoShape = remember { RoundedCornerShape(4.dp) }
    val frameBg = if (darkTheme) Color(0xFF23252C) else Color(0xFFFFFFFF)
    val frameBorder = if (darkTheme) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    val captionColor = if (darkTheme) Color(0xFFECEFF4) else Color(0xFF23262F)

    Box(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight)
            .then(
                if (!flatUi) {
                    Modifier.shadow(
                        elevation = if (isTop) 18.dp else (13 - depth).coerceAtLeast(6).dp,
                        shape = frameShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = if (darkTheme) 0.48f else 0.20f),
                        spotColor = Color.Black.copy(alpha = if (darkTheme) 0.56f else 0.24f),
                    )
                } else Modifier
            )
            .clip(frameShape)
            .background(frameBg)
            .border(0.6.dp, frameBorder, frameShape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 纯净无遮挡封面画幅
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(photoShape)
                    .background(if (darkTheme) Color(0xFF1A1C22) else Color(0xFFF0EFEA)),
            ) {
                cover(Modifier.fillMaxSize())
                // 柔和相纸玻璃微反光
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.White.copy(alpha = 0.10f),
                                    0.35f to Color.Transparent,
                                    0.80f to Color.Transparent,
                                    1.00f to Color.Black.copy(alpha = 0.08f),
                                )
                            )
                        ),
                )
            }

            // 经典拍立得底部印字留白（单行清晰书名，与视频 Canada / Norway / New Zealand 风格一致）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    text = title,
                    color = captionColor,
                    fontSize = 12.5.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 随叠放层级递增的克制纵深暗幕，凸显最前排画廊主角
        if (depthDimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = depthDimAlpha)),
            )
        }
    }
}
