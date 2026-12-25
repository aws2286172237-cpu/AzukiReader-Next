package io.legado.app.ui.book.explore

import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.ui.theme.LocalAppBackgroundRendered
import io.legado.app.ui.theme.LocalAppUiConfiguration

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.core.designsystem.wenku8.effects.rememberWenku8Effects
import io.legado.app.data.entities.SearchBook
import io.legado.app.ui.main.bookCoverSharedElementKey
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.SignalDesign
import io.legado.app.ui.theme.appPressScale
import io.legado.app.ui.theme.resolveFlatBarSurfaceColor
import io.legado.app.ui.theme.resolvePageSurfaceBackgroundColor
import io.legado.app.ui.theme.resolveUserGlassBlurDp
import io.legado.app.ui.widget.components.image.cover.BookCoverImage
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

// ============================================================================
// 惯性视差微倾 & 拼接墙 Project-Scroll 展开控制器（纯 graphicsLayer，120Hz 零重组）
// ============================================================================

@Stable
class ScrollInertiaTiltController(
    private val scope: CoroutineScope,
) {
    val tiltDeg = Animatable(0f)
    private var settleJob: Job? = null

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            val dy = consumed.y
            if (abs(dy) > 0.4f) {
                settleJob?.cancel()
                val target = (dy * 0.11f).coerceIn(-6.5f, 6.5f)
                val blended = tiltDeg.value * 0.50f + target * 0.50f
                scope.launch {
                    tiltDeg.snapTo(blended.coerceIn(-7.0f, 7.0f))
                }
                scheduleElasticReturn()
            }
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            springBackToZero()
            return Velocity.Zero
        }
    }

    private fun scheduleElasticReturn() {
        settleJob?.cancel()
        settleJob = scope.launch {
            delay(80L)
            springBackToZero()
        }
    }

    private fun springBackToZero() {
        settleJob?.cancel()
        settleJob = scope.launch {
            tiltDeg.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = 320f,
                ),
            )
        }
    }
}

@Composable
fun rememberScrollInertiaTiltController(): ScrollInertiaTiltController {
    val scope = rememberCoroutineScope()
    return remember(scope) { ScrollInertiaTiltController(scope) }
}

/**
 * 为瀑布流卡片附加随滑动速度动态微倾 + 停滑弹性回正的纯 GPU 动效。
 */
fun Modifier.applyScrollInertiaTilt(
    controller: ScrollInertiaTiltController,
    columnBias: Float = 0f,
): Modifier = graphicsLayer {
    val t = controller.tiltDeg.value
    if (abs(t) > 0.02f) {
        cameraDistance = 14f * density
        rotationX = t
        if (columnBias != 0f) {
            translationY = t * columnBias * 2.8f
        }
    }
}

// ============================================================================
// 拼接墙：视口纵深 3D 翻转缩放 + 连续 120Hz 弹簧速度滞后（100% 实时跟手、双向可逆）
// ============================================================================

/**
 * 拼接墙动效的纯数学策略（无 Compose 依赖，便于单测）。
 *
 * fraction 约定（相对顶栏与底栏之间的真实可见视口区）：
 * -1f = 区块中心抵达可视区顶沿（离开），0f = 区块中心位于可视区正中，+1f = 区块中心位于可视区底沿（刚进入）。
 */
object BentoScrollMotion {
    const val FOCUS_ZONE: Float = 0.32f

    const val ENTER_ROTATION_X: Float = 14f
    const val ENTER_SCALE: Float = 0.90f
    const val ENTER_ALPHA: Float = 0.65f

    const val EXIT_ROTATION_X: Float = -16f
    const val EXIT_SCALE: Float = 0.86f
    const val EXIT_ALPHA: Float = 0.42f

    const val CAMERA_DISTANCE_PER_DENSITY: Float = 16f

    /** 速度滞后位移的硬上限（严格钳制在 ±12dp 以内）。 */
    const val MAX_LAG_DP: Float = 12f

    /**
     * 卡片滞后系数区间：大卡 0.35f、小卡/侧列 1.00f，最大跨卡差值 = 0.65 * 12dp = 7.8dp，
     * 严格小于拼接墙区块间 8dp 间距，且同列纵向堆叠小卡共用同一系数，永不穿模撞车。
     */
    const val LAG_FACTOR_MIN: Float = 0.35f
    const val LAG_FACTOR_MAX: Float = 1.00f

