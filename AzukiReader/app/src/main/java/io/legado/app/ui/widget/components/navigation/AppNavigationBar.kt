package io.legado.app.ui.widget.components.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Measured
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import io.legado.app.domain.model.settings.customColors
import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.core.designsystem.wenku8.Wenku8Design
import io.legado.app.core.designsystem.wenku8.Wenku8NavigationBar
import io.legado.app.core.designsystem.wenku8.Wenku8NavigationItem
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.EinkNavigationBar
import io.legado.app.ui.theme.EinkNavigationBarItem
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalHazeState
import io.legado.app.ui.theme.SignalNavItem
import io.legado.app.ui.theme.isGlobalGlassBlurActive
import io.legado.app.ui.theme.regularHazeEffect
import io.legado.app.ui.theme.miuixBottomBarBlur
import io.legado.app.ui.theme.rememberGlobalGlassHazeStyle
import io.legado.app.ui.theme.resolveFlatBarSurfaceColor
import io.legado.app.ui.theme.resolveGlobalGlassSurfaceColor
import io.legado.app.ui.widget.components.GlassDefaults
import io.legado.app.ui.widget.components.text.AnimatedText
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.NavigationBar as MiuixNavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem as MiuixNavigationBarItem

@Composable
fun AppNavigationBar(
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    alwaysShowLabel: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val configuration = LocalAppUiConfiguration.current
    if (LegadoTheme.isEInk) {
        EinkNavigationBar(modifier, content)
        return
    }
    if (LegadoTheme.isWenku8) {
        Wenku8NavigationBar(modifier, content)
        return
    }
    // Signal 主题：专用黑底底栏，不走 Miuix/Material 容器
    if (io.legado.app.ui.theme.SignalDesign.enabled) {
        io.legado.app.ui.theme.SignalNavBar(modifier, content)
        return
    }
    val themeSettings = configuration.theme
    val miuixMode = when {
        !showLabel -> NavigationBarDisplayMode.IconOnly
        alwaysShowLabel -> NavigationBarDisplayMode.IconAndText
        else -> NavigationBarDisplayMode.IconWithSelectedLabel
    }
    val opacity = (themeSettings.bottomBarOpacity.coerceIn(0, 100)) / 100f
    val customSecondaryColor = themeSettings.customColors(LegadoTheme.isDark).secondary
    val hasCustomSecondary = themeSettings.appTheme == "12" &&
        themeSettings.enableDeepPersonalization && customSecondaryColor != 0
    // 扁平化与壁纸适配：
    // 1. 开启自定义背景图时：底栏与顶栏一致透明融入背景图，彻底消除底部硬白条；
    // 2. 无背景图 + 扁平化模式：使用与纯白通栏顶栏 100% 一致的 resolveFlatBarSurfaceColor()，无顶部分割线，上下严格呼应。
    val flatUi = LocalFlatUiEnabled.current
    val hasImageBg = themeSettings.hasBackgroundImage(LegadoTheme.isDark) || io.legado.app.ui.theme.LocalAppBackgroundRendered.current
    val globalGlassActive = isGlobalGlassBlurActive()
    val flatBarSurfaceColor = resolveFlatBarSurfaceColor()
    val globalGlassColor = if (globalGlassActive) resolveGlobalGlassSurfaceColor(alpha = 0.56f) else Color.Unspecified
    val globalHazeStyle = if (globalGlassActive) rememberGlobalGlassHazeStyle() else null
    val hazeState = LocalHazeState.current
    val hazeModifier = when {
        flatUi || hazeState == null -> Modifier
        globalGlassActive && globalHazeStyle != null -> Modifier.hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = globalHazeStyle,
        )
        else -> Modifier.regularHazeEffect(hazeState)
    }
    val flatDividerModifier = Modifier

    when (LegadoTheme.composeEngine) {
        ComposeEngine.Miuix -> {
            val baseColor = when {
                hasImageBg -> if (flatUi) Color.Transparent else LegadoTheme.colorScheme.surfaceContainer.copy(alpha = opacity.coerceIn(0.25f, 0.88f))
                hasCustomSecondary -> Color(customSecondaryColor)
                flatUi -> flatBarSurfaceColor
                globalGlassActive -> globalGlassColor
                else -> GlassDefaults.glassColor(
                    noBlurColor = resolveGlobalGlassSurfaceColor(alpha = 1f),
                    blurAlpha = GlassDefaults.TransparentAlpha
                )
            }
            val finalColor = if (hasImageBg) {
                baseColor
            } else if (globalGlassActive) {
                baseColor.copy(alpha = (baseColor.alpha * opacity).coerceIn(0.05f, 0.90f))
            } else {
                baseColor.copy(alpha = (baseColor.alpha * opacity).coerceIn(0f, 1f))
            }

            MiuixNavigationBar(
                modifier = modifier.then(flatDividerModifier)
                    .then(if (flatUi) Modifier else Modifier.miuixBottomBarBlur()),
                color = finalColor,
                showDivider = !flatUi,
                mode = miuixMode,
                content = content
            )
        }
        ComposeEngine.Material, ComposeEngine.Mochi, ComposeEngine.Coui -> {
            val baseColor = when {
                hasImageBg -> if (flatUi) Color.Transparent else LegadoTheme.colorScheme.surfaceContainer.copy(alpha = opacity.coerceIn(0.25f, 0.88f))
                hasCustomSecondary -> Color(customSecondaryColor)
                flatUi -> flatBarSurfaceColor
                globalGlassActive -> globalGlassColor.copy(alpha = if (hazeState != null) 0.28f else 0.72f)
                else -> GlassDefaults.glassColor(
                    noBlurColor = resolveGlobalGlassSurfaceColor(alpha = 1f),
                    blurAlpha = GlassDefaults.TransparentAlpha
                )
            }
            val finalColor = if (hasImageBg) {
                baseColor
            } else if (globalGlassActive) {
                baseColor.copy(alpha = (baseColor.alpha * opacity).coerceIn(0.05f, 0.90f))
            } else {
                baseColor.copy(alpha = (baseColor.alpha * opacity).coerceIn(0f, 1f))
            }

            ShortNavigationBar(
                modifier = modifier.then(flatDividerModifier).then(hazeModifier),
                containerColor = finalColor,
                content = {
                    ShortNavigationBarRowScope.content()
                }
            )
        }
    }
}

