package io.legado.app.ui.theme

import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import dev.chrisbanes.haze.blur.HazeBlurStyle
import io.legado.app.core.designsystem.wenku8.effects.rememberWenku8Effects
import io.legado.app.ui.theme.hazeStyle.HazeLegado
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * 全局透明玻璃模糊（对齐视频里的 ColorOS 16 高明度亮雾玻璃，统一全 App 底栏、按钮、下拉菜单、弹窗与底部面板）。
 *
 * 与「性能与动效」实时联动：
 * - 扁平化开启或「低性能模式」关闭了玻璃效果时自动退回干净实色；
 * - 模糊强度与不透明度 100% 实时读取 `wenku8GlassBlur` 与 `wenku8GlassOpacity`。
 */
@Composable
fun isGlobalGlassBlurActive(): Boolean {
    val effects = rememberWenku8Effects()
    return !LocalFlatUiEnabled.current &&
        LocalAppUiConfiguration.current.theme.globalGlassBlurEnabled &&
        effects.optics
}

internal fun isNeutralWhiteGlassTheme(appTheme: String): Boolean {
    return appTheme == ThemeResolver.APP_THEME_DYNAMIC || // 默认/动态取色：保持纯净默认白玻璃，严禁泛蓝
        appTheme == ThemeResolver.APP_THEME_PURE_WHITE ||
        appTheme == "3" || // 黑白
        appTheme == "4" || // 电子书
        appTheme == "13"   // 透明
}

/**
 * 当前是否处于「默认/中性纯净白底」模式（彻底杜绝 Miuix 未开自定义主题色时把默认蓝混入背景/底栏/按钮）：
 * - Miuix 未开启「自定义主题色」时：无论历史 appTheme 是什么，一律按纯净白处理，严禁发蓝；
 * - 其余引擎：动态默认（"0"）/ 纯白（"14"）/ 黑白 / 电子书 / 透明均为纯净白；
 * - 手动选择任意彩色主题（如暖绿/柠檬/樱粉/自定义等）时返回 false，底栏与右上角按钮自动同步主题色！
 */
@Composable
internal fun isNeutralWhiteSurfaceMode(): Boolean {
    val theme = LocalAppUiConfiguration.current.theme
    val engine = LegadoTheme.composeEngine
    if (engine == ComposeEngine.Miuix && !theme.useMiuixMonet) return true
    return isNeutralWhiteGlassTheme(theme.appTheme)
}

/**
 * 读取「性能与动效 -> 玻璃外观 -> 模糊强度」滑块（`wenku8GlassBlur: 0..24`）：
 * - 滑到 0 时返回 `0.dp`（彻底关闭模糊，立即生效）；
 * - 默认 8f 时映射为视频同款 22.dp 柔焦玻璃，最高 24f 可达 32.dp。
 */
@Composable
fun resolveUserGlassBlurDp(defaultAtSlider8: Float = 22f): Dp {
    val effects = rememberWenku8Effects()
    if (!effects.blur) return 0.dp
    val raw = LocalAppUiConfiguration.current.theme.wenku8GlassBlur.coerceIn(0f, 24f)
    if (raw <= 0.1f) return 0.dp
    val mapped = if (raw <= 8f) {
        (raw / 8f) * defaultAtSlider8
    } else {
        defaultAtSlider8 + ((raw - 8f) / 16f) * (32f - defaultAtSlider8)
    }
    return mapped.coerceIn(0f, 32f).dp
}

/**
 * 读取「性能与动效 -> 玻璃外观 -> 不透明度」滑块（`wenku8GlassOpacity: 0..1`）并叠加底栏透明度设置：
 * - 滑到 0% 时返回 0f（完全通透水晶玻璃，立即生效）；
 * - 默认 87% 时映射为视频同款高通透值 [defaultVideoAlpha]（约 0.34~0.40）；
 * - 滑到 100% 时平滑过渡至 0.94f。
 */