    const val LAG_FACTOR_HERO: Float = 0.35f
    const val LAG_FACTOR_SMALL: Float = 1.00f

    /** 速度 -> 滞后位移的时间常数：正常拇指快滑即可呈现清晰弹性微视差并柔和钳制在 ±12dp。 */
    const val LAG_TIME_CONSTANT_SEC: Float = 0.018f

    const val SPRING_DAMPING: Float = 0.72f
    const val SPRING_STIFFNESS: Float = 260f

    /** 超过该时长无滚动输入即判定松手/刹停，目标归零并由二阶弹簧弹性回弹对齐。 */
    const val IDLE_RELEASE_MILLIS: Long = 52L

    /**
     * 计算区块中心在真实可视内容区 [visibleStartPx, visibleEndPx] 中的归一化位置 [-1f, +1f]。
     */
    fun viewportFraction(
        itemOffsetPx: Int,
        itemSizePx: Int,
        visibleStartPx: Int,
        visibleEndPx: Int,
    ): Float {
        val halfVisible = (visibleEndPx - visibleStartPx) * 0.5f
        if (halfVisible <= 0f) return 0f
        val visibleCenter = (visibleStartPx + visibleEndPx) * 0.5f
        val itemCenter = itemOffsetPx + itemSizePx.coerceAtLeast(0) * 0.5f
        return ((itemCenter - visibleCenter) / halfVisible).coerceIn(-1f, 1f)
    }

    /**
     * 焦点区（|fraction| <= 0.32）内严格为 0；离开焦点区后以柔和幂曲线（t^1.2）平滑展开，
     * 避免 smoothstep 在进出屏前半段过于扁平导致 3D 动效被“吃掉”。
     */
    private fun edgeProgress(fraction: Float): Float {
        val distance = abs(fraction)
        if (distance <= FOCUS_ZONE) return 0f
        val t = ((distance - FOCUS_ZONE) / (1f - FOCUS_ZONE)).coerceIn(0f, 1f)
        return t.pow(1.2f)
    }

    fun rotationX(fraction: Float): Float {
        val p = edgeProgress(fraction)
        return if (fraction > 0f) ENTER_ROTATION_X * p else EXIT_ROTATION_X * p
    }

    fun scale(fraction: Float): Float {
        val p = edgeProgress(fraction)
        val target = if (fraction > 0f) ENTER_SCALE else EXIT_SCALE
        return 1f + (target - 1f) * p
    }

    fun alpha(fraction: Float): Float {
        val p = edgeProgress(fraction)
        val target = if (fraction > 0f) ENTER_ALPHA else EXIT_ALPHA
        return 1f + (target - 1f) * p
    }

    /** 内容速度（px/s，向上滑为负）-> 卡片纵向滞后目标位移（px），严格钳制在 ±maxLagPx。 */
    fun lagTargetPx(contentVelocityPxPerSec: Float, maxLagPx: Float): Float =
        (-contentVelocityPxPerSec * LAG_TIME_CONSTANT_SEC).coerceIn(-maxLagPx, maxLagPx)

    fun cardTranslationY(lagPx: Float, factor: Float, maxLagPx: Float): Float =
        (lagPx * factor.coerceIn(LAG_FACTOR_MIN, LAG_FACTOR_MAX)).coerceIn(-maxLagPx, maxLagPx)
}

/**
 * 连续 120Hz 二阶弹簧滤波控制器（无每帧取消/重建协程开销）：
 * - [nestedScrollConnection] 实时采样列表消费的纵向滚动速度并更新目标滞后量；
 * - 滚动/回弹期间以 `withFrameNanos` 连续积分二阶阻尼弹簧（dampingRatio=0.72, stiffness=260），
 *   天然保留动量并在松手刹停时柔和弹性回弹对齐；静止后自动休眠零 CPU 占用；
 * - 仅 [lagPx] 在 `Modifier.graphicsLayer` 绘制期被读取，滚动每一帧严格零重组。
 */
