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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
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

/** The same parallel projection and wave equations as archive_shelf_geometry.dart. */
internal object ArchiveShelfGeometry {
    const val depthX = .66f
    const val depthY = -.30f
    fun spine(width: Float) = (width * .043f).coerceIn(14f, 18f)
    fun cover(width: Float) = (width * .32f).coerceIn(100f, 128f)
    fun height(cover: Float) = (cover - 20f) * 166f / 118f + 54f
    fun baseY(cover: Float, height: Float) = -cover * depthY + height * .60f + 12f
    fun rail(distance: Float): Float = distance.coerceIn(-7f, 7f).let { it * 2.5f + it * it * .45f }
    fun weight(distance: Float): Float = if (abs(distance) >= 1.48f) 0f else cos(distance / 1.48f * PI.toFloat() / 2).let { it * it }
    fun origin(cover: Float, height: Float, weight: Float): Offset {
        val pull = cover * .84f * weight * (1.24f - .24f * weight)
        val lift = weight * weight * (3 - 2 * weight)
        return Offset(-pull * depthX, baseY(cover, height) - pull * depthY - height * .60f * lift)
    }
    fun contains(point: Offset, spine: Float, cover: Float, height: Float): Boolean {
        val dx = cover * depthX
        val dy = -cover * depthY
        val x = point.x
        val y = point.y
        if (x < 0 || x > spine + dx) return false
        // Upper rim: (0,dy) -> (dx,0) -> (dx+s,.1s). Bottom follows spine/cover faces.
        val top = if (x <= dx) dy - x * dy / dx else (x - dx) * .1f
        val bottom = if (x <= spine) dy + x * .1f + height else dy + spine * .1f - (x - spine) * dy / dx + height
        return y in top..bottom
    }
    fun bookIndex(lane: Int, count: Int) = ((lane % count) + count) % count