@Composable
fun resolveUserGlassAlpha(
    defaultVideoAlpha: Float = 0.34f,
    applyBottomBarSliders: Boolean = false,
): Float {
    val theme = LocalAppUiConfiguration.current.theme
    val raw = theme.wenku8GlassOpacity.coerceIn(0f, 1f)
    val base = when {
        raw <= 0.005f -> 0f
        raw <= 0.87f -> (raw / 0.87f) * defaultVideoAlpha
        else -> defaultVideoAlpha + ((raw - 0.87f) / 0.13f) * (0.94f - defaultVideoAlpha)
    }
    if (!applyBottomBarSliders) return base.coerceIn(0f, 0.96f)
    val barOpacity = theme.bottomBarOpacity.coerceIn(0, 100) / 100f
    val barBlurAlpha = theme.bottomBarBlurAlpha.coerceIn(0, 100) / 100f
    return (base * barOpacity * barBlurAlpha).coerceIn(0f, 0.96f)
}

@Composable
fun resolveOverlayGlassBlurDp(): Dp {
    val effects = rememberWenku8Effects()
    val theme = LocalAppUiConfiguration.current.theme
    if (!effects.blur || !theme.overlayBlurEnabled) return 0.dp
    return theme.overlayGlassBlur.coerceIn(0f, 32f).dp
}

@Composable
fun resolveOverlayGlassAlpha(
    hasRealBackdropBlur: Boolean,
    isDark: Boolean = LegadoTheme.isDark,
): Float {
    val theme = LocalAppUiConfiguration.current.theme
    val userOpacity = theme.overlayGlassOpacity.coerceIn(0.30f, 1f)
    if (!theme.overlayBlurEnabled || !hasRealBackdropBlur) {
        val floor = if (isDark) 0.84f else 0.86f
        return (floor + (userOpacity - 0.30f) / 0.70f * (0.98f - floor)).coerceIn(0.78f, 0.99f)
    }
    return userOpacity.coerceIn(0.30f, 0.98f)
}

@Composable
fun resolveGlobalGlassSurfaceColor(
    alpha: Float = 0.78f,
): Color {
    val isDark = LegadoTheme.isDark
    val neutralBase = if (isDark) Color(0xFF1C1C1E) else Color.White
    val tintedBase = if (isNeutralWhiteSurfaceMode()) {
        neutralBase
    } else {
        // 彩色主题（如抹茶/暖绿/柠檬/樱粉/天蓝/自定义等）：
        // 直接把当前页面底色与高辨识度的 primaryContainer / surfaceContainerHigh 融合，
        // 让底栏与顶栏按钮在切换主题色后清晰呈现对应主题色调，绝不发死白；
        // 默认动态 / 纯白 / Miuix 未开自定义色则走上方 neutralBase 保持纯净白零泛蓝。
        val pageBg = resolvePageSurfaceBackgroundColor()
        val themeContainer = lerp(
            LegadoTheme.colorScheme.surfaceContainerHigh,
            LegadoTheme.colorScheme.primaryContainer,
            if (isDark) 0.44f else 0.56f,
        )
        lerp(pageBg, themeContainer, if (isDark) 0.65f else 0.72f)
    }
    return tintedBase.copy(alpha = alpha.coerceIn(0f, 1f))
}

/**
 * 全站顶栏圆形按钮与发现页胶囊的统一融色基底：
 * - 默认主题（含 Miuix 未开自定义主题色、Mochi、Material）与纯白主题：纯净亮白/深炭圆钮，绝不异常发蓝；
 * - 手动切换彩色主题色（如暖绿/樱粉等）时：清晰跟随当前主题色融色，不再死白；
 * - 开启「全局透明玻璃模糊」时对齐视频高通透质感，并实时响应「玻璃外观」不透明度滑块。
 */
