package io.legado.app.ui.widget.components.topbar

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppBackgroundRendered
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.LocalHazeState
import io.legado.app.ui.theme.LocalMiuixBarBackdrop
import io.legado.app.ui.theme.isMiuixHyperOs4Enabled
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassTopAppBar as NativeGlassTopAppBar

internal val LocalMiuixGlassTopBar = compositionLocalOf { false }
internal val LocalMiuixGlassTopBarActionProgress = compositionLocalOf<State<Float>?> { null }

@Composable
internal fun MiuixGlassTopBarActions(
    compact: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun MiuixNativeTopBar(
    title: String,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    subtitle: String = "",
    scrollBehavior: ScrollBehavior? = null,
    defaultWindowInsetsPadding: Boolean = false,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {},
    isContentScrolled: Boolean? = null,
    compactActions: Boolean = false,
    defaultBar: @Composable () -> Unit,
) {
    val theme = LocalAppUiConfiguration.current.theme
    val flatUi = LocalFlatUiEnabled.current
    val isDark = LegadoTheme.isDark
    val hasWallpaper = !LegadoTheme.isEInk && (theme.hasBackgroundImage(isDark) || LocalAppBackgroundRendered.current)
    val hazeState = LocalHazeState.current
    val density = LocalDensity.current
    val rangePx = with(density) { 56.dp.toPx() }.coerceAtLeast(1f)
    val rawScrollProgress = when {
        flatUi && !hasWallpaper -> 0f
        isContentScrolled != null -> if (isContentScrolled) 1f else 0f
        scrollBehavior != null -> maxOf(
            scrollBehavior.state.collapsedFraction,
            (-scrollBehavior.state.contentOffset / rangePx).coerceIn(0f, 1f),
        ).coerceIn(0f, 1f)
        else -> 0f
    }
    val smoothScrollProgress by animateFloatAsState(
        targetValue = rawScrollProgress,
        animationSpec = tween(durationMillis = 120),
        label = "MiuixNativeTopBarScrollProgress",
    )

    if (!isMiuixHyperOs4Enabled()) {
        if (flatUi && !hasWallpaper) {
            defaultBar()
        } else {
            Box(modifier) {
                ColorOsProgressiveTopBackdrop(
                    scrollProgress = smoothScrollProgress,
                    hazeState = hazeState,
                    isDark = isDark,
                    modifier = Modifier.matchParentSize(),
                )
                CompositionLocalProvider(
                    LocalUnifiedTopBarCircleButtons provides !flatUi,
                    LocalUnifiedTopBarScrollProgress provides smoothScrollProgress,
                ) {
                    defaultBar()
                }
            }
        }
        return
    }

    val backdrop = LocalMiuixBarBackdrop.current
    val floating = isContentScrolled ?: scrollBehavior?.state?.let { it.contentOffset < 0f } ?: true
    val transition = updateTransition(floating, label = "miuixTopBarFloat")
    // Match the native button transition for actions that need custom content or long press.
    val actionProgress = transition.animateFloat(
        transitionSpec = { tween(350, easing = LinearEasing) },
        label = "miuixTopBarActionMaterial",
    ) { if (it) 1f else 0f }

    CompositionLocalProvider(
        LocalMiuixGlassTopBar provides true,
        LocalMiuixGlassTopBarActionProgress provides actionProgress,
        LocalUnifiedTopBarCircleButtons provides !flatUi,
        LocalUnifiedTopBarScrollProgress provides smoothScrollProgress,
    ) {
        Box(modifier) {
            // 全站 Miuix 二级页面（设置及所有子页）统一使用相册视频同款 ColorOS 16 渐进式模糊 + 柔和暗渐变遮罩
            if (!flatUi || hasWallpaper) {
                ColorOsProgressiveTopBackdrop(
                    scrollProgress = smoothScrollProgress,
                    hazeState = hazeState,
                    isDark = isDark,
                    modifier = Modifier.matchParentSize(),
                )
            }
            NativeGlassTopAppBar(
                title = title,
                isContentScrolled = floating,
                contentModifier = contentModifier,
                subtitle = subtitle,
                scrollBehavior = scrollBehavior,
                defaultWindowInsetsPadding = defaultWindowInsetsPadding,
                backdrop = null,
                progressiveBlur = false,
                bandBrush = SolidColor(Color.Transparent),
                bandOverhang = 0.dp,
                backgroundAlpha = { 0f },
                navigationIcon = navigationIcon,
                actions = { MiuixGlassTopBarActions(compactActions, actions) },
                bottomContent = bottomContent,
            )
        }
    }
}
