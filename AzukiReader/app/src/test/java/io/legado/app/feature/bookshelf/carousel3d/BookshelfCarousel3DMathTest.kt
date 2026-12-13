package io.legado.app.feature.bookshelf.carousel3d

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookshelfCarousel3DMathTest {

    @Test
    fun modeAOrbitRingUsesEightCardsMountedOnUpperLeftTiltedRingWithFiveLayerZOrder() {
        val radiusPx = 420f
        val focalPx = 3800f

        val frame = BookshelfCarousel3DMath.computeSortedFrame(
            mode = CarouselMode.ORBIT_RING,
            bookCount = 7,
            scrollProgress = 0f,
            infiniteLoop = true,
            viewportWidthPx = 1080f,
            cardWidthPx = 270f,
            cardSpacingPx = 36f,
            focalLengthPx = focalPx,
        )
        // 严格 8 张贴环照片
        assertEquals(8, frame.size)
        // 全部卡片统一保持往左上倾斜的刚体圆柱倾角（tiltZ = -14°）
        frame.forEach { card ->
            assertEquals(BookshelfCarousel3DMath.ORBIT_TILT_Z_DEG, card.rotationZDeg, 0.001f)
        }

        val front = BookshelfCarousel3DMath.computeOrbitCard(
            slot = 0,
            bookCount = 7,
            scrollProgress = 0f,
            infiniteLoop = true,
            radiusPx = radiusPx,
            focalLengthPx = focalPx,
            ringSlots = 8,
        )
        val back = BookshelfCarousel3DMath.computeOrbitCard(
            slot = 4,
            bookCount = 7,
            scrollProgress = 0f,
            infiniteLoop = true,
            radiusPx = radiusPx,
            focalLengthPx = focalPx,
            ringSlots = 8,
        )

        assertTrue(front.zPx > 0f)
        assertTrue(back.zPx < 0f)
        assertTrue(front.isForeground)
        assertFalse(back.isForeground)
        assertEquals(1.0f, front.scale, 0.001f)
        assertEquals(1.0f, front.alpha, 0.001f)
        assertTrue(back.scale in 0.55f..0.65f)
        assertEquals(0.45f, back.alpha, 0.001f)

        // 严格五层穿插校验：后景卡(<45) < 后轨(45) < 居中大字(50) < 前轨(55) < 前景卡(>=60)
        assertTrue(back.zOrder < 45f)
        assertTrue(front.zOrder >= 60f)

        // 3D 轨道采样与卡片 3D 投影在 θ = 0 处重合
        val ringSamples = BookshelfCarousel3DMath.sampleOrbitRing3D(radiusPx, focalPx, segments = 96)
        assertEquals(front.xPx, ringSamples.first().screenX, 0.01f)
        assertEquals(front.yPx, ringSamples.first().screenY, 0.01f)
        assertEquals(front.zPx, ringSamples.first().zPx, 0.01f)
    }

    @Test
    fun modeBCoverFlowBowsGentlyDownwardWithFiveVisibleCardsAndStretchedEdges() {
        val viewportW = 1080f
        val cardW = viewportW * 0.232f
        val focal = 3800f

        val center = BookshelfCarousel3DMath.computeCoverFlowCard(
            slot = 0,
            bookCount = 7,
            scrollProgress = 0f,
            infiniteLoop = true,
            viewportWidthPx = viewportW,
            cardWidthPx = cardW,
            velocityLeanDeg = 0f,
            focalLengthPx = focal,
        )
        val flank1 = BookshelfCarousel3DMath.computeCoverFlowCard(
            slot = 1,
            bookCount = 7,
            scrollProgress = 0f,
            infiniteLoop = true,
            viewportWidthPx = viewportW,
            cardWidthPx = cardW,
            velocityLeanDeg = 0f,
            focalLengthPx = focal,
        )
        val edge2 = BookshelfCarousel3DMath.computeCoverFlowCard(
            slot = 2,
            bookCount = 7,
            scrollProgress = 0f,
            infiniteLoop = true,
            viewportWidthPx = viewportW,
            cardWidthPx = cardW,
            velocityLeanDeg = 0f,
            focalLengthPx = focal,
        )

        // 圆弧微微往下冒：中心 y 最大（更靠下），向两侧 ±1、±2 平滑上扬
        assertTrue(center.yPx > flank1.yPx)
        assertTrue(flank1.yPx > edge2.yPx)

        // 主次层次与同心唱片弧贴合校验：C 位主推最挺拔，±1 与 ±2 顺着唱片切线自然摆角
        assertTrue(center.scale > flank1.scale)
        assertTrue(flank1.scale > edge2.scale)
        assertEquals(0f, center.rotationZDeg, 0.001f)
        assertTrue(flank1.rotationZDeg < -3f)
        assertTrue(edge2.rotationZDeg < flank1.rotationZDeg)

        // 中 3 张完整在屏幕内，±2 横跨左右边缘各露约一半且有明显横向拉扯 stretchX > 1，且彼此零重叠
        val centerRightEdge = center.xPx + cardW * center.scale * 0.5f
        val flank1LeftEdge = flank1.xPx - cardW * flank1.scale * flank1.stretchX * 0.5f
        val flank1RightEdge = flank1.xPx + cardW * flank1.scale * flank1.stretchX * 0.5f
        val edge2LeftEdge = edge2.xPx - cardW * edge2.scale * edge2.stretchX * 0.5f
        assertTrue("Center hero and ±1 should keep clean sculptural gap", flank1LeftEdge > centerRightEdge)
        assertTrue(flank1RightEdge < viewportW * 0.5f)
        assertTrue("±1 and ±2 should have clean gap without overlapping", edge2LeftEdge > flank1RightEdge)
        assertTrue(edge2LeftEdge < viewportW * 0.5f)
        assertTrue(edge2.xPx + cardW * edge2.scale * edge2.stretchX * 0.5f > viewportW * 0.5f)
        assertEquals(1f, center.stretchX, 0.001f)
        assertTrue(edge2.stretchX > 1.15f)
        // 右翼内收偏航角为负、左翼为正
        assertTrue(flank1.rotationYDeg < 0f)
    }

    @Test
    fun modeCBookWheelKeepsCenterHeroFrontalWithSideGapAndPaperThicknessOnWings() {
        val radiusX = 460f
        val radiusY = 110f
        val focal = 3800f

        val center = BookshelfCarousel3DMath.computeBookWheelCard(
            slot = 0,
            bookCount = 7,
            scrollProgress = 0f,
            infiniteLoop = true,
            radiusXPx = radiusX,
            radiusYPx = radiusY,
            focalLengthPx = focal,
        )
        val right1 = BookshelfCarousel3DMath.computeBookWheelCard(
            slot = 1,
            bookCount = 7,
            scrollProgress = 0f,
            infiniteLoop = true,
            radiusXPx = radiusX,
            radiusYPx = radiusY,
            focalLengthPx = focal,
        )
        val back = BookshelfCarousel3DMath.computeBookWheelCard(
            slot = 9,
            bookCount = 7,
            scrollProgress = 0f,
            infiniteLoop = true,
            radiusXPx = radiusX,
            radiusYPx = radiusY,
            focalLengthPx = focal,
        )

        assertEquals(0f, center.rotationYDeg, 0.001f)
        assertEquals(0f, center.rotationXDeg, 0.001f)
        assertEquals(0f, center.sideThicknessFraction, 0.001f)
        assertTrue(right1.sideThicknessFraction > 0.8f)
        assertTrue("Right wing book should face front-right (+rotationY)", right1.rotationYDeg > 0f)
        assertTrue(center.zPx > right1.zPx)
        assertTrue(right1.zPx > back.zPx)
        // 后弧抬升高于前排（y 更小），且正后方留白淡出（不堵住居中标题与指针）
        assertTrue(back.yPx < center.yPx)
        assertTrue(back.alpha < 0.05f)
    }

    @Test
    fun orbitSpellRingRepeatsShortTitlesWithClearGapsAndSeparators() {
        val shortGlyphs = BookshelfCarousel3DMath.buildOrbitSpellRingGlyphs("捞尸人")
        val separators = shortGlyphs.filter { it.isSeparator }
        val letters = shortGlyphs.filterNot { it.isSeparator }
        // 3 字书名按 360° 重复 5 组，每组 3 字 + 1 颗「✦」星符分隔
        assertEquals(5, separators.size)
        assertEquals(15, letters.size)

        // 检查任意相邻两个字符（包括跨组首尾）都不会粘连重叠，且组间留白明显大于组内字距
        val sorted = shortGlyphs.sortedBy { it.baseAngleRad }
        val innerStep = letters[1].baseAngleRad - letters[0].baseAngleRad
        val sepGap = separators[0].baseAngleRad - letters[2].baseAngleRad
        assertTrue("Group separator gap must clearly exceed intra-word spacing", sepGap > innerStep * 1.15f)
        for (i in 0 until sorted.size - 1) {
            assertTrue(sorted[i + 1].baseAngleRad - sorted[i].baseAngleRad > 0.08f)
        }

        // 长书名洁净截断并重复 2 组，绝不挤在一起
        val longGlyphs = BookshelfCarousel3DMath.buildOrbitSpellRingGlyphs("在俊男美女的教室里如何选出第一名的伴侣")
        assertEquals(2, longGlyphs.count { it.isSeparator })
        assertTrue(longGlyphs.count { !it.isSeparator } <= 20)
    }

    @Test
    fun paintersAlgorithmSortsAllModesStrictlyAscendingByZ() {
        for (mode in CarouselMode.entries) {
            for (progress in listOf(-1.35f, 0f, 0.42f, 2.78f)) {
                val frame = BookshelfCarousel3DMath.computeSortedFrame(
                    mode = mode,
                    bookCount = 7,
                    scrollProgress = progress,
                    infiniteLoop = true,
                    viewportWidthPx = 1080f,
                    cardWidthPx = 280f,
                    cardSpacingPx = 36f,
                    focalLengthPx = 3800f,
                )
                assertTrue(frame.isNotEmpty())
                for (i in 0 until frame.size - 1) {
                    assertTrue(
                        "Painter's Algorithm violated for $mode at progress=$progress",
                        frame[i].zPx <= frame[i + 1].zPx + 0.0001f,
                    )
                }
            }
        }
    }
}
