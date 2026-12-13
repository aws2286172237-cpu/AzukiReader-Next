package io.legado.app.feature.reader.core.transition

import com.google.gson.Gson
import io.legado.app.constant.PageAnim
import io.legado.app.feature.reader.core.model.ReaderElement
import io.legado.app.feature.reader.core.model.ReaderPage
import io.legado.app.feature.reader.core.model.ReaderPageId
import io.legado.app.feature.reader.core.model.ReaderRect
import io.legado.app.feature.reader.core.model.ReaderTextStyle
import io.legado.app.help.config.ReadBookConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParagraphContinuationPageDelegateTest {

    private val defaultStyle = ReaderTextStyle(colorArgb = 0xFF222222.toInt(), fontSizePx = 42f)

    private fun textElement(
        text: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        paragraphIndex: Int,
        emphasized: Boolean = false,
        chapterPosition: Int = 0,
    ) = ReaderElement.Text(
        bounds = ReaderRect(left, top, right, bottom),
        baselinePx = bottom - 6f,
        value = text,
        style = defaultStyle,
        selected = false,
        emphasized = emphasized,
        chapterPosition = chapterPosition,
        paragraphIndex = paragraphIndex,
    )

    private fun page(
        chapterIndex: Int,
        pageIndex: Int,
        elements: List<ReaderElement>,
        isPlaceholder: Boolean = false,
        layoutRevision: Long = 1L,
    ) = ReaderPage(
        id = ReaderPageId(chapterIndex, pageIndex),
        chapterTitle = "Chapter $chapterIndex",
        text = elements.filterIsInstance<ReaderElement.Text>().joinToString("") { it.value },
        widthPx = 1080,
        heightPx = 2200,
        contentTopPx = 120f,
        contentBottomPx = 2080f,
        elements = elements,
        revision = layoutRevision,
        layoutRevision = layoutRevision,
        isPlaceholder = isPlaceholder,
        contentLeftPx = 60f,
        contentRightPx = 1020f,
    )

    @Test
    fun persistedIdsStayIntactDefaultUnchangedAndNewModeRoundTrips() {
        val allIds = listOf(
            PageAnim.coverPageAnim,
            PageAnim.slidePageAnim,
            PageAnim.simulationPageAnim,
            PageAnim.scrollPageAnim,
            PageAnim.fadePageAnim,
            PageAnim.noAnim,
            PageAnim.iosCurlPageAnim,
            PageAnim.googleCurlPageAnim,
            PageAnim.parallaxPageAnim,
            PageAnim.paragraphContinuationPageAnim,
        )
        assertEquals((0..9).toList(), allIds)

        // Default pageAnim must remain unchanged (coverPageAnim = 0).
        val defaultConfig = ReadBookConfig.Config()
        assertEquals(PageAnim.coverPageAnim, defaultConfig.getPageAnim())

        val gson = Gson()
        val config = ReadBookConfig.Config(pageAnim = PageAnim.paragraphContinuationPageAnim)
        val restored = gson.fromJson(gson.toJson(config), ReadBookConfig.Config::class.java)
        assertEquals(PageAnim.paragraphContinuationPageAnim, restored.getPageAnim())
        assertEquals(
            ReaderTransitionMode.PARAGRAPH_CONTINUATION,
            ReaderTransitionMode.fromPageAnim(restored.getPageAnim()),
        )
    }

    @Test
    fun nextTurnShiftsOldPageUpAndFloatsNewPageUpFromBelow() {
        val density = 3f
        val shiftPx = ParagraphContinuationPageDelegate.VERTICAL_SHIFT_DP * density // 48px

        val start = ReaderPageTransition(ReaderTurnDirection.NEXT, 0f, 800f, true)
            .transforms(ReaderTransitionMode.PARAGRAPH_CONTINUATION, density)
        assertEquals(0f, start.current.translationY, 0.001f)
        assertEquals(1f, start.current.alpha, 0.001f)
        assertEquals(shiftPx, requireNotNull(start.next).translationY, 0.001f)
        assertEquals(0f, start.next.alpha, 0.001f)
        assertFalse(start.currentOnTop)
        assertNull(start.previous)

        val mid = ReaderPageTransition(ReaderTurnDirection.NEXT, -400f, 800f, true)
            .transforms(ReaderTransitionMode.PARAGRAPH_CONTINUATION, density)
        assertEquals(-shiftPx * 0.5f, mid.current.translationY, 0.001f)
        assertEquals(0.5f, mid.current.alpha, 0.001f)
        assertEquals(shiftPx * 0.5f, requireNotNull(mid.next).translationY, 0.001f)
        assertEquals(0.5f, mid.next.alpha, 0.001f)

        val end = ReaderPageTransition(ReaderTurnDirection.NEXT, -800f, 800f, true)
            .transforms(ReaderTransitionMode.PARAGRAPH_CONTINUATION, density)
        assertEquals(-shiftPx, end.current.translationY, 0.001f)
        assertEquals(0f, end.current.alpha, 0.001f)
        assertEquals(0f, requireNotNull(end.next).translationY, 0.001f)
        assertEquals(1f, end.next.alpha, 0.001f)
    }

    @Test
    fun previousTurnMirrorsVerticalShiftAndFadeSymmetrically() {
        val density = 2f
        val shiftPx = ParagraphContinuationPageDelegate.VERTICAL_SHIFT_DP * density // 32px

        val mid = ReaderPageTransition(ReaderTurnDirection.PREVIOUS, 400f, 800f, true)
            .transforms(ReaderTransitionMode.PARAGRAPH_CONTINUATION, density)
        assertEquals(shiftPx * 0.5f, mid.current.translationY, 0.001f)
        assertEquals(0.5f, mid.current.alpha, 0.001f)
        assertEquals(-shiftPx * 0.5f, requireNotNull(mid.previous).translationY, 0.001f)
        assertEquals(0.5f, mid.previous.alpha, 0.001f)
        assertNull(mid.next)
        assertFalse(mid.currentOnTop)

        val idle = ReaderPageTransition().transforms(ReaderTransitionMode.PARAGRAPH_CONTINUATION, density)
        assertEquals(0f, idle.current.translationY, 0.001f)
        assertEquals(1f, idle.current.alpha, 0.001f)
        assertNull(idle.previous)
        assertNull(idle.next)
    }

    @Test
    fun settleDurationMatches280msAtDefaultSpeedAndScalesWithRemainingDistance() {
        assertEquals(
            280,
            ReaderPageTransitionPolicy.settleDurationMillis(
                ReaderTransitionMode.PARAGRAPH_CONTINUATION,
                currentOffsetPx = 0f,
                targetOffsetPx = -800f,
                pageExtentPx = 800f,
                baseDurationMillis = ReaderPageTurnSpeed.MODERATE.baseDurationMillis,
            ),
        )
        assertEquals(
            140,
            ReaderPageTransitionPolicy.settleDurationMillis(
                ReaderTransitionMode.PARAGRAPH_CONTINUATION,
                currentOffsetPx = -400f,
                targetOffsetPx = -800f,
                pageExtentPx = 800f,
                baseDurationMillis = ReaderPageTurnSpeed.MODERATE.baseDurationMillis,
            ),
        )
        // Small drag cancel retains smooth minimum rebound duration.
        assertEquals(
            ParagraphContinuationPageDelegate.MIN_SETTLE_DURATION_MILLIS,
            ReaderPageTransitionPolicy.settleDurationMillis(
                ReaderTransitionMode.PARAGRAPH_CONTINUATION,
                currentOffsetPx = -40f,
                targetOffsetPx = 0f,
                pageExtentPx = 800f,
                baseDurationMillis = ReaderPageTurnSpeed.MODERATE.baseDurationMillis,
            ),
        )
        assertEquals(
            0,
            ReaderPageTransitionPolicy.settleDurationMillis(
                ReaderTransitionMode.PARAGRAPH_CONTINUATION,
                currentOffsetPx = -800f,
                targetOffsetPx = -800f,
                pageExtentPx = 800f,
                baseDurationMillis = ReaderPageTurnSpeed.MODERATE.baseDurationMillis,
            ),
        )
    }

    @Test
    fun guideAlphaPeaksAtPoint08AndFadesToZero() {
        assertEquals(0f, ParagraphContinuationPageDelegate.guideAlpha(0f), 0.0001f)
        assertEquals(
            ParagraphContinuationPageDelegate.GUIDE_MAX_ALPHA,
            ParagraphContinuationPageDelegate.guideAlpha(ParagraphContinuationPageDelegate.GUIDE_PEAK_FRACTION),
            0.0001f,
        )
        assertTrue(ParagraphContinuationPageDelegate.guideAlpha(0.5f) in 0.001f..ParagraphContinuationPageDelegate.GUIDE_MAX_ALPHA)
        assertEquals(0f, ParagraphContinuationPageDelegate.guideAlpha(1f), 0.0001f)
    }

    @Test
    fun resolveGuideDetectsSameChapterContinuedParagraph() {
        val prev = page(
            chapterIndex = 1,
            pageIndex = 0,
            elements = listOf(
                textElement("前一段", 60f, 120f, 1020f, 170f, paragraphIndex = 2),
                textElement("未说完的段落开头", 60f, 1900f, 1020f, 1950f, paragraphIndex = 3),
            ),
        )
        val next = page(
            chapterIndex = 1,
            pageIndex = 1,
            elements = listOf(
                textElement("接续上页第一行", 60f, 120f, 1020f, 170f, paragraphIndex = 3),
                textElement("接续上页第二行", 60f, 180f, 640f, 230f, paragraphIndex = 3),
                textElement("下一段新开始", 60f, 260f, 1020f, 310f, paragraphIndex = 4),
            ),
        )

        val guide = ParagraphContinuationPageDelegate.resolveGuide(prev, next, density = 1f)
        assertNotNull(guide)
        assertTrue(guide!!.isContinuedParagraph)
        assertEquals(next.id, guide.pageId)
        assertEquals(54f, guide.bounds.left, 0.01f)
        assertEquals(116f, guide.bounds.top, 0.01f)
        assertEquals(1026f, guide.bounds.right, 0.01f)
        assertEquals(234f, guide.bounds.bottom, 0.01f)
    }

    @Test
    fun resolveGuideFallsBackToFirstParagraphWhenNewParagraphOrCrossChapter() {
        val prev = page(
            chapterIndex = 1,
            pageIndex = 0,
            elements = listOf(textElement("完整结束段。", 60f, 1900f, 600f, 1950f, paragraphIndex = 3)),
        )
        val next = page(
            chapterIndex = 1,
            pageIndex = 1,
            elements = listOf(
                textElement("全新第一段", 60f, 120f, 900f, 170f, paragraphIndex = 4),
                textElement("第二段", 60f, 220f, 900f, 270f, paragraphIndex = 5),
            ),
        )

        val guide = ParagraphContinuationPageDelegate.resolveGuide(prev, next, density = 1f)
        assertNotNull(guide)
        assertFalse(guide!!.isContinuedParagraph)
        assertEquals(116f, guide.bounds.top, 0.01f)
        assertEquals(174f, guide.bounds.bottom, 0.01f)

        val nextChapter = page(
            chapterIndex = 2,
            pageIndex = 0,
            elements = listOf(
                textElement("第二章", 60f, 120f, 400f, 180f, paragraphIndex = -1, emphasized = true),
                textElement("正文首段", 60f, 240f, 900f, 290f, paragraphIndex = 0),
            ),
        )
        val crossGuide = ParagraphContinuationPageDelegate.resolveGuide(prev, nextChapter, density = 1f)
        assertNotNull(crossGuide)
        assertFalse(crossGuide!!.isContinuedParagraph)
        assertEquals(236f, crossGuide.bounds.top, 0.01f)
        assertEquals(294f, crossGuide.bounds.bottom, 0.01f)
    }

    @Test
    fun resolveGuideCapsLongParagraphLinesAndIgnoresPlaceholders() {
        val longParagraph = (0 until 8).map { line ->
            val top = 120f + line * 60f
            textElement("长段落第${line}行", 60f, top, 1020f, top + 48f, paragraphIndex = 1)
        }
        val next = page(chapterIndex = 1, pageIndex = 1, elements = longParagraph)
        val guide = ParagraphContinuationPageDelegate.resolveGuide(null, next, density = 1f)
        assertNotNull(guide)
        // Capped at MAX_GUIDE_LINES (4 lines: 0..3 -> bottom of line 3 is 120 + 3*60 + 48 = 348, +4 pad = 352)
        assertEquals(352f, guide!!.bounds.bottom, 0.01f)

        val placeholder = page(chapterIndex = 1, pageIndex = 2, elements = longParagraph, isPlaceholder = true)
        assertNull(ParagraphContinuationPageDelegate.resolveGuide(next, placeholder, density = 1f))
    }
}
