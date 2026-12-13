package io.legado.app.feature.bookshelf.carousel3d

import android.graphics.Paint as NativePaint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.legado.app.feature.bookshelf.archive.BookshelfShowcaseInfoBar
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.resolveFlatBarSurfaceColor
import io.legado.app.ui.theme.resolvePageSurfaceBackgroundColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 3D 轮播书目数据模型（解耦书架业务实体，支持全部 3 种 3D 模式、模式 B 背面进度与模式 C 图 3 简介摘录）。
 */
data class CarouselBookItem(
    val id: String,
    val title: String,
    val author: String,
    val coverUrl: String?,
    val progress: Float,
    val currentChapter: String,
    val totalChapterNum: Int,
    val subtitle: String,
    val intro: String = "",
    val isLocked: Boolean = false,
)

/**
 * 顶级 3D 书架轮播统一组件：
 *
 * - **[CarouselMode.ORBIT_RING]（倾斜书环，仿 OPEN FOLIO）**：
 *   8 张纯净封面贴附在整体朝左上倾斜（tiltX=18°/tiltZ=-14°）的 3D 轨道周围，
 *   严格五层 Painter's Algorithm Z 轴穿插（后景卡 → 3D 投影后轨 → 居中大字 → 3D 投影前轨 → 前景卡）。
 * - **[CarouselMode.COVER_FLOW_FLIP]（唱片书墙）**：
 *   圆弧微微往下冒，同屏清晰展示 5 张图片（中间 3 张完整 + 左右两边各露一半并带透视拉伸张力），
 *   点击居中卡片触发 Y 轴 0°↔180° 3D 弹簧翻转展示章节与阅读进度。
 * - **[CarouselMode.CYLINDER_GALLERY]（曲面画廊 / 书架轮盘，严格按图 3《深空夜航》排版）**：
 *   居中《书名》+ 章节已读进度 + 细进度条 +「继续阅读 →」胶囊按钮 →「书架轮盘 · 滑动选书 ▼」→
 *   18 本 3:4 精装书宽敞马蹄形 3D 轮盘（朝向中心的纸页侧厚 + 正中 C 位旋正留隙）→
 *   跟随书架主题配色的可拖动精密旋转角度环（含度数与 `< 01 / 07 >`）→ 柔和渐隐简介摘录。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookshelfCarousel3D(
    books: List<CarouselBookItem>,
    mode: CarouselMode,
    infiniteLoop: Boolean,
    onOpenBook: (CarouselBookItem) -> Unit,
    onLongClickBook: ((CarouselBookItem) -> Unit)? = null,
    modifier: Modifier = Modifier,
    autoPlayOrbit: Boolean = true,
    cover: @Composable (CarouselBookItem, Modifier) -> Unit,
) {
    if (books.isEmpty()) return

    val count = books.size
    val flatUi = LocalFlatUiEnabled.current
    val darkTheme = isSystemInDarkTheme()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val controller = rememberBookshelfCarousel3DController(
        bookCount = count,
        infiniteLoop = infiniteLoop,
    )

    var lastTickSlot by remember { mutableIntStateOf(controller.centerSlot) }
    LaunchedEffect(controller.centerSlot) {
        if (controller.centerSlot != lastTickSlot) {
            lastTickSlot = controller.centerSlot
            if (controller.isDragging || controller.isAnimating) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    // 模式 A：水流环/星芒流光相位；模式 B：黑胶唱片匀速自转角度（均仅在绘制期读取，零 Composable 重组）
    val flowPhaseState = remember { mutableFloatStateOf(0f) }
    val vinylSpinDegState = remember { mutableFloatStateOf(0f) }

    // 模式 A 闲置公转 + 水流/星芒流动驱动；模式 B 黑胶唱片持续旋转驱动
    // 严格绑定 RESUMED 生命周期且响应「书架自动动画」开关：切 Tab 或关闭自动动画时完全休眠 0 帧耗时
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, mode, autoPlayOrbit, infiniteLoop, count) {
        if (!autoPlayOrbit) return@LaunchedEffect
        if (mode != CarouselMode.ORBIT_RING && mode != CarouselMode.COVER_FLOW_FLIP) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var prevNanos = 0L
            val twoPi = 2f * PI.toFloat()
            while (true) {
                val frameNanos = withFrameNanos { it }
                if (prevNanos == 0L) {
                    prevNanos = frameNanos
                    continue
                }
                val dtSec = ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                prevNanos = frameNanos
                if (mode == CarouselMode.ORBIT_RING) {
                    flowPhaseState.floatValue = (flowPhaseState.floatValue + dtSec * 1.45f) % (twoPi * 6f)
                    if (infiniteLoop && count > 1) {
                        val idleMs = System.currentTimeMillis() - controller.lastInteractionMillis
                        if (!controller.isDragging && !controller.isAnimating && idleMs >= ORBIT_AUTO_RESUME_MS) {
                            controller.advanceAutoOrbit(ORBIT_AUTO_SLOTS_PER_SEC * dtSec)
                        }
                    }
                } else if (mode == CarouselMode.COVER_FLOW_FLIP) {
                    vinylSpinDegState.floatValue = (vinylSpinDegState.floatValue + dtSec * 24f) % 360f
                }
            }
        }
    }

    // 模式 B：居中卡片 Y 轴 0° <-> 180° 3D 弹簧翻转状态
    var flippedSlot by remember(mode) { mutableStateOf<Int?>(null) }
    val flipAngleAnim = remember(mode) { Animatable(0f) }
    val flipJob = remember { arrayOfNulls<Job>(1) }
    val flipSpringSpec = remember {
        spring<Float>(dampingRatio = 0.80f, stiffness = 260f)
    }

    fun resetFlipAnimated() {
        if (flippedSlot == null && flipAngleAnim.value == 0f) return
        flippedSlot = null
        flipJob[0]?.cancel()
        flipJob[0] = scope.launch {
            flipAngleAnim.animateTo(0f, flipSpringSpec)
        }
    }

    fun toggleCenterFlip(slot: Int) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (abs(controller.scrollProgress - slot) > 0.01f) {
            controller.snapToSlot(slot)
        }
        val willFlipToBack = flippedSlot != slot
        flippedSlot = if (willFlipToBack) slot else null
        flipJob[0]?.cancel()
        flipJob[0] = scope.launch {
            flipAngleAnim.animateTo(if (willFlipToBack) 180f else 0f, flipSpringSpec)
        }
    }

    LaunchedEffect(controller.centerSlot, mode) {
        val currentFlipped = flippedSlot
        if (currentFlipped != null && currentFlipped != controller.centerSlot) {
            resetFlipAnimated()
        }
    }

    val stageHeight: Dp
    val dragStepDp: Dp
    when (mode) {
        CarouselMode.ORBIT_RING -> {
            stageHeight = 312.dp
            dragStepDp = 96.dp
        }

        CarouselMode.COVER_FLOW_FLIP -> {
            stageHeight = 258.dp
            dragStepDp = 104.dp
        }

        CarouselMode.CYLINDER_GALLERY -> {
            stageHeight = 190.dp
            dragStepDp = 56.dp
        }
    }

    val dragStepPx = with(density) { dragStepDp.toPx() }.coerceAtLeast(1f)
    val focalLengthPx = with(density) { (BookshelfCarousel3DMath.CAMERA_DISTANCE_FACTOR * 72f).dp.toPx() }
    val activeIndex = controller.activeBookIndex.coerceIn(0, count - 1)
    val activeBook = books[activeIndex]

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                top = when (mode) {
                    CarouselMode.CYLINDER_GALLERY -> 10.dp
                    CarouselMode.COVER_FLOW_FLIP -> 8.dp
                    CarouselMode.ORBIT_RING -> 20.dp
                },
                bottom = 0.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 模式 C：顶部居中《书名》+ 当前章节与已读进度 + 纤细进度条，与下方 3D 书轮之间保留与 3D 书架一致的舒展留白
        if (mode == CarouselMode.CYLINDER_GALLERY) {
            BookWheelFigure3Header(
                book = activeBook,
                onContinueRead = { onOpenBook(activeBook) },
            )
            Spacer(modifier = Modifier.height(28.dp))
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .then(if (mode == CarouselMode.COVER_FLOW_FLIP) Modifier.clipToBounds() else Modifier)
                .carousel3DHorizontalGesture(
                    controller = controller,
                    dragStepPx = dragStepPx,
                    onHorizontalGestureStart = {
                        if (mode == CarouselMode.COVER_FLOW_FLIP) resetFlipAnimated()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            val viewportWidthPx = with(density) { maxWidth.toPx() }
            val scrollProgress = controller.scrollProgress

            // 按模式动态确定单卡尺寸：模式 B 精确保证 5 张（中 3 完整 + 两边各半露拉伸）；模式 C 回归图 7 3:4 精装书比例
            val cardWidth: Dp = when (mode) {
                CarouselMode.ORBIT_RING -> 90.dp
                CarouselMode.COVER_FLOW_FLIP -> (maxWidth * 0.232f).coerceIn(82.dp, 106.dp)
                CarouselMode.CYLINDER_GALLERY -> 92.dp
            }
            val cardHeight: Dp = when (mode) {
                CarouselMode.ORBIT_RING -> 126.dp
                CarouselMode.COVER_FLOW_FLIP -> cardWidth * 1.44f
                CarouselMode.CYLINDER_GALLERY -> 124.dp // 精确 3:4 精装书比例
            }
            val cardWidthPx = with(density) { cardWidth.toPx() }
            val cardSpacingPx = with(density) { 12.dp.toPx() }
            val velocityLeanDeg = if (mode == CarouselMode.COVER_FLOW_FLIP) {
                controller.velocityLeanDeg
            } else {
                0f
            }
            // 模式 B 将 5 张书籍与后方巨幅同心弧形唱片优雅错落叠合：主角略微越出唱片下沿产生浮雕层次，±1/±2 顺着唱片环带展开
            val coverFlowDownShiftPx = if (mode == CarouselMode.COVER_FLOW_FLIP) {
                with(density) { 18.dp.toPx() }
            } else {
                0f
            }

            // 模式 A 预采样真实 3D 投影宽幅行星+天使+水流复合轨道点集（静态轨零每帧分配）
            val orbitRadiusPx = (viewportWidthPx * 0.42f).coerceAtLeast(cardWidthPx * 1.22f)
            val haloGeometry = remember(mode, orbitRadiusPx, focalLengthPx) {
                if (mode == CarouselMode.ORBIT_RING) {
                    OrbitHaloGeometry(
                        radiusPx = orbitRadiusPx,
                        focalLengthPx = focalLengthPx,
                        innerBand = BookshelfCarousel3DMath.sampleOrbitRing3D(
                            radiusPx = orbitRadiusPx * BookshelfCarousel3DMath.ORBIT_HALO_INNER_RATIO,
                            focalLengthPx = focalLengthPx,
                            segments = 96,
                        ),
                        cassiniInner = BookshelfCarousel3DMath.sampleOrbitRing3D(
                            radiusPx = orbitRadiusPx * 0.87f,
                            focalLengthPx = focalLengthPx,
                            segments = 96,
                        ),
                        coreTrack = BookshelfCarousel3DMath.sampleOrbitRing3D(
                            radiusPx = orbitRadiusPx,
                            focalLengthPx = focalLengthPx,
                            segments = 96,
                        ),
                        cassiniOuter = BookshelfCarousel3DMath.sampleOrbitRing3D(
                            radiusPx = orbitRadiusPx * 1.10f,
                            focalLengthPx = focalLengthPx,
                            segments = 96,
                        ),
                        outerBand = BookshelfCarousel3DMath.sampleOrbitRing3D(
                            radiusPx = orbitRadiusPx * BookshelfCarousel3DMath.ORBIT_HALO_OUTER_RATIO,
                            focalLengthPx = focalLengthPx,
                            segments = 96,
                        ),
                        angelHaloA = BookshelfCarousel3DMath.sampleOrbitRing3D(
                            radiusPx = orbitRadiusPx * 1.04f,
                            focalLengthPx = focalLengthPx,
                            segments = 96,
                            tiltXDeg = BookshelfCarousel3DMath.ORBIT_TILT_X_DEG + 6.5f,
                            tiltZDeg = BookshelfCarousel3DMath.ORBIT_TILT_Z_DEG + 4.0f,
                        ),
                        angelHaloB = BookshelfCarousel3DMath.sampleOrbitRing3D(
                            radiusPx = orbitRadiusPx * 1.02f,
                            focalLengthPx = focalLengthPx,
                            segments = 96,
                            tiltXDeg = BookshelfCarousel3DMath.ORBIT_TILT_X_DEG - 5.5f,
                            tiltZDeg = BookshelfCarousel3DMath.ORBIT_TILT_Z_DEG - 4.5f,
                        ),
                        spellGuideInner = BookshelfCarousel3DMath.sampleOrbitRing3D(
                            radiusPx = orbitRadiusPx * (BookshelfCarousel3DMath.ORBIT_SPELL_RADIUS_RATIO - 0.055f),
                            focalLengthPx = focalLengthPx,
                            segments = 84,
                        ),
                        spellGuideOuter = BookshelfCarousel3DMath.sampleOrbitRing3D(
                            radiusPx = orbitRadiusPx * (BookshelfCarousel3DMath.ORBIT_SPELL_RADIUS_RATIO + 0.055f),
                            focalLengthPx = focalLengthPx,
                            segments = 84,
                        ),
                    )
                } else {
                    null
                }
            }
            val spellGlyphs = remember(mode, activeBook.title) {
                if (mode == CarouselMode.ORBIT_RING) {
                    BookshelfCarousel3DMath.buildOrbitSpellRingGlyphs(activeBook.title)
                } else {
                    emptyList()
                }
            }

            // 每帧按实时 zPx 升序计算动态 Painter's Algorithm 绘制列表
            val sortedCards = BookshelfCarousel3DMath.computeSortedFrame(
                mode = mode,
                bookCount = count,
                scrollProgress = scrollProgress,
                infiniteLoop = infiniteLoop,
                viewportWidthPx = viewportWidthPx,
                cardWidthPx = cardWidthPx,
                cardSpacingPx = cardSpacingPx,
                focalLengthPx = focalLengthPx,
                velocityLeanDeg = velocityLeanDeg,
            )

            // 模式 A：六层真实 3D Z 轴穿插
            // 后景卡 [0..40] → 后半复合宽环 [45] → 后半旋转咒语阵 [47] → 前半旋转咒语阵 [53] → 前半复合宽环 [55] → 前景卡 [60..100]
            if (mode == CarouselMode.ORBIT_RING && haloGeometry != null) {
                OrbitCompositeHalo3DCanvas(
                    geometry = haloGeometry,
                    scrollProgress = scrollProgress,
                    flowPhaseProvider = { flowPhaseState.floatValue },
                    darkTheme = darkTheme,
                    drawFrontHalf = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(45f),
                )
                OrbitSpellCircle3DCanvas(
                    geometry = haloGeometry,
                    glyphs = spellGlyphs,
                    scrollProgress = scrollProgress,
                    darkTheme = darkTheme,
                    drawFrontHalf = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(47f),
                )
                OrbitSpellCircle3DCanvas(
                    geometry = haloGeometry,
                    glyphs = spellGlyphs,
                    scrollProgress = scrollProgress,
                    darkTheme = darkTheme,
                    drawFrontHalf = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(53f),
                )
                OrbitCompositeHalo3DCanvas(
                    geometry = haloGeometry,
                    scrollProgress = scrollProgress,
                    flowPhaseProvider = { flowPhaseState.floatValue },
                    darkTheme = darkTheme,
                    drawFrontHalf = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(55f),
                )
            }

            // 模式 B：后方巨幅同心弧形唱片环带（环面全幅当前书高清模糊封面 + 精致同心沟槽）+ 主角书正下方柔和落地投影
            if (mode == CarouselMode.COVER_FLOW_FLIP) {
                CoverFlowVinylDiscBackdrop(
                    activeBook = activeBook,
                    rotationDegProvider = { (vinylSpinDegState.floatValue + scrollProgress * 36f) % 360f },
                    darkTheme = darkTheme,
                    cover = cover,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(4f),
                )
                val heroGroundShadow = if (darkTheme) Color.Black.copy(alpha = 0.36f) else Color.Black.copy(alpha = 0.14f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .zIndex(6f),
                ) {
                    val ovalW = (cardWidthPx * 1.18f).coerceAtMost(size.width * 0.46f)
                    val ovalH = 16.dp.toPx()
                    val left = (size.width - ovalW) * 0.5f
                    val top = (size.height - ovalH) * 0.5f
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(heroGroundShadow, Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = ovalW * 0.52f,
                        ),
                        topLeft = Offset(left, top),
                        size = Size(ovalW, ovalH),
                    )
                }
            }

            // 模式 C：轮盘底部柔和环境落地椭圆投影
            if (mode == CarouselMode.CYLINDER_GALLERY) {
                val shadowColor = if (darkTheme) Color.Black.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.08f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .zIndex(0f),
                ) {
                    val ovalW = (size.width * 0.88f).coerceAtMost(size.width)
                    val ovalH = 20.dp.toPx()
                    val left = (size.width - ovalW) * 0.5f
                    val top = (size.height - ovalH) * 0.5f
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(shadowColor, Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = ovalW * 0.52f,
                        ),
                        topLeft = Offset(left, top),
                        size = Size(ovalW, ovalH),
                    )
                }
            }

            // 按 Painter's Algorithm 排序（由远及近）渲染全部 3D 书卡（跳过完全淡出的后正中留白槽位）
            sortedCards.forEach { card ->
                if (card.alpha <= 0.01f) return@forEach
                val book = books[card.bookIndex]
                key(mode, card.slot) {
                    val isFlippingThisCard = mode == CarouselMode.COVER_FLOW_FLIP &&
                        (flippedSlot == card.slot || (flipAngleAnim.value > 0.5f && card.isCenterFocus))
                    val flipDeg = if (isFlippingThisCard) flipAngleAnim.value else 0f
                    val showingBackFace = flipDeg > 90f

                    Carousel3DCardContainer(
                        mode = mode,
                        card = card,
                        book = book,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        extraTranslationYPx = coverFlowDownShiftPx,
                        flipDeg = flipDeg,
                        showingBackFace = showingBackFace,
                        flatUi = flatUi,
                        darkTheme = darkTheme,
                        cover = cover,
                        onCardClick = {
                            if (!card.isCenterFocus) {
                                if (mode == CarouselMode.COVER_FLOW_FLIP) resetFlipAnimated()
                                controller.snapToSlot(card.slot)
                            } else if (mode == CarouselMode.COVER_FLOW_FLIP) {
                                toggleCenterFlip(card.slot)
                            } else {
                                onOpenBook(book)
                            }
                        },
                        onCardLongClick = onLongClickBook?.let { longCb ->
                            {
                                if (card.isCenterFocus) {
                                    longCb(book)
                                } else {
                                    controller.snapToSlot(card.slot)
                                }
                            }
                        },
                        onOpenFromBackFace = { onOpenBook(book) },
                    )
                }
            }
        }

        if (mode == CarouselMode.CYLINDER_GALLERY) {
            // 模式 C：宽敞留白排版（图 4 指针环位置恒定不跳动）
            // 顶部《书名》进度条 → 与 3D 书架等宽的呼吸留白 → 3D 精装书轮 → < 01 / 07 > → 默认 3 行简介（超 3 行末尾下箭头可展开，不足 3 行留白占位）→ 空气感大弧指针环
            Spacer(modifier = Modifier.height(10.dp))
            BookWheelPagerRow(
                activeIndex = activeIndex,
                totalCount = count,
                canPrevious = controller.canStepPrevious(),
                canNext = controller.canStepNext(),
                onPrevious = { controller.stepBy(-1) },
                onNext = { controller.stepBy(1) },
            )
            Spacer(modifier = Modifier.height(14.dp))
            BookWheelExcerptLines(
                intro = if (activeBook.isLocked) "" else activeBook.intro,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
            )
            Spacer(modifier = Modifier.height(22.dp))
            val effectiveRingSlots = if (infiniteLoop && count > 1) {
                BookshelfCarousel3DMath.WHEEL_VISIBLE_SLOTS
            } else {
                count.coerceAtLeast(16)
            }
            val rawAngleDeg = controller.scrollProgress * (360f / effectiveRingSlots.toFloat())
            BookWheelAngleDial(
                rawAngleDeg = rawAngleDeg,
                modifier = Modifier
                    .fillMaxWidth()
                    .carousel3DHorizontalGesture(
                        controller = controller,
                        dragStepPx = dragStepPx,
                    ),
            )
            Spacer(modifier = Modifier.height(10.dp))
        } else {
            // 模式 A / B 底部统一衔接标准中间书籍信息条
            BookshelfShowcaseInfoBar(
                title = activeBook.title,
                subtitle = activeBook.subtitle,
                activeIndex = activeIndex,
                totalCount = count,
                canPrevious = controller.canStepPrevious(),
                canNext = controller.canStepNext(),
                onPrevious = {
                    if (mode == CarouselMode.COVER_FLOW_FLIP) resetFlipAnimated()
                    controller.stepBy(-1)
                },
                onNext = {
                    if (mode == CarouselMode.COVER_FLOW_FLIP) resetFlipAnimated()
                    controller.stepBy(1)
                },
                onClick = { onOpenBook(activeBook) },
                topPadding = if (mode == CarouselMode.COVER_FLOW_FLIP) 10.dp else 24.dp,
                bottomPadding = 2.dp,
            )
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 模式 C（对齐图 7 顶部排版）：居中《书名》+ 当前章节与已读百分比 + 纤细进度条  */
/* -------------------------------------------------------------------------- */

