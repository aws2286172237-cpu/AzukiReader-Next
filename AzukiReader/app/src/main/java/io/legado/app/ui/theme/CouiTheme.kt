package io.legado.app.ui.theme

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.itos.coui.material3.CouiMaterial3Style
import com.itos.coui.theme.CouiPresets
import com.itos.coui.theme.CouiTheme

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
internal fun couiDefaultColorScheme(isDark: Boolean): ColorScheme {
    val colors = if (isDark) CouiPresets.Dark else CouiPresets.Light
    val inverse = if (isDark) CouiPresets.Light else CouiPresets.Dark
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = colors.accent,
        onPrimary = colors.onAccent,
        primaryContainer = colors.container,
        onPrimaryContainer = colors.onSurface,
        inversePrimary = inverse.accent,
        // secondary 过去直接借用 onSurfaceVariant（正文次要文字色），结果次级强调的按钮、
        // 标签全变成一片灰字色。改用 accent 在 surface 上的协调变体，配 surface 作前景。
        secondary = colors.accentOnSurface,
        onSecondary = colors.surface,
        secondaryContainer = colors.container,
        onSecondaryContainer = colors.onSurface,
        tertiary = colors.accentOnSurface,
        onTertiary = colors.onAccent,
        tertiaryContainer = colors.surface,
        onTertiaryContainer = colors.onSurface,
        background = colors.background,
        onBackground = colors.onSurface,
        surface = colors.surface,
        onSurface = colors.onSurface,
        surfaceVariant = colors.container,
        onSurfaceVariant = colors.onSurfaceVariant,
        surfaceTint = Color.Transparent,
        inverseSurface = inverse.surface,
        inverseOnSurface = inverse.onSurface,
        // outline 同理：onSurfaceVariant 是文字色，画成分割线就是一道实心黑线。
        // 弱化成低透明度，才是分割线该有的强度。
        outline = colors.onSurfaceVariant.copy(alpha = 0.22f),
        outlineVariant = colors.outlineVariant,
        surfaceBright = colors.container,
        surfaceDim = colors.background,
        // 恢复层级递进：最低层（浅色纯白卡片）→ 低层 → 容器 → 高层 → 最高层。
        // 原先 Lowest/Container 都等于 background，High/Highest 都等于 container，
        // 中间只剩两档，卡片和页面糊成一块。
        surfaceContainerLowest = if (isDark) colors.background else Color.White,
        surfaceContainerLow = if (isDark) colors.card.compositeOver(colors.background) else Color.White,
        surfaceContainer = colors.background,
        surfaceContainerHigh = colors.container,
        surfaceContainerHighest = colors.container,
    )
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
internal fun ProvideCouiTheme(
    isDark: Boolean,
    useDefaultColors: Boolean = false,
    content: @Composable () -> Unit,
) {
    val style = remember { CouiMaterial3Style() }
    val defaults = style.themeDefaults(isDark)
    val colors = if (useDefaultColors) {
        val preset = if (isDark) CouiPresets.Dark else CouiPresets.Light
        // Keep the native menu and card roles, with the host's optional AMOLED surface.
        preset.copy(surface = MaterialTheme.colorScheme.surface)
    } else {
        defaults.colorScheme
    }
    CouiTheme(
        darkTheme = isDark,
        colorScheme = colors,
        typography = defaults.typography,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onSurface, content = content)
    }
}