@Composable
fun resolveThemedControlSurfaceColor(
    scrollProgress: Float = 0f,
    baseLightAlpha: Float = 0.92f,
    baseDarkAlpha: Float = 0.88f,
): Color {
    val isDark = LegadoTheme.isDark
    val p = scrollProgress.coerceIn(0f, 1f)
    val theme = LocalAppUiConfiguration.current.theme
    val globalGlass = isGlobalGlassBlurActive() && theme.topBarBlurEnabled
    val topBarFactor = (theme.topBarOpacity.coerceIn(20, 100) / 100f)
    val hasCustomWallpaper = !LegadoTheme.isEInk && (
        LocalAppBackgroundRendered.current ||
            !theme.backgroundImageLight.isNullOrBlank() ||
            !theme.backgroundImageDark.isNullOrBlank()
    )
    val neutralBase = if (isDark) Color(0xFF262629) else Color.White
    val themedBase = when {
        hasCustomWallpaper -> lerp(neutralBase, LegadoTheme.colorScheme.surfaceContainerHigh, 0.35f)
        isNeutralWhiteSurfaceMode() -> neutralBase
        else -> {
            val pageBg = resolvePageSurfaceBackgroundColor()
            val themeContainer = lerp(
                LegadoTheme.colorScheme.surfaceContainerHigh,
                LegadoTheme.colorScheme.primaryContainer,
                if (isDark) 0.44f else 0.56f,
            )
            lerp(pageBg, themeContainer, if (isDark) 0.65f else 0.72f)
        }
    }
    val glassAlpha = if (globalGlass) {
        resolveUserGlassAlpha(defaultVideoAlpha = if (isDark) 0.34f else 0.36f) * topBarFactor
    } else 0f
    val targetAlpha = when {
        globalGlass -> (glassAlpha * (1f - 0.16f * p)).coerceIn(0f, 0.94f)
        isDark -> ((baseDarkAlpha - 0.52f * p) * topBarFactor).coerceIn(0.20f, 0.96f)
        else -> ((baseLightAlpha - 0.22f * p) * topBarFactor).coerceIn(0.20f, 0.96f)
    }
    val scrollTarget = if (isDark) Color.White else themedBase
    val blendedBase = lerp(themedBase, scrollTarget, p * 0.20f)
    return blendedBase.copy(alpha = targetAlpha)
}

/** 视频同款顶亮底柔的液态玻璃高光描边。 */
@Composable
fun resolveVideoGlassBorderBrush(isDark: Boolean = LegadoTheme.isDark): Brush {
    return if (!isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.90f),
                Color.White.copy(alpha = 0.28f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.08f),
            )
        )
    }
}

@Composable
fun resolveGlobalGlassBorder(): BorderStroke {
    val isDark = LegadoTheme.isDark
    val primary = LegadoTheme.colorScheme.primary
    val baseBorder = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.82f)
    val color = if (isNeutralWhiteSurfaceMode()) {
        baseBorder
    } else {
        lerp(baseBorder, primary.copy(alpha = if (isDark) 0.24f else 0.18f), 0.16f)
    }
    return BorderStroke(0.85.dp, color)
}

/** 检测当前 Dialog 窗口是否支持 Android 12+ 硬件实时跨窗高斯模糊。 */
@Composable
fun isDialogWindowBlurSupported(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val view = LocalView.current
    return remember(view) {
        runCatching {
            val window = (view.parent as? DialogWindowProvider)?.window
            window?.windowManager?.isCrossWindowBlurEnabled == true
        }.getOrDefault(false)
    }
}

/**
 * 统一全站底部面板、弹窗与浮层的「悬浮底栏同款液态玻璃」基底色，100% 实时联动「性能与动效 -> 玻璃外观」：
 * - [hasRealBackdropBlur] 为 true 时：与悬浮底栏完全同源的高通透亮雾玻璃（默认 87% 映射至 ~0.40/0.44，0% 为纯透水晶，100% 为实底）；
 * - [hasRealBackdropBlur] 为 false 时（如滑块拖到 0 或系统关闭跨窗模糊）：自动兜底到可读半透雾面，同时依然随不透明度滑块平滑变化。
 */
