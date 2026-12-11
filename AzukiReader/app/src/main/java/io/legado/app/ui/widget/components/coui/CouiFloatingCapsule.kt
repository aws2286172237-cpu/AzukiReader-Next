package io.legado.app.ui.widget.components.coui

import android.graphics.BlendMode
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.effect.CouiFloatingMaterial
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.CouiFloatingSurface
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.effect.couiFloatingSurface
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiTopAppBarButtonDefaults
import com.kyant.backdrop.Backdrop
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import timber.log.Timber

/**
 * ColorOS 16 / 液态亮白玻璃极简风单层全圆角胶囊材质（主导航胶囊与右侧独立圆形朗读胶囊共用）。
 *
 * 为消除每帧整屏离屏录制与大半径实时模糊导致的滚动掉帧：
 * - 非扁平模式：采用高明度半透明纯白基底（浅色 `White@0.92f`、深色 `#1C1C1E@0.92f`）
 *   + 顶亮底淡 `1.dp` 亮白渐变高光描边 + `8.dp` 柔和弥散浅阴影，单层 [CircleShape] 零重绘开销；
 * - 扁平模式（`LocalFlatUiEnabled`）：完全取消阴影与渐变高光，改为纯色底 + `0.5.dp` 极细边框。
 */
@Composable
internal fun Modifier.couiLiquidGlassCapsule(
    @Suppress("UNUSED_PARAMETER") backdrop: Backdrop?,
    @Suppress("UNUSED_PARAMETER") isBlurEnabled: Boolean,
    isDark: Boolean = LegadoTheme.isDark,
    shadowAlpha: Float = 1f,
): Modifier {
    val flatUi = LocalFlatUiEnabled.current
    val surfaceFill = if (!isDark) {
        if (flatUi) Color.White else Color.White.copy(alpha = 0.92f)
    } else {
        if (flatUi) Color(0xFF1C1C1E) else Color(0xFF1C1C1E).copy(alpha = 0.92f)
    }
    if (flatUi) {
        return this
            .background(surfaceFill, CircleShape)
            .border(
                width = 0.5.dp,
                color = LegadoTheme.colorScheme.outline,
                shape = CircleShape,
            )
    }
    val borderBrush = if (!isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.96f),
                Color.White.copy(alpha = 0.36f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.05f),
            )
        )
    }
    val clampedShadow = shadowAlpha.coerceIn(0f, 1f)
    val shadowColor = Color.Black.copy(
        alpha = (if (!isDark) 0.08f else 0.26f) * clampedShadow
    )
    return this
        .then(
            if (clampedShadow > 0f) {
                Modifier.shadow(
                    elevation = 8.dp * clampedShadow,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = shadowColor,
                    spotColor = shadowColor,
                )
            } else Modifier
        )
        .background(surfaceFill, CircleShape)
        .border(width = 1.dp, brush = borderBrush, shape = CircleShape)
}

internal val LocalCouiFloatingNavigation = staticCompositionLocalOf<CouiFloatingNavigation?> { null }

internal class CouiFloatingNavigation(val backdrop: CouiBackdrop, val renderer: CouiFloatingRenderer)

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
internal fun rememberCouiCapsuleRenderer(): CouiFloatingRenderer? = remember {
    try {
        CouiFloatingRenderer.standalone()
    } catch (error: IllegalArgumentException) {
        Timber.w(error, "COUI floating material is unavailable")
        null
    } catch (error: UnsupportedOperationException) {
        Timber.w(error, "COUI floating material is unavailable")
        null
    }
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
internal fun couiFloatingCapsule(
    backdrop: CouiBackdrop,
    renderer: CouiFloatingRenderer,
    shadowAlpha: Float = 1f,
    /**
     * 叠在 COUI 材料之上、内容之下的遮盖层。
     *
     * COUI 的浮动材料本身是固定半透明的（浅色 firstColor = 0xA3666666 + COLOR_DODGE），
     * 直接用在列表/书架上方时下层文字会整片透上来，和图标叠在一起。这里补一层
     * 高不透明度的纯色底，既保留材料的光泽与描边，又把内容挡干净。
     */
    scrimColor: Color = Color.Transparent,
    scale: (Size) -> Float = { 1f },
): Modifier {
    val dark = CouiTheme.isDark
    val tint = CouiTheme.materialTintFor(dark)
    val contour = LocalCouiContourGlowEnabled.current
    val density = LocalDensity.current.density
    val material = remember(dark, tint) {
        CouiFloatingMaterial(
            firstColor = if (dark) Color(0x80666666) else Color(0xA3666666),
            firstBlendMode = if (dark) BlendMode.OVERLAY else BlendMode.COLOR_DODGE,
            secondColor = if (dark) Color(0xB3262626) else Color(0x80F0F0F0),
            edgeAlpha = if (dark) 0.8f else 0.25f,
            innerGlowAlpha = if (dark) 0.03f else 0.1f,
            themeTint = tint,
        )
    }
    val shadow = remember(dark, density, contour, shadowAlpha) {
        val preset = CouiTopAppBarButtonDefaults.shadow(dark = dark, capsule = true, density = density, contour = contour)
        preset.copy(color = preset.color.copy(alpha = preset.color.alpha * shadowAlpha.coerceIn(0f, 1f)))
    }
    val contentLayer = rememberGraphicsLayer()
    var size by remember { mutableStateOf(Size.Zero) }
    return Modifier
        .onSizeChanged { size = it.toSize() }
        .couiFloatingSurface(
            backdrop = backdrop,
            renderer = renderer,
            material = material,
            shadow = shadow,
            shape = CouiCapsuleShape,
            contentLayer = contentLayer,
            contourGlowEnabled = contour,
            foregroundComposition = true,
        ) {
            val factor = scale(size)
            CouiFloatingSurface(bounds = Rect(Offset.Zero, size), scaleX = factor, scaleY = factor)
        }
        .drawWithContent {
            // 先补遮盖层，再记录前景：顺序反了会把图标一起盖掉。
            if (scrimColor.alpha > 0f) drawRect(scrimColor)
            // COUI composites this foreground after the material, keeping icons and text clear.
            contentLayer.record { this@drawWithContent.drawContent() }
        }
}
