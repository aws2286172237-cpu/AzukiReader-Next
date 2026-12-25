package io.legado.app.ui.widget.components.topbar

import io.legado.app.domain.model.settings.hasBackgroundImage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.LocalHazeState
import io.legado.app.ui.theme.MiuixBlurredTopBar
import io.legado.app.ui.theme.isGlobalGlassBlurActive
import io.legado.app.ui.theme.rememberGlobalGlassHazeStyle
import io.legado.app.ui.theme.resolveFlatBarSurfaceColor
import io.legado.app.ui.theme.resolveGlobalGlassSurfaceColor
import io.legado.app.ui.theme.responsiveHazeEffect
import io.legado.app.ui.theme.SignalTopBarAccent
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import io.legado.app.ui.widget.components.GlassDefaults
import io.legado.app.ui.widget.components.coui.AppCouiTopBar
import io.legado.app.ui.widget.components.coui.CouiGlassScrollBehavior
import io.legado.app.ui.widget.components.mochi.AppMochiTitleBar
import io.legado.app.ui.widget.components.text.AdaptiveAnimatedText
import io.legado.app.ui.widget.components.text.AnimatedTextLine
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun GlassMediumFlexibleTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    useCharMode: Boolean = false,
    subtitle: String? = null,
    scrollBehavior: GlassTopAppBarScrollBehavior? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    isContentScrolled: Boolean? = null,
    compactMiuixActions: Boolean = false,
    bottomContent: @Composable (ColumnScope.() -> Unit)? = null,
    archiveCode: String? = null,
) {

    val composeEngine = LegadoTheme.composeEngine
    // 「档案风格」的顶栏只在 Material + 暖纸组合下生效；
    // Miuix / COUI / Mochi 引擎始终拥有自己的顶栏（含 HyperOS 4 玻璃顶栏与 COUI 顶栏），
    // 不再被 appTheme == "wenku8" 提前短路。
    if (LegadoTheme.isEInk) {
        io.legado.app.ui.theme.EinkSubTopBar(
            title = title,
            subtitle = subtitle,
            navigationIcon = navigationIcon,
            actions = actions,
            bottomContent = bottomContent,
            modifier = modifier,
        )
        return
    }
    if (LegadoTheme.isSignal) {
        io.legado.app.ui.theme.P3rTopBar(
            title = title,
            modifier = modifier,
            subtitle = subtitle,
            navigationIcon = navigationIcon,
            actions = actions,
            bottomContent = bottomContent,
        )
        return
    }
    if (LegadoTheme.isWenku8 && !io.legado.app.ui.theme.isMiuixHyperOs4Enabled()) {
        io.legado.app.core.designsystem.wenku8.chrome.Wenku8TopBar(
            title, modifier, subtitle, navigationIcon, actions, bottomContent, archiveCode,
        )
        return
    }
    val hazeState = LocalHazeState.current
    val themeSettings = LocalAppUiConfiguration.current.theme
    val flatUi = LocalFlatUiEnabled.current
    val isDark = LegadoTheme.isDark
    val hasWallpaperAnyEngine = (themeSettings.hasBackgroundImage(isDark) || io.legado.app.ui.theme.LocalAppBackgroundRendered.current) && !LegadoTheme.isEInk
    val effectiveScrollProgress = when {
        flatUi && !hasWallpaperAnyEngine -> 0f
        isContentScrolled != null -> if (isContentScrolled) 1f else 0f
        scrollBehavior != null -> scrollBehavior.scrollProgress.coerceIn(0f, 1f)
        else -> 0f
    }
    if (composeEngine == ComposeEngine.Coui) {
        Box(modifier) {
            if (!flatUi || hasWallpaperAnyEngine) {
                ColorOsProgressiveTopBackdrop(
                    scrollProgress = effectiveScrollProgress,
                    hazeState = hazeState,
                    isDark = isDark,
                    modifier = Modifier.matchParentSize(),
                )
            }
            CompositionLocalProvider(
                LocalUnifiedTopBarCircleButtons provides !flatUi,
                LocalUnifiedTopBarScrollProgress provides effectiveScrollProgress,
            ) {
                AppCouiTopBar(
                    title = title,
                    modifier = Modifier,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    subtitle = subtitle,
                    useCharMode = useCharMode,
                    expanded = themeSettings.useFlexibleTopAppBar,
                    scrollBehavior = scrollBehavior,
                    bottomContent = bottomContent,
                )
            }
        }
        return
    }
    if (composeEngine == ComposeEngine.Mochi) {
        Box(modifier) {
            if (!flatUi || hasWallpaperAnyEngine) {
                ColorOsProgressiveTopBackdrop(
                    scrollProgress = effectiveScrollProgress,
                    hazeState = hazeState,
                    isDark = isDark,
                    modifier = Modifier.matchParentSize(),
                )
            }
            CompositionLocalProvider(
                LocalUnifiedTopBarCircleButtons provides !flatUi,
                LocalUnifiedTopBarScrollProgress provides effectiveScrollProgress,
            ) {
                Column {
                    AppMochiTitleBar(
                        title, subtitle = subtitle, navigationIcon = navigationIcon, actions = actions,
                        scrollBehavior = scrollBehavior, expandable = true,
                    )
                    bottomContent?.invoke(this)
                }
            }
        }
        return
    }
    val subtitleText = subtitle?.takeIf { it.isNotBlank() }
    if (composeEngine == ComposeEngine.Miuix) {
        val miuixBehavior = (scrollBehavior as? MiuixGlassScrollBehavior)?.miuixBehavior
        val contentModifier = Modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets)
        MiuixNativeTopBar(
            title = title,
            modifier = modifier,
            contentModifier = contentModifier,
            subtitle = subtitleText.orEmpty(),
            scrollBehavior = miuixBehavior,
            navigationIcon = navigationIcon,
            actions = actions,
            bottomContent = { if (bottomContent != null) Column(content = bottomContent) },
            isContentScrolled = isContentScrolled,
            compactActions = compactMiuixActions,
        ) {
            Column(
                modifier = if (flatUi && !hasWallpaperAnyEngine) Modifier.background(resolveFlatBarSurfaceColor()) else Modifier
            ) {
                MiuixTopAppBar(
                    modifier = contentModifier,
                    title = title,
                    subtitle = subtitleText.orEmpty(),
                    navigationIcon = navigationIcon,
                    actions = actions,
                    color = Color.Transparent,
                    defaultWindowInsetsPadding = false,
                    scrollBehavior = miuixBehavior,
                )
                bottomContent?.invoke(this)
            }
        }
        return
    }

    val flatBarColor = resolveFlatBarSurfaceColor()
    val transparentColors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = Color.Transparent,
    )
    Box(
        modifier = if (flatUi && !hasWallpaperAnyEngine) {
            modifier.background(flatBarColor)
        } else {
            modifier
        }
    ) {
        if (!flatUi || hasWallpaperAnyEngine) {
            ColorOsProgressiveTopBackdrop(
                scrollProgress = effectiveScrollProgress,
                hazeState = hazeState,
                isDark = isDark,
                modifier = Modifier.matchParentSize(),
            )
        }
        CompositionLocalProvider(
            LocalUnifiedTopBarCircleButtons provides !flatUi,
            LocalUnifiedTopBarScrollProgress provides effectiveScrollProgress,
        ) {
            Column {
                if (themeSettings.useFlexibleTopAppBar) {
                    MediumFlexibleTopAppBar(
                        modifier = Modifier,
                        title = {
                            AdaptiveAnimatedText(
                                text = title,
                                useCharMode = useCharMode,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        subtitle = subtitleText?.let { text ->
                            {
                                AnimatedTextLine(text = text)
                            }
                        },
                        navigationIcon = navigationIcon,
                        actions = {
                            Box(modifier = Modifier.padding(end = 12.dp)) {
                                TopBarActionsRow { actions() }
                            }
                        },
                        scrollBehavior = (scrollBehavior as? M3GlassScrollBehavior)?.m3Behavior,
                        colors = transparentColors
                    )
                } else {
                    TopAppBar(
                        modifier = Modifier,
                        title = {
                            Column {
                                AdaptiveAnimatedText(
                                    text = title,
                                    useCharMode = useCharMode,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                subtitleText?.let { text ->
                                    AnimatedTextLine(
                                        text = text,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        navigationIcon = navigationIcon,
                        actions = {
                            Box(modifier = Modifier.padding(end = 12.dp)) {
                                TopBarActionsRow { actions() }
                            }
                        },
                        scrollBehavior = (scrollBehavior as? M3GlassScrollBehavior)?.m3Behavior,
                        colors = transparentColors
                    )
                }
                bottomContent?.invoke(this)
                if (LegadoTheme.isSignal) SignalTopBarAccent()
            }
        }
    }
}

object GlassTopAppBarDefaults {

    @Composable
    fun getMiuixAppBarColor(): Color {
        val flatUi = LocalFlatUiEnabled.current
        val hasWallpaper = !LegadoTheme.isEInk && (
            LocalAppUiConfiguration.current.theme.hasBackgroundImage(LegadoTheme.isDark) ||
                io.legado.app.ui.theme.LocalAppBackgroundRendered.current
        )
        if (flatUi && !hasWallpaper) return resolveFlatBarSurfaceColor()
        val baseColor = GlassDefaults.secondaryColorOr { MiuixTheme.colorScheme.surface }
        if (isGlobalGlassBlurActive()) {
            return resolveGlobalGlassSurfaceColor(alpha = 0.56f)
        }
        return GlassDefaults.glassColor(
            noBlurColor = baseColor,
            blurAlpha = GlassDefaults.TransparentAlpha
        )
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun defaultScrollBehavior(): GlassTopAppBarScrollBehavior {
        val configuration = LocalAppUiConfiguration.current
        val composeEngine = ThemeResolver.resolveComposeEngine(configuration.appShell.composeEngine)

        val isWenku8Archive = composeEngine == ComposeEngine.Material &&
            configuration.theme.appTheme == "wenku8"
        val isSignalP3r = LegadoTheme.isSignal
        val isEInk = LegadoTheme.isEInk
        val flatUi = io.legado.app.ui.theme.LocalFlatUiEnabled.current

        return if (isWenku8Archive || isSignalP3r || isEInk) {
            val behavior = TopAppBarDefaults.pinnedScrollBehavior()
            remember(behavior) { M3GlassScrollBehavior(behavior) }
        } else if (composeEngine == ComposeEngine.Miuix) {
            val miuixBehavior = MiuixScrollBehavior()
            remember(miuixBehavior) { MiuixGlassScrollBehavior(miuixBehavior) }
        } else if (composeEngine == ComposeEngine.Coui && configuration.theme.useFlexibleTopAppBar &&
            !flatUi
        ) {
            val behavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior()
            remember(behavior) { CouiGlassScrollBehavior(behavior) }
        } else if (configuration.theme.useFlexibleTopAppBar) {
            val m3Behavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
            remember(m3Behavior) { M3GlassScrollBehavior(m3Behavior) }
        } else {
            val m3Behavior = TopAppBarDefaults.pinnedScrollBehavior()
            remember(m3Behavior) { M3GlassScrollBehavior(m3Behavior) }
        }
    }

    @Composable
    fun glassColors(): TopAppBarColors {

        val containerBaseColor = GlassDefaults.secondaryColorOr {
            MaterialTheme.colorScheme.surface
        }
        val containerColor = GlassDefaults.glassColor(
            noBlurColor = containerBaseColor,
            blurAlpha = GlassDefaults.TransparentAlpha
        )

        val scrolledBaseColor = GlassDefaults.secondaryColorOr {
            MaterialTheme.colorScheme.surfaceContainer
        }
        val scrolledContainerColor = if (!LocalFlatUiEnabled.current) {
            scrolledBaseColor.copy(alpha = GlassDefaults.TransparentAlpha)
        } else {
            scrolledBaseColor
        }

        return TopAppBarDefaults.topAppBarColors(
            containerColor = applyTopBarOpacity(containerColor),
            scrolledContainerColor = applyTopBarOpacity(scrolledContainerColor)
        )
    }

    @Composable
    fun containerColor(): Color {
        val flatUi = LocalFlatUiEnabled.current
        val hasWallpaper = !LegadoTheme.isEInk && (
            LocalAppUiConfiguration.current.theme.hasBackgroundImage(LegadoTheme.isDark) ||
                io.legado.app.ui.theme.LocalAppBackgroundRendered.current
        )
        if (flatUi && !hasWallpaper) return resolveFlatBarSurfaceColor()
        // 非扁平化静止态与页面主体背景保持完全同色，消除上白下灰分层
        val baseColor = GlassDefaults.secondaryColorOr { MaterialTheme.colorScheme.background }
        val glassColor = GlassDefaults.glassColor(
            noBlurColor = baseColor,
            blurAlpha = GlassDefaults.TransparentAlpha
        )
        return applyTopBarOpacity(glassColor)
    }

    @Composable
    fun scrolledContainerColor(): Color {
        val flatUi = LocalFlatUiEnabled.current
        val hasWallpaper = !LegadoTheme.isEInk && (
            LocalAppUiConfiguration.current.theme.hasBackgroundImage(LegadoTheme.isDark) ||
                io.legado.app.ui.theme.LocalAppBackgroundRendered.current
        )
        if (flatUi && !hasWallpaper) return resolveFlatBarSurfaceColor()
        if (isGlobalGlassBlurActive()) {
            return applyTopBarOpacity(resolveGlobalGlassSurfaceColor(alpha = 0.62f))
        }
        val baseColor = GlassDefaults.secondaryColorOr {
            MaterialTheme.colorScheme.background
        }
        val glassColor = GlassDefaults.glassColor(
            noBlurColor = baseColor,
            blurAlpha = GlassDefaults.TransparentAlpha
        )
        return applyTopBarOpacity(glassColor)
    }

    @Composable
    fun controlContainerColor(): Color {
        val baseColor = GlassDefaults.glassColor(
            noBlurColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            blurAlpha = GlassDefaults.DefaultBlurAlpha
        )
        return applyTopBarOpacity(baseColor)
    }

    @Composable
    private fun applyTopBarOpacity(color: Color): Color {
        val opacity = (LocalAppUiConfiguration.current.theme.topBarOpacity.coerceIn(0, 100)) / 100f
        return color.copy(alpha = (color.alpha * opacity).coerceIn(0f, 1f))
    }
}