@Composable
fun resolveOverlayGlassSurfaceColor(
    hasRealBackdropBlur: Boolean,
    isDark: Boolean = LegadoTheme.isDark,
): Color {
    val alpha = resolveOverlayGlassAlpha(hasRealBackdropBlur = hasRealBackdropBlur, isDark = isDark)
    return resolveGlobalGlassSurfaceColor(alpha = alpha)
}

/** 玻璃底部面板 / 弹窗上方的轻透空气感遮罩，避免黑灰压暗玻璃质感。 */
@Composable
fun resolveOverlayGlassScrimColor(isDark: Boolean = LegadoTheme.isDark): Color {
    return Color.Black.copy(alpha = if (isDark) 0.30f else 0.14f)
}

/** 玻璃面板内部卡片/磁贴底色：全局玻璃开启时使用与底栏一致的通透玻璃气泡，避免生硬纯白实心块。 */
@Composable
fun resolveOverlayGlassTileColor(
    selected: Boolean = false,
    isDark: Boolean = LegadoTheme.isDark,
): Color {
    if (!isGlobalGlassBlurActive()) {
        return if (selected) {
            LegadoTheme.colorScheme.secondaryContainer
        } else {
            LegadoTheme.colorScheme.surfaceContainer
        }
    }
    val userAlpha = resolveUserGlassAlpha(defaultVideoAlpha = if (isDark) 0.34f else 0.40f)
    return if (selected) {
        LegadoTheme.colorScheme.primary.copy(alpha = (0.14f + userAlpha * 0.18f).coerceIn(0.12f, 0.32f))
    } else if (isDark) {
        Color.White.copy(alpha = (0.08f + userAlpha * 0.14f).coerceIn(0.06f, 0.24f))
    } else {
        Color.White.copy(alpha = (0.36f + userAlpha * 0.42f).coerceIn(0.24f, 0.78f))
    }
}

/**
 * 为 Android Dialog 弹窗（底部面板、对话框等）启用 Android 12+ 原生硬件高斯玻璃模糊，
 * 模糊半径直接联动「性能与动效 -> 模糊强度」，与悬浮底栏保持统一液态玻璃观感。
 */