@Composable
private fun BookWheelFigure3Header(
    book: CarouselBookItem,
    onContinueRead: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val pct = (book.progress.coerceIn(0f, 1f) * 100f).roundToInt()
    val metaLine = remember(book.currentChapter, book.author, pct, book.isLocked) {
        if (book.isLocked) {
            ""
        } else {
            val chapter = book.currentChapter.trim()
            val author = book.author.trim()
            when {
                chapter.isNotEmpty() -> "$chapter · 已读 $pct%"
                author.isNotEmpty() -> "$author · 已读 $pct%"
                else -> "已读 $pct%"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onContinueRead)
            .padding(horizontal = 24.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "《${book.title}》",
            color = colors.onSurface,
            fontSize = 20.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (metaLine.isNotEmpty()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = metaLine,
                color = colors.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .width(188.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.outlineVariant.copy(alpha = 0.35f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(book.progress.coerceIn(0.03f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(colors.primary),
            )
        }
    }
}

@Composable
private fun BookWheelPagerRow(
    activeIndex: Int,
    totalCount: Int,
    canPrevious: Boolean,
    canNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (totalCount > 1) {
            Icon(
                imageVector = Icons.AutoMirrored.Default.KeyboardArrowLeft,
                contentDescription = null,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(enabled = canPrevious, onClick = onPrevious),
                tint = colors.onSurfaceVariant.copy(alpha = if (canPrevious) 0.72f else 0.24f),
            )
        }
        Text(
            text = "%02d / %02d".format(activeIndex + 1, totalCount.coerceAtLeast(1)),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = colors.onSurfaceVariant.copy(alpha = 0.85f),
        )
        if (totalCount > 1) {
            Icon(
                imageVector = Icons.AutoMirrored.Default.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(enabled = canNext, onClick = onNext),
                tint = colors.onSurfaceVariant.copy(alpha = if (canNext) 0.72f else 0.24f),
            )
        }
    }
}

@Composable
private fun BookWheelExcerptLines(
    intro: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val flatUi = LocalFlatUiEnabled.current
    val pageFadeColor = if (flatUi) resolveFlatBarSurfaceColor() else resolvePageSurfaceBackgroundColor()
    val cleanedIntro = remember(intro) {
        intro
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</?p[^>]*>"), "\n")
            .replace("&nbsp;", " ")
            .replace("\r", "\n")
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }
    var expanded by remember(cleanedIntro) { mutableStateOf(false) }
    var hasOverflow by remember(cleanedIntro) { mutableStateOf(false) }

    // 无论简介是否不足 3 行或为空，都保留严格 3 行高度（63dp）的留白，确保下方指针环稳稳留在图 4 位置绝不跳动
    if (cleanedIntro.isEmpty()) {
        Spacer(modifier = modifier.height(63.dp))
        return
    }

    Crossfade(
        targetState = cleanedIntro,
        animationSpec = tween(durationMillis = 240),
        label = "bookWheelCollapsibleIntro",
        modifier = modifier.animateContentSize(animationSpec = tween(durationMillis = 220)),
    ) { fullText ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (hasOverflow || expanded) {
                        Modifier.clickable { expanded = !expanded }
                    } else Modifier
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = fullText,
                    color = colors.onSurfaceVariant.copy(alpha = 0.80f),
                    fontSize = 12.5.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center,
                    minLines = 3,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { layoutResult ->
                        if (!expanded) {
                            hasOverflow = layoutResult.hasVisualOverflow
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                // 超出 3 行时在第 3 行末尾柔和叠加小下箭头，点击平滑展开全文
                if (!expanded && hasOverflow) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color.Transparent,
                                    0.35f to pageFadeColor.copy(alpha = 0.92f),
                                    1.0f to pageFadeColor,
                                )
                            )
                            .padding(start = 18.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "展开简介",
                            tint = colors.primary.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            if (expanded) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "收起简介",
                    tint = colors.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(18.dp),
                )
            }
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 模式 C：空气感局部大弧指针环（呼应唱片局部弧带观感，宽阔留白与柔和渐隐刻度）   */
/* -------------------------------------------------------------------------- */

@Composable
private fun BookWheelAngleDial(
    rawAngleDeg: Float,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val pointerColor = colors.primary
    val surfaceArcTint = colors.onSurface.copy(alpha = 0.032f)
    val arcBorderColor = colors.outlineVariant.copy(alpha = 0.28f)
    val majorTickColor = colors.onSurface.copy(alpha = 0.44f)
    val minorTickColor = colors.onSurfaceVariant.copy(alpha = 0.22f)
    val labelMutedColor = colors.onSurfaceVariant.copy(alpha = 0.54f)
    val labelActiveColor = colors.onSurface

    val labelSizePx = with(density) { 10.sp.toPx() }
    val activeLabelSizePx = with(density) { 11.5.sp.toPx() }
    val numberPaint = remember {
        NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
            textAlign = NativePaint.Align.CENTER
            typeface = Typeface.MONOSPACE
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(82.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            // 巨幅同心局部弧半径（与唱片书墙一致只露出优雅的一段圆弧，营造通透、大气、有空气感的仪表盘留白）
            val arcRadius = size.width * 1.08f
            val bandHalfThickness = 15.dp.toPx()
            val arcBottomY = size.height - 26.dp.toPx()
            val cy = arcBottomY - arcRadius
            val arcCenter = Offset(cx, cy)

            // 极轻透局部环带底韵（左右自然渐隐消散，像半露的一截水晶精密刻度环）
            val horizontalFadeBandBrush = Brush.horizontalGradient(
                0.00f to Color.Transparent,
                0.18f to surfaceArcTint,
                0.50f to surfaceArcTint.copy(alpha = surfaceArcTint.alpha * 1.35f),
                0.82f to surfaceArcTint,
                1.00f to Color.Transparent,
            )
            val horizontalFadeRimBrush = Brush.horizontalGradient(
                0.00f to Color.Transparent,
                0.20f to arcBorderColor,
                0.50f to arcBorderColor.copy(alpha = (arcBorderColor.alpha * 1.45f).coerceAtMost(0.55f)),
                0.80f to arcBorderColor,
                1.00f to Color.Transparent,
            )
            drawCircle(
                brush = horizontalFadeBandBrush,
                radius = arcRadius - bandHalfThickness * 0.35f,
                center = arcCenter,
                style = Stroke(width = bandHalfThickness * 1.85f),
            )
            drawCircle(
                brush = horizontalFadeRimBrush,
                radius = arcRadius + bandHalfThickness * 0.58f,
                center = arcCenter,
                style = Stroke(width = 0.8.dp.toPx()),
            )
            drawCircle(
                brush = horizontalFadeRimBrush,
                radius = arcRadius - bandHalfThickness * 1.25f,
                center = arcCenter,
                style = Stroke(width = 0.7.dp.toPx()),
            )

            val spanDeg = 42f
            val stepHalf = 2.5f
            val startSteps = ((rawAngleDeg - spanDeg) / stepHalf).toInt()
            val endSteps = ((rawAngleDeg + spanDeg) / stepHalf).toInt()
            val majorLen = 11.dp.toPx()
            val midLen = 6.5.dp.toPx()
            val minorLen = 4.dp.toPx()
            val labelOffsetPx = 15.dp.toPx()
            val nativeCanvas = drawContext.canvas.nativeCanvas

            for (s in startSteps..endSteps) {
                val degF = s * stepHalf
                val rel = degF - rawAngleDeg
                val normRel = (abs(rel) / spanDeg).coerceIn(0f, 1f)
                // 更柔顺的边缘空气感渐隐
                val edgeFade = ((1f - normRel * normRel) * (1f - normRel * 0.35f)).coerceIn(0f, 1f)
                if (edgeFade <= 0.03f) continue

                val rad = Math.toRadians(rel.toDouble())
                val sinR = sin(rad).toFloat()
                val cosR = cos(rad).toFloat()

                val isMajor15 = s % 6 == 0
                val isMid5 = s % 2 == 0
                val tickLen = when {
                    isMajor15 -> majorLen
                    isMid5 -> midLen
                    else -> minorLen
                }
                val ox = cx + arcRadius * sinR
                val oy = cy + arcRadius * cosR
                val ix = cx + (arcRadius - tickLen) * sinR
                val iy = cy + (arcRadius - tickLen) * cosR

                val isCenterAligned = abs(rel) < 1.35f
                val tickColor = when {
                    isCenterAligned -> pointerColor
                    isMajor15 -> majorTickColor.copy(alpha = majorTickColor.alpha * edgeFade)
                    else -> minorTickColor.copy(alpha = minorTickColor.alpha * edgeFade)
                }
                drawLine(
                    color = tickColor,
                    start = Offset(ox, oy),
                    end = Offset(ix, iy),
                    strokeWidth = (if (isCenterAligned) 1.9f else if (isMajor15) 1.2f else 0.8f).dp.toPx(),
                    cap = StrokeCap.Round,
                )

                if (isMajor15) {
                    val normDeg = (((degF.roundToInt() % 360) + 360) % 360)
                    val isNearCenter = abs(rel) < 7.5f
                    val lx = cx + (arcRadius + labelOffsetPx) * sinR
                    val ly = cy + (arcRadius + labelOffsetPx) * cosR
                    numberPaint.textSize = if (isNearCenter) activeLabelSizePx else labelSizePx
                    numberPaint.typeface = if (isNearCenter) {
                        Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    } else {
                        Typeface.MONOSPACE
                    }
                    val textColor = if (isNearCenter) {
                        labelActiveColor.copy(alpha = (0.90f * edgeFade).coerceIn(0f, 1f))
                    } else {
                        labelMutedColor.copy(alpha = (labelMutedColor.alpha * edgeFade).coerceIn(0f, 1f))
                    }
                    numberPaint.color = textColor.toArgb()
                    val fm = numberPaint.fontMetrics
                    val baseY = -(fm.ascent + fm.descent) * 0.5f

                    nativeCanvas.save()
                    nativeCanvas.translate(lx, ly)
                    nativeCanvas.rotate(-rel * 0.78f)
                    nativeCanvas.drawText(normDeg.toString(), 0f, baseY, numberPaint)
                    nativeCanvas.restore()
                }
            }

            // 正中克制精致的竖向主指针 + 极小高光圆点
            drawLine(
                color = pointerColor,
                start = Offset(cx, arcBottomY - 13.5.dp.toPx()),
                end = Offset(cx, arcBottomY + 2.dp.toPx()),
                strokeWidth = 2.0.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = pointerColor.copy(alpha = 0.88f),
                radius = 2.2.dp.toPx(),
                center = Offset(cx, arcBottomY - 16.5.dp.toPx()),
            )
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 模式 B（唱片书墙）：巨幅放大弧形唱片环带（仅截取 5 本书后方的圆环区 + 书面模糊）*/
/* -------------------------------------------------------------------------- */

@Composable
private fun CoverFlowVinylDiscBackdrop(
    activeBook: CarouselBookItem,
    rotationDegProvider: () -> Float,
    darkTheme: Boolean,
    cover: @Composable (CarouselBookItem, Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val coverBlurPx = with(density) { 22.dp.toPx() }
    val bandThicknessPx = with(density) { 148.dp.toPx() }
    val bottomInsetPx = with(density) { 22.dp.toPx() }
    // 预缓存模糊 RenderEffect（杜绝每帧在 graphicsLayer 内反复创建 JNI RenderEffect 导致的卡顿）
    val cachedBlurEffect = remember(coverBlurPx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && coverBlurPx > 0.5f) {
            RenderEffect.createBlurEffect(
                coverBlurPx,
                coverBlurPx,
                Shader.TileMode.CLAMP,
            ).asComposeRenderEffect()
        } else null
    }

    // 用 EvenOdd 双同心巨圆精准裁出与 5 本书同心弯曲的巨幅唱片环带（outerR = 1.28W 与书弧同率，C 位主角书轻微越出环带形成浮雕立体层次）
    val ringArcShape = remember(bandThicknessPx, bottomInsetPx) {
        GenericShape { size, _ ->
            fillType = PathFillType.EvenOdd
            val cx = size.width * 0.5f
            val outerR = size.width * 1.28f
            val innerR = (outerR - bandThicknessPx).coerceAtLeast(outerR * 0.56f)
            val cy = (size.height - bottomInsetPx) - outerR
            addOval(Rect(cx - outerR, cy - outerR, cx + outerR, cy + outerR))
            addOval(Rect(cx - innerR, cy - innerR, cx + innerR, cy + innerR))
        }
    }

    Box(
        modifier = modifier
            .clip(ringArcShape),
        contentAlignment = Alignment.Center,
    ) {
        // 环面全幅以当前书封面高清模糊图填充，并绕唱片中心持续 360° 顺滑转动
        Crossfade(
            targetState = activeBook,
            animationSpec = tween(durationMillis = 360),
            label = "vinylArcBlurredCover",
            modifier = Modifier.fillMaxSize(),
        ) { targetBook ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val spin = rotationDegProvider()
                        scaleX = 1.88f
                        scaleY = 1.88f
                        rotationZ = spin
                        alpha = if (cachedBlurEffect != null) 0.94f else 0.72f
                        if (cachedBlurEffect != null) {
                            renderEffect = cachedBlurEffect
                        }
                    },
            ) {
                cover(targetBook, Modifier.fillMaxSize())
            }
        }

        // 轻透黑胶微细同心唱片沟槽 + 随唱片同步 360° 旋转的各向异性黑胶反光纹路（肉眼清晰可见流畅转动）
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val outerR = size.width * 1.28f
            val innerR = (outerR - bandThicknessPx).coerceAtLeast(outerR * 0.56f)
            val cy = (size.height - bottomInsetPx) - outerR
            val center = Offset(cx, cy)
            val spinDeg = rotationDegProvider()

            // 极轻透立体景深薄雾（仅轻勾勒唱片立体弧度，绝不遮盖书封模糊色彩）
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (darkTheme) {
                        listOf(
                            Color.Black.copy(alpha = 0.22f),
                            Color.Black.copy(alpha = 0.08f),
                            Color.Black.copy(alpha = 0.24f),
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.14f),
                        )
                    }
                )
            )

            // 26 道顺着巨幅唱片圆弧弯曲的精密同心沟槽线
            val grooveCount = 26
            val grooveStep = (outerR - innerR) / grooveCount
            val strokePx = 0.75.dp.toPx()
            for (g in 1 until grooveCount) {
                val r = innerR + g * grooveStep
                val isHighlight = g % 3 == 0
                drawCircle(
                    color = if (isHighlight) {
                        Color.White.copy(alpha = if (darkTheme) 0.14f else 0.24f)
                    } else {
                        Color.Black.copy(alpha = if (darkTheme) 0.18f else 0.10f)
                    },
                    radius = r,
                    center = center,
                    style = Stroke(width = strokePx),
                )
            }

            // 绕真实唱片圆心旋转的精致辐射微光刻痕与光泽扇面，让唱片旋转观感真实灵动
            withTransform({
                rotate(degrees = spinDeg, pivot = center)
            }) {
                val spokeCount = 36
                val twoPi = 2f * PI.toFloat()
                val rayStrokePx = 1.1.dp.toPx()
                for (k in 0 until spokeCount) {
                    val angle = (k.toFloat() / spokeCount) * twoPi
                    val cosA = cos(angle)
                    val sinA = sin(angle)
                    val isAccentRay = k % 3 == 0
                    val rStart = innerR + (if (isAccentRay) 3.dp.toPx() else 14.dp.toPx())
                    val rEnd = outerR - (if (isAccentRay) 3.dp.toPx() else 18.dp.toPx())
                    drawLine(
                        color = if (isAccentRay) {
                            Color.White.copy(alpha = if (darkTheme) 0.15f else 0.28f)
                        } else {
                            Color.Black.copy(alpha = if (darkTheme) 0.10f else 0.06f)
                        },
                        start = Offset(cx + rStart * sinA, cy + rStart * cosA),
                        end = Offset(cx + rEnd * sinA, cy + rEnd * cosA),
                        strokeWidth = if (isAccentRay) rayStrokePx else rayStrokePx * 0.65f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // 上下两道柔和弧形高光边缘线，明确勾勒唱片环带边界
            drawCircle(
                color = Color.White.copy(alpha = if (darkTheme) 0.26f else 0.55f),
                radius = innerR + 0.8.dp.toPx(),
                center = center,
                style = Stroke(width = 1.3.dp.toPx()),
            )
            drawCircle(
                color = Color.Black.copy(alpha = if (darkTheme) 0.30f else 0.16f),
                radius = outerR - 0.8.dp.toPx(),
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )

            // 随转盘旋转呼吸的宽幅斜向缎面反光
            val sheenShift = sin(Math.toRadians(spinDeg.toDouble())).toFloat() * size.width * 0.22f
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (darkTheme) 0.14f else 0.26f),
                        Color.Transparent,
                    ),
                    startX = cx - size.width * 0.36f + sheenShift,
                    endX = cx + size.width * 0.36f + sheenShift,
                )
            )
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 模式 A：宽幅 3D 复合环（天使交织光环 + 行星宽光带 + 流动水流丝带 + 四芒星钻）  */
/* -------------------------------------------------------------------------- */

private data class OrbitHaloGeometry(
    val radiusPx: Float,
    val focalLengthPx: Float,
    val innerBand: List<OrbitSamplePoint>,
    val cassiniInner: List<OrbitSamplePoint>,
    val coreTrack: List<OrbitSamplePoint>,
    val cassiniOuter: List<OrbitSamplePoint>,
    val outerBand: List<OrbitSamplePoint>,
    val angelHaloA: List<OrbitSamplePoint>,
    val angelHaloB: List<OrbitSamplePoint>,
    val spellGuideInner: List<OrbitSamplePoint>,
    val spellGuideOuter: List<OrbitSamplePoint>,
)

@Composable
private fun OrbitCompositeHalo3DCanvas(
    geometry: OrbitHaloGeometry,
    scrollProgress: Float,
    flowPhaseProvider: () -> Float,
    darkTheme: Boolean,
    drawFrontHalf: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val primary = colors.primary
    val tertiary = colors.tertiary
    val waterAqua = remember(primary, darkTheme) {
        lerp(primary, if (darkTheme) Color(0xFF7DD3FC) else Color(0xFF22B8CF), 0.50f)
    }
    val planetTint = remember(primary, tertiary) {
        lerp(primary, tertiary, 0.30f)
    }
    val angelPearl = if (darkTheme) Color(0xFFF0F9FF) else Color(0xFFFFFFFF)

    val quadPath = remember { Path() }
    val starPath = remember { Path() }

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val flowPhase = flowPhaseProvider()
        val scrollRad = scrollProgress * (2f * PI.toFloat() / BookshelfCarousel3DMath.ORBIT_VISIBLE_SLOTS)

        // 1. 行星宽幅半透明星尘光带（0.78R ~ 1.19R 外带 + 0.87R ~ 1.10R 核心稠密水光带）
        val inner = geometry.innerBand
        val outer = geometry.outerBand
        val cIn = geometry.cassiniInner
        val cOut = geometry.cassiniOuter
        val segCount = (inner.size - 1).coerceAtLeast(0)
        for (i in 0 until segCount) {
            val midZ = (inner[i].zPx + outer[i].zPx + inner[i + 1].zPx + outer[i + 1].zPx) * 0.25f
            if ((midZ >= 0f) != drawFrontHalf) continue
            val depth = ((inner[i].depth01 + outer[i + 1].depth01) * 0.5f).coerceIn(0f, 1f)

            // 宽幅外行星环带
            quadPath.reset()
            quadPath.moveTo(cx + inner[i].screenX, cy + inner[i].screenY)
            quadPath.lineTo(cx + outer[i].screenX, cy + outer[i].screenY)
            quadPath.lineTo(cx + outer[i + 1].screenX, cy + outer[i + 1].screenY)
            quadPath.lineTo(cx + inner[i + 1].screenX, cy + inner[i + 1].screenY)
            quadPath.close()
            val outerBandAlpha = if (drawFrontHalf) {
                (0.11f + 0.13f * depth) * (if (darkTheme) 1.15f else 1.0f)
            } else {
                0.045f + 0.06f * depth
            }
            drawPath(
                path = quadPath,
                color = planetTint.copy(alpha = outerBandAlpha.coerceIn(0f, 0.34f)),
            )

            // 中层高亮水流-行星核心带（营造卡西尼环缝层次感）
            quadPath.reset()
            quadPath.moveTo(cx + cIn[i].screenX, cy + cIn[i].screenY)
            quadPath.lineTo(cx + cOut[i].screenX, cy + cOut[i].screenY)
            quadPath.lineTo(cx + cOut[i + 1].screenX, cy + cOut[i + 1].screenY)
            quadPath.lineTo(cx + cIn[i + 1].screenX, cy + cIn[i + 1].screenY)
            quadPath.close()
            val coreBandAlpha = if (drawFrontHalf) {
                0.13f + 0.15f * depth
            } else {
                0.04f + 0.055f * depth
            }
            drawPath(
                path = quadPath,
                color = waterAqua.copy(alpha = coreBandAlpha.coerceIn(0f, 0.34f)),
            )
        }

        // 2. 行星精细卡西尼细轨线（内缘、中轨、外缘）
        fun drawTrackLine(
            pts: List<OrbitSamplePoint>,
            color: Color,
            frontAlphaBase: Float,
            frontAlphaGain: Float,
            backAlphaBase: Float,
            strokeFrontDp: Float,
            strokeBackDp: Float,
        ) {
            val fStroke = strokeFrontDp.dp.toPx()
            val bStroke = strokeBackDp.dp.toPx()
            for (i in 0 until pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midZ = (p0.zPx + p1.zPx) * 0.5f
                if ((midZ >= 0f) != drawFrontHalf) continue
                val depth = ((p0.depth01 + p1.depth01) * 0.5f).coerceIn(0f, 1f)
                val alpha = if (drawFrontHalf) {
                    (frontAlphaBase + frontAlphaGain * depth).coerceIn(0f, 1f)
                } else {
                    (backAlphaBase + backAlphaBase * 0.7f * depth).coerceIn(0f, 1f)
                }
                drawLine(
                    color = color.copy(alpha = alpha),
                    start = Offset(cx + p0.screenX, cy + p0.screenY),
                    end = Offset(cx + p1.screenX, cy + p1.screenY),
                    strokeWidth = (if (drawFrontHalf) fStroke else bStroke) * (0.78f + 0.30f * depth),
                    cap = StrokeCap.Round,
                )
            }
        }

        drawTrackLine(geometry.innerBand, primary, 0.24f, 0.26f, 0.09f, 1.0f, 0.7f)
        drawTrackLine(geometry.cassiniInner, angelPearl, 0.34f, 0.32f, 0.12f, 0.9f, 0.6f)
        drawTrackLine(geometry.cassiniOuter, waterAqua, 0.30f, 0.30f, 0.10f, 1.1f, 0.7f)
        drawTrackLine(geometry.outerBand, primary, 0.28f, 0.30f, 0.10f, 1.15f, 0.75f)

        // 3. 天使交织双光环（柔和光晕外发光 + 纯净高光细芯，双倾角交叉缠绕）
        fun drawAngelHalo(pts: List<OrbitSamplePoint>, tint: Color) {
            drawTrackLine(pts, tint, 0.14f, 0.16f, 0.06f, 7.0f, 3.2f)
            drawTrackLine(pts, angelPearl, 0.46f, 0.44f, 0.16f, 1.6f, 0.9f)
        }
        drawAngelHalo(geometry.angelHaloA, waterAqua)
        drawAngelHalo(geometry.angelHaloB, planetTint)

        // 4. 流动 3D 水流丝带双股波纹（实时随 flowPhase 沿 3D 斜环荡漾流淌 + 水光高光脊线）
        val rBase = geometry.radiusPx
        val focal = geometry.focalLengthPx
        val waterSteps = 72
        val twoPi = 2f * PI.toFloat()

        fun drawWaterStream(
            harmonic: Float,
            phaseSign: Float,
            phaseSpeed: Float,
            phaseOffset: Float,
            radialBase: Float,
            radialAmp: Float,
            verticalAmp: Float,
            bodyColor: Color,
            bodyWidthFrontDp: Float,
        ) {
            val bodyStrokeF = bodyWidthFrontDp.dp.toPx()
            val bodyStrokeB = (bodyWidthFrontDp * 0.52f).dp.toPx()
            val crestStrokeF = 1.5.dp.toPx()
            var prevSx = 0f
            var prevSy = 0f
            var prevZ = 0f
            var prevDepth = 0f

            for (i in 0..waterSteps) {
                val theta = (i.toFloat() / waterSteps) * twoPi
                val waveArg = harmonic * theta + phaseSign * flowPhase * phaseSpeed + phaseOffset - scrollRad * 0.65f
                val rNow = rBase * (radialBase + radialAmp * sin(waveArg))
                val yWave = rBase * verticalAmp * cos(waveArg * 0.85f + 0.6f)
                val raw = Vec3(x = rNow * sin(theta), y = yWave, z = rNow * cos(theta))
                val rot = BookshelfCarousel3DMath.rotateOrbitPoint3D(raw)
                val persp = BookshelfCarousel3DMath.perspectiveFactor(rot.z, focal)
                val sx = cx + rot.x * persp
                val sy = cy + rot.y * persp
                val depth = ((rot.z / rBase.coerceAtLeast(1f)) + 1f).coerceIn(0f, 2f) * 0.5f

                if (i > 0) {
                    val midZ = (prevZ + rot.z) * 0.5f
                    if ((midZ >= 0f) == drawFrontHalf) {
                        val d = ((prevDepth + depth) * 0.5f).coerceIn(0f, 1f)
                        val shimmer = (0.55f + 0.45f * sin(waveArg + 0.8f)).coerceIn(0f, 1f)
                        val start = Offset(prevSx, prevSy)
                        val end = Offset(sx, sy)
                        if (drawFrontHalf) {
                            drawLine(
                                color = bodyColor.copy(alpha = (0.18f + 0.24f * d) * (0.72f + 0.28f * shimmer)),
                                start = start,
                                end = end,
                                strokeWidth = bodyStrokeF * (0.68f + 0.48f * shimmer),
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = angelPearl.copy(alpha = (0.36f + 0.44f * d) * shimmer),
                                start = start,
                                end = end,
                                strokeWidth = crestStrokeF * (0.65f + 0.45f * d),
                                cap = StrokeCap.Round,
                            )
                        } else {
                            drawLine(
                                color = bodyColor.copy(alpha = 0.08f + 0.11f * d),
                                start = start,
                                end = end,
                                strokeWidth = bodyStrokeB,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                prevSx = sx
                prevSy = sy
                prevZ = rot.z
                prevDepth = depth
            }
        }

        drawWaterStream(
            harmonic = 3f,
            phaseSign = -1f,
            phaseSpeed = 1.0f,
            phaseOffset = 0f,
            radialBase = 0.99f,
            radialAmp = 0.13f,
            verticalAmp = 0.055f,
            bodyColor = waterAqua,
            bodyWidthFrontDp = 6.2f,
        )
        drawWaterStream(
            harmonic = 2f,
            phaseSign = 1f,
            phaseSpeed = 0.82f,
            phaseOffset = 1.6f,
            radialBase = 0.96f,
            radialAmp = 0.105f,
            verticalAmp = 0.045f,
            bodyColor = primary,
            bodyWidthFrontDp = 4.6f,
        )

        // 5. 随水流漂浮的微光水珠粒 + 8 颗天使四芒菱钻星芒（✦）
        val dropletCount = 14
        for (k in 0 until dropletCount) {
            val theta = (k.toFloat() / dropletCount) * twoPi - flowPhase * 0.38f - scrollRad * 0.5f
            val rDrop = rBase * (0.88f + 0.22f * ((k % 3) * 0.5f) + 0.05f * sin(theta * 3f - flowPhase))
            val yDrop = rBase * 0.06f * sin(theta * 2f + flowPhase + k)
            val rot = BookshelfCarousel3DMath.rotateOrbitPoint3D(
                Vec3(rDrop * sin(theta), yDrop, rDrop * cos(theta))
            )
            if ((rot.z >= 0f) != drawFrontHalf) continue
            val persp = BookshelfCarousel3DMath.perspectiveFactor(rot.z, focal)
            val dx = cx + rot.x * persp
            val dy = cy + rot.y * persp
            val depth = ((rot.z / rBase.coerceAtLeast(1f)) + 1f).coerceIn(0f, 2f) * 0.5f
            val beadR = (if (drawFrontHalf) 2.2f else 1.2f).dp.toPx() * (0.65f + 0.55f * depth)
            drawCircle(
                color = waterAqua.copy(alpha = if (drawFrontHalf) 0.26f + 0.24f * depth else 0.12f),
                radius = beadR * 2.1f,
                center = Offset(dx, dy),
            )
            drawCircle(
                color = angelPearl.copy(alpha = if (drawFrontHalf) 0.65f + 0.30f * depth else 0.24f),
                radius = beadR * 0.72f,
                center = Offset(dx, dy),
            )
        }

        val starCount = 8
        for (s in 0 until starCount) {
            val theta = (s.toFloat() / starCount) * twoPi + flowPhase * 0.18f - scrollRad * 0.75f
            val rStar = rBase * (if (s % 2 == 0) 1.15f else 0.83f)
            val yStar = rBase * (if (s % 2 == 0) -0.03f else 0.035f) * sin(theta * 2f + flowPhase)
            val rot = BookshelfCarousel3DMath.rotateOrbitPoint3D(
                Vec3(rStar * sin(theta), yStar, rStar * cos(theta))
            )
            if ((rot.z >= 0f) != drawFrontHalf) continue
            val persp = BookshelfCarousel3DMath.perspectiveFactor(rot.z, focal)
            val sx = cx + rot.x * persp
            val sy = cy + rot.y * persp
            val depth = ((rot.z / rBase.coerceAtLeast(1f)) + 1f).coerceIn(0f, 2f) * 0.5f
            val twinkle = 0.72f + 0.28f * sin(flowPhase * 2.2f + s * 1.7f)
            val outerStarR = (if (drawFrontHalf) 6.2f else 3.8f).dp.toPx() * (0.68f + 0.45f * depth) * twinkle
            val innerStarR = outerStarR * 0.28f

            // 四芒凹边菱钻星芒
            starPath.reset()
            starPath.moveTo(sx, sy - outerStarR)
            starPath.lineTo(sx + innerStarR, sy - innerStarR)
            starPath.lineTo(sx + outerStarR, sy)
            starPath.lineTo(sx + innerStarR, sy + innerStarR)
            starPath.lineTo(sx, sy + outerStarR)
            starPath.lineTo(sx - innerStarR, sy + innerStarR)
            starPath.lineTo(sx - outerStarR, sy)
            starPath.lineTo(sx - innerStarR, sy - innerStarR)
            starPath.close()

            drawCircle(
                color = waterAqua.copy(alpha = (if (drawFrontHalf) 0.22f else 0.08f) * twinkle),
                radius = outerStarR * 1.45f,
                center = Offset(sx, sy),
            )
            drawPath(
                path = starPath,
                color = lerp(waterAqua, angelPearl, if (drawFrontHalf) 0.65f else 0.35f)
                    .copy(alpha = (if (drawFrontHalf) 0.72f + 0.26f * depth else 0.26f + 0.16f * depth) * twinkle),
            )
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 模式 A：3D 旋转法阵咒语文字环（书名小巧重复 + 清晰留白分隔 + 严格跟环 3D 公转）  */
/* -------------------------------------------------------------------------- */

@Composable
private fun OrbitSpellCircle3DCanvas(
    geometry: OrbitHaloGeometry,
    glyphs: List<SpellGlyphSpec>,
    scrollProgress: Float,
    darkTheme: Boolean,
    drawFrontHalf: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val inkColor = colors.onSurface
    val runeAccent = colors.primary
    val density = LocalDensity.current

    val glyphSizePx = with(density) { 12.sp.toPx() }
    val sepSizePx = with(density) { 9.5.sp.toPx() }
    val textPaint = remember {
        NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
            textAlign = NativePaint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val rSpell = geometry.radiusPx * BookshelfCarousel3DMath.ORBIT_SPELL_RADIUS_RATIO
        val focal = geometry.focalLengthPx
        val scrollRad = scrollProgress * (2f * PI.toFloat() / BookshelfCarousel3DMath.ORBIT_VISIBLE_SLOTS)

        // 内法阵极细双同心线框（包裹旋转咒语字带）
        fun drawGuideRing(pts: List<OrbitSamplePoint>) {
            val strokePx = (if (drawFrontHalf) 0.85f else 0.55f).dp.toPx()
            for (i in 0 until pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midZ = (p0.zPx + p1.zPx) * 0.5f
                if ((midZ >= 0f) != drawFrontHalf) continue
                val depth = ((p0.depth01 + p1.depth01) * 0.5f).coerceIn(0f, 1f)
                drawLine(
                    color = runeAccent.copy(alpha = if (drawFrontHalf) 0.16f + 0.16f * depth else 0.06f + 0.06f * depth),
                    start = Offset(cx + p0.screenX, cy + p0.screenY),
                    end = Offset(cx + p1.screenX, cy + p1.screenY),
                    strokeWidth = strokePx,
                )
            }
        }
        drawGuideRing(geometry.spellGuideInner)
        drawGuideRing(geometry.spellGuideOuter)

        // 法阵极细旋转刻度（24 等分，与环同步公转）
        val tickInnerR = geometry.radiusPx * (BookshelfCarousel3DMath.ORBIT_SPELL_RADIUS_RATIO - 0.055f)
        val tickOuterR = geometry.radiusPx * (BookshelfCarousel3DMath.ORBIT_SPELL_RADIUS_RATIO - 0.032f)
        val twoPi = 2f * PI.toFloat()
        for (t in 0 until 24) {
            val theta = (t.toFloat() / 24f) * twoPi - scrollRad
            val sinT = sin(theta)
            val cosT = cos(theta)
            val pIn = BookshelfCarousel3DMath.rotateOrbitPoint3D(Vec3(tickInnerR * sinT, 0f, tickInnerR * cosT))
            if ((pIn.z >= 0f) != drawFrontHalf) continue
            val pOut = BookshelfCarousel3DMath.rotateOrbitPoint3D(Vec3(tickOuterR * sinT, 0f, tickOuterR * cosT))
            val perspIn = BookshelfCarousel3DMath.perspectiveFactor(pIn.z, focal)
            val perspOut = BookshelfCarousel3DMath.perspectiveFactor(pOut.z, focal)
            val depth = ((pIn.z / rSpell.coerceAtLeast(1f)) + 1f).coerceIn(0f, 2f) * 0.5f
            drawLine(
                color = runeAccent.copy(alpha = if (drawFrontHalf) 0.20f + 0.18f * depth else 0.07f + 0.06f * depth),
                start = Offset(cx + pIn.x * perspIn, cy + pIn.y * perspIn),
                end = Offset(cx + pOut.x * perspOut, cy + pOut.y * perspOut),
                strokeWidth = 0.85.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        if (glyphs.isEmpty()) return@Canvas

        // 逐字 3D 投影绘制：严格跟随环同步公转、沿 3D 斜环切线排布并带真实透视缩放与前后景 Z 分层
        val nativeCanvas = drawContext.canvas.nativeCanvas
        val deltaStep = 0.025f
        for (glyph in glyphs) {
            val theta = glyph.baseAngleRad - scrollRad
            val sinT = sin(theta)
            val cosT = cos(theta)
            val pt = BookshelfCarousel3DMath.rotateOrbitPoint3D(
                Vec3(x = rSpell * sinT, y = 0f, z = rSpell * cosT)
            )
            if ((pt.z >= 0f) != drawFrontHalf) continue

            val persp = BookshelfCarousel3DMath.perspectiveFactor(pt.z, focal)
            val sx = cx + pt.x * persp
            val sy = cy + pt.y * persp

            // 计算该字符在屏幕投影上的局部切线方向，使整圈咒语文字贴合斜环平滑弯曲
            val nextTheta = theta + deltaStep
            val ptNext = BookshelfCarousel3DMath.rotateOrbitPoint3D(
                Vec3(x = rSpell * sin(nextTheta), y = 0f, z = rSpell * cos(nextTheta))
            )
            val perspNext = BookshelfCarousel3DMath.perspectiveFactor(ptNext.z, focal)
            val tx = ptNext.x * perspNext - pt.x * persp
            val ty = ptNext.y * perspNext - pt.y * persp
            val tangentAngleDeg = if (drawFrontHalf) {
                atan2(ty, tx) * (180f / PI.toFloat())
            } else {
                atan2(-ty, -tx) * (180f / PI.toFloat())
            }

            val depth = ((pt.z / rSpell.coerceAtLeast(1f)) + 1f).coerceIn(0f, 2f) * 0.5f
            val baseScale = 0.72f + 0.34f * depth
            val foreshortenX = (0.36f + 0.64f * abs(cosT)).coerceIn(0.32f, 1f)
            val finalScaleX = if (drawFrontHalf) baseScale * foreshortenX else -baseScale * foreshortenX

            val baseAlpha = if (drawFrontHalf) {
                if (glyph.isSeparator) 0.58f + 0.32f * depth else 0.44f + 0.34f * depth
            } else {
                if (glyph.isSeparator) 0.16f + 0.14f * depth else 0.12f + 0.14f * depth
            }
            val colorToUse = if (glyph.isSeparator) {
                runeAccent.copy(alpha = baseAlpha.coerceIn(0f, 1f))
            } else {
                lerp(inkColor, runeAccent, if (darkTheme) 0.32f else 0.24f)
                    .copy(alpha = baseAlpha.coerceIn(0f, 1f))
            }

            textPaint.textSize = if (glyph.isSeparator) sepSizePx else glyphSizePx
            textPaint.color = colorToUse.toArgb()
            val fm = textPaint.fontMetrics
            val baselineOffset = -(fm.ascent + fm.descent) * 0.5f

            nativeCanvas.save()
            nativeCanvas.translate(sx, sy)
            nativeCanvas.rotate(tangentAngleDeg)
            nativeCanvas.scale(finalScaleX, baseScale)
            nativeCanvas.drawText(glyph.text, 0f, baselineOffset, textPaint)
            nativeCanvas.restore()
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 单张 3D 卡片容器（纯净封面 + 真实 3D 透视变换 + 模式 B 翻转 + 模式 C 精装侧厚） */
/* -------------------------------------------------------------------------- */

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Carousel3DCardContainer(
    mode: CarouselMode,
    card: CardTransform3D,
    book: CarouselBookItem,
    cardWidth: Dp,
    cardHeight: Dp,
    extraTranslationYPx: Float = 0f,
    flipDeg: Float,
    showingBackFace: Boolean,
    flatUi: Boolean,
    darkTheme: Boolean,
    cover: @Composable (CarouselBookItem, Modifier) -> Unit,
    onCardClick: () -> Unit,
    onCardLongClick: (() -> Unit)?,
    onOpenFromBackFace: () -> Unit,
) {
    val density = LocalDensity.current
    val cornerRadius = when (mode) {
        CarouselMode.CYLINDER_GALLERY -> 6.dp
        CarouselMode.COVER_FLOW_FLIP -> 9.dp
        CarouselMode.ORBIT_RING -> 10.dp
    }
    val cardShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val rimColor = if (flatUi) {
        if (darkTheme) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.13f)
    } else {
        if (darkTheme) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f)
    }
    val effectiveElevationDp = if (flatUi) {
        // 扁平化模式下保留极克制的 3D 分层微影与描边，避免 3D 书轮失去前后纵深感或与扁平底栏冲突
        (card.shadowElevationDp * 0.35f).coerceIn(0f, 5f)
    } else {
        card.shadowElevationDp
    }

    // 真实三维变换：透视 cameraDistance + 投影位置 + 欧拉角 (X, Y, Z) + 边缘水平拉扯 stretchX
    val transformModifier = Modifier
        .zIndex(card.zOrder)
        .graphicsLayer {
            cameraDistance = BookshelfCarousel3DMath.CAMERA_DISTANCE_FACTOR * density.density
            transformOrigin = TransformOrigin.Center
            translationX = card.xPx
            translationY = card.yPx + extraTranslationYPx
            scaleX = card.scale * card.stretchX
            scaleY = card.scale
            rotationX = card.rotationXDeg
            rotationY = card.rotationYDeg + flipDeg
            rotationZ = card.rotationZDeg
            alpha = card.alpha
        }

    Box(
        modifier = transformModifier
            .width(cardWidth)
            .height(cardHeight)
            .then(
                if (effectiveElevationDp > 0.5f) {
                    Modifier.shadow(
                        elevation = effectiveElevationDp.dp,
                        shape = cardShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = if (darkTheme) 0.38f else 0.13f),
                        spotColor = Color.Black.copy(alpha = if (darkTheme) 0.45f else 0.18f),
                    )
                } else Modifier
            )
            .clip(cardShape)
            .background(if (darkTheme) Color(0xFF1E2027) else Color(0xFFF6F4EF))
            .border(if (flatUi) 0.85.dp else 0.6.dp, rimColor, cardShape)
            .combinedClickable(
                enabled = mode != CarouselMode.ORBIT_RING || card.isForeground,
                onClick = onCardClick,
                onLongClick = onCardLongClick,
            ),
    ) {
        if (!showingBackFace) {
            if (mode == CarouselMode.CYLINDER_GALLERY && card.sideThicknessFraction > 0.04f) {
                // 模式 C（图 3 精装书轮盘）：朝向中心的内侧展示逼真纸页厚度，正面保持纯净封面
                HardcoverWheelBookFace(
                    book = book,
                    isOnRightFlank = card.relOffset > 0f,
                    sideThicknessFraction = card.sideThicknessFraction,
                    darkTheme = darkTheme,
                    cover = cover,
                )
            } else {
                // 纯净高质感封面，严禁叠加任何丑陋黑条或进度条
                cover(book, Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(6.dp)
                        .align(Alignment.CenterStart)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                )
                            )
                        ),
                )
                // 模式 B 唱片书墙 C 位主角卡专属：极柔左上斜角画册光感高光与细腻亮边，提升黑胶展陈质感
                if (mode == CarouselMode.COVER_FLOW_FLIP && card.isCenterFocus && !flatUi) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (darkTheme) 0.10f else 0.16f),
                                        Color.Transparent,
                                        Color.Transparent,
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(180f, 220f),
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = if (darkTheme) 0.34f else 0.72f),
                                        Color.White.copy(alpha = 0.08f),
                                    )
                                ),
                                shape = cardShape,
                            ),
                    )
                }
            }

            if (card.dimOverlayAlpha > 0.005f) {
                val veilColor = if (mode == CarouselMode.CYLINDER_GALLERY) {
                    MaterialTheme.colorScheme.surface.copy(alpha = card.dimOverlayAlpha)
                } else {
                    Color.Black.copy(alpha = card.dimOverlayAlpha)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(veilColor),
                )
            }
        } else {
            // 模式 B 背面（90° -> 180°）：预转 180° 使文字正向可读，展示精致章节/阅读进度信息卡
            CoverFlowBackCard(
                book = book,
                darkTheme = darkTheme,
                onOpenBook = onOpenFromBackFace,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f },
            )
        }
    }
}

/**
 * 图 3 同款精装书本体：封面满铺 + 左侧装订压槽微光 + 朝向轮盘中心的内侧米白纸页厚度块。
 */
@Composable
private fun HardcoverWheelBookFace(
    book: CarouselBookItem,
    isOnRightFlank: Boolean,
    sideThicknessFraction: Float,
    darkTheme: Boolean,
    cover: @Composable (CarouselBookItem, Modifier) -> Unit,
) {
    val pageBase = if (darkTheme) Color(0xFF3A3C44) else Color(0xFFF6F2EA)
    val pageShadow = if (darkTheme) Color(0xFF23242A) else Color(0xFFDAD2C4)
    val thicknessDp = (7.5f * sideThicknessFraction).dp

    Row(modifier = Modifier.fillMaxSize()) {
        if (isOnRightFlank && thicknessDp > 0.5.dp) {
            Box(
                modifier = Modifier
                    .width(thicknessDp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(pageShadow, pageBase, pageShadow.copy(alpha = 0.85f)),
                        )
                    ),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            cover(book, Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(6.dp)
                    .align(Alignment.CenterStart)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.22f),
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent,
                            )
                        )
                    ),
            )
        }
        if (!isOnRightFlank && thicknessDp > 0.5.dp) {
            Box(
                modifier = Modifier
                    .width(thicknessDp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(pageShadow.copy(alpha = 0.85f), pageBase, pageShadow),
                        )
                    ),
            )
        }
    }
}

