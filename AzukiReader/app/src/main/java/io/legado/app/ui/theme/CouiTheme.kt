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

// ColorOS 16 / 液态亮白玻璃极简风浅色色板
internal val CouiLightBackground = Color(0xFFF4F5F7)
internal val CouiLightSurface = Color(0xFFFFFFFF)
internal val CouiLightSurfaceContainer = Color(0xFFECEEF0)
internal val CouiLightSurfaceContainerHigh = Color(0xFFE4E6EA)
internal val CouiLightSurfaceContainerHighest = Color(0xFFDCDFE4)
internal val CouiLightOnSurface = Color(0xFF111111)
internal val CouiLightOnSurfaceVariant = Color(0xFF8A8A8E)
internal val CouiLightOutline = Color.Black.copy(alpha = 0.08f)
internal val CouiLightOutlineVariant = Color.Black.copy(alpha = 0.06f)

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
internal fun couiDefaultColorScheme(isDark: Boolean): ColorScheme {
    val colors = if (isDark) CouiPresets.Dark else CouiPresets.Light
    val inverse = if (isDark) CouiPresets.Light else CouiPresets.Dark
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    if (!isDark) {
        return base.copy(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            primaryContainer = CouiLightSurfaceContainer,
            onPrimaryContainer = CouiLightOnSurface,
            inversePrimary = inverse.accent,
            secondary = colors.accentOnSurface,
            onSecondary = CouiLightSurface,
            secondaryContainer = CouiLightSurfaceContainer,
            onSecondaryContainer = CouiLightOnSurface,
            tertiary = colors.accentOnSurface,
            onTertiary = colors.onAccent,
            tertiaryContainer = CouiLightSurface,
            onTertiaryContainer = CouiLightOnSurface,
            background = CouiLightBackground,
            onBackground = CouiLightOnSurface,
            surface = CouiLightSurface,
            onSurface = CouiLightOnSurface,
            surfaceVariant = CouiLightSurfaceContainer,
            onSurfaceVariant = CouiLightOnSurfaceVariant,
            surfaceTint = Color.Transparent,
            inverseSurface = inverse.surface,
            inverseOnSurface = inverse.onSurface,
            outline = CouiLightOutline,
            outlineVariant = CouiLightOutlineVariant,
            surfaceBright = CouiLightSurface,
            surfaceDim = CouiLightBackground,
            surfaceContainerLowest = CouiLightSurface,
            surfaceContainerLow = CouiLightSurface,
            surfaceContainer = CouiLightSurfaceContainer,
            surfaceContainerHigh = CouiLightSurfaceContainerHigh,
            surfaceContainerHighest = CouiLightSurfaceContainerHighest,
        )
    }
    return base.copy(
        primary = colors.accent,
        onPrimary = colors.onAccent,
        primaryContainer = colors.container,
        onPrimaryContainer = colors.onSurface,
        inversePrimary = inverse.accent,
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
        outline = colors.onSurfaceVariant.copy(alpha = 0.22f),
        outlineVariant = colors.outlineVariant,
        surfaceBright = colors.container,
        surfaceDim = colors.background,
        surfaceContainerLowest = colors.background,
        surfaceContainerLow = colors.card.compositeOver(colors.background),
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
    val hostScheme = MaterialTheme.colorScheme
    val colors = remember(
        isDark,
        useDefaultColors,
        defaults,
        hostScheme.primary,
        hostScheme.onPrimary,
        hostScheme.background,
        hostScheme.surface,
        hostScheme.surfaceContainerLow,
        hostScheme.surfaceContainer,
        hostScheme.onSurface,
        hostScheme.onSurfaceVariant,
        hostScheme.outlineVariant,
    ) {
        if (useDefaultColors) {
            val preset = if (isDark) CouiPresets.Dark else CouiPresets.Light
            if (!isDark) {
                preset.copy(
                    background = CouiLightBackground,
                    surface = CouiLightSurface,
                    container = CouiLightSurfaceContainer,
                    card = CouiLightSurface,
                    onSurface = CouiLightOnSurface,
                    onSurfaceVariant = CouiLightOnSurfaceVariant,
                    outlineVariant = CouiLightOutline,
                )
            } else {
                // 深色与纯黑模式下，将主背景与容器阶梯同步到原生 COUI 配色，
                // 确保原生 COUI 顶栏、卡片、弹窗在纯黑模式下同样真实呈现 #000000 背景。
                preset.copy(
                    background = hostScheme.background,
                    surface = hostScheme.surface,
                    card = hostScheme.surfaceContainerLow,
                    container = hostScheme.surfaceContainer,
                )
            }
        } else {
            // 非默认 COUI（如「纯白」主题）：将主背景、卡片与强调色精确同步到原生 COUI 组件，
            // 确保开关、标题与卡片彻底去掉默认蓝/灰，呈现纯净极简配色。
            defaults.colorScheme.copy(
                accent = hostScheme.primary,
                onAccent = hostScheme.onPrimary,
                accentOnSurface = hostScheme.primary,
                background = hostScheme.background,
                surface = hostScheme.surface,
                card = hostScheme.surfaceContainer,
                container = hostScheme.surfaceContainer,
                onSurface = hostScheme.onSurface,
                onSurfaceVariant = hostScheme.onSurfaceVariant,
                outlineVariant = hostScheme.outlineVariant,
            )
        }
    }
    CouiTheme(
        darkTheme = isDark,
        colorScheme = colors,
        typography = defaults.typography,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onSurface, content = content)
    }
}
