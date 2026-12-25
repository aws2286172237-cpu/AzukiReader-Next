package io.legado.app.feature.bookshelf.archive

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.*

/** 1:1 实体书立体书架投影几何参数（修长挺拔实体书比例 + 自然高低与胖瘦厚薄层次）。 */
internal object ArchiveShelfGeometry {
    const val depthX = .62f
    const val depthY = -.22f
    fun spine(width: Float, scale: Float = 1f) = ((width * .054f).coerceIn(18f, 23f) * scale)
    fun cover(width: Float, scale: Float = 1f) = ((width * .35f).coerceIn(112f, 140f) * scale)
    fun height(cover: Float) = cover * 1.62f
    fun baseY(cover: Float, height: Float) = -cover * depthY + height * .46f + 10f
    // 柔和的透视底线（左略高远、右略低近），所有立书脚底紧贴同一架面，不再出现生硬大抛物线。
    fun rail(distance: Float): Float = distance.coerceIn(-7f, 7f) * 1.65f
    fun weight(distance: Float): Float = if (abs(distance) >= 1.38f) 0f else cos(distance / 1.38f * PI.toFloat() / 2).let { it * it }
    fun origin(cover: Float, height: Float, weight: Float): Offset {
        val pull = cover * .74f * weight * (1.20f - .20f * weight)
        val lift = weight * weight * (3 - 2 * weight)
        return Offset(-pull * depthX, baseY(cover, height) - pull * depthY - height * .44f * lift)
    }
    /** 确定性的自然书高错落系数（0.85..1.05），底边严格对齐同一架面，顶边自然高低有致。 */
    fun heightFactor(bookKey: Any, lane: Int, count: Int, infiniteLoop: Boolean): Float {
        if (count == 1) return 1.0f
        val seed = if (infiniteLoop && count <= 4) {
            (bookKey.hashCode() * 31) xor (lane * 1103515245 + 12345)
        } else {
            bookKey.hashCode() * 31 + 17
        }
        val bucket = ((seed ushr 4) and 0xFF) / 255f
        return 0.85f + bucket * 0.20f
    }
    /** 确定性的自然胖瘦（书脊厚薄）系数（0.74..1.32），与高度独立分布，还原真实实体书架厚薄参差感。 */
    fun thicknessFactor(bookKey: Any, lane: Int, count: Int, infiniteLoop: Boolean): Float {
        if (count == 1) return 0.96f
        val seed = if (infiniteLoop && count <= 4) {
            (bookKey.hashCode() * 131) xor (lane * 1664525 + 1013904223)
        } else {
            bookKey.hashCode() * 131 + 97
        }
        val bucket = ((seed ushr 7) and 0xFF) / 255f
        return 0.74f + bucket * 0.58f
    }
    fun contains(point: Offset, spine: Float, cover: Float, height: Float): Boolean {
        val dx = cover * depthX
        val dy = -cover * depthY
        val x = point.x
        val y = point.y
        if (x < 0 || x > spine + dx) return false
        val top = if (x <= dx) dy - x * dy / dx else (x - dx) * .1f
        val bottom = if (x <= spine) dy + x * .1f + height else dy + spine * .1f - (x - spine) * dy / dx + height
        return y in top..bottom
    }
    fun bookIndex(lane: Int, count: Int) = ((lane % count) + count) % count

    fun visibleIndex(lane: Int, count: Int, infiniteLoop: Boolean) =
        if (infiniteLoop) bookIndex(lane, count)
        else lane.coerceIn(0, (count - 1).coerceAtLeast(0))
}

