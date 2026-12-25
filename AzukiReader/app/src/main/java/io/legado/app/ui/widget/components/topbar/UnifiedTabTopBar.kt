package io.legado.app.ui.widget.components.topbar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import io.legado.app.R
import io.legado.app.core.designsystem.wenku8.effects.rememberWenku8Effects
import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.LocalHazeState
import io.legado.app.ui.theme.resolveFlatBarSurfaceColor
import io.legado.app.ui.theme.resolveUserGlassBlurDp
import io.legado.app.ui.widget.components.SearchBar
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.text.AppText

/**
 * 计算 [LazyListState] 顶部滚动联动进度（0f 在顶部 -> 滚动 [rangeDp] 平滑过渡至 1f）。
 */
@Composable
fun rememberLazyListScrollProgress(
    state: LazyListState,
    rangeDp: Dp = 64.dp,
): Float {
    val rangePx = with(LocalDensity.current) { rangeDp.toPx() }.coerceAtLeast(1f)
    val progress by remember(state, rangePx) {
        derivedStateOf {
            if (state.firstVisibleItemIndex > 0) 1f
            else {
                val raw = (state.firstVisibleItemScrollOffset / rangePx).coerceIn(0f, 1f)
                (raw * 24f).toInt() / 24f
            }
        }
    }
    return progress
}

/**
 * 计算 [LazyGridState] 顶部滚动联动进度（0f 在顶部 -> 滚动 [rangeDp] 平滑过渡至 1f）。
 */
@Composable
fun rememberLazyGridScrollProgress(
    state: LazyGridState,
    rangeDp: Dp = 64.dp,
): Float {
    val rangePx = with(LocalDensity.current) { rangeDp.toPx() }.coerceAtLeast(1f)
    val progress by remember(state, rangePx) {
        derivedStateOf {
            if (state.firstVisibleItemIndex > 0) 1f
            else {
                val raw = (state.firstVisibleItemScrollOffset / rangePx).coerceIn(0f, 1f)
                (raw * 24f).toInt() / 24f
            }
        }
    }
    return progress
}

/**
 * 计算 [ScrollState] 顶部滚动联动进度（0f 在顶部 -> 滚动 [rangeDp] 平滑过渡至 1f）。
 */
@Composable
fun rememberScrollStateProgress(
    state: ScrollState,
    rangeDp: Dp = 64.dp,
): Float {
    val rangePx = with(LocalDensity.current) { rangeDp.toPx() }.coerceAtLeast(1f)
    val progress by remember(state, rangePx) {
        derivedStateOf {
            val raw = (state.value / rangePx).coerceIn(0f, 1f)
            (raw * 24f).toInt() / 24f
        }
    }
    return progress
}

/**
 * ColorOS 16 原生相册同款「渐进式模糊 + 顶部柔和暗渐变遮罩」背景层（零硬边界、零实心色块）：
 * - progress == 0f：完全透明清透，与页面底色浑然一体；
 * - progress 0f -> 1f：通过 GPU graphicsLayer alpha 平滑浮现渐进式模糊（顶强底 0）与柔和暗雾渐变，
 *   下方滚动内容自然穿过状态栏与顶栏背后并顺滑融化，绝不产生底部分割线或色块断层。
 */
