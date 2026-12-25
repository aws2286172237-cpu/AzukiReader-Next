package io.legado.app.ui.theme

import android.content.Context
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme as darkMiuixMaterialScheme
import androidx.compose.material3.lightColorScheme as lightMiuixMaterialScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.legado.app.domain.model.settings.customColors
import io.legado.app.core.designsystem.wenku8.Wenku8Design
import ui.feice.mochi.basic.mochiSheetBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import io.legado.app.ui.widget.components.AppGlassOverlayLayer
import io.legado.app.ui.widget.components.AppGlassOverlayState
import io.legado.app.ui.widget.components.LocalAppGlassOverlay
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme
import top.yukonga.miuix.kmp.theme.defaultTextStyles
import java.io.File

private fun buildMiuixLightColors(isPureWhiteTheme: Boolean): top.yukonga.miuix.kmp.theme.Colors {
    val base = miuixLightColorScheme()
    if (!isPureWhiteTheme) return base
    return base.copy(
        primary = Color(0xFF1C1C1E),
        onPrimary = Color.White,
        primaryVariant = Color(0xFF2C2C2E),
        onPrimaryVariant = Color.White,
        disabledPrimary = Color(0xFFD4D4D8),
        disabledOnPrimary = Color(0xFF8E8E93),
        disabledPrimaryButton = Color(0xFFE5E5EA),
        disabledOnPrimaryButton = Color(0xFF8E8E93),
        disabledPrimarySlider = Color(0xFFD4D4D8),
        primaryContainer = Color(0xFFEBEBED),
        onPrimaryContainer = Color(0xFF111113),
        secondary = Color(0xFF52525B),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF0F0F2),
        onSecondaryContainer = Color(0xFF1C1C1E),
        tertiaryContainer = Color(0xFFF5F5F7),
        onTertiaryContainer = Color(0xFF1C1C1E),
        background = Color(0xFFF5F5F7),
        onBackground = Color(0xFF111113),
        onBackgroundVariant = Color(0xFF6E6E73),
        surface = Color(0xFFF5F5F7),
        onSurface = Color(0xFF111113),
        surfaceVariant = Color(0xFFEEEEF1),
        onSurfaceSecondary = Color(0xFF6E6E73),
        onSurfaceVariantSummary = Color(0xFF6E6E73),
        onSurfaceVariantActions = Color(0xFF1C1C1E),
        surfaceContainer = Color.White,
        onSurfaceContainer = Color(0xFF111113),
        onSurfaceContainerVariant = Color(0xFF6E6E73),
        surfaceContainerHigh = Color(0xFFF8F8FA),
        onSurfaceContainerHigh = Color(0xFF111113),
        surfaceContainerHighest = Color(0xFFEEEEF1),
        onSurfaceContainerHighest = Color(0xFF111113),
        outline = Color(0xFFD8D8DD),
        dividerLine = Color(0xFFE5E5EA),
    )
}

private fun buildMiuixDarkColors(
    pureBlack: Boolean,
    isPureWhiteTheme: Boolean,
): top.yukonga.miuix.kmp.theme.Colors {
    val base = miuixDarkColorScheme()
    val withPureBlack = if (!pureBlack) base else base.copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceContainer = Color(0xFF121212),
        surfaceContainerHigh = Color(0xFF1C1C1C),
        surfaceContainerHighest = Color(0xFF242424),
    )
    if (!isPureWhiteTheme) return withPureBlack
    return withPureBlack.copy(
        primary = Color(0xFFF4F4F5),
        onPrimary = Color(0xFF111113),
        primaryVariant = Color(0xFFE4E4E7),
        onPrimaryVariant = Color(0xFF111113),
        primaryContainer = Color(0xFF27272A),
        onPrimaryContainer = Color(0xFFFAFAFA),
        secondary = Color(0xFFA1A1AA),
        secondaryContainer = Color(0xFF27272A),
        onSecondaryContainer = Color(0xFFE4E4E7),
    )
}

@Composable
fun rememberCustomFont(fontPath: String?): FontFamily? {
    val context = LocalContext.current.applicationContext
    val path = fontPath?.takeIf(String::isNotBlank)
    val cachedFont = remember(path) {
        path?.let { synchronized(customFontCache) { customFontCache.get(it) } }
    }
    // 加载结果跨 path 保留：切换字体时旧字体一直用到新字体就位，
    // 中途不回落默认字体。
    var loadedFont by remember(context) { mutableStateOf<FontFamily?>(null) }
    LaunchedEffect(path, context) {
        if (path == null || cachedFont != null) return@LaunchedEffect
        loadedFont = withContext(Dispatchers.IO) {
            loadCustomFont(context, path)?.also { family ->
                // Font(File) 是 Blocking 加载策略：首次 resolve 同步读盘，且发生在
                // 文本布局线程。加载期在 IO 线程预热（Font 实例内部缓存构建好的
                // Typeface），冷启动/切换字体的首帧布局不再读盘；失败不抛出，
                // 届时组合内解析回落默认字体（与缺失字体同一兜底）
                runCatching { createFontFamilyResolver(context).preload(family) }
                synchronized(customFontCache) { customFontCache.put(path, family) }
            }
        }
    }
    // path 为空即"清除"，必须当帧生效，不能受 loadedFont 影响。
    return if (path == null) null else cachedFont ?: loadedFont
}

