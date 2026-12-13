package io.legado.app.feature.reader.core.transition

import io.legado.app.feature.reader.core.model.ReaderElement
import io.legado.app.feature.reader.core.model.ReaderPage
import io.legado.app.feature.reader.core.model.ReaderPageId
import io.legado.app.feature.reader.core.model.ReaderRect
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 翻向下一页落地瞬间的段落接续视觉引导带描述。
 *
 * @param pageId 引导带所属的新页标识，用于换页/外部跳转时精准失效。
 * @param layoutRevision 新页的排版修订号，用于字号/边距重排时立即失效。
 * @param bounds 新页顶部接续段落（或回退的首段）高亮引导区域。
 * @param isContinuedParagraph true 表示精确命中上一页未说完的同一段落；false 表示回退到新页首段。
 */
data class ParagraphContinuationGuide(
    val pageId: ReaderPageId,
    val layoutRevision: Long,
    val bounds: ReaderRect,
    val isContinuedParagraph: Boolean,
)

/**
 * 「段落接续」翻页动画专属委托（纯逻辑与几何策略层）。
 *
 * 视觉运动：
 * - 翻向下一页：旧页平滑微上移（16dp）并柔和淡出，新页从下方 16dp 处以 CubicOut 曲线平滑上浮淡入（约 280ms）。
 * - 翻向上一页：对称反向（旧页微下沉淡出，上一页自上方 16dp 柔和落入）。
 * - 翻向下一页落地衔接的 200ms 尾段：优先识别新页顶部是否为上一页未说完的接续段落（否则取首段），
 *   在其区域叠加一层极淡的主题色/暖色柔光引导带（最大透明度 0.08 平滑淡出至 0）。
 */
object ParagraphContinuationPageDelegate {
    const val VERTICAL_SHIFT_DP: Float = 16f
    const val TRANSITION_DURATION_MILLIS: Int = 280
    const val MIN_SETTLE_DURATION_MILLIS: Int = 90
    const val GUIDE_DURATION_MILLIS: Int = 200
    const val GUIDE_MAX_ALPHA: Float = 0.08f
    const val GUIDE_PEAK_FRACTION: Float = 0.15f
    const val GUIDE_HORIZONTAL_PADDING_DP: Float = 6f
    const val GUIDE_VERTICAL_PADDING_DP: Float = 4f
    const val GUIDE_CORNER_RADIUS_DP: Float = 8f
    const val MAX_GUIDE_LINES: Int = 4

    /** 暖色柔光底色（与主题主色按 [WARM_BLEND_RATIO] 轻度融合，日夜间均柔和不刺眼）。 */
    const val WARM_GLOW_COLOR_ARGB: Int = 0xFFD99A4E.toInt()
    const val WARM_BLEND_RATIO: Float = 0.35f

    /**
     * 计算单帧页变换（支持点击补间与拖拽跟手/取消回弹）。
     * 零对象池外开销，仅返回轻量值对象供 `graphicsLayer` 期消费。
     */
    fun transforms(
        transition: ReaderPageTransition,
        density: Float = 1f,
    ): ReaderTransitionTransforms {
        val direction = transition.direction ?: return ReaderTransitionTransforms()
        val shiftPx = VERTICAL_SHIFT_DP * density.coerceAtLeast(0f)
        val p = transition.progress
        val outgoingAlpha = (1f - p).coerceIn(0f, 1f)
        val incomingAlpha = p.coerceIn(0f, 1f)
        return when (direction) {
            ReaderTurnDirection.NEXT -> ReaderTransitionTransforms(
                current = ReaderPageTransform(
                    translationY = -shiftPx * p,
                    alpha = outgoingAlpha,
                ),
                next = ReaderPageTransform(
                    translationY = shiftPx * (1f - p),
                    alpha = incomingAlpha,
                ),
                currentOnTop = false,
            )

            ReaderTurnDirection.PREVIOUS -> ReaderTransitionTransforms(
                current = ReaderPageTransform(
                    translationY = shiftPx * p,
                    alpha = outgoingAlpha,
                ),
                previous = ReaderPageTransform(
                    translationY = -shiftPx * (1f - p),
                    alpha = incomingAlpha,
                ),
                currentOnTop = false,
            )
        }
    }

