package io.legado.app.feature.bookshelf.archive

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * 原创「弧形 3D 书脊书架」（对齐图一密集弧面内收纵深 + 图二 3D 侧转亮出正面封面）：
 * - 单屏两侧各密集排布 8~9 本（共 17~19 本）带 3D 侧倾角的书脊，由中间向两侧明显弧形收窄退远；
 * - 左右滑动时，滑入正中的书籍宽度与 3D 偏航角平滑过渡（书脊边 + 正面封面同步 3D 旋正，绝不生硬跳切）；
 * - 底部配简约横向进度刻度线与主题色游标圆点 + 当前居中书籍信息。
 */
@Composable
fun CurvedSpineArcShelf(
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

    var focusFloat by rememberSaveable(count) { mutableFloatStateOf(0f) }
    val focusAnim = remember { Animatable(focusFloat) }
    val activeJob = remember { arrayOfNulls<Job>(1) }

    fun clampFocus(v: Float): Float =
        if (infiniteLoop && count > 1) v else v.coerceIn(0f, (count - 1).coerceAtLeast(0).toFloat())

    LaunchedEffect(count, infiniteLoop) {
        val clamped = clampFocus(focusAnim.value)
        focusAnim.snapTo(clamped)
        focusFloat = clamped
    }

    val centerLane by remember { derivedStateOf { focusAnim.value.roundToInt() } }
    val poolCenter by remember { derivedStateOf { floor(focusAnim.value).toInt() } }

    // 经过每本书中心时轻震提示
    var lastTickLane by remember { mutableIntStateOf(centerLane) }
    LaunchedEffect(centerLane) {
        if (centerLane != lastTickLane) {
            lastTickLane = centerLane
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun slotToBookIdx(lane: Int): Int =
        if (infiniteLoop) ((lane % count) + count) % count
        else lane.coerceIn(0, count - 1)

    val activeBookIdx = slotToBookIdx(centerLane)

    fun settleTo(targetLane: Int) {
        val clampedTarget = clampFocus(targetLane.toFloat())
        activeJob[0]?.cancel()
        activeJob[0] = scope.launch {
            focusAnim.animateTo(
                targetValue = clampedTarget,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            focusFloat = focusAnim.value
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp || configuration.screenHeightDp < 540
    val coverWidth = if (isLandscape) 94.dp else 132.dp
    val coverHeight = if (isLandscape) 148.dp else 218.dp
    val baseSpineWidth = if (isLandscape) 22.dp else 26.dp
    val dragStepPx = with(density) { (if (isLandscape) 38.dp else 46.dp).toPx() }.coerceAtLeast(1f)

    val draggableState = remember(count, infiniteLoop, dragStepPx) {
        DraggableState { deltaPx ->
            if (count <= 1) return@DraggableState
            activeJob[0]?.cancel()
            val next = clampFocus(focusAnim.value - deltaPx / dragStepPx)
            scope.launch {
                focusAnim.snapTo(next)
                focusFloat = next
            }
        }
    }

    fun onDragStopped(velocityPx: Float) {
        if (count <= 1) return
        val velocitySlots = (-velocityPx / (dragStepPx * 9f)).coerceIn(-5f, 5f)
        settleTo((focusAnim.value + velocitySlots).roundToInt())
    }

    val primaryTint = LegadoTheme.colorScheme.primary
    val spinePalette = remember(darkTheme, primaryTint) {
        if (darkTheme) {
            listOf(
                lerp(Color(0xFF282D38), primaryTint, 0.28f),
                Color(0xFF332A28),
                Color(0xFF24322C),
                Color(0xFF363126),
                Color(0xFF2B2838),
                Color(0xFF25303A),
                Color(0xFF342C30),
                Color(0xFF29322A),
            )
        } else {
            listOf(
                lerp(Color(0xFFE0E6EE), primaryTint, 0.20f),
                Color(0xFFDFD6CE),
                Color(0xFFD4E0DA),
                Color(0xFFE7DFCF),
                Color(0xFFDCD8E6),
                Color(0xFFD2DCE4),
                Color(0xFFE5D8D9),
                Color(0xFFD8E0D4),
            )
        }
    }
    val spineInk = if (darkTheme) Color(0xFFF0F2F5) else Color(0xFF1F2228)
    val spineEdge = if (darkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (isLandscape) 2.dp else 28.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isLandscape) 164.dp else 254.dp)
                .clipToBounds()
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = { v -> onDragStopped(v) },
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            // 选中书固定排在最左侧第一位完整展示封面，后续书脊向右弧形纵深排开；横屏自动水平居中整排书架
            val rightSpanSlots = 14
            val lanes = remember(poolCenter, count, infiniteLoop) {
                val raw = ((poolCenter - 1)..(poolCenter + rightSpanSlots)).toList()
                if (infiniteLoop && count > 1) raw
                else raw.filter { it in 0 until count }
            }
            val firstStepDp = coverWidth.value + 16f
            val visibleRightSlots = if (infiniteLoop && count > 1) rightSpanSlots else (count - 1).coerceIn(0, rightSpanSlots)
            val arcTailSpan = when {
                visibleRightSlots <= 0 -> 0f
                visibleRightSlots == 1 -> firstStepDp + baseSpineWidth.value
                else -> {
                    val k = (visibleRightSlots - 1).toFloat()
                    firstStepDp + 28.5f * ((1f - 0.88f.pow(k)) / (1f - 0.88f)) + baseSpineWidth.value
                }
            }
            val totalArcWidthDp = maxOf(coverWidth.value, arcTailSpan)
            val firstBookLeftDp = if (isLandscape && maxWidth.value > totalArcWidthDp + 40f) {
                ((maxWidth.value - totalArcWidthDp) / 2f).coerceAtLeast(20f)
            } else {
                20f
            }

            lanes.forEach { lane ->
                key(lane) {
                    val bookIdx = slotToBookIdx(lane)
                    val bookName = title(bookIdx)
                    val spineColor = spinePalette[bookIdx % spinePalette.size]
                    val focusDistance = lane - focusAnim.value
                    val absDist = abs(focusDistance)

                    val focusWeight = (1f - (absDist / 1.05f)).coerceIn(0f, 1f).let { t ->
                        t * t * (3f - 2f * t)
                    }

                    val arcX: Float
                    val depthScale: Float
                    val arcY: Float
                    val arcAlpha: Float
                    val turnRotY: Float
                    if (focusDistance >= 0f) {
                        arcX = if (focusDistance <= 1f) {
                            firstBookLeftDp + focusDistance * firstStepDp
                        } else {
                            val k = focusDistance - 1f
                            val compressed = 28.5f * ((1f - 0.88f.pow(k)) / (1f - 0.88f))
                            firstBookLeftDp + firstStepDp + compressed
                        }
                        val normDist = (focusDistance / rightSpanSlots.toFloat()).coerceIn(0f, 1f)
                        depthScale = (0.94f * (1f - normDist * 0.48f)).coerceIn(0.46f, 0.94f) + 0.08f * focusWeight
                        arcY = normDist * normDist * 10f - focusWeight * 5f
                        arcAlpha = (1f - normDist.pow(2.2f) * 0.48f).coerceIn(0.42f, 1f)
                        val flankTiltY = 20f + normDist * 28f
                        turnRotY = if (focusWeight > 0.15f) {
                            val turnProgress = ((focusWeight - 0.15f) / 0.85f).coerceIn(0f, 1f)
                            flankTiltY * (1f - turnProgress)
                        } else {
                            flankTiltY
                        }
                    } else {
                        val exitP = (-focusDistance).coerceIn(0f, 1.2f)
                        arcX = firstBookLeftDp - exitP * (coverWidth.value * 0.95f)
                        depthScale = (1.02f - exitP * 0.12f).coerceIn(0.85f, 1.02f)
                        arcY = exitP * 4f
                        arcAlpha = (1f - exitP / 0.85f).coerceIn(0f, 1f)
                        turnRotY = -exitP * 18f
                    }

                    // 平滑宽度插值：从书脊宽无缝过渡到完整封面宽
                    val showCoverFace = focusWeight > 0.22f || focusDistance < 0f
                    val animatedWidth = if (focusDistance < 0f) coverWidth else lerp(baseSpineWidth, coverWidth, focusWeight)
                    val zOrder = if (focusDistance < 0f) 32f + focusDistance else 30f - focusDistance

                    Box(
                        modifier = Modifier
                            .zIndex(zOrder)
                            .width(animatedWidth)
                            .height(coverHeight)
                            .graphicsLayer {
                                cameraDistance = 11.5f * density.density
                                translationX = arcX.dp.toPx()
                                translationY = arcY.dp.toPx()
                                scaleX = depthScale
                                scaleY = depthScale
                                rotationY = turnRotY.coerceIn(-62f, 62f)
                                alpha = arcAlpha
                            }
                            .pointerInput(lane, count, activeBookIdx) {
                                detectTapGestures(
                                    onTap = {
                                        if (abs(lane - focusAnim.value) < 0.35f) {
                                            onOpen(bookIdx)
                                        } else {
                                            settleTo(lane)
                                        }
                                    },
                                    onLongPress = {
                                        if (abs(lane - focusAnim.value) < 0.35f) {
                                            onLongOpen(bookIdx)
                                        } else {
                                            settleTo(lane)
                                        }
                                    },
                                )
                            },
                    ) {
                        if (showCoverFace) {
                            ArcCenterBookWithSpine(
                                focusWeight = focusWeight,
                                spineColor = spineColor,
                                flatUi = flatUi,
                                darkTheme = darkTheme,
                                cover = { mod -> cover(bookIdx, mod) },
                            )
                        } else {
                            ArcFlankBookSpine3D(
                                title = bookName,
                                indexLabel = (bookIdx + 1).toString().padStart(2, '0'),
                                isRightSide = focusDistance > 0f,
                                spineColor = spineColor,
                                inkColor = spineInk,
                                edgeColor = spineEdge,
                                flatUi = flatUi,
                                darkTheme = darkTheme,
                            )
                        }
                    }
                }
            }
        }

        // 严格对齐图 1 统一节奏：充足留白 + 中间当前书籍信息条（含 < 01 / 07 > 切换）
        val safeActiveIdx = activeBookIdx.coerceIn(0, count - 1)
        BookshelfShowcaseInfoBar(
            title = title(safeActiveIdx),
            subtitle = subtitle(safeActiveIdx),
            activeIndex = safeActiveIdx,
            totalCount = count,
            canPrevious = count > 1 && (infiniteLoop || centerLane > 0),
            canNext = count > 1 && (infiniteLoop || centerLane < count - 1),
            onPrevious = { settleTo(centerLane - 1) },
            onNext = { settleTo(centerLane + 1) },
            onClick = { onOpen(safeActiveIdx) },
            topPadding = if (isLandscape) 8.dp else 36.dp,
            bottomPadding = 2.dp,
        )
    }
}

/**
 * 居中旋转展开态：左侧保留随旋转自然收窄的实体书脊厚度条 + 右侧完整满铺封面（还原图二 3D 侧转质感）。
 */
@Composable
private fun ArcCenterBookWithSpine(
    focusWeight: Float,
    spineColor: Color,
    flatUi: Boolean,
    darkTheme: Boolean,
    cover: @Composable (Modifier) -> Unit,
) {
    val shape = remember { RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 8.dp, bottomEnd = 8.dp) }
    val visibleSpineEdge = lerp(16.dp, 6.dp, focusWeight)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (!flatUi) {
                    Modifier.shadow(
                        elevation = (10f + 8f * focusWeight).dp,
                        shape = shape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = if (darkTheme) 0.45f else 0.22f),
                        spotColor = Color.Black.copy(alpha = if (darkTheme) 0.52f else 0.26f),
                    )
                } else Modifier
            )
            .clip(shape)
            .background(if (darkTheme) Color(0xFF202126) else Color(0xFFEAE7E0)),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // 侧转书脊厚度边
            Box(
                modifier = Modifier
                    .width(visibleSpineEdge)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                lerp(spineColor, Color.Black, if (darkTheme) 0.30f else 0.14f),
                                spineColor,
                                lerp(spineColor, Color.Black, if (darkTheme) 0.40f else 0.22f),
                            )
                        )
                    ),
            )
            // 完整满铺封面
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                cover(Modifier.fillMaxSize())
                // 书脊折痕微光
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(8.dp)
                        .align(Alignment.CenterStart)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.24f),
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                )
                            )
                        ),
                )
            }
        }
    }
}