private val customFontCache = LruCache<String, FontFamily>(4)

// FontFamily(typeface) 对所有字重请求原样返回该 Typeface（LoadedFontFamily
// 不进 FontList 的 synthesizeTypeface 合成路径），Bold 样式会静默降为
// Regular；包成单 Normal 声明的 FontList 后，Bold 请求经 Typeface.create
// 合成假粗——与平台默认字体（FontFamily.Default）的加粗渲染同机制。
// internal 供单测锚定 FontList 构造形态
internal fun loadCustomFont(context: Context, fontPath: String): FontFamily? =
    runCatching {
        val uri = Uri.parse(fontPath)
        val fontFile = if (uri.scheme == "content") {
            // Font(fileDescriptor) 的实际读取在 Compose 解析期（懒加载），use
            // 关闭后的 PFD 会加载失败；历史 content:// 值复制到缓存文件走稳定
            // 的懒加载路径（现行选择流程 appFontPath 恒为 AppFontStore 拷贝
            // 的纯路径，不进本分支）
            val target = File(context.cacheDir, "appfont-${uri.hashCode()}.ttf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { input.copyTo(it) }
            } ?: return@runCatching null
            target
        } else {
            // 缺失文件回退 null（走系统默认字体）：Font(File) 构造不读盘，
            // 不在此拦截会把失败推迟到布局期
            uri.path?.let(::File)?.takeIf { it.isFile } ?: return@runCatching null
        }
        FontFamily(Font(fontFile))
    }.getOrNull()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MiuixThemeWrapper(
    themeColors: LegadoThemeMode,
    customFontFamily: FontFamily?,
    applyBackground: Boolean = true,
    content: @Composable () -> Unit
) {
    val configuration = LocalAppUiConfiguration.current
    val themeSettings = configuration.theme
    val isPureWhiteTheme = themeSettings.appTheme == ThemeResolver.APP_THEME_PURE_WHITE
    val useMiuixMonet = themeSettings.useMiuixMonet && !isPureWhiteTheme
    val paletteStyleValue = themeSettings.paletteStyle
    val materialVersion = themeSettings.materialVersion
    val darkTheme = themeColors.isDark

    // AppTheme has already resolved system mode to an explicit light/dark value.
    // Do not pass System/MonetSystem to Miuix here: MainActivity handles uiMode
    // changes without recreation, so Miuix must not read a second, stale system mode.
    // Miuix only applies keyColor in Monet modes. Keep its built-in Light/Dark
    // palette until the user explicitly enables useMiuixMonet.
    val miuixColorSchemeMode = remember(darkTheme, useMiuixMonet) {
        when {
            useMiuixMonet && darkTheme -> ColorSchemeMode.MonetDark
            useMiuixMonet -> ColorSchemeMode.MonetLight
            darkTheme -> ColorSchemeMode.Dark
            else -> ColorSchemeMode.Light
        }
    }
    val miuixPaletteStyle = remember(paletteStyleValue) {
        ThemeResolver.resolveMiuixPaletteStyle(paletteStyleValue)
    }
    val miuixColorSpec = remember(materialVersion, paletteStyleValue) {
        ThemeResolver.resolveMiuixColorSpec(materialVersion, paletteStyleValue)
    }

    val keyColor = themeColors.seedColor

    // 「纯黑深色模式」与「纯白主题」在 Miuix 上必须从 ThemeController 这一层就吃进去。
    val pureBlack = themeSettings.isPureBlack && darkTheme
    val miuixLightColors = remember(isPureWhiteTheme) {
        buildMiuixLightColors(isPureWhiteTheme)
    }
    val miuixDarkColors = remember(pureBlack, isPureWhiteTheme) {
        buildMiuixDarkColors(pureBlack, isPureWhiteTheme)
    }

    val controller = remember(
        miuixColorSchemeMode,
        useMiuixMonet,
        keyColor,
        miuixPaletteStyle,
        miuixColorSpec,
        darkTheme,
        miuixLightColors,
        miuixDarkColors,
    ) {
        if (useMiuixMonet) {
            ThemeController(
                colorSchemeMode = miuixColorSchemeMode,
                lightColors = miuixLightColors,
                darkColors = miuixDarkColors,
                keyColor = keyColor,
                paletteStyle = miuixPaletteStyle,
                colorSpec = miuixColorSpec,
                isDark = darkTheme
            )
        } else {
            ThemeController(
                colorSchemeMode = miuixColorSchemeMode,
                lightColors = miuixLightColors,
                darkColors = miuixDarkColors,
                isDark = darkTheme
            )
        }
    }

    val miuixTextStyles = remember(customFontFamily) {
        defaultTextStyles()
            .withFont(customFontFamily)
            .withMaterialLineHeights()
    }

    MiuixTheme(
        controller = controller,
        textStyles = miuixTextStyles,
    ) {
        val miuixStyles = MiuixTheme.textStyles
        val legadoTypography = remember(miuixStyles, customFontFamily) {
            miuixStylesToM3Typography(miuixStyles)
                .toLegadoTypography()
                .withFont(customFontFamily)
        }

        val miuixColorScheme = MiuixTheme.colorScheme
        val customColors = themeSettings.customColors(darkTheme)
        val isDeepPersonalizationActive =
            themeSettings.appTheme == "12" && themeSettings.enableDeepPersonalization
        // MiuixTheme keeps one Colors instance and updates its state-backed fields in place.
        // 按关键槽位色值与配置维度做 remember 缓存：既能在深浅色/纯黑切换时立即更新，
        // 又避免无关重组时重复分配 50+ 槽位对象引发全树重组。
        val mappedColorScheme = remember(
            miuixColorScheme.primary,
            miuixColorScheme.background,
            miuixColorScheme.surface,
            miuixColorScheme.onSurface,
            miuixColorScheme.surfaceContainer,
            darkTheme,
            pureBlack,
            isPureWhiteTheme,
            isDeepPersonalizationActive,
            customColors,
            themeSettings.bookInfoInputColor,
        ) {
            val customBgColor = if (isDeepPersonalizationActive && customColors.background != 0) {
                Color(customColors.background)
            } else {
                miuixColorScheme.surface
            }
            val customFontColor = if (isDeepPersonalizationActive && customColors.primaryText != 0) {
                Color(customColors.primaryText)
            } else {
                miuixColorScheme.onSurface
            }

            LegadoColorScheme(
                primary = miuixColorScheme.primary,
                onPrimary = miuixColorScheme.onPrimary,
                primaryContainer = miuixColorScheme.primaryContainer,
                onPrimaryContainer = miuixColorScheme.onPrimaryContainer,
                inversePrimary = miuixColorScheme.primaryVariant,

                secondary = miuixColorScheme.secondary,
                onSecondary = miuixColorScheme.onSecondary,
                secondaryContainer = miuixColorScheme.secondaryContainer,
                onSecondaryContainer = miuixColorScheme.onSecondaryContainer,

                tertiary = miuixColorScheme.primary,
                onTertiary = miuixColorScheme.onPrimary,
                tertiaryContainer = miuixColorScheme.primaryContainer,
                onTertiaryContainer = miuixColorScheme.primaryVariant,

                background = if (pureBlack) Color.Black else customBgColor,
                onBackground = customFontColor,

                surface = if (pureBlack) Color.Black else miuixColorScheme.surface,
                onSurface = customFontColor,
                surfaceVariant = miuixColorScheme.surfaceVariant,
                onSurfaceVariant = customFontColor,
                surfaceTint = miuixColorScheme.primary,
                inverseSurface = miuixColorScheme.onSurface,
                inverseOnSurface = miuixColorScheme.surface,

                error = miuixColorScheme.error,
                onError = miuixColorScheme.onError,
                errorContainer = miuixColorScheme.errorContainer,
                onErrorContainer = miuixColorScheme.onErrorContainer,

                outline = miuixColorScheme.outline,
                outlineVariant = miuixColorScheme.secondary.copy(alpha = 0.32f),
                scrim = miuixColorScheme.windowDimming,

                surfaceBright = if (pureBlack) Color(0xFF1C1C1C) else miuixColorScheme.surface,
                surfaceDim = if (pureBlack) Color.Black else miuixColorScheme.background,
                surfaceContainer = when {
                    pureBlack -> Color(0xFF161616)
                    darkTheme -> miuixColorScheme.surfaceContainer
                    else -> miuixColorScheme.surface
                },
                surfaceContainerHigh = if (pureBlack) Color(0xFF1C1C1C) else miuixColorScheme.surfaceContainerHigh,
                surfaceContainerHighest = if (pureBlack) Color(0xFF242424) else miuixColorScheme.surfaceContainerHighest,
                // 浅色下低层容器必须是纯白，否则「灰蓝底 + 灰蓝卡片」叠在一起没有层级，
                // 页面看起来像一整块脏灰。深色保持 Miuix 自带的分层。
                // 纯黑时用 #121212 一档，卡片和纯黑页面之间仍留一层可见的层次。
                surfaceContainerLow = when {
                    pureBlack -> Color(0xFF121212)
                    darkTheme -> miuixColorScheme.surfaceContainer
                    else -> Color.White
                },
                surfaceContainerLowest = when {
                    pureBlack -> Color.Black
                    darkTheme -> miuixColorScheme.background
                    else -> Color.White
                },

                primaryFixed = miuixColorScheme.primaryContainer,
                primaryFixedDim = miuixColorScheme.primary,
                onPrimaryFixed = miuixColorScheme.onPrimaryContainer,
                onPrimaryFixedVariant = miuixColorScheme.onPrimary,
                secondaryFixed = miuixColorScheme.secondaryContainer,
                secondaryFixedDim = miuixColorScheme.secondary,
                onSecondaryFixed = miuixColorScheme.onSecondaryContainer,
                onSecondaryFixedVariant = miuixColorScheme.onSecondary,
                tertiaryFixed = miuixColorScheme.tertiaryContainer,
                tertiaryFixedDim = miuixColorScheme.tertiaryContainerVariant,
                onTertiaryFixed = miuixColorScheme.onTertiaryContainer,
                onTertiaryFixedVariant = miuixColorScheme.onTertiaryContainer,

                // 卡片容器同理：浅色必须是纯白，才和浅灰页面底色分出层次。
                // 纯黑时用 #161616，避免卡片直接塌进纯黑背景里看不出边界。
                cardContainer = when {
                    pureBlack -> Color(0xFF161616)
                    darkTheme -> miuixColorScheme.surfaceContainer
                    isPureWhiteTheme -> Color.White
                    else -> Color.White
                },
                onCardContainer = miuixColorScheme.onSurface,
                onSheetContent = miuixColorScheme.surface.copy(alpha = 0.5f),
                cardPrimaryContainer = miuixColorScheme.primary.copy(alpha = 0.1f)
                    .compositeOver(miuixColorScheme.surface),
                surfaceInput = if (themeSettings.bookInfoInputColor != 0) {
                    Color(themeSettings.bookInfoInputColor)
                } else {
                    Color.Unspecified
                }
            )
        }

        val flatUi = LocalFlatUiEnabled.current
        val glassOverlay = if (!flatUi && themeSettings.useHyperOs4Components && applyBackground &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            remember { AppGlassOverlayState() }
        } else null

        // Miuix 分支此前**从不提供 MaterialTheme**。
        // 全 App 有大量组件读 MaterialTheme.colorScheme.*（顶栏、阅读页菜单标题栏、
        // 3D 书壳的 paper/ink/line 等）；在 Miuix 引擎下它们会静默回落到 Material3
        // 默认的浅色方案（#FFFBFE 一类近纯白），
        // 于是深色主题下顶栏是一条白带、阅读页标题栏上方出现一大块纯白。
        // 这里用同一份映射结果补一个 MaterialTheme，让这些读取点拿到正确深浅色。
        val materialScheme = remember(mappedColorScheme, darkTheme) {
            val base = if (darkTheme) darkMiuixMaterialScheme() else lightMiuixMaterialScheme()
            base.copy(
                primary = mappedColorScheme.primary,
                onPrimary = mappedColorScheme.onPrimary,
                primaryContainer = mappedColorScheme.primaryContainer,
                onPrimaryContainer = mappedColorScheme.onPrimaryContainer,
                secondary = mappedColorScheme.secondary,
                onSecondary = mappedColorScheme.onSecondary,
                secondaryContainer = mappedColorScheme.secondaryContainer,
                onSecondaryContainer = mappedColorScheme.onSecondaryContainer,
                tertiary = mappedColorScheme.tertiary,
                onTertiary = mappedColorScheme.onTertiary,
                background = mappedColorScheme.background,
                onBackground = mappedColorScheme.onBackground,
                surface = mappedColorScheme.surface,
                onSurface = mappedColorScheme.onSurface,
                surfaceVariant = mappedColorScheme.surfaceVariant,
                onSurfaceVariant = mappedColorScheme.onSurfaceVariant,
                surfaceTint = mappedColorScheme.surfaceTint,
                inverseSurface = mappedColorScheme.inverseSurface,
                inverseOnSurface = mappedColorScheme.inverseOnSurface,
                error = mappedColorScheme.error,
                onError = mappedColorScheme.onError,
                errorContainer = mappedColorScheme.errorContainer,
                onErrorContainer = mappedColorScheme.onErrorContainer,
                outline = mappedColorScheme.outline,
                outlineVariant = mappedColorScheme.outlineVariant,
                scrim = mappedColorScheme.scrim,
                surfaceBright = mappedColorScheme.surfaceBright,
                surfaceDim = mappedColorScheme.surfaceDim,
                surfaceContainer = mappedColorScheme.surfaceContainer,
                surfaceContainerHigh = mappedColorScheme.surfaceContainerHigh,
                surfaceContainerHighest = mappedColorScheme.surfaceContainerHighest,
                surfaceContainerLow = mappedColorScheme.surfaceContainerLow,
                surfaceContainerLowest = mappedColorScheme.surfaceContainerLowest,
            )
        }
        MaterialTheme(colorScheme = materialScheme) {
            CompositionLocalProvider(
                LocalLegadoTypography provides legadoTypography,
                LocalLegadoColorScheme provides mappedColorScheme,
                // Theme wrapper does NOT mount a MiuixScaffold / MiuixPopupHost; only AppScaffold does.
                // Leaving this false prevents non-scaffold screens (like ReadBookRouteScreen) from
                // dispatching OverlayBottomSheet into a non-existent root popup host.
                LocalHasMiuixPopupHost provides false,
                LocalMiuixBarBackdrop provides glassOverlay?.backdrop,
                LocalAppGlassOverlay provides glassOverlay,
            ) {
                Box(Modifier.fillMaxSize()) {
                    AppBackground(darkTheme = darkTheme, enabled = applyBackground) {
                        content()
                    }
                    // Menus opened inside a native sheet or dialog must draw above that surface.
                    if (glassOverlay != null) {
                        AppGlassOverlayLayer(glassOverlay)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialThemeWrapper(
    themeColors: LegadoThemeMode,
    customFontFamily: FontFamily?,
    applyBackground: Boolean = true,
    content: @Composable () -> Unit
) {
    val themeSettings = LocalAppUiConfiguration.current.theme
    val darkTheme = themeColors.isDark
    val colorScheme = themeColors.colorScheme
    val isWenku8 = themeSettings.appTheme == Wenku8Design.ThemeValue
    val isSignal = LegadoTheme.isSignal
    val isEInk = themeSettings.appTheme == ThemeResolver.APP_THEME_EINK && !isSignal

    val materialTypography = remember(customFontFamily, isWenku8) {
        val base = Typography()
        if (customFontFamily != null) {
            base.copy(
                headlineLarge = base.headlineLarge.copy(fontFamily = customFontFamily),
                headlineMedium = base.headlineMedium.copy(fontFamily = customFontFamily),
                headlineSmall = base.headlineSmall.copy(fontFamily = customFontFamily),
                titleLarge = base.titleLarge.copy(fontFamily = customFontFamily),
                titleMedium = base.titleMedium.copy(fontFamily = customFontFamily),
                titleSmall = base.titleSmall.copy(fontFamily = customFontFamily),
                bodyLarge = base.bodyLarge.copy(fontFamily = customFontFamily),
                bodyMedium = base.bodyMedium.copy(fontFamily = customFontFamily),
                bodySmall = base.bodySmall.copy(fontFamily = customFontFamily),
                labelLarge = base.labelLarge.copy(fontFamily = customFontFamily),
                labelMedium = base.labelMedium.copy(fontFamily = customFontFamily),
                labelSmall = base.labelSmall.copy(fontFamily = customFontFamily)
            )
        } else {
            base
        }
    }

    val resolvedTypography = remember(materialTypography, isWenku8, isSignal, isEInk, customFontFamily) {
        when {
            isWenku8 -> Wenku8Design.typography(materialTypography, customFontFamily)
            isSignal -> SignalDesign.typography(materialTypography)
            isEInk -> EinkDesign.typography(materialTypography)
            else -> materialTypography
        }
    }
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        typography = resolvedTypography,
        motionScheme = if (isWenku8) io.legado.app.core.designsystem.wenku8.effects.Wenku8MotionScheme else MotionScheme.expressive(),
        shapes = when {
            isWenku8 -> Wenku8Design.shapes
            isSignal -> SignalDesign.shapes
            isEInk -> EinkDesign.shapes
            else -> Shapes()
        }
    ) {
        val legadoTypography = remember(resolvedTypography, customFontFamily) {
            resolvedTypography.toLegadoTypography().withFont(customFontFamily)
        }
        val surfaceInput = themeSettings.bookInfoInputColor
            .takeIf { it != 0 }
            ?.let(::Color)
            ?: Color.Unspecified
        val semanticColors = remember(colorScheme, surfaceInput) {
            colorScheme.toLegadoColorScheme(
                customBgColor = colorScheme.background,
                customFontColor = colorScheme.onSurface,
                customTopBarColor = colorScheme.surface,
                customNavBarColor = colorScheme.surface,
                surfaceInput = surfaceInput,
            )
        }

        CompositionLocalProvider(
            LocalLegadoTypography provides legadoTypography,
            LocalLegadoColorScheme provides semanticColors
        ) {
            AppBackground(darkTheme = darkTheme, enabled = applyBackground) { content() }
        }
    }
}

/**
 * 全引擎单一稳定主题宿主：
 *
 * 将 Miuix / Material3 / COUI / Mochi 四套引擎的 CompositionLocal 提供者合并在一条
 * 固定槽位路径中，彻底消除切换 `composeEngine` / `appTheme` / `flatUiEnabled` 时
 * 跨分支搬移 `movableContentOf` 或销毁重挂整棵 `NavDisplay` 的风险（修复 Navigation3
 * 在 `GapComposer.recomposeMovableContent` 中丢失 `LocalLifecycleOwner` 的崩溃）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun UnifiedEngineThemeHost(
    themeColors: LegadoThemeMode,
    customFontFamily: FontFamily?,
    useCouiDefaultColors: Boolean,
    applyBackground: Boolean,
    content: @Composable () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalAppUiConfiguration.current
    val themeSettings = configuration.theme
    val flatUi = LocalFlatUiEnabled.current
    val darkTheme = themeColors.isDark
    val engine = themeColors.composeEngine
    val isMiuix = engine == ComposeEngine.Miuix
    val isMochi = engine == ComposeEngine.Mochi
    val isWenku8 = engine == ComposeEngine.Material && themeSettings.appTheme == Wenku8Design.ThemeValue
    val isSignal = LegadoTheme.isSignal
    val isEInk = themeSettings.appTheme == ThemeResolver.APP_THEME_EINK && !isSignal

    // --- 1. Miuix ThemeController & TextStyles（仅提供 Miuix locals，零布局节点） ---
    val isPureWhiteTheme = themeSettings.appTheme == ThemeResolver.APP_THEME_PURE_WHITE
    val useMiuixMonet = themeSettings.useMiuixMonet && !isPureWhiteTheme
    val paletteStyleValue = themeSettings.paletteStyle
    val materialVersion = themeSettings.materialVersion
    val miuixColorSchemeMode = remember(darkTheme, useMiuixMonet) {
        when {
            useMiuixMonet && darkTheme -> ColorSchemeMode.MonetDark
            useMiuixMonet -> ColorSchemeMode.MonetLight
            darkTheme -> ColorSchemeMode.Dark
            else -> ColorSchemeMode.Light
        }
    }
    val miuixPaletteStyle = remember(paletteStyleValue) {
        ThemeResolver.resolveMiuixPaletteStyle(paletteStyleValue)
    }
    val miuixColorSpec = remember(materialVersion, paletteStyleValue) {
        ThemeResolver.resolveMiuixColorSpec(materialVersion, paletteStyleValue)
    }
    val keyColor = themeColors.seedColor
    val pureBlack = themeSettings.isPureBlack && darkTheme
    val miuixLightColors = remember(isPureWhiteTheme) {
        buildMiuixLightColors(isPureWhiteTheme)
    }
    val miuixDarkColors = remember(pureBlack, isPureWhiteTheme) {
        buildMiuixDarkColors(pureBlack, isPureWhiteTheme)
    }
    val miuixController = remember(
        miuixColorSchemeMode,
        useMiuixMonet,
        keyColor,
        miuixPaletteStyle,
        miuixColorSpec,
        darkTheme,
        miuixLightColors,
        miuixDarkColors,
    ) {
        if (useMiuixMonet) {
            ThemeController(
                colorSchemeMode = miuixColorSchemeMode,
                lightColors = miuixLightColors,
                darkColors = miuixDarkColors,
                keyColor = keyColor,
                paletteStyle = miuixPaletteStyle,
                colorSpec = miuixColorSpec,
                isDark = darkTheme,
            )
        } else {
            ThemeController(
                colorSchemeMode = miuixColorSchemeMode,
                lightColors = miuixLightColors,
                darkColors = miuixDarkColors,
                isDark = darkTheme,
            )
        }
    }
    val miuixTextStyles = remember(customFontFamily) {
        defaultTextStyles()
            .withFont(customFontFamily)
            .withMaterialLineHeights()
    }

    // --- 2. Material 3 Typography ---
    val materialTypography = remember(customFontFamily, isWenku8, isSignal) {
        val base = Typography()
        if (customFontFamily != null) {
            base.copy(
                headlineLarge = base.headlineLarge.copy(fontFamily = customFontFamily),
                headlineMedium = base.headlineMedium.copy(fontFamily = customFontFamily),
                headlineSmall = base.headlineSmall.copy(fontFamily = customFontFamily),
                titleLarge = base.titleLarge.copy(fontFamily = customFontFamily),
                titleMedium = base.titleMedium.copy(fontFamily = customFontFamily),
                titleSmall = base.titleSmall.copy(fontFamily = customFontFamily),
                bodyLarge = base.bodyLarge.copy(fontFamily = customFontFamily),
                bodyMedium = base.bodyMedium.copy(fontFamily = customFontFamily),
                bodySmall = base.bodySmall.copy(fontFamily = customFontFamily),
                labelLarge = base.labelLarge.copy(fontFamily = customFontFamily),
                labelMedium = base.labelMedium.copy(fontFamily = customFontFamily),
                labelSmall = base.labelSmall.copy(fontFamily = customFontFamily),
            )
        } else {
            base
        }
    }
    val resolvedTypography = remember(materialTypography, isWenku8, isSignal, customFontFamily) {
        when {
            isWenku8 -> Wenku8Design.typography(materialTypography, customFontFamily)
            isSignal -> SignalDesign.typography(materialTypography)
            else -> materialTypography
        }
    }

    val parentMochiRegistry = LocalMochiBackdropRegistry.current
    val mochiRegistry = parentMochiRegistry ?: remember { MochiBackdropRegistry() }
    // Capture the stable platform overscroll factory before MiuixTheme / MochiTheme override it,
    // preventing ScrollableAreaNode.update -> DelegatingNode.undelegate crashes when switching composeEngine live.
    val stablePlatformOverscroll = androidx.compose.foundation.LocalOverscrollFactory.current

    MiuixTheme(
        controller = miuixController,
        textStyles = miuixTextStyles,
    ) {
        val miuixStyles = MiuixTheme.textStyles
        val miuixColorScheme = MiuixTheme.colorScheme
        val customColors = themeSettings.customColors(darkTheme)
        val isDeepPersonalizationActive =
            themeSettings.appTheme == "12" && themeSettings.enableDeepPersonalization
        val miuixMappedScheme = remember(
            miuixColorScheme.primary,
            miuixColorScheme.background,
            miuixColorScheme.surface,
            miuixColorScheme.onSurface,
            miuixColorScheme.surfaceContainer,
            darkTheme,
            pureBlack,
            isPureWhiteTheme,
            isDeepPersonalizationActive,
            customColors,
            themeSettings.bookInfoInputColor,
        ) {
            // MiuixScaffold 正文底层画的是 miuixColorScheme.surface；
            // 将 LegadoColorScheme.background 与其保持严格同色，彻底根除顶栏纯白、正文浅灰的色差断层！
            val customBgColor = if (isDeepPersonalizationActive && customColors.background != 0) {
                Color(customColors.background)
            } else {
                miuixColorScheme.surface
            }
            val customFontColor = if (isDeepPersonalizationActive && customColors.primaryText != 0) {
                Color(customColors.primaryText)
            } else {
                miuixColorScheme.onSurface
            }
            LegadoColorScheme(
                primary = miuixColorScheme.primary,
                onPrimary = miuixColorScheme.onPrimary,
                primaryContainer = miuixColorScheme.primaryContainer,
                onPrimaryContainer = miuixColorScheme.onPrimaryContainer,
                inversePrimary = miuixColorScheme.primaryVariant,
                secondary = miuixColorScheme.secondary,
                onSecondary = miuixColorScheme.onSecondary,
                secondaryContainer = miuixColorScheme.secondaryContainer,
                onSecondaryContainer = miuixColorScheme.onSecondaryContainer,
                tertiary = miuixColorScheme.primary,
                onTertiary = miuixColorScheme.onPrimary,
                tertiaryContainer = miuixColorScheme.primaryContainer,
                onTertiaryContainer = miuixColorScheme.primaryVariant,
                background = if (pureBlack) Color.Black else customBgColor,
                onBackground = customFontColor,
                surface = if (pureBlack) Color.Black else miuixColorScheme.surface,
                onSurface = customFontColor,
                surfaceVariant = miuixColorScheme.surfaceVariant,
                onSurfaceVariant = customFontColor,
                surfaceTint = miuixColorScheme.primary,
                inverseSurface = miuixColorScheme.onSurface,
                inverseOnSurface = miuixColorScheme.surface,
                error = miuixColorScheme.error,
                onError = miuixColorScheme.onError,
                errorContainer = miuixColorScheme.errorContainer,
                onErrorContainer = miuixColorScheme.onErrorContainer,
                outline = miuixColorScheme.outline,
                outlineVariant = miuixColorScheme.secondary.copy(alpha = 0.32f),
                scrim = miuixColorScheme.windowDimming,
                surfaceBright = if (pureBlack) Color(0xFF1C1C1C) else miuixColorScheme.surface,
                surfaceDim = if (pureBlack) Color.Black else miuixColorScheme.background,
                surfaceContainer = when {
                    pureBlack -> Color(0xFF161616)
                    darkTheme -> miuixColorScheme.surfaceContainer
                    isPureWhiteTheme -> Color.White
                    else -> miuixColorScheme.surfaceContainer
                },
                surfaceContainerHigh = if (pureBlack) Color(0xFF1C1C1C) else miuixColorScheme.surfaceContainerHigh,
                surfaceContainerHighest = if (pureBlack) Color(0xFF242424) else miuixColorScheme.surfaceContainerHighest,
                surfaceContainerLow = when {
                    pureBlack -> Color(0xFF121212)
                    darkTheme -> miuixColorScheme.surfaceContainer
                    isPureWhiteTheme -> Color.White
                    else -> Color.White
                },
                surfaceContainerLowest = when {
                    pureBlack -> Color.Black
                    darkTheme -> miuixColorScheme.background
                    isPureWhiteTheme -> Color.White
                    else -> Color.White
                },
                primaryFixed = miuixColorScheme.primaryContainer,
                primaryFixedDim = miuixColorScheme.primary,
                onPrimaryFixed = miuixColorScheme.onPrimaryContainer,
                onPrimaryFixedVariant = miuixColorScheme.onPrimary,
                secondaryFixed = miuixColorScheme.secondaryContainer,
                secondaryFixedDim = miuixColorScheme.secondary,
                onSecondaryFixed = miuixColorScheme.onSecondaryContainer,
                onSecondaryFixedVariant = miuixColorScheme.onSecondary,
                tertiaryFixed = miuixColorScheme.tertiaryContainer,
                tertiaryFixedDim = miuixColorScheme.tertiaryContainerVariant,
                onTertiaryFixed = miuixColorScheme.onTertiaryContainer,
                onTertiaryFixedVariant = miuixColorScheme.onTertiaryContainer,
                cardContainer = when {
                    pureBlack -> Color(0xFF161616)
                    darkTheme -> miuixColorScheme.surfaceContainer
                    isPureWhiteTheme -> Color.White
                    else -> Color.White
                },
                onCardContainer = miuixColorScheme.onSurface,
                onSheetContent = miuixColorScheme.surface.copy(alpha = 0.5f),
                cardPrimaryContainer = miuixColorScheme.primary.copy(alpha = 0.1f)
                    .compositeOver(miuixColorScheme.surface),
                surfaceInput = if (themeSettings.bookInfoInputColor != 0) {
                    Color(themeSettings.bookInfoInputColor)
                } else {
                    Color.Unspecified
                },
            )
        }
        val miuixMaterialScheme = remember(miuixMappedScheme, darkTheme) {
            val base = if (darkTheme) darkMiuixMaterialScheme() else lightMiuixMaterialScheme()
            base.copy(
                primary = miuixMappedScheme.primary,
                onPrimary = miuixMappedScheme.onPrimary,
                primaryContainer = miuixMappedScheme.primaryContainer,
                onPrimaryContainer = miuixMappedScheme.onPrimaryContainer,
                secondary = miuixMappedScheme.secondary,
                onSecondary = miuixMappedScheme.onSecondary,
                secondaryContainer = miuixMappedScheme.secondaryContainer,
                onSecondaryContainer = miuixMappedScheme.onSecondaryContainer,
                tertiary = miuixMappedScheme.tertiary,
                onTertiary = miuixMappedScheme.onTertiary,
                background = miuixMappedScheme.background,
                onBackground = miuixMappedScheme.onBackground,
                surface = miuixMappedScheme.surface,
                onSurface = miuixMappedScheme.onSurface,
                surfaceVariant = miuixMappedScheme.surfaceVariant,
                onSurfaceVariant = miuixMappedScheme.onSurfaceVariant,
                surfaceTint = miuixMappedScheme.surfaceTint,
                inverseSurface = miuixMappedScheme.inverseSurface,
                inverseOnSurface = miuixMappedScheme.inverseOnSurface,
                error = miuixMappedScheme.error,
                onError = miuixMappedScheme.onError,
                errorContainer = miuixMappedScheme.errorContainer,
                onErrorContainer = miuixMappedScheme.onErrorContainer,
                outline = miuixMappedScheme.outline,
                outlineVariant = miuixMappedScheme.outlineVariant,
                scrim = miuixMappedScheme.scrim,
                surfaceBright = miuixMappedScheme.surfaceBright,
                surfaceDim = miuixMappedScheme.surfaceDim,
                surfaceContainer = miuixMappedScheme.surfaceContainer,
                surfaceContainerHigh = miuixMappedScheme.surfaceContainerHigh,
                surfaceContainerHighest = miuixMappedScheme.surfaceContainerHighest,
                surfaceContainerLow = miuixMappedScheme.surfaceContainerLow,
                surfaceContainerLowest = miuixMappedScheme.surfaceContainerLowest,
            )
        }

        val activeMaterialScheme = if (isMiuix) miuixMaterialScheme else themeColors.colorScheme
        val surfaceInput = themeSettings.bookInfoInputColor
            .takeIf { it != 0 }
            ?.let(::Color)
            ?: Color.Unspecified
        val materialSemanticColors = remember(themeColors.colorScheme, surfaceInput) {
            themeColors.colorScheme.toLegadoColorScheme(
                customBgColor = themeColors.colorScheme.background,
                customFontColor = themeColors.colorScheme.onSurface,
                customTopBarColor = themeColors.colorScheme.surface,
                customNavBarColor = themeColors.colorScheme.surface,
                surfaceInput = surfaceInput,
            )
        }
        val activeLegadoScheme = if (isMiuix) miuixMappedScheme else materialSemanticColors
        val miuixLegadoTypography = remember(miuixStyles, customFontFamily) {
            miuixStylesToM3Typography(miuixStyles)
                .toLegadoTypography()
                .withFont(customFontFamily)
        }
        val materialLegadoTypography = remember(resolvedTypography, customFontFamily) {
            resolvedTypography.toLegadoTypography().withFont(customFontFamily)
        }
        val activeLegadoTypography = if (isMiuix) miuixLegadoTypography else materialLegadoTypography

        val glassOverlay = if (isMiuix && !flatUi && themeSettings.useHyperOs4Components && applyBackground &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            remember { AppGlassOverlayState() }
        } else null

        MaterialExpressiveTheme(
            colorScheme = activeMaterialScheme,
            typography = resolvedTypography,
            motionScheme = if (isWenku8) io.legado.app.core.designsystem.wenku8.effects.Wenku8MotionScheme else MotionScheme.expressive(),
            shapes = when {
                isWenku8 -> Wenku8Design.shapes
                isSignal -> SignalDesign.shapes
                isEInk -> EinkDesign.shapes
                else -> Shapes()
            },
        ) {
            val innerHost: @Composable () -> Unit = {
                ProvideMochiTheme(
                    colorScheme = activeMaterialScheme,
                    isDark = darkTheme,
                    enableOverscroll = false,
                ) {
                    CompositionLocalProvider(
                        androidx.compose.foundation.LocalOverscrollFactory provides stablePlatformOverscroll,
                        LocalLifecycleOwner provides lifecycleOwner,
                        LocalLegadoTypography provides activeLegadoTypography,
                        LocalLegadoColorScheme provides activeLegadoScheme,
                        // Theme host does NOT mount a MiuixScaffold / MiuixPopupHost; only AppScaffold does.
                        // Keeping this false ensures reader sheets fall back to WindowBottomSheet and open reliably.
                        LocalHasMiuixPopupHost provides false,
                        LocalMiuixBarBackdrop provides glassOverlay?.backdrop,
                        LocalAppGlassOverlay provides glassOverlay,
                        LocalMochiBackdropRegistry provides mochiRegistry,
                    ) {
                        val mochiSheetModifier = if (isMochi && parentMochiRegistry == null) {
                            mochiRegistry.currentSheet?.let { Modifier.mochiSheetBackdrop(it) } ?: Modifier
                        } else {
                            Modifier
                        }
                        val einkModifier = if (isEInk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.graphicsLayer {
                                renderEffect = EinkDesign.einkScreenRenderEffect
                            }
                        } else {
                            Modifier
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(mochiSheetModifier)
                                .then(einkModifier),
                            propagateMinConstraints = true,
                        ) {
                            AppBackground(darkTheme = darkTheme, enabled = applyBackground) {
                                content()
                            }
                            if (glassOverlay != null) {
                                AppGlassOverlayLayer(glassOverlay)
                            }
                        }
                    }
                }
            }
            // isCouiSupported() 只取决于设备 API 级别（Build.VERSION.SDK_INT >= 34），
            // 进程期内永远不变，因此该分支永不会在运行时翻转，槽位 100% 恒定。
            if (ThemeResolver.isCouiSupported()) {
                ProvideCouiTheme(
                    isDark = darkTheme,
                    useDefaultColors = useCouiDefaultColors,
                    content = innerHost,
                )
            } else {
                innerHost()
            }
        }
    }
}