/** Bounded visible pool over an unbounded logical lane, including a one-book static case. */
@Composable
fun Wenku8ArchiveShelf(
    count: Int,
    initialIndex: Int,
    key: (Int) -> Any,
    title: (Int) -> String,
    onSettled: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onOpen: ((Int) -> Unit)? = null,
    onLongOpen: ((Int) -> Unit)? = null,
    /** 书架 3D 轮播是否无限循环；关闭时按实际藏书数量摆几本，翻到头即止。 */
    infiniteLoop: Boolean = false,
    author: (Int) -> String = { "" },
    /** 可选副标题（如「作者 · 阅读进度」），未提供时回退为 [author]。 */
    subtitle: ((Int) -> String)? = null,
    focusedBook: (@Composable (Int) -> Unit)? = null,
    book: @Composable (Int) -> Unit,
) {
    if (count == 0) return
    val effects = io.legado.app.core.designsystem.wenku8.effects.rememberWenku8Effects()
    /** 槽位 → 书籍下标：关闭无限循环时不做取模，越界槽位夹到首尾。 */
    fun slotIndex(lane: Int) = ArchiveShelfGeometry.visibleIndex(lane, count, infiniteLoop)
    /** 关闭无限循环时把焦点锁在 0..count-1，滑动与点击都不会滑出藏书范围。 */
    fun clampFocus(value: Float): Float =
        if (infiniteLoop) value else value.coerceIn(0f, (count - 1).toFloat())
    var focus by rememberSaveable { mutableFloatStateOf(initialIndex.coerceIn(0, count - 1).toFloat()) }
    // Only integer crossings invalidate composition; fractional motion belongs to layers.
    val activeLane by remember { derivedStateOf { archiveLaneRound(focus).toInt() } }
    val poolCenter by remember { derivedStateOf { floor(focus).toInt() } }
    val scope = rememberCoroutineScope()
    var settling by remember { mutableStateOf<Job?>(null) }
    val callback by rememberUpdatedState(onSettled)
    val currentOpen by rememberUpdatedState(onOpen)
    val currentLongOpen by rememberUpdatedState(onLongOpen)
    val haptic = LocalHapticFeedback.current
    val entrance = remember { Animatable(if (effects.motion) 0f else 1f) }
    LaunchedEffect(effects.motion) { if (effects.motion) entrance.animateTo(1f, tween(720, easing = LinearEasing)) else entrance.snapTo(1f) }
    LaunchedEffect(count, infiniteLoop) { focus = if (count == 1) 0f else clampFocus(focus) }
    /** 左右翻页的目标槽位：无限循环时任意翻，关闭时夹在 0..count-1。 */
    fun stepLane(steps: Int): Float {
        val current = archiveLaneRound(focus).toInt()
        return if (infiniteLoop) (current + steps).toFloat()
        else (current + steps).coerceIn(0, count - 1).toFloat()
    }
    fun settle(target: Float? = null, velocity: Float = 0f, minimumVelocity: Float = 0f) {
        settling?.cancel()
        val destination = target?.let { clampFocus(it) }
        settling = scope.launch {
            val simulation = ArchiveShelfScrollSimulation(focus, velocity,
                minimumVelocity = minimumVelocity, destination = destination)
            if (effects.motion) {
                if (destination != null) animate(focus, destination,
                    animationSpec = tween(380, easing = CubicBezierEasing(.22f, 1f, .36f, 1f))) { value, _ -> focus = clampFocus(value) }
                else animate(0f, simulation.duration,
                    animationSpec = tween((simulation.duration * 1000).roundToInt(), easing = LinearEasing)) { time, _ ->
                    focus = clampFocus(simulation.position(time))
                }
            }
            focus = clampFocus(simulation.target)
            haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            callback(slotIndex(archiveLaneRound(focus).toInt()))
        }
    }
    val previous = stringResource(R.string.wenku8_previous_book)
    val next = stringResource(R.string.wenku8_next_book)
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    // 横屏按可用视口高度等比缩放 3D 书架，避免顶到状态栏或压住悬浮底栏
    val viewportScale = if (isLandscape || configuration.screenHeightDp < 540) {
        ((configuration.screenHeightDp - 165f) / 285f).coerceIn(0.54f, 0.80f)
    } else {
        1f
    }
    // 3D 书架本体与 App 主题色完全解耦：复刻参考图清透洁净的实体书纸页、原色书脊与细腻纯黑光影。
    val paperTopBright = Color(0xFFF6F3EC)
    val paperTopMid = Color(0xFFEBE6DB)
    val paperTopShade = Color(0xFFD7D0C2)
    val paperPageLine = Color(0xFF8C8476)
    val coverBoardLip = Color(0xFFB5ADA0)
    val spineFallbackBg = Color(0xFF343840)
    val spineTextColor = Color(0xFFFCFBF8)
    val spineTextShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.72f),
            offset = Offset(0f, 1f),
            blurRadius = 3.5f,
        )
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(
            Modifier
                .widthIn(max = if (isLandscape) 640.dp else 520.dp)
                .fillMaxWidth()
        ) {
            val width = maxWidth.value
            val isSingleBook = count == 1
            val baseSpine = ArchiveShelfGeometry.spine(width, viewportScale)
            val spine = if (isSingleBook) baseSpine * 0.96f else baseSpine
            val cover = if (isSingleBook) {
                ArchiveShelfGeometry.cover(width, viewportScale) * 1.18f
            } else {
                ArchiveShelfGeometry.cover(width, viewportScale)
            }
            val height = if (isSingleBook) cover * 1.56f else ArchiveShelfGeometry.height(cover)
            val slotGap = 8.5f * viewportScale
            fun spineForLane(lane: Int): Float {
                if (isSingleBook) return spine
                val idx = slotIndex(lane)
                return baseSpine * ArchiveShelfGeometry.thicknessFactor(key(idx), lane, count, infiniteLoop)
            }
            fun stepForLane(lane: Int): Float = if (effects.shelf3d) spineForLane(lane) + slotGap else cover + 24f
            fun cumulativeX(lane: Int): Float {
                val baseLane = floor(focus).toInt()
                val frac = focus - baseLane
                var acc = -frac * stepForLane(baseLane)
                if (lane > baseLane) {
                    for (k in baseLane until lane) acc += stepForLane(k)
                } else if (lane < baseLane) {
                    for (k in lane until baseLane) acc -= stepForLane(k)
                }
                return acc
            }
            val pitch = if (effects.shelf3d) baseSpine + slotGap else cover + 24f
            val singleTopPad = if (isLandscape) 14f else 22f
            val rowHeight = when {
                !effects.shelf3d -> height + 18f
                isSingleBook -> singleTopPad + cover * -ArchiveShelfGeometry.depthY + height + 26f * viewportScale
                else -> ArchiveShelfGeometry.baseY(cover, height) + height + 26f * viewportScale
            }
            val density = LocalDensity.current.density
            val footprint = spine + cover * ArchiveShelfGeometry.depthX
            val pullOffset = cover * .74f * ArchiveShelfGeometry.depthX
            val anchorLeft = false
            val leftAnchor = 20f + if (effects.shelf3d) pullOffset else 0f
            val center = when {
                anchorLeft -> leftAnchor
                effects.shelf3d && isSingleBook -> (width - footprint) / 2f
                effects.shelf3d -> width / 2f - footprint / 2f + pullOffset
                else -> (width - cover) / 2f
            }
            val clipLeftDp = 0f
            val clipLeftPx = clipLeftDp * density
            val radius = ceil((width / 2 + footprint + cover) / (pitch * 0.78f)).toInt()
            val lanes = remember(count, poolCenter, radius, infiniteLoop) {
                if (count == 1) listOf(0)
                else if (infiniteLoop) ((poolCenter - radius)..(poolCenter + radius + 1)).toList()
                else ((poolCenter - radius)..(poolCenter + radius + 1)).filter { it in 0 until count }
            }
            fun position(lane: Int): Offset {
                if (isSingleBook) {
                    val arrival = ArchiveShelfEase.transform(entrance.value.coerceIn(0f, 1f))
                    val x = center
                    val y = if (effects.shelf3d) {
                        singleTopPad + cover * -ArchiveShelfGeometry.depthY + (1f - arrival) * 14f
                    } else 8f
                    return Offset(x, y)
                }
                val distance = lane - focus
                val crest = ArchiveShelfEase.transform(((entrance.value - .38f) / .62f).coerceIn(0f, 1f))
                val origin = ArchiveShelfGeometry.origin(cover, height, ArchiveShelfGeometry.weight(distance) * crest)
                val order = (distance + width / pitch / 2 + 2).coerceIn(0f, 16f)
                val arrival = ArchiveShelfEase.transform(((entrance.value - order * .018f) / .52f).coerceIn(0f, 1f))
                val assembly = 56 * (1 - arrival)
                val x = if (effects.shelf3d) center + cumulativeX(lane) + origin.x + assembly * .62f
                else (if (anchorLeft) leftAnchor else (width - cover) / 2f) + distance * pitch
                val y = if (effects.shelf3d) origin.y + ArchiveShelfGeometry.rail(distance) - assembly * .24f else 8f
                return Offset(x, y)
            }
            val currentPosition by rememberUpdatedState(::position)
            val currentLanes by rememberUpdatedState(lanes)
            // 横竖屏切换或容器宽度变化时重置舞台图层，彻底避免旧方向 graphicsLayer 坐标残留
            key(isLandscape, width.roundToInt(), (viewportScale * 100f).roundToInt()) {
            Box(Modifier.fillMaxWidth().height(rowHeight.dp).clipToBounds()
                .drawWithContent {
                    clipRect(left = clipLeftPx) { this@drawWithContent.drawContent() }
                }
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(previous) { settle(stepLane(if (count > 1) -1 else 0)); true },
                        CustomAccessibilityAction(next) { settle(stepLane(if (count > 1) 1 else 0)); true })
                }
                .pointerInput(count, infiniteLoop, effects.shelf3d, effects.motion, width, viewportScale) {
                    fun hit(point: Offset): Int? = currentLanes.asReversed().firstOrNull { lane ->
                        val (x, y) = currentPosition(lane)
                        if (anchorLeft && x < clipLeftDp - 1f) return@firstOrNull false
                        val local = Offset(point.x / density - x, point.y / density - y + if (effects.shelf3d) cover * -ArchiveShelfGeometry.depthY else 0f)
                        if (effects.shelf3d) ArchiveShelfGeometry.contains(local, spine, cover, height)
                        else local.x in 0f..cover && local.y in 0f..height
                    }
                    detectTapGestures(
                        onTap = { point -> hit(point)?.let { lane ->
                            settling?.cancel()
                            scope.launch { entrance.snapTo(1f) }
                            if (abs(lane - focus) >= .03f) settle(lane.toFloat())
                            else currentOpen?.invoke(slotIndex(lane))
                        } },
                        onLongPress = { point -> hit(point)?.let { lane ->
                            settling?.cancel()
                            scope.launch { entrance.snapTo(1f) }
                            if (lane == archiveLaneRound(focus).toInt()) currentLongOpen?.invoke(slotIndex(lane))
                        } },
                    )
                }
                .draggable(rememberDraggableState { delta -> if (count > 1) { settling?.cancel()
                        val oldLane = archiveLaneRound(focus)
                        focus = clampFocus(focus - delta / density / pitch)
                        if (oldLane != archiveLaneRound(focus)) haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) } },
                    Orientation.Horizontal, enabled = count > 1,
                    onDragStarted = { entrance.snapTo(1f) },
                    onDragStopped = { velocity -> settle(velocity = -velocity / density / pitch, minimumVelocity = 50f / pitch) })) {
                if (effects.shelf3d && isSingleBook) {
                    Canvas(Modifier.fillMaxSize()) {
                        // 单本写实落地阴影：紧贴实体书底边（无悬空圆环/靶心割裂感），柔和向左下方投射
                        val pos = position(0)
                        val bx = pos.x * density
                        val by = (pos.y + height) * density
                        val sPx = spine * density
                        val dxPx = cover * ArchiveShelfGeometry.depthX * density
                        val dyPx = cover * -ArchiveShelfGeometry.depthY * density
                        val spreadY = 14f * viewportScale * density
                        val spreadLeft = 10f * viewportScale * density
                        val ambientCast = Path().apply {
                            moveTo(bx - spreadLeft, by + spreadY * 0.72f)
                            lineTo(bx + sPx + 2f * density, by + sPx * .1f + spreadY)
                            lineTo(bx + sPx + dxPx + 8f * density, by - dyPx + sPx * .1f + spreadY * 0.42f)
                            lineTo(bx + sPx + dxPx, by - dyPx + sPx * .1f)
                            lineTo(bx + sPx, by + sPx * .1f)
                            lineTo(bx, by)
                            close()
                        }
                        drawPath(
                            path = ambientCast,
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.16f),
                                    0.45f to Color.Black.copy(alpha = 0.08f),
                                    0.80f to Color.Black.copy(alpha = 0.025f),
                                    1.0f to Color.Transparent,
                                ),
                                startY = by - dyPx,
                                endY = by + spreadY + 2f * density,
                            ),
                        )
                        val contactDrop = 4.2f * viewportScale * density
                        val contactCast = Path().apply {
                            moveTo(bx - 2f * density, by + contactDrop * 0.6f)
                            lineTo(bx + sPx + 1f * density, by + sPx * .1f + contactDrop)
                            lineTo(bx + sPx + dxPx + 1f * density, by - dyPx + sPx * .1f + contactDrop * 0.5f)
                            lineTo(bx + sPx + dxPx, by - dyPx + sPx * .1f)
                            lineTo(bx + sPx, by + sPx * .1f)
                            lineTo(bx, by)
                            close()
                        }
                        drawPath(
                            path = contactCast,
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.30f),
                                    0.55f to Color.Black.copy(alpha = 0.11f),
                                    1.0f to Color.Transparent,
                                ),
                                startY = by - dyPx * 0.8f,
                                endY = by + contactDrop + 2f * density,
                            ),
                        )
                    }
                } else if (effects.shelf3d) Canvas(Modifier.fillMaxSize()) {
                    // 清透克制的双层纯黑底脚接触影（跟随每本书实际胖瘦宽度与累积坐标，紧贴脚底）
                    lanes.forEach { lane ->
                        val dist = lane - focus
                        val turn = ArchiveShelfGeometry.weight(dist)
                        val grounded = (1f - turn * 0.72f).coerceIn(0.18f, 1f)
                        val x = (center + cumulativeX(lane)) * density
                        val y = (ArchiveShelfGeometry.baseY(cover, height) + height + ArchiveShelfGeometry.rail(dist)) * density
                        val sPx = spineForLane(lane) * density
                        val ambientDrop = (9.5f + turn * 3f) * viewportScale * density
                        val ambientLeft = (5.5f + turn * 2f) * viewportScale * density
                        // 外层柔和底脚扩散影
                        drawOval(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.16f * grounded),
                                    0.55f to Color.Black.copy(alpha = 0.06f * grounded),
                                    1.0f to Color.Transparent,
                                ),
                                startY = y - 1f * density,
                                endY = y + ambientDrop,
                            ),
                            topLeft = Offset(x - ambientLeft, y - 1f * density),
                            size = Size(sPx + ambientLeft + 10f * viewportScale * density, ambientDrop + 1f * density),
                        )
                        // 内层紧贴书脊底边的细腻接触线影
                        val contactDrop = 3.5f * viewportScale * density
                        val contactPath = Path().apply {
                            moveTo(x - 1f * density, y + contactDrop * 0.7f)
                            lineTo(x + sPx + 1f * density, y + 1.4f * density + contactDrop)
                            lineTo(x + sPx + 2.5f * density, y + 1.4f * density)
                            lineTo(x, y)
                            close()
                        }
                        drawPath(
                            path = contactPath,
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.34f * grounded),
                                    0.6f to Color.Black.copy(alpha = 0.12f * grounded),
                                    1.0f to Color.Transparent,
                                ),
                                startY = y,
                                endY = y + contactDrop + 1.5f * density,
                            ),
                        )
                    }
                }
                lanes.forEach { lane ->
                    val index = slotIndex(lane)
                    val bookKey = key(index)
                    key(lane, bookKey) {
                        val focused = lane == activeLane
                        val isLifted by remember(lane) { derivedStateOf { abs(lane - focus) < 1.38f } }
                        val label = title(index)
                        val bookDepthX = ArchiveShelfGeometry.depthX
                        val bookDepthY = ArchiveShelfGeometry.depthY
                        val bookSpineW = spineForLane(lane)
                        // 固定每本书自身自然高度与胖瘦（厚薄），动画期间绝不改 Box 尺寸，彻底杜绝切换跳动与闪烁
                        val rawHeightFactor = ArchiveShelfGeometry.heightFactor(bookKey, lane, count, infiniteLoop)
                        val bookHeight = height * rawHeightFactor
                        val bottomAlignOffset = height - bookHeight
                        val bookFootprint = bookSpineW + cover * bookDepthX
                        val isFirstLane = lane == lanes.firstOrNull()
                        val spineTextScale = (bookSpineW / baseSpine).coerceIn(0.86f, 1.06f)
                        Box(
                            Modifier
                                .zIndex(
                                    when {
                                        focused -> 2f
                                        isLifted -> 1f
                                        else -> 0f
                                    }
                                )
                                .graphicsLayer {
                                    val dist = lane - focus
                                    val focusTurn = ArchiveShelfGeometry.weight(dist)
                                    val pos = position(lane)
                                    val perspectiveScale = if (isSingleBook) {
                                        1f
                                    } else {
                                        (1f + dist.coerceIn(-6f, 6f) * 0.010f) + 0.045f * focusTurn
                                    }
                                    translationX = pos.x * density
                                    translationY = (pos.y + bottomAlignOffset + if (effects.shelf3d) cover * bookDepthY else 0f) * density
                                    if (effects.shelf3d) {
                                        transformOrigin = TransformOrigin(0.5f, 1f)
                                        scaleX = perspectiveScale
                                        scaleY = perspectiveScale
                                    }
                                }
                                .size(
                                    (if (effects.shelf3d) bookFootprint else cover).dp,
                                    (bookHeight + if (effects.shelf3d) cover * -bookDepthY + bookSpineW * .1f else 0f).dp,
                                )
                                .semantics(mergeDescendants = true) {
                                    contentDescription = label
                                    selected = focused
                                    role = Role.Button
                                    onClick { if (abs(lane - focus) >= .03f) settle(lane.toFloat()) else onOpen?.invoke(index); true }
                                    if (onLongOpen != null) onLongClick { onLongOpen(index); true }
                                }
                        ) {
                            // 1. 细腻书缝环境光遮蔽（AO）：单本不绘多余侧边竖条；多本保持节点稳定不增删，零重组
                            if (effects.shelf3d && !isSingleBook) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val dist = lane - focus
                                    val focusTurn = ArchiveShelfGeometry.weight(dist)
                                    if (!isFirstLane || focusTurn > 0.15f) {
                                        val dy = cover * -bookDepthY * density
                                        val h = bookHeight * density
                                        val aoWidth = (8f + focusTurn * 6f) * viewportScale * density
                                        val aoAlpha = if (focusTurn > 0.15f) 0.30f else 0.34f
                                        val aoPath = Path().apply {
                                            moveTo(-aoWidth, dy + 1.5f * density)
                                            lineTo(0f, dy)
                                            lineTo(0f, dy + h)
                                            lineTo(-aoWidth, dy + h + 1.5f * density)
                                            close()
                                        }
                                        drawPath(
                                            path = aoPath,
                                            brush = Brush.horizontalGradient(
                                                colorStops = arrayOf(
                                                    0.0f to Color.Transparent,
                                                    0.55f to Color.Black.copy(alpha = aoAlpha * 0.32f),
                                                    1.0f to Color.Black.copy(alpha = aoAlpha),
                                                ),
                                                startX = -aoWidth,
                                                endX = 0f,
                                            ),
                                        )
                                        // 选中书抬起后向右侧后排书投射一层轻柔纵深影
                                        if (focusTurn > 0.25f) {
                                            val s = bookSpineW * density
                                            val dx = cover * bookDepthX * density
                                            val rightShadowW = 9f * viewportScale * density * focusTurn
                                            val rightShadow = Path().apply {
                                                moveTo(s + dx, s * .1f + 3f * density)
                                                lineTo(s + dx + rightShadowW, s * .1f + 7f * density)
                                                lineTo(s + dx + rightShadowW, s * .1f + h + 4f * density)
                                                lineTo(s + dx, s * .1f + h)
                                                close()
                                            }
                                            drawPath(
                                                path = rightShadow,
                                                brush = Brush.horizontalGradient(
                                                    colorStops = arrayOf(
                                                        0.0f to Color.Black.copy(alpha = 0.22f * focusTurn),
                                                        0.55f to Color.Black.copy(alpha = 0.08f * focusTurn),
                                                        1.0f to Color.Transparent,
                                                    ),
                                                    startX = s + dx,
                                                    endX = s + dx + rightShadowW,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. 正面满版清透封面（固定单一槽位不随 focused 重建，切书零闪跳）
                            Box(
                                Modifier
                                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                                    .requiredSize(cover.dp, bookHeight.dp)
                                    .drawWithContent {
                                        if (effects.shelf3d) {
                                            val projection = Matrix().apply {
                                                this[0, 0] = bookDepthX
                                                this[0, 1] = bookDepthY
                                                this[3, 0] = bookSpineW * density
                                                this[3, 1] = (cover * -bookDepthY + bookSpineW * .10f) * density
                                            }
                                            withTransform({ transform(projection) }) {
                                                this@drawWithContent.drawContent()
                                            }
                                        } else {
                                            drawContent()
                                        }
                                    }
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(spineFallbackBg)
                                        .clipToBounds()
                                ) {
                                    if (focusedBook != null) focusedBook(index) else book(index)
                                    if (effects.shelf3d) {
                                        Canvas(Modifier.fillMaxSize()) {
                                            // 极精致的左缘装帧压痕线（暗沟 + 细高光，不发脏）
                                            val hingeW = 5.5f * viewportScale * density
                                            drawRect(
                                                brush = Brush.horizontalGradient(
                                                    colorStops = arrayOf(
                                                        0.0f to Color.Black.copy(alpha = 0.22f),
                                                        0.30f to Color.Black.copy(alpha = 0.07f),
                                                        0.58f to Color.White.copy(alpha = 0.20f),
                                                        1.0f to Color.Transparent,
                                                    ),
                                                    startX = 0f,
                                                    endX = hingeW,
                                                ),
                                                topLeft = Offset.Zero,
                                                size = Size(hingeW, size.height),
                                            )
                                            // 极轻纸面自然高光（保住封面原有明艳色彩，不糊灰）
                                            drawRect(
                                                brush = Brush.linearGradient(
                                                    colorStops = arrayOf(
                                                        0.0f to Color.White.copy(alpha = 0.06f),
                                                        0.50f to Color.Transparent,
                                                        1.0f to Color.Black.copy(alpha = 0.05f),
                                                    ),
                                                    start = Offset.Zero,
                                                    end = Offset(size.width, size.height),
                                                ),
                                            )
                                        }
                                    }
                                }
                            }

                            // 3. 1:1 实体书脊（原色高清封面左缘延展，无脏模糊、无厚黑底，细腻圆柱微光 + 清晰白色排印）
                            if (effects.shelf3d) {
                                Box(
                                    Modifier
                                        .offset(y = (cover * -bookDepthY).dp)
                                        .requiredSize(bookSpineW.dp, bookHeight.dp)
                                        .drawWithContent {
                                            val shear = Matrix().apply { this[0, 1] = .10f }
                                            withTransform({ transform(shear) }) {
                                                this@drawWithContent.drawContent()
                                            }
                                        }
                                        .clipToBounds()
                                        .background(spineFallbackBg)
                                ) {
                                    // 清晰原色封面左缘切片直接延展到书脊（零发糊发脏）
                                    Box(
                                        Modifier
                                            .wrapContentSize(Alignment.TopStart, unbounded = true)
                                            .requiredSize(cover.dp, bookHeight.dp)
                                    ) {
                                        book(index)
                                    }
                                    // 精致微弧受光层：左侧轻暗、1/3 处柔和纸面高光、右侧转角细棱，保住原色鲜亮质感
                                    Canvas(Modifier.fillMaxSize()) {
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                colorStops = arrayOf(
                                                    0.0f to Color.Black.copy(alpha = 0.28f),
                                                    0.18f to Color.Black.copy(alpha = 0.08f),
                                                    0.36f to Color.White.copy(alpha = 0.14f),
                                                    0.72f to Color.Black.copy(alpha = 0.08f),
                                                    0.94f to Color.Black.copy(alpha = 0.24f),
                                                    1.0f to Color.Black.copy(alpha = 0.36f),
                                                ),
                                            ),
                                        )
                                        // 上下极微护字渐变，让浅色封面的书脊编号与书名同样清晰可读
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.0f to Color.Black.copy(alpha = 0.26f),
                                                    0.16f to Color.Black.copy(alpha = 0.12f),
                                                    0.50f to Color.Black.copy(alpha = 0.16f),
                                                    0.84f to Color.Black.copy(alpha = 0.12f),
                                                    1.0f to Color.Black.copy(alpha = 0.28f),
                                                ),
                                            ),
                                        )
                                        // 书脊与正面转角 90° 精致细高光棱
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.34f),
                                            start = Offset(size.width - 0.65f * density, 0f),
                                            end = Offset(size.width - 0.65f * density, size.height),
                                            strokeWidth = 0.7f * density,
                                        )
                                        // 顶部编号下方极细分割线
                                        val topLineY = 18.5f * viewportScale * density
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.45f),
                                            start = Offset(3f * viewportScale * density, topLineY),
                                            end = Offset(size.width - 3f * viewportScale * density, topLineY),
                                            strokeWidth = 0.55f * density,
                                        )
                                        // 底部极简书脊装帧细线
                                        val footY = size.height - 11f * viewportScale * density
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.48f),
                                            start = Offset(4f * viewportScale * density, footY),
                                            end = Offset(size.width - 4f * viewportScale * density, footY),
                                            strokeWidth = 0.65f * density,
                                        )
                                    }
                                    // 精致书脊排印：顶部编号 + 居中竖排书名
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(
                                                top = (6f * viewportScale).dp,
                                                bottom = (15f * viewportScale).dp,
                                            ),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = "%02d".format(index + 1),
                                            fontSize = (7.2f * viewportScale * spineTextScale).coerceAtLeast(5.5f).sp,
                                            lineHeight = (9f * viewportScale * spineTextScale).coerceAtLeast(7f).sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Medium,
                                            color = spineTextColor,
                                            style = MaterialTheme.typography.labelSmall.copy(shadow = spineTextShadow),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(top = (5f * viewportScale).dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            val maxChars = if (viewportScale < 0.75f) 6 else 8
                                            val glyphs = label.codePoints().toArray().take(maxChars).map { String(Character.toChars(it)) }
                                            Text(
                                                text = glyphs.joinToString("\n") + if (label.codePointCount(0, label.length) > maxChars) "\n…" else "",
                                                fontSize = (8.5f * viewportScale * spineTextScale).coerceAtLeast(6.2f).sp,
                                                lineHeight = (9.8f * viewportScale * spineTextScale).coerceAtLeast(7.2f).sp,
                                                color = spineTextColor,
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.Center,
                                                style = MaterialTheme.typography.bodySmall.copy(shadow = spineTextShadow),
                                            )
                                        }
                                    }
                                }

                                // 4. 轻盈暖米白微凹纸页顶面（去掉厚黑粗框，保留极细书皮硬边 + 细密浅纸纹）
                                Canvas(Modifier.fillMaxSize()) {
                                    val s = bookSpineW * density
                                    val dx = cover * bookDepthX * density
                                    val dy = cover * -bookDepthY * density
                                    val h = bookHeight * density

                                    val topOuter = Path().apply {
                                        moveTo(0f, dy)
                                        lineTo(s, dy + s * .1f)
                                        lineTo(s + dx, s * .1f)
                                        lineTo(dx, 0f)
                                        close()
                                    }
                                    // 浅雅温润的书皮薄壳边（不再用深黑硬框）
                                    drawPath(
                                        path = topOuter,
                                        brush = Brush.linearGradient(
                                            colors = listOf(coverBoardLip, Color(0xFFD5CFC4)),
                                            start = Offset(0f, dy),
                                            end = Offset(s + dx, 0f),
                                        ),
                                    )

                                    val lipFrac = (0.95f * viewportScale * density / s).coerceIn(0.04f, 0.11f)
                                    val depthInset = 0.012f
                                    fun topPt(u: Float, v: Float): Offset = Offset(
                                        x = u * s + v * dx,
                                        y = dy + u * s * .1f - v * dy,
                                    )
                                    val p00 = topPt(lipFrac, depthInset)
                                    val p10 = topPt(1f - lipFrac, depthInset)
                                    val p11 = topPt(1f - lipFrac, 1f - depthInset)
                                    val p01 = topPt(lipFrac, 1f - depthInset)
                                    val paperBlock = Path().apply {
                                        moveTo(p00.x, p00.y)
                                        lineTo(p10.x, p10.y)
                                        lineTo(p11.x, p11.y)
                                        lineTo(p01.x, p01.y)
                                        close()
                                    }
                                    drawPath(
                                        path = paperBlock,
                                        brush = Brush.linearGradient(
                                            colorStops = arrayOf(
                                                0.0f to paperTopBright,
                                                0.52f to paperTopMid,
                                                1.0f to paperTopShade,
                                            ),
                                            start = p10,
                                            end = p01,
                                        ),
                                    )

                                    // 细腻轻盈的 5 层书页切面纹理
                                    val leafLines = 5
                                    for (i in 1..leafLines) {
                                        val u = lipFrac + (1f - 2f * lipFrac) * (i.toFloat() / (leafLines + 1))
                                        val a = topPt(u, depthInset)
                                        val b = topPt(u, 1f - depthInset)
                                        drawLine(
                                            color = paperPageLine.copy(alpha = if (i % 2 == 0) 0.16f else 0.09f),
                                            start = a,
                                            end = b,
                                            strokeWidth = 0.38f * density,
                                        )
                                    }
                                    // 纸块内凹微暗收口（极轻，不发黑）
                                    drawLine(
                                        color = Color.Black.copy(alpha = 0.12f),
                                        start = p10,
                                        end = p11,
                                        strokeWidth = 0.45f * density,
                                    )
                                    drawLine(
                                        color = Color.Black.copy(alpha = 0.10f),
                                        start = p00,
                                        end = p01,
                                        strokeWidth = 0.40f * density,
                                    )
                                    drawPath(
                                        path = topOuter,
                                        color = Color.Black.copy(alpha = 0.10f),
                                        style = Stroke(0.35f * density),
                                    )

                                    // 极克制的封面与书脊轮廓细线（防止浅色封面在浅底上融掉，绝不生硬发黑）
                                    val coverOutline = Path().apply {
                                        moveTo(s, dy + s * .1f)
                                        lineTo(s + dx, s * .1f)
                                        lineTo(s + dx, s * .1f + h)
                                        lineTo(s, dy + s * .1f + h)
                                        close()
                                    }
                                    drawPath(
                                        path = coverOutline,
                                        color = Color.Black.copy(alpha = 0.14f),
                                        style = Stroke(0.45f * density),
                                    )
                                    val spineOutline = Path().apply {
                                        moveTo(0f, dy)
                                        lineTo(s, dy + s * .1f)
                                        lineTo(s, dy + s * .1f + h)
                                        lineTo(0f, dy + h)
                                        close()
                                    }
                                    drawPath(
                                        path = spineOutline,
                                        color = Color.Black.copy(alpha = 0.16f),
                                        style = Stroke(0.4f * density),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
        val active = slotIndex(activeLane)
        val metaText = subtitle?.invoke(active)?.takeIf { it.isNotBlank() } ?: author(active)
        val captionSafeInsets = WindowInsets.displayCutout.union(WindowInsets.navigationBars)
            .only(WindowInsetsSides.Horizontal)
        if (count == 1) {
            // 单本（参考图 3）：大号书名独占一行、左对齐；下一行「作者 · 已读 n/m 章」在左、「01 / 01」在右，
            // 没有翻页箭头，也不再和长副标题挤在同一行。
            val captionDensity = LocalDensity.current
            val singleTitleSize = with(captionDensity) { 24.dp.toSp() }
            val singleTitleLine = with(captionDensity) { 32.dp.toSp() }
            val singleMetaSize = with(captionDensity) { 13.dp.toSp() }
            val singleMetaLine = with(captionDensity) { 18.dp.toSp() }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(captionSafeInsets)
                    .archiveShelfReveal(entrance.asState(), .52f)
                    .clickable { onOpen?.invoke(active) }
                    .padding(horizontal = 20.dp)
                    .padding(top = if (isLandscape) 12.dp else 30.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title(active),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = singleTitleSize,
                    lineHeight = singleTitleLine,
                    fontWeight = FontWeight.W700,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (metaText.isNotBlank()) {
                        Text(
                            text = metaText,
                            fontSize = singleMetaSize,
                            lineHeight = singleMetaLine,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    Text(
                        text = "%02d / %02d".format(active + 1, count),
                        fontFamily = FontFamily.Monospace,
                        fontSize = singleMetaSize,
                        lineHeight = singleMetaLine,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@Column
        }
        // 对齐图 1 精致比例，确保悬浮底栏与贴底底栏下首屏都正好完整露出下方第 1 本书
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(captionSafeInsets)
                .archiveShelfReveal(entrance.asState(), .52f)
                .clickable { onOpen?.invoke(active) }
                .padding(horizontal = 20.dp)
                .padding(top = if (isLandscape) 12.dp else 32.dp, bottom = 2.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = title(active),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 17.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.W700,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = metaText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (count > 1) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.KeyboardArrowLeft,
                            contentDescription = previous,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(enabled = infiniteLoop || archiveLaneRound(focus).toInt() > 0) {
                                    settle(stepLane(-1))
                                },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = if (infiniteLoop || archiveLaneRound(focus).toInt() > 0) 0.75f else 0.25f
                            ),
                        )
                    }
                    Text(
                        text = "%02d / %02d".format(active + 1, count),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (count > 1) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.KeyboardArrowRight,
                            contentDescription = next,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(enabled = infiniteLoop || archiveLaneRound(focus).toInt() < count - 1) {
                                    settle(stepLane(1))
                                },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = if (infiniteLoop || archiveLaneRound(focus).toInt() < count - 1) 0.75f else 0.25f
                            ),
                        )
                    }
                }
            }
        }
    }
}