@Stable
class BentoScrollMotionController internal constructor(
    private val scope: CoroutineScope,
    private val maxLagPx: Float,
) {
    private val lagState = mutableFloatStateOf(0f)
    val lagPx: Float get() = lagState.floatValue
    val maxLag: Float get() = maxLagPx

    private var currentLag = 0f
    private var currentVelocity = 0f
    private var targetLag = 0f
    private var smoothedScrollVel = 0f
    private var lastSampleNanos = 0L
    private var lastEventNanos = 0L
    private var tickerJob: Job? = null

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            val dy = consumed.y
            if (abs(dy) > 0.25f) onScrollDelta(dy)
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            releaseTarget()
            return Velocity.Zero
        }
    }

    private fun onScrollDelta(dy: Float) {
        val now = System.nanoTime()
        val dtSec = if (lastSampleNanos == 0L) {
            DEFAULT_FRAME_SEC
        } else {
            ((now - lastSampleNanos) / 1_000_000_000f).coerceIn(MIN_SAMPLE_SEC, MAX_SAMPLE_SEC)
        }
        lastSampleNanos = now
        lastEventNanos = now
        val instVel = dy / dtSec
        smoothedScrollVel = smoothedScrollVel * VELOCITY_SMOOTHING + instVel * (1f - VELOCITY_SMOOTHING)
        targetLag = BentoScrollMotion.lagTargetPx(smoothedScrollVel, maxLagPx)
        ensureTickerRunning()
    }

    private fun releaseTarget() {
        smoothedScrollVel = 0f
        lastSampleNanos = 0L
        targetLag = 0f
        if (abs(currentLag) > SETTLE_POS_EPS || abs(currentVelocity) > SETTLE_VEL_EPS) {
            ensureTickerRunning()
        }
    }

    private fun ensureTickerRunning() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            val k = BentoScrollMotion.SPRING_STIFFNESS
            val c = 2f * BentoScrollMotion.SPRING_DAMPING * sqrt(k)
            val idleReleaseNanos = BentoScrollMotion.IDLE_RELEASE_MILLIS * 1_000_000L
            var prevFrameNanos = 0L

            while (true) {
                val frameNanos = withFrameNanos { it }
                if (prevFrameNanos == 0L) {
                    prevFrameNanos = frameNanos
                    continue
                }
                val dt = ((frameNanos - prevFrameNanos) / 1_000_000_000f).coerceIn(0.002f, 0.032f)
                prevFrameNanos = frameNanos

                // 超过 52ms 未收到新滚动增量，判定刹停，目标平滑归零让弹簧自然弹性回正
                if (targetLag != 0f && (System.nanoTime() - lastEventNanos) >= idleReleaseNanos) {
                    smoothedScrollVel = 0f
                    lastSampleNanos = 0L
                    targetLag = 0f
                }

                // 两步辛欧拉积分，确保 60Hz/90Hz/120Hz 均无条件稳定且手感光洁
                val subDt = dt * 0.5f
                repeat(2) {
                    val accel = k * (targetLag - currentLag) - c * currentVelocity
                    currentVelocity += accel * subDt
                    currentLag += currentVelocity * subDt
                }
                currentLag = currentLag.coerceIn(-maxLagPx, maxLagPx)
                lagState.floatValue = currentLag

                if (targetLag == 0f &&
                    abs(currentLag) < SETTLE_POS_EPS &&
                    abs(currentVelocity) < SETTLE_VEL_EPS
                ) {
                    currentLag = 0f
                    currentVelocity = 0f
                    lagState.floatValue = 0f
                    break
                }
            }
        }
    }

    private companion object {
        const val DEFAULT_FRAME_SEC = 1f / 120f
        const val MIN_SAMPLE_SEC = 0.004f
        const val MAX_SAMPLE_SEC = 0.045f
        const val VELOCITY_SMOOTHING = 0.52f
        const val SETTLE_POS_EPS = 0.06f
        const val SETTLE_VEL_EPS = 0.6f
    }
}

@Composable
fun rememberBentoScrollMotionController(): BentoScrollMotionController {
    val scope = rememberCoroutineScope()
    val maxLagPx = with(LocalDensity.current) { BentoScrollMotion.MAX_LAG_DP.dp.toPx() }
    return remember(scope, maxLagPx) { BentoScrollMotionController(scope, maxLagPx) }
}

