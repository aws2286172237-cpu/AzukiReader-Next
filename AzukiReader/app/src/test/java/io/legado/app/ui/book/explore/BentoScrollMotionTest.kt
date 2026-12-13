package io.legado.app.ui.book.explore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class BentoScrollMotionTest {

    @Test
    fun focusZoneRemainsFlatCrispAndFullAlpha() {
        for (fraction in listOf(-0.32f, -0.15f, 0f, 0.2f, 0.32f)) {
            assertEquals(0f, BentoScrollMotion.rotationX(fraction), 0.0001f)
            assertEquals(1f, BentoScrollMotion.scale(fraction), 0.0001f)
            assertEquals(1f, BentoScrollMotion.alpha(fraction), 0.0001f)
        }
    }

    @Test
    fun bottomEntryAndTopExitReachExactEndpointsSmoothly() {
        assertEquals(14f, BentoScrollMotion.rotationX(1f), 0.001f)
        assertEquals(0.90f, BentoScrollMotion.scale(1f), 0.001f)
        assertEquals(0.65f, BentoScrollMotion.alpha(1f), 0.001f)

        assertEquals(-16f, BentoScrollMotion.rotationX(-1f), 0.001f)
        assertEquals(0.86f, BentoScrollMotion.scale(-1f), 0.001f)
        assertEquals(0.42f, BentoScrollMotion.alpha(-1f), 0.001f)

        // Mid-edge values must be clearly visible (not squashed flat)
        assertTrue(BentoScrollMotion.rotationX(0.66f) in 4f..11f)
        assertTrue(BentoScrollMotion.scale(0.66f) in 0.90f..0.97f)
        assertTrue(BentoScrollMotion.alpha(0.66f) in 0.65f..0.90f)

        assertTrue(BentoScrollMotion.rotationX(-0.66f) in -12f..-4f)
        assertTrue(BentoScrollMotion.scale(-0.66f) in 0.86f..0.96f)
        assertTrue(BentoScrollMotion.alpha(-0.66f) in 0.42f..0.82f)
    }

    @Test
    fun viewportFractionMapsTopCenterAndBottomOfVisibleAreaToMinusOneZeroPlusOne() {
        // Visible content area 0..1600, item height 400 (halfItem = 200)
        assertEquals(
            0f,
            BentoScrollMotion.viewportFraction(
                itemOffsetPx = 600,
                itemSizePx = 400,
                visibleStartPx = 0,
                visibleEndPx = 1600,
            ),
            0.0001f,
        )
        assertEquals(
            1f,
            BentoScrollMotion.viewportFraction(
                itemOffsetPx = 1400,
                itemSizePx = 400,
                visibleStartPx = 0,
                visibleEndPx = 1600,
            ),
            0.0001f,
        )
        assertEquals(
            -1f,
            BentoScrollMotion.viewportFraction(
                itemOffsetPx = -200,
                itemSizePx = 400,
                visibleStartPx = 0,
                visibleEndPx = 1600,
            ),
            0.0001f,
        )
    }

    @Test
    fun velocityLagClampsWithin12DpAndDifferentiatesHeroVsSmallWithoutCollision() {
        val density = 3f
        val maxLagPx = BentoScrollMotion.MAX_LAG_DP * density // 36px
        assertEquals(maxLagPx, BentoScrollMotion.lagTargetPx(-100_000f, maxLagPx), 0.001f)
        assertEquals(-maxLagPx, BentoScrollMotion.lagTargetPx(100_000f, maxLagPx), 0.001f)
        assertEquals(0f, BentoScrollMotion.lagTargetPx(0f, maxLagPx), 0.001f)

        val heroY = BentoScrollMotion.cardTranslationY(maxLagPx, BentoScrollMotion.LAG_FACTOR_HERO, maxLagPx)
        val smallY = BentoScrollMotion.cardTranslationY(maxLagPx, BentoScrollMotion.LAG_FACTOR_SMALL, maxLagPx)
        assertTrue(abs(heroY) <= maxLagPx)
        assertTrue(abs(smallY) <= maxLagPx)
        assertTrue(smallY > heroY)
        // Max differential 7.8dp stays strictly below 8dp inter-block gap (24px at 3x density)
        assertTrue(abs(smallY - heroY) < 8f * density)
    }
}