private object ShortNavigationBarRowScope : RowScope {
    override fun Modifier.weight(weight: Float, fill: Boolean): Modifier = this
    override fun Modifier.align(alignment: Alignment.Vertical): Modifier = this
    override fun Modifier.alignBy(alignmentLine: HorizontalAlignmentLine): Modifier = this
    override fun Modifier.alignByBaseline(): Modifier = this
    override fun Modifier.alignBy(alignmentLineBlock: (Measured) -> Int): Modifier = this
}

@Composable
fun RowScope.AppNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelString: String,
    iconVector: ImageVector,
    m3Icon: @Composable () -> Unit,
    m3IndicatorColor: Color,
    m3ShowLabel: Boolean,
    m3AlwaysShowLabel: Boolean = true,
    useCustomIcon: Boolean = false,
) {
    if (LegadoTheme.isEInk) {
        EinkNavigationBarItem(
            selected = selected,
            onClick = onClick,
            labelString = labelString,
            showLabel = m3ShowLabel && (m3AlwaysShowLabel || selected),
            icon = m3Icon,
            modifier = modifier,
        )
        return
    }
    if (io.legado.app.ui.theme.SignalDesign.enabled) {
        SignalNavItem(
            selected = selected,
            onClick  = onClick,
            label    = labelString,
            icon     = m3Icon,
            modifier = modifier,
        )
        return
    }
    val isMiuix = LegadoTheme.composeEngine == ComposeEngine.Miuix
    if (LegadoTheme.isWenku8) {
        Wenku8NavigationItem(
            selected = selected, onClick = onClick, label = labelString,
            showLabel = m3ShowLabel && (m3AlwaysShowLabel || selected),
            modifier = modifier, icon = m3Icon,
        )
        return
    }
    val useCustomIconBox =
        useCustomIcon && LocalAppUiConfiguration.current.appShell.useFloatingBottomBar

    if (useCustomIconBox) {
        Box(
            modifier = modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 32.dp),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(m3IndicatorColor)
                )
            }
            m3Icon()
        }
    } else if (isMiuix && useCustomIcon) {
        MiuixCustomNavigationBarItem(
            selected = selected,
            onClick = onClick,
            modifier = modifier,
            labelString = labelString,
            showLabel = m3ShowLabel && (m3AlwaysShowLabel || selected),
            icon = m3Icon,
        )
    } else when (LegadoTheme.composeEngine) {
        ComposeEngine.Miuix -> {
            MiuixNavigationBarItem(
                selected = selected,
                onClick = onClick,
                icon = iconVector,
                label = labelString,
                modifier = modifier
            )
        }
        ComposeEngine.Material, ComposeEngine.Mochi, ComposeEngine.Coui -> {
            ShortNavigationBarItem(
                selected = selected,
                onClick = onClick,
                modifier = modifier,
                icon = m3Icon,
                colors = ShortNavigationBarItemDefaults.colors(selectedIndicatorColor = m3IndicatorColor),
                label = if (m3ShowLabel && (m3AlwaysShowLabel || selected)) {
                    {
                        AnimatedText(labelString)
                    }
                } else null
            )
        }
    }
}

@Composable
private fun RowScope.MiuixCustomNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    labelString: String,
    showLabel: Boolean,
    icon: @Composable () -> Unit,
) {
    val itemColor = MiuixTheme.colorScheme.onSurfaceContainer.let { color ->
        if (selected) color else color.copy(alpha = 0.4f)
    }
    Column(
        modifier = modifier
            .height(64.dp)
            .weight(1f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        icon()
        if (showLabel) {
            AnimatedText(
                text = labelString,
                color = itemColor,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
            )
        }
    }
}
