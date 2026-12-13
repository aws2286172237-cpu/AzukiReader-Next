package io.legado.app.feature.bookshelf.carousel3d

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * 3D 轮播专属手势与物理引擎（第 2 步）：
 *
 * - **1:1 跟手拖拽**：通过 `awaitEachGesture` + `VelocityTracker` 精确捕获横向滑动与瞬时速度，
 *   水平方向优先独占消费避免外层 `HorizontalPager` 误切 Tab，纵向滑动自然放行给外层 `LazyColumn`。
 * - **二段式物理松手**：
 *   1. 惯性减速阶段（`exponentialDecay` Fling）：快划时按真实指数摩擦自然滑行多本；
 *   2. 磁吸居中阶段（`spring(dampingRatio = 0.82f, stiffness = 290f)`）：接续余速柔和吸附到最近整数书位，微回弹不晃眼。
 * - **连续快速猛划/打断安全**：任意时刻按下立即中止旧动画并无缝续滑，绝不错位、抖动或卡死。
 * - **速度微倾斜滤波**：用轻量连续二阶弹簧输出平滑的 [velocityLeanDeg]，供曲面画廊在绘制期驱动动态偏斜。
 */
@Stable
class BookshelfCarousel3DController(
    private val scope: CoroutineScope,
    initialBookCount: Int,
    initialInfiniteLoop: Boolean,
) {
    private val scrollAnim = Animatable(0f)
    private var motionJob: Job? = null
    private var leanJob: Job? = null

    var bookCount: Int by mutableIntStateOf(initialBookCount.coerceAtLeast(0))
        private set

    var infiniteLoop: Boolean by mutableStateOf(initialInfiniteLoop)
        private set

    var isDragging: Boolean by mutableStateOf(false)
        private set

    var lastInteractionMillis: Long by mutableLongStateOf(0L)
        private set

    /** 实时连续滚动进度（整数代表正中焦点的槽位，小数代表过渡态）。 */
    val scrollProgress: Float
        get() = scrollAnim.value

    /** 当前吸附目标对应的未取模整数槽位。 */
    val centerSlot: Int by derivedStateOf { scrollAnim.value.roundToInt() }

    /** 当前居中书籍对应的真实书目索引 [0, bookCount)。 */
    val activeBookIndex: Int by derivedStateOf {
        BookshelfCarousel3DMath.resolveBookIndex(centerSlot, bookCount, infiniteLoop)
    }

    /** 供模式 C 使用的平滑速度动态 3D 倾斜角（度），仅在绘制期读取，零重组。 */
    private val velocityLeanState = mutableFloatStateOf(0f)
    val velocityLeanDeg: Float get() = velocityLeanState.floatValue

    private var leanPos = 0f
    private var leanVel = 0f
    private var leanTarget = 0f
    private var lastLeanFeedNanos = 0L

    private val decaySpec = exponentialDecay<Float>(frictionMultiplier = 2.35f)
    private val snapSpringSpec = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = 290f,
    )

    val isAnimating: Boolean
        get() = motionJob?.isActive == true

    /** 吸收残余水平滚动，防止外层 HorizontalPager 误切底栏 Tab。 */
    val pagerGuardConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset = Offset(x = available.x, y = 0f)

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
            Velocity(x = available.x, y = 0f)
    }

    fun updateConfig(newBookCount: Int, newInfiniteLoop: Boolean) {
        val safeCount = newBookCount.coerceAtLeast(0)
        val changed = (safeCount != bookCount) || (newInfiniteLoop != infiniteLoop)
        bookCount = safeCount
        infiniteLoop = newInfiniteLoop
        if (changed) {
            val clamped = clampSlot(scrollAnim.value)
            if (clamped != scrollAnim.value) {
                motionJob?.cancel()
                scope.launch { scrollAnim.snapTo(clamped) }
            }
        }
    }

    fun canStepPrevious(): Boolean =
        bookCount > 1 && (infiniteLoop || centerSlot > 0)

    fun canStepNext(): Boolean =
        bookCount > 1 && (infiniteLoop || centerSlot < bookCount - 1)

    fun clampSlot(value: Float): Float {
        if (bookCount <= 1) return 0f
        return if (infiniteLoop) value else value.coerceIn(0f, (bookCount - 1).toFloat())
    }

    /** 非无限循环边界轻度橡皮筋阻尼，避免拖到首尾生硬撞墙。 */
    private fun applyRubberBand(candidate: Float): Float {
        if (bookCount <= 1) return 0f
        if (infiniteLoop) return candidate
        val maxSlot = (bookCount - 1).toFloat()
        return when {
            candidate < 0f -> candidate * 0.28f
            candidate > maxSlot -> maxSlot + (candidate - maxSlot) * 0.28f
            else -> candidate
        }
    }

    fun onGestureDown() {
        lastInteractionMillis = System.currentTimeMillis()
        motionJob?.cancel()
    }

    fun onDragStart() {
        isDragging = true
        lastInteractionMillis = System.currentTimeMillis()
        motionJob?.cancel()
    }

    fun onDragBy(deltaPx: Float, dragStepPx: Float) {
        if (bookCount <= 1 || dragStepPx <= 0f) return
        lastInteractionMillis = System.currentTimeMillis()
        val rawNext = scrollAnim.value - deltaPx / dragStepPx
        val next = if (infiniteLoop) rawNext else applyRubberBand(rawNext)
        feedVelocityLean((-deltaPx / dragStepPx) * 42f)
        scope.launch {
            scrollAnim.snapTo(next)
        }
    }

    /**
     * 松手物理结算：
     * 1. 高速甩动 -> 先按 `exponentialDecay` 惯性滑行，速度降至磁吸阈值时无损接力给阻尼弹簧；
     * 2. 慢拖松手 -> 直接由阻尼弹簧磁吸到最近整数书位（带轻度方向倾向避免回退卡顿）。
     */
    fun onDragRelease(velocityXPxPerSec: Float, dragStepPx: Float) {
        isDragging = false
        lastInteractionMillis = System.currentTimeMillis()
        if (bookCount <= 1 || dragStepPx <= 0f) {
            snapToSlot(0)
            return
        }
        val slotVelocity = (-velocityXPxPerSec / dragStepPx).coerceIn(-20f, 20f)
        feedVelocityLean(slotVelocity * 1.3f)

        motionJob?.cancel()
        motionJob = scope.launch {
            try {
                val current = scrollAnim.value
                // 越界回弹直接弹簧归位
                if (!infiniteLoop && (current < 0f || current > (bookCount - 1).toFloat())) {
                    scrollAnim.animateTo(
                        targetValue = clampSlot(current),
                        initialVelocity = slotVelocity * 0.25f,
                        animationSpec = snapSpringSpec,
                    )
                    return@launch
                }

                if (abs(slotVelocity) >= FLING_THRESHOLD_SLOTS_PER_SEC) {
                    // 预测惯性终点并确定最终磁吸的整数目标槽位
                    val projected = decaySpec.calculateTargetValue(current, slotVelocity)
                    val clampedTarget = clampSlot(projected.roundToInt().toFloat())
                    val maxStepDistance = MAX_FLING_SLOTS.toFloat()
                    val boundedTarget = clampSlot(
                        clampedTarget.coerceIn(
                            (current - maxStepDistance).roundToInt().toFloat(),
                            (current + maxStepDistance).roundToInt().toFloat(),
                        )
                    )

                    // 阶段 1：真实惯性减速滑行（实时逼近目标区间，越界或降速即交接给弹簧）
                    var handoffVelocity = slotVelocity
                    try {
                        scrollAnim.animateDecay(
                            initialVelocity = slotVelocity,
                            animationSpec = decaySpec,
                        ) {
                            handoffVelocity = velocity
                            feedVelocityLean(velocity * 0.85f)
                            val distToTarget = abs(boundedTarget - value)
                            val outOfBounds = !infiniteLoop && (value <= 0f || value >= (bookCount - 1).toFloat())
                            val passedTarget = (slotVelocity > 0f && value >= boundedTarget - 0.15f) ||
                                (slotVelocity < 0f && value <= boundedTarget + 0.15f)
                            if (outOfBounds || passedTarget ||
                                (distToTarget < 0.65f && abs(velocity) < SNAP_HANDOFF_VEL)
                            ) {
                                throw DecayHandoffSignal()
                            }
                        }
                    } catch (_: DecayHandoffSignal) {
                        // 正常交接进入阶段 2 磁吸弹簧
                    }

                    // 阶段 2：接续余速阻尼弹簧磁吸居中（零停顿、无跳帧）
                    val finalTarget = clampSlot(
                        if (!infiniteLoop && (scrollAnim.value < 0f || scrollAnim.value > (bookCount - 1).toFloat())) {
                            scrollAnim.value.roundToInt().toFloat()
                        } else {
                            boundedTarget
                        }
                    )
                    scrollAnim.animateTo(
                        targetValue = finalTarget,
                        initialVelocity = handoffVelocity.coerceIn(-8f, 8f),
                        animationSpec = snapSpringSpec,
                    )
                } else {
                    // 慢滑松手：保留轻度方向倾向，直接由弹簧丝滑磁吸到最近一本
                    val directionalBias = when {
                        slotVelocity > 0.35f -> 0.18f
                        slotVelocity < -0.35f -> -0.18f
                        else -> 0f
                    }
                    val targetSlot = clampSlot((current + directionalBias).roundToInt().toFloat())
                    scrollAnim.animateTo(
                        targetValue = targetSlot,
                        initialVelocity = slotVelocity * 0.5f,
                        animationSpec = snapSpringSpec,
                    )
                }
            } finally {
                leanTarget = 0f
            }
        }
    }

    /** 编程/点击侧卡/点击左右箭头切到指定槽位（平滑弹簧吸附）。 */
    fun snapToSlot(targetSlot: Int) {
        if (bookCount <= 0) return
        lastInteractionMillis = System.currentTimeMillis()
        val clamped = clampSlot(targetSlot.toFloat())
        motionJob?.cancel()
        motionJob = scope.launch {
            scrollAnim.animateTo(
                targetValue = clamped,
                animationSpec = snapSpringSpec,
            )
        }
    }

    fun stepBy(deltaSlots: Int) {
        if (bookCount <= 1) return
        snapToSlot(centerSlot + deltaSlots)
    }

    /** 模式 A 闲置时的轻柔公转推进（每帧直接写入 Animatable，不抢夺用户手势）。 */
    internal suspend fun advanceAutoOrbit(deltaSlots: Float) {
        if (bookCount <= 1 || !infiniteLoop || isDragging || isAnimating) return
        scrollAnim.snapTo(scrollAnim.value + deltaSlots)
    }

    private fun feedVelocityLean(targetDeg: Float) {
        leanTarget = targetDeg.coerceIn(-12f, 12f)
        lastLeanFeedNanos = System.nanoTime()
        if (leanJob?.isActive == true) return
        leanJob = scope.launch {
            val k = 220f
            val c = 2f * 0.76f * sqrt(k)
            var prevNanos = 0L
            while (true) {
                val frameNanos = withFrameNanos { it }
                if (prevNanos == 0L) {
                    prevNanos = frameNanos
                    continue
                }
                val dt = ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0.002f, 0.032f)
                prevNanos = frameNanos
                if (leanTarget != 0f && (System.nanoTime() - lastLeanFeedNanos) > 55_000_000L) {
                    leanTarget = 0f
                }
                val subDt = dt * 0.5f
                repeat(2) {
                    val accel = k * (leanTarget - leanPos) - c * leanVel
                    leanVel += accel * subDt
                    leanPos += leanVel * subDt
                }
                leanPos = leanPos.coerceIn(-14f, 14f)
                velocityLeanState.floatValue = leanPos
                if (leanTarget == 0f && abs(leanPos) < 0.05f && abs(leanVel) < 0.4f) {
                    leanPos = 0f
                    leanVel = 0f
                    velocityLeanState.floatValue = 0f
                    break
                }
            }
        }
    }

    private class DecayHandoffSignal : CancellationException()

    companion object {
        private const val FLING_THRESHOLD_SLOTS_PER_SEC = 2.0f
        private const val SNAP_HANDOFF_VEL = 3.2f
        private const val MAX_FLING_SLOTS = 6
    }
}

