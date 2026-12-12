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
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.isGlobalGlassBlurActive
import io.legado.app.ui.theme.resolveGlobalGlassBorder
import io.legado.app.ui.theme.resolveGlobalGlassSurfaceColor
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
    backdrop: Backdrop?,
    isBlurEnabled: Boolean,
    isDark: Boolean = LegadoTheme.isDark,
    shadowAlpha: Float = 1f,
): Modifier {
    val flatUi = LocalFlatUiEnabled.current
    val globalGlassActive = isGlobalGlassBlurActive()
    if (flatUi) {
        val surfaceFill = resolveGlobalGlassSurfaceColor(alpha = 1f)
        return this.background(surfaceFill, CircleShape)
    }
    val useGlass = isBlurEnabled || globalGlassActive
    val clampedShadow = shadowAlpha.coerceIn(0f, 1f)
    val shadowColor = Color.Black.copy(
        alpha = (if (!isDark) 0.09f else 0.26f) * clampedShadow
    )
    val specularBorder = if (!isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (useGlass) 0.90f else 0.96f),
                Color.White.copy(alpha = if (useGlass) 0.30f else 0.36f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (useGlass) 0.24f else 0.16f),
                Color.White.copy(alpha = if (useGlass) 0.08f else 0.05f),
            )
        )
    }
    if (useGlass) {
        val userBlurDp = io.legado.app.ui.theme.resolveUserGlassBlurDp(defaultAtSlider8 = 22f)
        val userAlpha = io.legado.app.ui.theme.resolveUserGlassAlpha(
            defaultVideoAlpha = if (!isDark) 0.34f else 0.40f,
            applyBottomBarSliders = true,
        )
        val glassFill = resolveGlobalGlassSurfaceColor(alpha = userAlpha)
        if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return this
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    effects = {
                        if (userBlurDp > 0.5.dp) {
                            vibrancy()
                            blur(userBlurDp.toPx())
                            lens(10.dp.toPx(), 10.dp.toPx())
                        }
                    },
                    highlight = { Highlight.Default },
                    shadow = {
                        Shadow.Default.copy(
                            color = shadowColor,
                        )
                    },
                    onDrawSurface = { drawRect(glassFill) },
                )
                .border(width = 1.dp, brush = specularBorder, shape = CircleShape)
        }
        return this
            .then(
                if (clampedShadow > 0f) {
                    Modifier.shadow(
                        elevation = 9.dp * clampedShadow,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = shadowColor,
                        spotColor = shadowColor,
                    )
                } else Modifier
            )
            .background(glassFill, CircleShape)
            .border(width = 1.dp, brush = specularBorder, shape = CircleShape)
    }
    // 关掉玻璃模糊时：纯白主题用纯净 #FFFFFF，彩色主题自动同步主题色底色
    val solidFill = resolveGlobalGlassSurfaceColor(alpha = 1f)
    val solidBorder = if (!isDark) {
        Color.Black.copy(alpha = 0.06f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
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
        .background(solidFill, CircleShape)
        .border(width = 0.75.dp, color = solidBorder, shape = CircleShape)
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