/**
 * 区块级视口纵深 3D 翻转与缩放：全部在 `Modifier.graphicsLayer` 绘制阶段读取 [LazyListState.layoutInfo] 计算，
 * 滚动帧零重组；中段焦点区（|fraction| <= 0.32）保持完全平正清晰，不影响看封面与零延迟点击。
 */
fun Modifier.bentoViewportDepth(
    listState: LazyListState,
    blockIndex: Int,
): Modifier = graphicsLayer {
    val info = listState.layoutInfo
    val items = info.visibleItemsInfo
    var fraction = 0f
    // LazyColumn 的 item.offset=0 对应顶栏内容起线；可视内容区在 [0, viewportEndOffset - afterContentPadding]
    val visibleStartPx = 0
    val visibleEndPx = (info.viewportEndOffset - info.afterContentPadding).coerceAtLeast(1)
    for (i in items.indices) {
        val item = items[i]
        if (item.index == blockIndex) {
            fraction = BentoScrollMotion.viewportFraction(
                itemOffsetPx = item.offset,
                itemSizePx = item.size,
                visibleStartPx = visibleStartPx,
                visibleEndPx = visibleEndPx,
            )
            break
        }
    }
    if (abs(fraction) <= BentoScrollMotion.FOCUS_ZONE) return@graphicsLayer
    cameraDistance = BentoScrollMotion.CAMERA_DISTANCE_PER_DENSITY * density
    transformOrigin = if (fraction > 0f) {
        TransformOrigin(0.5f, 0.22f)
    } else {
        TransformOrigin(0.5f, 0.78f)
    }
    rotationX = BentoScrollMotion.rotationX(fraction)
    val s = BentoScrollMotion.scale(fraction)
    scaleX = s
    scaleY = s
    alpha = BentoScrollMotion.alpha(fraction)
}

/** 卡片级速度弹性滞后：同一拼接模块内大卡/小卡以不同系数错开，绘制期读取，零重组。 */
fun Modifier.bentoLagStagger(
    controller: BentoScrollMotionController,
    factor: Float,
): Modifier = graphicsLayer {
    val lagPx = controller.lagPx
    if (lagPx != 0f) {
        translationY = BentoScrollMotion.cardTranslationY(lagPx, factor, controller.maxLag)
    }
}