@Composable
fun rememberBookshelfCarousel3DController(
    bookCount: Int,
    infiniteLoop: Boolean,
): BookshelfCarousel3DController {
    val scope = rememberCoroutineScope()
    val controller = remember(scope) {
        BookshelfCarousel3DController(
            scope = scope,
            initialBookCount = bookCount,
            initialInfiniteLoop = infiniteLoop,
        )
    }
    LaunchedEffect(bookCount, infiniteLoop) {
        controller.updateConfig(bookCount, infiniteLoop)
    }
    return controller
}

/**
 * 水平拖拽 + `VelocityTracker` 速度追踪修饰符：
 * - 水平方向超过 touchSlop 立刻独占消费（防止外层底栏 HorizontalPager 抢手势）；
 * - 垂直方向不消费，确保上下滚动进入书籍列表依然跟手丝滑。
 */
fun Modifier.carousel3DHorizontalGesture(
    controller: BookshelfCarousel3DController,
    dragStepPx: Float,
    onHorizontalGestureStart: () -> Unit = {},
): Modifier = this
    .nestedScroll(controller.pagerGuardConnection)
    .pointerInput(controller, dragStepPx) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            controller.onGestureDown()
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)

            var totalDx = 0f
            var totalDy = 0f
            var lockedHorizontal = false
            var yieldedVertical = false

            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    if (lockedHorizontal) {
                        change.consume()
                        val vx = tracker.calculateVelocity().x
                        controller.onDragRelease(vx, dragStepPx)
                    } else if (!yieldedVertical &&
                        abs(controller.scrollProgress - controller.centerSlot) > 0.015f
                    ) {
                        controller.snapToSlot(controller.centerSlot)
                    }
                    break
                }

                val delta = change.positionChange()
                totalDx += delta.x
                totalDy += delta.y
                tracker.addPosition(change.uptimeMillis, change.position)

                if (!lockedHorizontal && !yieldedVertical) {
                    val absX = abs(totalDx)
                    val absY = abs(totalDy)
                    if (absX > touchSlop && absX >= absY * 0.9f) {
                        lockedHorizontal = true
                        onHorizontalGestureStart()
                        controller.onDragStart()
                        change.consume()
                        controller.onDragBy(totalDx, dragStepPx)
                    } else if (absY > touchSlop && absY > absX) {
                        // 纵向滑动：直接让位给外层书籍列表 LazyColumn
                        yieldedVertical = true
                    }
                } else if (lockedHorizontal) {
                    change.consume()
                    if (delta.x != 0f) {
                        controller.onDragBy(delta.x, dragStepPx)
                    }
                }
            }

            if (lockedHorizontal && controller.isDragging) {
                // 手势异常取消时也要弹簧磁吸居中，绝不停在半格位置
                controller.onDragRelease(0f, dragStepPx)
            }
        }
    }