@Composable
fun ColorOsProgressiveTopBackdrop(
    scrollProgress: Float,
    hazeState: HazeState?,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val clamped = scrollProgress.coerceIn(0f, 1f)
    val flatUi = LocalFlatUiEnabled.current
    val themeSettings = LocalAppUiConfiguration.current.theme
    val hasWallpaper = !LegadoTheme.isEInk &&
        (themeSettings.hasBackgroundImage(isDark) || io.legado.app.ui.theme.LocalAppBackgroundRendered.current)
    // 扁平化模式下关闭顶部毛玻璃与静止态彩色雾条，仅在上滑后轻柔渐隐衬托文字，确保与全站扁平顶栏完全一致；
    // 非扁平化壁纸模式保持统一单层渐进模糊。
    val effectiveAlpha = when {
        flatUi && hasWallpaper -> clamped
        hasWallpaper -> 1f
        else -> clamped
    }
    val effects = rememberWenku8Effects()
    val userEdgeBlurDp = if (!flatUi && (effects.edgeBlur || hasWallpaper)) {
        resolveUserGlassBlurDp(defaultAtSlider8 = 18f)
    } else {
        0.dp
    }

    val effectiveBlurDp = if (effectiveAlpha > 0.005f) userEdgeBlurDp else 0.dp
    val progressiveStyle = remember(effectiveBlurDp) {
        HazeBlurStyle {
            blurRadius(effectiveBlurDp)
            backgroundColor(Color.Transparent)
            progressive(
                HazeProgressive.verticalGradient(
                    startIntensity = 1f,
                    endIntensity = 0f,
                )
            )
        }
    }
    val surfaceTint = LegadoTheme.colorScheme.surfaceContainer
    val pageSurface = LegadoTheme.colorScheme.surface
    val scrimBrush = remember(isDark, hasWallpaper, surfaceTint, pageSurface) {
        if (hasWallpaper) {
            Brush.verticalGradient(
                0.00f to surfaceTint.copy(alpha = if (isDark) 0.56f else 0.52f),
                0.36f to surfaceTint.copy(alpha = if (isDark) 0.36f else 0.34f),
                0.66f to surfaceTint.copy(alpha = if (isDark) 0.14f else 0.12f),
                0.86f to surfaceTint.copy(alpha = if (isDark) 0.04f else 0.03f),
                1.00f to Color.Transparent,
            )
        } else if (isDark) {
            Brush.verticalGradient(
                0.00f to Color.Black.copy(alpha = 0.58f),
                0.52f to Color.Black.copy(alpha = 0.36f),
                0.80f to Color.Black.copy(alpha = 0.14f),
                1.00f to Color.Transparent,
            )
        } else {
            // 浅色无壁纸：柔白雾化顶栏，与深色标题保持清晰对比，不再出现灰黑脏条或白字隐身
            Brush.verticalGradient(
                0.00f to pageSurface.copy(alpha = 0.90f),
                0.52f to pageSurface.copy(alpha = 0.72f),
                0.82f to pageSurface.copy(alpha = 0.28f),
                1.00f to Color.Transparent,
            )
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = effectiveAlpha
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                // DstIn 渐隐遮罩：保证模糊层与染色层在到达底边前平滑归零，彻底消除下滑时的 1px 横向接缝线
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Black,
                        0.56f to Color.Black,
                        0.82f to Color.Black.copy(alpha = 0.42f),
                        0.96f to Color.Black.copy(alpha = 0.06f),
                        1.00f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
            .then(
                if (hazeState != null && userEdgeBlurDp > 0.5.dp) {
                    Modifier.hazeBlur(
                        input = HazeInput.Sources(hazeState),
                        style = progressiveStyle,
                    )
                } else {
                    Modifier
                }
            )
            .background(scrimBrush)
    )
}

/**
 * 一级页面（首页 / 书架 / 书签 / 发现 / 订阅 / 我的）像素级对齐的统一双行极简顶栏（严格对齐图 2 格局）：
 * - 第 1 行（固定 46dp）：右侧功能图标按钮区（含搜索 🔍 触发器与页面操作按钮）；
 * - 第 2 行（固定 44dp）：左对齐舒展大标题（30sp Bold，padding start 20dp）+ 同行底对齐小字副标题；
 * - 切 Tab 时所有一级页面大标题坐标像素级纹丝不动；点击 🔍 按需展开搜索输入框；
 * - 非扁平化模式下完整保留 ColorOS 16 四层滚动渐进模糊联动（全屏穿透 + 渐进暗雾模糊 + 标题黑→白 + 水晶圆钮）；
 * - 扁平化模式下保持干净纯白通栏（无模糊、无暗遮罩），与贴底底栏上下呼应。
 */
@Composable
fun UnifiedTabTopBar(
    title: String,
    subtitle: String? = null,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    searchPlaceholder: String = "",
    showSearchBar: Boolean = true,
    searchLeadingInActions: Boolean = false,
    isScrolled: Boolean = false,
    scrollProgress: Float = if (isScrolled) 1f else 0f,
    hazeState: HazeState? = LocalHazeState.current,
    modifier: Modifier = Modifier,
    onSearchSubmit: (String) -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val themeSettings = LocalAppUiConfiguration.current.theme
    val hasImageBg = !LegadoTheme.isEInk &&
        (themeSettings.hasBackgroundImage(isDark) || io.legado.app.ui.theme.LocalAppBackgroundRendered.current)
    val flatBarColor = resolveFlatBarSurfaceColor()

    var searchExpanded by rememberSaveable(title) { mutableStateOf(false) }
    val showInlineSearch = showSearchBar && (searchExpanded || searchQuery.isNotEmpty())

    if (LegadoTheme.isEInk) {
        io.legado.app.ui.theme.EinkTabTopBar(
            title = title,
            subtitle = subtitle,
            searchQuery = searchQuery,
            onSearchQueryChange = onSearchQueryChange,
            searchPlaceholder = searchPlaceholder,
            showSearchBar = showSearchBar,
            searchLeadingInActions = searchLeadingInActions,
            onSearchSubmit = onSearchSubmit,
            actions = actions,
            modifier = modifier,
        )
        return
    }

    if (LegadoTheme.isSignal && !showInlineSearch) {
        io.legado.app.ui.theme.P3rTopBar(
            title = title,
            modifier = modifier,
            subtitle = subtitle,
            actions = {
                if (showSearchBar && searchLeadingInActions) {
                    TopBarActionButton(
                        onClick = { searchExpanded = true },
                        imageVector = io.legado.app.ui.widget.components.icon.AppIcons.Search,
                        contentDescription = searchPlaceholder.ifEmpty { "搜索" },
                    )
                }
                actions()
            },
        )
        return
    }

    val effectiveProgress = if (flatUi && !hasImageBg) 0f else scrollProgress.coerceIn(0f, 1f)
    val titleColor = if (!flatUi && !hasImageBg && isDark && effectiveProgress > 0.005f) {
        lerp(LegadoTheme.colorScheme.onSurface, Color.White, effectiveProgress)
    } else {
        LegadoTheme.colorScheme.onSurface
    }
    val subtitleColor = if (!flatUi && !hasImageBg && isDark && effectiveProgress > 0.005f) {
        lerp(LegadoTheme.colorScheme.onSurfaceVariant, Color.White.copy(alpha = 0.84f), effectiveProgress)
    } else {
        LegadoTheme.colorScheme.onSurfaceVariant
    }

    val searchBarBgColor = when {
        hasImageBg -> (if (isDark) Color(0xFF1C1C1E) else Color.White).copy(alpha = if (flatUi) 0.54f else 0.72f)
        flatUi -> LegadoTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.10f else 0.055f)
        !isDark -> Color.White.copy(alpha = 0.94f - 0.14f * effectiveProgress)
        else -> lerp(LegadoTheme.colorScheme.surfaceContainerHigh, Color(0xFF262629).copy(alpha = 0.76f), effectiveProgress)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        if (flatUi && !hasImageBg) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(flatBarColor)
            )
        } else {
            ColorOsProgressiveTopBackdrop(
                scrollProgress = effectiveProgress,
                hazeState = hazeState,
                isDark = isDark,
                modifier = Modifier.matchParentSize(),
            )
        }

        val barConfig = LocalConfiguration.current
        val isLandscapeBar = barConfig.screenWidthDp > barConfig.screenHeightDp
        val horizontalCutoutInsets = WindowInsets.displayCutout.union(WindowInsets.navigationBars)
            .only(WindowInsetsSides.Horizontal)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .windowInsetsPadding(horizontalCutoutInsets)
        ) {
            // 静止态留出舒展顶部间距，横屏收紧留白让主体更舒展；
            // 上滑后整行（标题与右侧按钮）同步向上位移到顶部紧贴状态栏的紧凑栏位置。
            val collapseP = scrollProgress.coerceIn(0f, 1f)
            val topBreathSpacer = (if (isLandscapeBar) 4.dp else 32.dp) * (1f - collapseP)
            val titleFontSp = (if (isLandscapeBar) 24f - 4f * collapseP else 30f - 9f * collapseP).sp
            val titleLineSp = (if (isLandscapeBar) 28f - 4f * collapseP else 36f - 10f * collapseP).sp
            if (topBreathSpacer > 0.5.dp) {
                Spacer(modifier = Modifier.height(topBreathSpacer))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isLandscapeBar) 44.dp else 50.dp)
                    .padding(start = 20.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AppText(
                        text = title,
                        style = LegadoTheme.typography.headlineMedium.copy(
                            fontSize = titleFontSp,
                            lineHeight = titleLineSp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        AppText(
                            text = subtitle,
                            style = LegadoTheme.typography.bodyMedium.copy(
                                fontSize = (14f - 1.5f * collapseP).sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = (4f * (1f - 0.5f * collapseP)).dp),
                        )
                    }
                }
                CompositionLocalProvider(
                    LocalUnifiedTopBarCircleButtons provides !flatUi,
                    LocalUnifiedTopBarScrollProgress provides effectiveProgress,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val searchButton: @Composable () -> Unit = {
                            TopBarActionButton(
                                onClick = {
                                    if (showInlineSearch) {
                                        searchExpanded = false
                                        if (searchQuery.isNotEmpty()) onSearchQueryChange("")
                                    } else {
                                        searchExpanded = true
                                    }
                                },
                                imageVector = if (showInlineSearch) AppIcons.Close else AppIcons.Search,
                                contentDescription = stringResource(
                                    if (showInlineSearch) R.string.close else R.string.search
                                ),
                            )
                        }
                        if (showSearchBar && searchLeadingInActions) {
                            searchButton()
                        }
                        actions()
                        if (showSearchBar && !searchLeadingInActions) {
                            searchButton()
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 点击右上角搜索图标时按需展开搜索输入框
            AnimatedVisibility(
                visible = showInlineSearch,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 10.dp),
                ) {
                    SearchBar(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onSearch = onSearchSubmit,
                        placeholder = searchPlaceholder,
                        backgroundColor = searchBarBgColor,
                        autoFocus = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