// ============================================================================
// 视图 6：时光书海（可视中段居中高清平正，上下边界外橡皮泥弹性拉伸 + 远端下拉模糊与背景融色）
// ============================================================================

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)
@Composable
fun ExplorePerspectiveFlowView(
    books: List<ExploreBookItemUi>,
    topPadding: Dp,
    bottomPadding: Dp,
    canLoadMore: Boolean,
    showLoadMoreFooter: Boolean,
    isInteractive: Boolean,
    onLoadMore: () -> Unit,
    onBookClick: (SearchBook, String?) -> Unit,
    onBookLongClick: (SearchBook, String?) -> Unit,
    loadMoreFooter: @Composable () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    onScrollProgressChanged: (Float) -> Unit = {},
) {
    val flatUi = LocalFlatUiEnabled.current
    val darkTheme = isSystemInDarkTheme()
    val density = LocalDensity.current
    val effects = rememberWenku8Effects()
    val userBlurDp = resolveUserGlassBlurDp(defaultAtSlider8 = 12f)
    val pageMeltColor = if (flatUi) resolveFlatBarSurfaceColor() else resolvePageSurfaceBackgroundColor()
    val listState = rememberLazyListState()
    val rows = remember(books) { books.chunked(3) }

    // 预构建 10 档纵向偏重「下拉运动模糊」RenderEffect 缓存池，绘制期查表复用，120Hz 零 JNI 分配
    val pullBlurEffects = remember(density, flatUi, effects.blur, userBlurDp) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !flatUi && effects.blur && userBlurDp > 0.5.dp) {
            val maxBlurPx = with(density) { userBlurDp.toPx() }.coerceIn(2f, 36f)
            Array(10) { idx ->
                val frac = (idx + 1) / 10f
                val rx = (maxBlurPx * 0.36f * frac).coerceAtLeast(0.5f)
                val ry = (maxBlurPx * 1.48f * frac).coerceAtLeast(1.2f)
                RenderEffect.createBlurEffect(rx, ry, Shader.TileMode.DECAL).asComposeRenderEffect()
            }
        } else {
            null
        }
    }

    val scrollRangePx = with(density) { 56.dp.toPx() }.coerceAtLeast(1f)
    val scrollProgress by remember(scrollRangePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else {
                val raw = (listState.firstVisibleItemScrollOffset / scrollRangePx).coerceIn(0f, 1f)
                (raw * 20f).toInt() / 20f
            }
        }
    }
    LaunchedEffect(scrollProgress) { onScrollProgressChanged(scrollProgress) }

    val shouldLoadMore by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 2
        }
    }
    LaunchedEffect(shouldLoadMore, canLoadMore, books.size) {
        if (shouldLoadMore && canLoadMore) onLoadMore()
    }

    // 精准对齐顶栏分类条与悬浮底栏之间的真实可视焦点区：
    // signedDist ∈ [-0.44, +0.44] 为正中清晰焦点带；超出红线即进入橡皮泥拉伸 + 远端下拉模糊融色区
    fun computeRowSignedDist(rowIndex: Int): Float {
        val info = listState.layoutInfo
        val items = info.visibleItemsInfo
        var itemOffset = 0
        var itemSize = 0
        var found = false
        for (i in items.indices) {
            val it = items[i]
            if (it.index == rowIndex) {
                itemOffset = it.offset
                itemSize = it.size
                found = true
                break
            }
        }
        if (!found) return 0f
        // LazyColumn 坐标系中 offset = 0 对应顶栏+分类条下沿，viewportEndOffset - afterContentPadding 对应悬浮底栏上沿
        val visibleEndPx = (info.viewportEndOffset - info.afterContentPadding).coerceAtLeast(1)
        val visibleCenterY = visibleEndPx * 0.48f
        val halfVisible = (visibleEndPx * 0.50f).coerceAtLeast(1f)
        val itemCenter = itemOffset + itemSize * 0.5f
        return ((itemCenter - visibleCenterY) / halfVisible).coerceIn(-1.45f, 1.45f)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topPadding + 14.dp,
            bottom = bottomPadding,
            start = 12.dp,
            end = 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        itemsIndexed(
            items = rows,
            key = { rowIndex, rowItems ->
                "pflow_${rowIndex}_${rowItems.firstOrNull()?.book?.bookUrl.orEmpty()}"
            },
        ) { rowIndex, rowItems ->
            val focusHalfBand = 0.44f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val signedDist = computeRowSignedDist(rowIndex)
                        val absDist = abs(signedDist)
                        if (absDist <= focusHalfBand) {
                            // 红色焦点带内：100% 平正清晰、零拉伸零模糊
                            return@graphicsLayer
                        }
                        val edgeT = ((absDist - focusHalfBand) / (1f - focusHalfBand)).coerceIn(0f, 1.45f)
                        val pull = edgeT.pow(1.42f)
                        val isBottom = signedDist > 0f

                        // 橡皮泥拉长锚点：靠近红线一侧稳固，向外侧像橡皮泥般弹性拉长并伴随体积守恒的轻微收窄
                        transformOrigin = if (isBottom) {
                            TransformOrigin(0.5f, 0.0f)
                        } else {
                            TransformOrigin(0.5f, 1.0f)
                        }
                        cameraDistance = 14f * this.density
                        rotationX = (-signedDist * 8.5f * pull).coerceIn(-16f, 16f)
                        scaleY = (1f + 0.52f * pull).coerceIn(1f, 1.82f)
                        scaleX = (1f - 0.18f * pull).coerceIn(0.74f, 1f)
                        translationY = (if (isBottom) 1f else -1f) * pull * 14.dp.toPx()

                        // 拉伸最远处叠加纵向偏重「下拉模糊」与柔和透明衰减
                        val farT = ((edgeT - 0.22f) / 0.78f).coerceIn(0f, 1f)
                        val farCurve = farT * farT
                        alpha = (1f - 0.30f * farCurve).coerceIn(0.52f, 1f)
                        if (pullBlurEffects != null && farCurve > 0.04f) {
                            val bucket = ((farCurve * (pullBlurEffects.size - 1)).toInt())
                                .coerceIn(0, pullBlurEffects.size - 1)
                            renderEffect = pullBlurEffects[bucket]
                        }
                    }
                    .drawWithContent {
                        drawContent()
                        val signedDist = computeRowSignedDist(rowIndex)
                        val absDist = abs(signedDist)
                        if (absDist > focusHalfBand) {
                            val edgeT = ((absDist - focusHalfBand) / (1f - focusHalfBand)).coerceIn(0f, 1.45f)
                            val farT = ((edgeT - 0.18f) / 0.82f).coerceIn(0f, 1f)
                            val meltAlpha = (farT * farT * 0.70f).coerceIn(0f, 0.74f)
                            if (meltAlpha > 0.01f) {
                                // 远端背景融色渐变：拉伸末梢自然融入当前主题页底色
                                val meltBrush = if (signedDist > 0f) {
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.42f to pageMeltColor.copy(alpha = meltAlpha * 0.42f),
                                        1.0f to pageMeltColor.copy(alpha = meltAlpha),
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        0.0f to pageMeltColor.copy(alpha = meltAlpha),
                                        0.58f to pageMeltColor.copy(alpha = meltAlpha * 0.42f),
                                        1.0f to Color.Transparent,
                                    )
                                }
                                drawRect(brush = meltBrush)
                            }
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (col in 0 until 3) {
                    val item = rowItems.getOrNull(col)
                    if (item != null) {
                        val globalIndex = rowIndex * 3 + col
                        val book = item.book
                        val sharedKey = bookCoverSharedElementKey(book.bookUrl, "explore:pflow:$globalIndex")
                        val isSignal = SignalDesign.enabled
                        val cardShape = remember(isSignal) {
                            if (isSignal) androidx.compose.foundation.shape.CutCornerShape(topEnd = 10.dp, bottomStart = 5.dp)
                            else RoundedCornerShape(10.dp)
                        }
                        val interactionSource = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .appPressScale(interactionSource, enabled = isInteractive)
                                .combinedClickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    enabled = isInteractive,
                                    onClick = { onBookClick(book, sharedKey) },
                                    onLongClick = { onBookLongClick(book, sharedKey) },
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.68f)
                                    .then(
                                        if (!flatUi) {
                                            Modifier.shadow(
                                                elevation = 7.dp,
                                                shape = cardShape,
                                                clip = false,
                                                ambientColor = (if (isSignal) SignalDesign.p3rCobalt else Color.Black).copy(alpha = if (darkTheme) 0.40f else 0.18f),
                                                spotColor = (if (isSignal) SignalDesign.p3rNavy else Color.Black).copy(alpha = if (darkTheme) 0.45f else 0.22f),
                                            )
                                        } else Modifier
                                    )
                                    .clip(cardShape)
                                    .background(
                                        if (isSignal) SignalDesign.p3rNavy
                                        else if (!LegadoTheme.isEInk && (LocalAppUiConfiguration.current.theme.hasBackgroundImage(darkTheme) || LocalAppBackgroundRendered.current)) {
                                            LegadoTheme.colorScheme.surfaceContainerLow.copy(
                                                alpha = (LocalAppUiConfiguration.current.theme.containerOpacity.coerceIn(20, 95) / 100f).coerceIn(0.35f, 0.78f)
                                            )
                                        } else LegadoTheme.colorScheme.surfaceContainerLow
                                    )
                                    .then(
                                        if (isSignal) Modifier.border(
                                            width = 1.6.dp,
                                            color = if (globalIndex % 2 == 0) SignalDesign.p3rCobalt else SignalDesign.p3rCyan.copy(alpha = 0.85f),
                                            shape = cardShape,
                                        ) else Modifier
                                    ),
                            ) {
                                BookCoverImage(
                                    name = book.name,
                                    author = book.author,
                                    path = book.coverUrl,
                                    modifier = Modifier.fillMaxSize(),
                                    sourceOrigin = book.origin,
                                    bookUrl = book.bookUrl,
                                    contentScale = ContentScale.Crop,
                                    sharedCoverKey = sharedKey,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    showLoadingPlaceholder = false,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            AppText(
                                text = book.name,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LegadoTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (book.author.isNotBlank()) {
                                AppText(
                                    text = book.author,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (showLoadMoreFooter) {
            item(key = "pflow_footer") {
                loadMoreFooter()
            }
        }
    }
}