/**
 * 两侧弧面书脊：自带 3D 侧厚阴面（左/右侧按朝向自动呈现内侧厚度面），强化弧形立体层次。
 */
@Composable
private fun ArcFlankBookSpine3D(
    title: String,
    indexLabel: String,
    isRightSide: Boolean,
    spineColor: Color,
    inkColor: Color,
    edgeColor: Color,
    flatUi: Boolean,
    darkTheme: Boolean,
) {
    val shape = remember { RoundedCornerShape(4.dp) }
    val verticalTitle = remember(title) {
        title.trim().take(7).toCharArray().joinToString("\n")
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (!flatUi) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = if (darkTheme) 0.38f else 0.16f),
                        spotColor = Color.Black.copy(alpha = if (darkTheme) 0.44f else 0.20f),
                    )
                } else Modifier
            )
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colorStops = if (isRightSide) {
                        arrayOf(
                            0.00f to lerp(spineColor, Color.Black, if (darkTheme) 0.52f else 0.30f),
                            0.14f to lerp(spineColor, Color.Black, if (darkTheme) 0.34f else 0.16f),
                            0.24f to lerp(spineColor, Color.White, if (darkTheme) 0.10f else 0.22f),
                            0.84f to spineColor,
                            1.00f to lerp(spineColor, Color.Black, if (darkTheme) 0.24f else 0.12f),
                        )
                    } else {
                        arrayOf(
                            0.00f to lerp(spineColor, Color.Black, if (darkTheme) 0.24f else 0.12f),
                            0.16f to spineColor,
                            0.76f to lerp(spineColor, Color.White, if (darkTheme) 0.10f else 0.22f),
                            0.86f to lerp(spineColor, Color.Black, if (darkTheme) 0.34f else 0.16f),
                            1.00f to lerp(spineColor, Color.Black, if (darkTheme) 0.52f else 0.30f),
                        )
                    }
                )
            )
            .border(0.5.dp, edgeColor, shape)
            .padding(vertical = 10.dp, horizontal = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.58f)
                .height(1.dp)
                .background(inkColor.copy(alpha = 0.22f)),
        )
        AppText(
            text = verticalTitle,
            color = inkColor.copy(alpha = 0.86f),
            fontSize = 9.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 7,
            overflow = TextOverflow.Clip,
            modifier = Modifier.align(Alignment.Center),
        )
        AppText(
            text = indexLabel,
            color = inkColor.copy(alpha = 0.48f),
            fontSize = 7.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