/* -------------------------------------------------------------------------- */
/* 模式 B：180° 翻转后的精致书籍背面详情卡                                       */
/* -------------------------------------------------------------------------- */

@Composable
private fun CoverFlowBackCard(
    book: CarouselBookItem,
    darkTheme: Boolean,
    onOpenBook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val cardBg = if (darkTheme) colors.surfaceContainerHigh else colors.surfaceContainerLowest
    val pct = (book.progress.coerceIn(0f, 1f) * 100f).roundToInt()

    Column(
        modifier = modifier
            .background(cardBg)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = book.title,
                color = colors.onSurface,
                fontSize = 11.5.sp,
                lineHeight = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (book.author.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = book.author,
                    color = colors.onSurfaceVariant,
                    fontSize = 9.sp,
                    lineHeight = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = colors.outlineVariant.copy(alpha = 0.45f),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "进度",
                    color = colors.onSurfaceVariant,
                    fontSize = 8.5.sp,
                )
                Text(
                    text = "$pct%",
                    color = colors.primary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.outlineVariant.copy(alpha = 0.35f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(book.progress.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(colors.primary),
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = book.currentChapter.ifBlank {
                    if (book.totalChapterNum > 0) "共 ${book.totalChapterNum} 章" else "暂无章节"
                },
                color = colors.onSurface.copy(alpha = 0.85f),
                fontSize = 8.5.sp,
                lineHeight = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "翻回",
                color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                fontSize = 8.5.sp,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.primary.copy(alpha = 0.14f))
                    .clickable(onClick = onOpenBook)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "阅读",
                    color = colors.primary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

private const val ORBIT_AUTO_SLOTS_PER_SEC = 0.15f
private const val ORBIT_AUTO_RESUME_MS = 2400L
