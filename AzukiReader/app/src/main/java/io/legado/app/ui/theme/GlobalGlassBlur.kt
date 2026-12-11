package io.legado.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.blur.HazeBlurStyle
import io.legado.app.ui.theme.hazeStyle.HazeLegado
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
    val primary = LegadoTheme.colorScheme.primary
    val neutralBase = if (isDark) Color(0xFF1A1A1E) else Color.White
    val tintedBase = if (isNeutralWhiteGlassTheme(appTheme)) {
        neutralBase
    } else {
        lerp(neutralBase, primary, if (isDark) 0.14f else 0.10f)
    }
    return tintedBase.copy(alpha = alpha.coerceIn(0f, 1f))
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