    /**
     * 收尾时长：默认速度（[ReaderPageTurnSpeed.BASE_DURATION_MILLIS]）整页点击翻页为 280ms，
     * 随速度挡位同比缩放；拖拽半途松手提交或取消回弹按剩余距离折算并保留平滑下限。
     */
    fun settleDurationMillis(
        currentOffsetPx: Float,
        targetOffsetPx: Float,
        pageExtentPx: Float,
        baseDurationMillis: Int = ReaderPageTurnSpeed.BASE_DURATION_MILLIS,
    ): Int {
        if (pageExtentPx <= 0f || baseDurationMillis <= 0 || currentOffsetPx == targetOffsetPx) {
            return 0
        }
        val fullDuration = (
            TRANSITION_DURATION_MILLIS.toLong() * baseDurationMillis /
                ReaderPageTurnSpeed.BASE_DURATION_MILLIS
            ).toInt().coerceAtLeast(1)
        val remainingFraction = (abs(targetOffsetPx - currentOffsetPx) / pageExtentPx).coerceIn(0f, 1f)
        val scaled = (fullDuration * remainingFraction).roundToInt()
        return scaled.coerceIn(minOf(MIN_SETTLE_DURATION_MILLIS, fullDuration), fullDuration)
    }

    /**
     * 200ms 柔光引导带的透明度包络：前 15% 柔和渐亮至 [GUIDE_MAX_ALPHA]（0.08），
     * 余下 85% 以二次缓出平滑淡出至 0，无生硬闪现与硬截断。
     */
    fun guideAlpha(normalizedTime: Float): Float {
        val t = normalizedTime.coerceIn(0f, 1f)
        if (t <= 0f || t >= 1f) return 0f
        return if (t < GUIDE_PEAK_FRACTION) {
            val rise = t / GUIDE_PEAK_FRACTION
            GUIDE_MAX_ALPHA * (1f - (1f - rise) * (1f - rise))
        } else {
            val decay = (t - GUIDE_PEAK_FRACTION) / (1f - GUIDE_PEAK_FRACTION)
            val remaining = 1f - decay
            GUIDE_MAX_ALPHA * remaining * remaining
        }
    }