@Composable
fun ApplyDialogWindowGlassBlur(
    enabled: Boolean,
    blurRadiusDp: Dp = resolveOverlayGlassBlurDp(),
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val view = LocalView.current
    val blurPx = with(LocalDensity.current) { blurRadiusDp.toPx().roundToInt().coerceIn(0, 120) }
    DisposableEffect(view, enabled, blurPx) {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (window != null) {
            runCatching {
                val supported = window.windowManager.isCrossWindowBlurEnabled
                if (enabled && supported && blurPx > 0) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    window.setBackgroundBlurRadius(blurPx)
                    window.attributes = window.attributes.apply {
                        blurBehindRadius = (blurPx * 0.85f).roundToInt().coerceIn(1, 100)
                    }
                } else {
                    window.setBackgroundBlurRadius(0)
                    window.attributes = window.attributes.apply {
                        blurBehindRadius = 0
                    }
                    window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }
        onDispose {
            if (window != null && enabled) {
                runCatching {
                    window.setBackgroundBlurRadius(0)
                    window.attributes = window.attributes.apply {
                        blurBehindRadius = 0
                    }
                    window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }
    }
}

/**
 * 为 Compose Popup / DropdownMenu 浮层窗口启用 Android 12+ 原生硬件高斯模糊（与「布局设置」底部面板一致），
 * 同时兼容 DialogWindowProvider 与 WindowManager PopupLayout。
 */
@Composable
fun ApplyPopupWindowGlassBlur(
    enabled: Boolean,
    blurRadiusDp: Dp = resolveOverlayGlassBlurDp(),
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val view = LocalView.current
    val blurPx = with(LocalDensity.current) { blurRadiusDp.toPx().roundToInt().coerceIn(0, 120) }
    DisposableEffect(view, enabled, blurPx) {
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        if (dialogWindow != null) {
            runCatching {
                val supported = dialogWindow.windowManager.isCrossWindowBlurEnabled
                if (enabled && supported && blurPx > 0) {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    dialogWindow.setBackgroundBlurRadius(blurPx)
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = (blurPx * 0.85f).roundToInt().coerceIn(1, 100)
                    }
                } else {
                    dialogWindow.setBackgroundBlurRadius(0)
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = 0
                    }
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        } else {
            val root = view.rootView
            val wm = view.context.getSystemService(WindowManager::class.java)
            val lp = root.layoutParams as? WindowManager.LayoutParams
            if (wm != null && lp != null) {
                runCatching {
                    val supported = wm.isCrossWindowBlurEnabled
                    if (enabled && supported && blurPx > 0) {
                        lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                        lp.blurBehindRadius = (blurPx * 0.85f).roundToInt().coerceIn(1, 100)
                    } else {
                        lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                        lp.blurBehindRadius = 0
                    }
                    wm.updateViewLayout(root, lp)
                }
            }
        }
        onDispose {
            if (dialogWindow != null && enabled) {
                runCatching {
                    dialogWindow.setBackgroundBlurRadius(0)
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = 0
                    }
                    dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                }
            }
        }
    }
}

@Composable
fun rememberGlobalGlassHazeStyle(
    blurRadiusDp: Int = 24,
    tintAlpha: Float = if (LegadoTheme.isDark) 0.64f else 0.66f,
): HazeBlurStyle {
    val solidTint = resolveGlobalGlassSurfaceColor(alpha = 1f)
    return HazeLegado.custom(
        containerColor = solidTint,
        blurRadius = blurRadiusDp,
        blurAlpha = (tintAlpha * 100f).roundToInt().coerceIn(0, 100),
    )
}

/**
 * 扁平化模式（无自定义背景图）下全站顶栏与贴底底栏共用的统一纯色底：
 * 默认/纯白主题浅色为纯净纯白，深色跟随纯黑或统一深炭底；手动选择彩色主题色时同步主题底色。
 */
@Composable
fun resolveFlatBarSurfaceColor(): Color {
    val isDark = LegadoTheme.isDark
    val theme = LocalAppUiConfiguration.current.theme
    return when {
        isDark && theme.isPureBlack -> Color.Black
        isNeutralWhiteSurfaceMode() -> if (!isDark) Color.White else Color(0xFF141416)
        else -> LegadoTheme.colorScheme.background
    }
}

/**
 * 自定义背景图上方的自适应柔和雾化遮罩：
 * 保留壁纸氛围感，同时确保扁平化无卡片状态下的文字、图标与开关 100% 清晰可读。
 */
@Composable
fun resolveWallpaperScrimColor(isDark: Boolean = LegadoTheme.isDark): Color {
    val opacity = LocalAppUiConfiguration.current.theme.backgroundImageScrimOpacity.coerceIn(0, 90)
    if (opacity <= 0) return Color.Transparent
    val base = LegadoTheme.colorScheme.background
    return base.copy(alpha = opacity / 100f)
}

/**
 * 当前页面主体真实底色（与 [AppScaffold] 的 containerColor 100% 同源）：
 * - Miuix 引擎：对应 MiuixTheme.colorScheme.surface；
 * - 其余引擎：对应 LegadoTheme.colorScheme.background。
 * 用于非扁平化静止态顶栏，彻底根除顶栏纯白、下方正文浅灰的色差断层。
 */
@Composable
fun resolvePageSurfaceBackgroundColor(): Color {
    return if (LegadoTheme.composeEngine == ComposeEngine.Miuix) {
        MiuixTheme.colorScheme.surface
    } else {
        LegadoTheme.colorScheme.background
    }
}
