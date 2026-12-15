package io.legado.app.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import io.legado.app.lib.theme.primaryColor
import io.legado.app.ui.theme.ThemeResolver.resolvePaletteStyle
import io.legado.app.ui.theme.colorScheme.AugustColorScheme
import io.legado.app.ui.theme.colorScheme.CarlottaColorScheme
import io.legado.app.ui.theme.colorScheme.ElinkColorScheme
import io.legado.app.ui.theme.colorScheme.GRColorScheme
import io.legado.app.ui.theme.colorScheme.KoharuColorScheme
import io.legado.app.ui.theme.colorScheme.LemonColorScheme
import io.legado.app.ui.theme.colorScheme.MujikaColorScheme
import io.legado.app.ui.theme.colorScheme.PhoebeColorScheme
import io.legado.app.ui.theme.colorScheme.PureWhiteColorScheme
import io.legado.app.ui.theme.colorScheme.SoraColorScheme
import io.legado.app.ui.theme.colorScheme.TransparentColorScheme
import io.legado.app.ui.theme.colorScheme.WHColorScheme
import io.legado.app.ui.theme.colorScheme.YuukaColorScheme

object ThemeEngine {

    private val predefinedColorSchemes: Map<AppThemeMode, BaseColorScheme> = mapOf(
        AppThemeMode.Wenku8 to io.legado.app.core.designsystem.wenku8.Wenku8Design,
        AppThemeMode.Signal to SignalDesign,
        AppThemeMode.GR to GRColorScheme,
        AppThemeMode.Lemon to LemonColorScheme,
        AppThemeMode.WH to WHColorScheme,
        AppThemeMode.Elink to ElinkColorScheme,
        AppThemeMode.Sora to SoraColorScheme,
        AppThemeMode.August to AugustColorScheme,
        AppThemeMode.Carlotta to CarlottaColorScheme,
        AppThemeMode.Koharu to KoharuColorScheme,
        AppThemeMode.Yuuka to YuukaColorScheme,
        AppThemeMode.Phoebe to PhoebeColorScheme,
        AppThemeMode.Mujika to MujikaColorScheme,
        AppThemeMode.Transparent to TransparentColorScheme,
        AppThemeMode.PureWhite to PureWhiteColorScheme,
    )

    fun getColorScheme(
        context: Context,
        mode: AppThemeMode,
        darkTheme: Boolean,
        isAmoled: Boolean,
        paletteStyle: String?,
        materialVersion: String? = null,
        forceOpaque: Boolean = false,
        customSeedColor: Int? = null,
        customContrast: String? = null,
        composeEngine: ComposeEngine = ComposeEngine.Material,
    ): ColorScheme {
        val resolvedMode = resolveMode(mode = mode, forceOpaque = forceOpaque)
        // COUI 引擎仅在默认动态主题（Dynamic）下使用原生中性色板；
        // 当用户显式切换了「纯白」或任意彩色主题色时，真实生效对应主题配色，确保底栏与整站同步变色。
        val baseColorScheme = if (
            composeEngine == ComposeEngine.Coui &&
            ThemeResolver.isCouiSupported() &&
            resolvedMode == AppThemeMode.Dynamic
        ) {
            couiDefaultColorScheme(darkTheme)
        } else {
            resolveBaseColorScheme(
                context = context,
                mode = resolvedMode,
                darkTheme = darkTheme,
                paletteStyle = paletteStyle,
                materialVersion = materialVersion,
                customSeedColor = customSeedColor,
                customContrast = customContrast,
            )
        }

        return baseColorScheme
            .applyAmoledIfNeeded(darkTheme = darkTheme, isAmoled = isAmoled)
            .applyTransparentIfNeeded(mode = resolvedMode, forceOpaque = forceOpaque)
    }

    private fun resolveMode(
        mode: AppThemeMode,
        forceOpaque: Boolean
    ): AppThemeMode {
        return if (forceOpaque && mode == AppThemeMode.Transparent) {
            AppThemeMode.WH
        } else {
            mode
        }
    }

    private fun resolveBaseColorScheme(
        context: Context,
        mode: AppThemeMode,
        darkTheme: Boolean,
        paletteStyle: String?,
        materialVersion: String?,
        customSeedColor: Int?,
        customContrast: String?,
    ): ColorScheme {
        if (mode == AppThemeMode.Dynamic) {
            return resolveDynamicColorScheme(context = context, darkTheme = darkTheme)
        }
        if (mode == AppThemeMode.Custom) {
            return resolveCustomColorScheme(
                seedColor = customSeedColor ?: context.primaryColor,
                darkTheme = darkTheme,
                paletteStyle = paletteStyle,
                materialVersion = materialVersion,
                customContrast = customContrast,
            )
        }
        return (predefinedColorSchemes[mode] ?: GRColorScheme).getColorScheme(darkTheme)
    }

    private fun resolveDynamicColorScheme(
        context: Context,
        darkTheme: Boolean
    ): ColorScheme {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return GRColorScheme.getColorScheme(darkTheme)
        }
        return if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }

    private fun resolveCustomColorScheme(
        seedColor: Int,
        darkTheme: Boolean,
        paletteStyle: String?,
        materialVersion: String?,
        customContrast: String?,
    ): ColorScheme {
        val style = resolvePaletteStyle(paletteStyle)
        val colorSpec = ThemeResolver.resolveColorSpecFromMaterialVersion(materialVersion)
        return CustomColorScheme(
            seed = seedColor,
            style = style,
            colorSpec = colorSpec,
            contrastLevel = ThemeResolver.resolveContrastLevel(
                customContrast ?: "Default"
            ),
        ).getColorScheme(darkTheme)
    }

    /**
     * 纯黑深色模式。
     *
     * 这里必须把**整条容器阶梯**一起覆盖，不能只改 surface/background：
     * 卡片、弹层、菜单读的是 surfaceContainer*，留下一档深灰就会在纯黑页面上
     * 露出一块突兀的浅色块。所以把五档都锚到 #0A0A0A~#242424，
     * 保证「纯黑页面 + 仍可分辨的卡片层次」。
     */
    internal fun ColorScheme.applyAmoledIfNeeded(
        darkTheme: Boolean,
        isAmoled: Boolean
    ): ColorScheme {
        if (!darkTheme || !isAmoled) return this
        return copy(
            surface = Color.Black,
            background = Color.Black,
            surfaceDim = Color.Black,
            surfaceBright = Color(0xFF242424),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0A),
            surfaceContainer = Color(0xFF121212),
            surfaceContainerHigh = Color(0xFF1A1A1A),
            surfaceContainerHighest = Color(0xFF242424),
        )
    }

    private fun ColorScheme.applyTransparentIfNeeded(
        mode: AppThemeMode,
        forceOpaque: Boolean
    ): ColorScheme {
        if (forceOpaque || mode != AppThemeMode.Transparent) return this
        return copy(
            surface = Color.Transparent,
            background = Color.Transparent,
            surfaceContainerLow = Color.Transparent,
            surfaceContainer = Color.Transparent,
        )
    }
}