    /**
     * 槽位 → 书籍下标。
     *
     * [infiniteLoop] 打开时沿用原来的取模，一条逻辑泳道无限循环；关闭时槽位与藏书
     * 一一对应，越界一律夹到首尾，2 本就只会出现 01、02，不会克隆出第三本。
     */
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
                    animationSpec = tween(420, easing = CubicBezierEasing(.2f, 1.06f, .35f, 1f))) { value, _ -> focus = clampFocus(value) }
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
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surfaceContainer
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
            val width = maxWidth.value
            val spine = ArchiveShelfGeometry.spine(width)
            val cover = ArchiveShelfGeometry.cover(width)
            val height = ArchiveShelfGeometry.height(cover)
            val pitch = if (effects.shelf3d) spine + 11f else cover + 24f
            // 收紧底部留白，使 3D 书架比例舒展
            val rowHeight = if (effects.shelf3d) ArchiveShelfGeometry.baseY(cover, height) + height + 16f else height + 18f
            val density = LocalDensity.current.density
            val footprint = spine + cover * ArchiveShelfGeometry.depthX
            // 选中书转正（focusTurn = 1）后的书壳宽度，与下方每本书的 bookFootprint 同公式。
            val focusFootprint = spine * (1f - 0.26f) + cover * 0.88f
            // 选中书抽出时向左前方的位移（书壳被拉向读者），贴左 / 居中锚点都要把它算进去。
            val pullOffset = cover * .84f * ArchiveShelfGeometry.depthX
            // 多本：选中书贴左（参考图 6），当前书固定在左侧、后面的书依次向右排，左侧不再露书脊；
            // 单本：仍整体居中（参考图 3），书壳中心落在屏宽中点。
            val anchorLeft = count > 1
            val leftAnchor = 20f + if (effects.shelf3d) pullOffset + (focusFootprint - footprint) * 0.35f else 0f
            val center = when {
                anchorLeft -> leftAnchor
                effects.shelf3d -> width / 2f - focusFootprint / 2f + pullOffset + (focusFootprint - footprint) * 0.35f
                else -> (width - cover) / 2f
            }
            // 贴左模式下，左侧 20dp 以内是「上一本」滑出画面的区域，整体裁掉，静止时左边缘不露书。
            val clipLeftDp = if (anchorLeft) 20f else 0f
            val clipLeftPx = clipLeftDp * density
            val radius = ceil((width / 2 + footprint + cover) / pitch).toInt()
            val lanes = remember(count, poolCenter, radius, infiniteLoop) {
                if (count == 1) listOf(0)
                else if (infiniteLoop) ((poolCenter - radius)..(poolCenter + radius + 1)).toList()
                // 关闭循环：泳道窗口裁到藏书范围内，有几本就只摆几本，不克隆重复项。
                else ((poolCenter - radius)..(poolCenter + radius + 1)).filter { it in 0 until count }
            }
            fun position(lane: Int): Offset {
                val distance = lane - focus
                val crest = ArchiveShelfEase.transform(((entrance.value - .38f) / .62f).coerceIn(0f, 1f))
                val origin = ArchiveShelfGeometry.origin(cover, height, ArchiveShelfGeometry.weight(distance) * crest)
                val order = (distance + width / pitch / 2 + 2).coerceIn(0f, 16f)
                val arrival = ArchiveShelfEase.transform(((entrance.value - order * .018f) / .52f).coerceIn(0f, 1f))
                val assembly = 56 * (1 - arrival)
                val x = if (effects.shelf3d) center + distance * pitch + origin.x + assembly * .66f
                else (if (anchorLeft) leftAnchor else (width - cover) / 2f) + distance * pitch
                val y = if (effects.shelf3d) origin.y + ArchiveShelfGeometry.rail(distance) - assembly * .30f else 8f
                return Offset(x, y)
            }
            val currentPosition by rememberUpdatedState(::position)
            val currentLanes by rememberUpdatedState(lanes)
            Box(Modifier.fillMaxWidth().height(rowHeight.dp).clipToBounds()
                .drawWithContent {
                    // 贴左模式：左侧 20dp 以内整体裁掉——「上一本」从这里滑出画面，静止时左边缘不露书脊。
                    clipRect(left = clipLeftPx) { this@drawWithContent.drawContent() }
                }
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(previous) { settle(stepLane(if (count > 1) -1 else 0)); true },
                        CustomAccessibilityAction(next) { settle(stepLane(if (count > 1) 1 else 0)); true })
                }
                .pointerInput(count, infiniteLoop, effects.shelf3d, effects.motion, width) {
                    fun hit(point: Offset): Int? = currentLanes.asReversed().firstOrNull { lane ->
                        val (x, y) = currentPosition(lane)
                        if (anchorLeft && x < clipLeftDp - 1f) return@firstOrNull false
                        val local = Offset(point.x / density - x, point.y / density - y + if (effects.shelf3d) cover * .30f else 0f)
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
                if (effects.shelf3d && count == 1) {
                    // 单本（参考图 3）：书正下方一枚柔和椭圆投影，不再画整排书架的斜向拖影。
                    Canvas(Modifier.fillMaxSize()) {
                        val cx = (center - pullOffset - (focusFootprint - footprint) * 0.35f + focusFootprint / 2f) * density
                        val cy = (ArchiveShelfGeometry.baseY(cover, height) + height + 14f) * density
                        val w = focusFootprint * 1.15f * density
                        val h = cover * 0.22f * density
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(ink.copy(alpha = 0.20f), ink.copy(alpha = 0.08f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = w / 2f,
                            ),
                            topLeft = Offset(cx - w / 2f, cy - h / 2f),
                            size = Size(w, h),
                        )
                    }
                } else if (effects.shelf3d) Canvas(Modifier.fillMaxSize()) {
                    lanes.forEach { lane ->
                        val x = (center + (lane - focus) * pitch) * density
                        val y = (ArchiveShelfGeometry.baseY(cover, height) + height + ArchiveShelfGeometry.rail(lane - focus)) * density
                        val shadow = Path().apply {
                            moveTo(x, y); lineTo(x + spine * density, y + 1.4f * density)
                            lineTo(x + (spine + cover * .66f) * density, y - cover * .30f * density)
                            lineTo(x + cover * .66f * density, y - cover * .30f * density)
                            lineTo(x - 10 * density, y + 10 * density); close()
                        }
                        drawPath(shadow, Brush.linearGradient(listOf(ink.copy(alpha = .08f), Color.Transparent)))
                    }
                }
                lanes.forEach { lane ->
                    val index = slotIndex(lane)
                    key(lane, key(index)) {
                        val focused = lane == activeLane
                        val label = title(index)
                        // 对齐图二：当前抽出的正中书籍平滑向正面微转展宽（0.66 -> 0.88，斜率 -0.30 -> -0.10），让选中封面更完整大气
                        val focusTurn = ArchiveShelfGeometry.weight(lane - focus)
                        val bookDepthX = ArchiveShelfGeometry.depthX + (0.88f - ArchiveShelfGeometry.depthX) * focusTurn
                        val bookDepthY = ArchiveShelfGeometry.depthY + (-0.10f - ArchiveShelfGeometry.depthY) * focusTurn
                        val bookSpineW = spine * (1f - 0.26f * focusTurn)
                        val bookFootprint = bookSpineW + cover * bookDepthX
                        Box(Modifier.graphicsLayer {
                            val position = currentPosition(lane)
                            translationX = (position.x - (bookFootprint - footprint) * 0.35f) * density
                            translationY = (position.y + if (effects.shelf3d) cover * bookDepthY else 0f) * density
                        }
                            .size((if (effects.shelf3d) bookFootprint else cover).dp, (height + if (effects.shelf3d) cover * -bookDepthY + bookSpineW * .1f else 0f).dp)
                            .semantics(mergeDescendants = true) {
                                contentDescription = label
                                selected = focused
                                role = Role.Button
                                onClick { if (abs(lane - focus) >= .03f) settle(lane.toFloat()) else onOpen?.invoke(index); true }
                                if (onLongOpen != null) onLongClick { onLongOpen(index); true }
                            }

                            ) {
                            // Cover and spine share vertices; center selected book turns smoothly toward front.
                            Box(Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(cover.dp, height.dp).drawWithContent {
                                if (effects.shelf3d) {
                                    val projection = Matrix().apply {
                                        this[0, 0] = bookDepthX
                                        this[0, 1] = bookDepthY
                                        this[3, 0] = bookSpineW * density
                                        this[3, 1] = (cover * -bookDepthY + bookSpineW * .10f) * density
                                    }
                                    withTransform({ transform(projection) }) { this@drawWithContent.drawContent() }
                                } else drawContent()
                            }) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(paper)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                ) {
                                    // 放宽可见封面范围，确保最右侧最后一本书封面主体完整渲染、不再出现空白缺角。
                                    if (abs(lane - activeLane) <= 4) {
                                        if (focused && focusedBook != null) focusedBook(index) else book(index)
                                    }
                                }
                            }
                            if (effects.shelf3d) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val s = bookSpineW * density
                                    val dx = cover * bookDepthX * density
                                    val dy = cover * -bookDepthY * density
                                    val h = height * density
                                    // 封面投影面外边框（独立绘制，不受 flatUiEnabled 影响），确保最后一本书右缘外框完整清晰
                                    val coverOutline = Path().apply {
                                        moveTo(s, dy + s * .1f)
                                        lineTo(s + dx, s * .1f)
                                        lineTo(s + dx, s * .1f + h)
                                        lineTo(s, dy + s * .1f + h)
                                        close()
                                    }
                                    drawPath(
                                        coverOutline,
                                        ink.copy(alpha = .20f),
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(.55f * density),
                                    )
                                    val top = Path().apply {
                                        moveTo(0f, dy); lineTo(s, dy + s * .1f)
                                        lineTo(s + dx, s * .1f); lineTo(dx, 0f); close()
                                    }
                                    drawPath(top, Brush.linearGradient(listOf(line, paper)))
                                    drawPath(top, line, style = androidx.compose.ui.graphics.drawscope.Stroke(.4f * density))
                                    val face = Path().apply {
                                        moveTo(0f, dy); lineTo(s, dy + s * .1f)
                                        lineTo(s, dy + s * .1f + h); lineTo(0f, dy + h); close()
                                    }
                                    drawPath(face, Brush.horizontalGradient(listOf(paper, line.copy(alpha = .85f), paper)))
                                    drawPath(face, ink.copy(alpha = .18f), style = androidx.compose.ui.graphics.drawscope.Stroke(.4f * density))
                                    drawLine(ink.copy(alpha = .22f), Offset(3 * density, dy + 15 * density), Offset(s - 3 * density, dy + 15 * density), density)
                                }
                                Column(Modifier.offset(y = (cover * -bookDepthY).dp).requiredSize(bookSpineW.dp, height.dp)
                                    .drawWithContent {
                                        val shear = Matrix().apply { this[0, 1] = .10f }
                                        withTransform({ transform(shear) }) { this@drawWithContent.drawContent() }
                                    }.padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("%02d".format(index + 1), fontSize = 7.sp, fontFamily = FontFamily.Monospace, color = ink)
                                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        val glyphs = label.codePoints().toArray().take(7).map { String(Character.toChars(it)) }
                                        Text(glyphs.joinToString("\n") + if (label.codePointCount(0, label.length) > 7) "\n…" else "",
                                            fontSize = 9.sp, lineHeight = 10.sp, color = ink,
                                            fontWeight = FontWeight.W600, textAlign = TextAlign.Center)
                                    }
                                    Text("○", fontSize = 7.sp, color = ink)
                                }
                            }
                        }
                    }
                }
            }
        }
        val active = slotIndex(activeLane)
        val metaText = subtitle?.invoke(active)?.takeIf { it.isNotBlank() } ?: author(active)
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
                    .archiveShelfReveal(entrance.asState(), .52f)
                    .clickable { onOpen?.invoke(active) }
                    .padding(horizontal = 20.dp)
                    .padding(top = 30.dp, bottom = 2.dp),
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
                .archiveShelfReveal(entrance.asState(), .52f)
                .clickable { onOpen?.invoke(active) }
                .padding(horizontal = 20.dp)
                .padding(top = 40.dp, bottom = 2.dp),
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
