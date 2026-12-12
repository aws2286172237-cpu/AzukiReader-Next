package io.legado.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.blur.HazeBlurStyle
import io.legado.app.ui.theme.hazeStyle.HazeLegado
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * 全局透明玻璃模糊（复用「选择发现书源」同款通透玻璃模糊，统一全 App 下拉菜单、底部面板与浮层）。
 *
 * 与主题色自然融合策略：
 * - 选中「白色」主题色或中性主题色时：纯净透明白/深灰磨砂（0% 偏色，不染底层花哨背景色）；
 * - 选中其他彩色主题色时：在清透玻璃基底上轻轻混入 10%~14% 当前主题主色，使玻璃质感与主题色浑然一体。
 */
@Composable
fun isGlobalGlassBlurActive(): Boolean {
    return !LocalFlatUiEnabled.current && LocalAppUiConfiguration.current.theme.globalGlassBlurEnabled
}

private fun isNeutralWhiteGlassTheme(appTheme: String): Boolean {
    return appTheme == ThemeResolver.APP_THEME_PURE_WHITE ||
        appTheme == "3" || // 黑白
        appTheme == "4" || // 电子书
        appTheme == "13"   // 透明
}

@Composable
fun resolveGlobalGlassSurfaceColor(
    alpha: Float = 0.78f,
): Color {
    val isDark = LegadoTheme.isDark
    val appTheme = LocalAppUiConfiguration.current.theme.appTheme
    val neutralBase = if (isDark) Color(0xFF1A1A1E) else Color.White
    val tintedBase = if (isNeutralWhiteGlassTheme(appTheme)) {
        neutralBase
    } else {
        // 真正融入当前主题色与页面背景色（如抹茶绿/薄荷/樱花粉等），不再发死白
        lerp(
            LegadoTheme.colorScheme.surfaceContainerLow,
            LegadoTheme.colorScheme.primaryContainer,
            if (isDark) 0.28f else 0.34f,
        )
    }
    return tintedBase.copy(alpha = alpha.coerceIn(0f, 1f))
}

/**
 * 全站顶栏圆形按钮与发现页胶囊的统一融色基底：
 * - 纯白主题保持纯净亮白/深炭圆钮；
 * - 彩色主题（如抹茶绿）自动跟随当前页面 surfaceContainer + primaryContainer 融色，不再突出死白圆块；
 * - 开启「全局透明玻璃模糊」或滚动进入暗雾顶栏时自动降低不透明度，呈现清透玻璃质感。
 */
@Composable
fun resolveThemedControlSurfaceColor(
    scrollProgress: Float = 0f,
    baseLightAlpha: Float = 0.90f,
    baseDarkAlpha: Float = 0.88f,
): Color {
    val isDark = LegadoTheme.isDark
    val p = scrollProgress.coerceIn(0f, 1f)
    val globalGlass = isGlobalGlassBlurActive()
    val appTheme = LocalAppUiConfiguration.current.theme.appTheme
    val themedBase = when {
        isNeutralWhiteGlassTheme(appTheme) -> if (isDark) Color(0xFF262629) else Color.White
        isDark -> lerp(LegadoTheme.colorScheme.surfaceContainerHigh, LegadoTheme.colorScheme.primaryContainer, 0.24f)
        else -> lerp(LegadoTheme.colorScheme.surfaceContainerLow, LegadoTheme.colorScheme.primaryContainer, 0.28f)
    }
    val targetAlpha = when {
        globalGlass -> (if (isDark) 0.44f else 0.52f) - 0.14f * p
        isDark -> baseDarkAlpha - 0.56f * p
        else -> baseLightAlpha - 0.24f * p
    }.coerceIn(0.18f, 0.96f)
    val scrollTarget = if (isDark) Color.White else themedBase
    val blendedBase = lerp(themedBase, scrollTarget, p * 0.35f)
    return blendedBase.copy(alpha = targetAlpha)
}

@Composable
fun resolveGlobalGlassBorder(): BorderStroke {
    val isDark = LegadoTheme.isDark
    val appTheme = LocalAppUiConfiguration.current.theme.appTheme
    val primary = LegadoTheme.colorScheme.primary
    val baseBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.72f)
    val color = if (isNeutralWhiteGlassTheme(appTheme)) {
        baseBorder
    } else {
        lerp(baseBorder, primary.copy(alpha = if (isDark) 0.28f else 0.22f), 0.35f)
    }
    return BorderStroke(0.75.dp, color)
}

@Composable
fun rememberGlobalGlassHazeStyle(
    blurRadiusDp: Int = 26,
    tintAlpha: Float = if (LegadoTheme.isDark) 0.74f else 0.76f,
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
 * 浅色模式为纯净纯白（与浅灰内容区形成上下对称呼应），深色模式跟随纯黑或统一深炭底。
 */
@Composable
fun resolveFlatBarSurfaceColor(): Color {
    val isDark = LegadoTheme.isDark
    val theme = LocalAppUiConfiguration.current.theme
    return when {
        isDark && theme.isPureBlack -> Color.Black
        !isNeutralWhiteGlassTheme(theme.appTheme) -> resolveGlobalGlassSurfaceColor(alpha = 1f)
        !isDark -> Color.White
        else -> Color(0xFF141416)
    }
}

/**
 * 自定义背景图上方的自适应柔和雾化遮罩：
 * 保留壁纸氛围感，同时确保扁平化无卡片状态下的文字、图标与开关 100% 清晰可读。
 */
@Composable
fun resolveWallpaperScrimColor(isDark: Boolean = LegadoTheme.isDark): Color {
    val base = LegadoTheme.colorScheme.background
    return base.copy(alpha = if (isDark) 0.65f else 0.72f)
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