    /**
     * 将主题主色与暖色柔光基色做轻度融合（返回不透明 RGB，绘制时由 Paint.alpha 统一控透明度）。
     */
    fun blendGuideColorArgb(themeColorArgb: Int): Int {
        val ratio = WARM_BLEND_RATIO
        val inv = 1f - ratio
        val r = ((((themeColorArgb ushr 16) and 0xFF) * inv) +
            (((WARM_GLOW_COLOR_ARGB ushr 16) and 0xFF) * ratio)).roundToInt().coerceIn(0, 255)
        val g = ((((themeColorArgb ushr 8) and 0xFF) * inv) +
            (((WARM_GLOW_COLOR_ARGB ushr 8) and 0xFF) * ratio)).roundToInt().coerceIn(0, 255)
        val b = (((themeColorArgb and 0xFF) * inv) +
            ((WARM_GLOW_COLOR_ARGB and 0xFF) * ratio)).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /**
     * 识别新页顶部的视觉引导区域：
     * 1. 优先识别同章内新页首段是否与上一页末段拥有相同的 [ReaderElement.Text.paragraphIndex]（即未说完的接续段落）；
     * 2. 若上一页段落已完整结束或发生跨章，则回退取新页顶部首段区域；
     * 3. 限制最多覆盖顶部 [MAX_GUIDE_LINES] 行且在双栏折列时止于首栏，避免超长段盖满整屏。
     */
    fun resolveGuide(
        previousPage: ReaderPage?,
        nextPage: ReaderPage,
        density: Float = 1f,
    ): ParagraphContinuationGuide? {
        if (nextPage.isPlaceholder) return null
        val bodyTexts = nextPage.elements
            .asSequence()
            .filterIsInstance<ReaderElement.Text>()
            .filter { !it.emphasized && it.paragraphIndex >= 0 && it.value.isNotBlank() }
            .toList()

        val targetElements: List<ReaderElement.Text>
        val isContinued: Boolean
        if (bodyTexts.isNotEmpty()) {
            val firstNextParagraph = bodyTexts.first().paragraphIndex
            val lastPrevParagraph = previousPage
                ?.takeIf { !it.isPlaceholder && it.id.chapterIndex == nextPage.id.chapterIndex }
                ?.elements
                ?.asSequence()
                ?.filterIsInstance<ReaderElement.Text>()
                ?.lastOrNull { !it.emphasized && it.paragraphIndex >= 0 && it.value.isNotBlank() }
                ?.paragraphIndex
            isContinued = lastPrevParagraph != null && lastPrevParagraph == firstNextParagraph
            targetElements = bodyTexts.filter { it.paragraphIndex == firstNextParagraph }
        } else {
            val fallbackTexts = nextPage.elements
                .asSequence()
                .filterIsInstance<ReaderElement.Text>()
                .filter { it.value.isNotBlank() }
                .toList()
            if (fallbackTexts.isEmpty()) return null
            isContinued = false
            targetElements = fallbackTexts
        }

        var minLeft = Float.POSITIVE_INFINITY
        var minTop = Float.POSITIVE_INFINITY
        var maxRight = Float.NEGATIVE_INFINITY
        var maxBottom = Float.NEGATIVE_INFINITY
        var lineCount = 0
        var currentLineTop = Float.NaN
        var currentLineHeight = 0f

        for (element in targetElements) {
            val rect = element.bounds
            if (rect.width <= 0f || rect.height <= 0f) continue
            if (currentLineTop.isNaN()) {
                currentLineTop = rect.top
                currentLineHeight = rect.height
                lineCount = 1
            } else {
                val lineTolerance = maxOf(currentLineHeight, rect.height) * 0.45f
                if (rect.top < currentLineTop - lineTolerance) {
                    // 双栏排版跨到右栏顶部时终止，引导带仅留在左栏首段入口处。
                    break
                }
                if (rect.top > currentLineTop + lineTolerance) {
                    lineCount++
                    if (lineCount > MAX_GUIDE_LINES) break
                    currentLineTop = rect.top
                    currentLineHeight = rect.height
                }
            }
            if (rect.left < minLeft) minLeft = rect.left
            if (rect.top < minTop) minTop = rect.top
            if (rect.right > maxRight) maxRight = rect.right
            if (rect.bottom > maxBottom) maxBottom = rect.bottom
        }

        if (lineCount == 0 || !minLeft.isFinite() || !maxRight.isFinite()) return null
        val safeDensity = density.coerceAtLeast(0f)
        val padH = GUIDE_HORIZONTAL_PADDING_DP * safeDensity
        val padV = GUIDE_VERTICAL_PADDING_DP * safeDensity
        val maxPageRight = nextPage.widthPx.toFloat().coerceAtLeast(maxRight)
        val maxPageBottom = nextPage.heightPx.toFloat().coerceAtLeast(maxBottom)
        val bounds = ReaderRect(
            left = (minLeft - padH).coerceIn(0f, maxPageRight),
            top = (minTop - padV).coerceIn(0f, maxPageBottom),
            right = (maxRight + padH).coerceIn(0f, maxPageRight),
            bottom = (maxBottom + padV).coerceIn(0f, maxPageBottom),
        )
        if (bounds.width <= 0f || bounds.height <= 0f) return null
        return ParagraphContinuationGuide(
            pageId = nextPage.id,
            layoutRevision = nextPage.layoutRevision,
            bounds = bounds,
            isContinuedParagraph = isContinued,
        )
    }
}
