package io.legado.app.feature.explore

import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.hazeStyle.HazeLegado
import io.legado.app.ui.theme.isGlobalGlassBlurActive
import io.legado.app.ui.theme.rememberGlobalGlassHazeStyle
import io.legado.app.ui.theme.resolveFlatBarSurfaceColor
import io.legado.app.ui.theme.resolveGlobalGlassSurfaceColor
import io.legado.app.ui.theme.resolvePageSurfaceBackgroundColor
import io.legado.app.ui.theme.resolveThemedControlSurfaceColor
import io.legado.app.R
import io.legado.app.data.entities.BookSourcePart
import io.legado.app.data.entities.SearchBook
import io.legado.app.data.entities.rule.ExploreKind
import io.legado.app.ui.book.explore.ExploreLayoutStore
import io.legado.app.ui.book.explore.ExploreShowIntent
import io.legado.app.ui.book.explore.ExploreShowRouteScreen
import io.legado.app.ui.book.explore.ExploreShowViewModel
import io.legado.app.ui.book.search.SearchScope
import io.legado.app.ui.main.explore.ExploreIntent
import io.legado.app.ui.main.explore.ExploreRouteScreen
import io.legado.app.ui.main.explore.ExploreViewModel
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.SignalDesign
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.responsiveHazeEffect
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.explore.ExploreKindSelectSheet
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.menuItem.MenuItemIcon
import io.legado.app.ui.widget.components.menuItem.RoundDropdownMenuItem
import io.legado.app.ui.widget.components.tabRow.AppTabRow
import io.legado.app.ui.widget.components.tabRow.AppTabRowIconButton
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.ColorOsProgressiveTopBackdrop
import io.legado.app.ui.widget.components.topbar.DynamicTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarOverflowMenu
import io.legado.app.ui.widget.components.topbar.UnifiedTabTopBar
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun ExploreMainRoute(
    onOpenExploreShow: (String?, String, String?) -> Unit,
    onOpenLogin: (String) -> Unit,
    onOpenEdit: (String) -> Unit,
    onOpenSearch: (String) -> Unit,
    onBookClick: (SearchBook, String?) -> Unit,
    viewModel: ExploreMainViewModel = koinViewModel(),
    sourceViewModel: ExploreViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sourceState by sourceViewModel.uiState.collectAsStateWithLifecycle()
    val layoutStyle by ExploreLayoutStore.style.collectAsStateWithLifecycle()
    val flatUi = LocalFlatUiEnabled.current
    if (!state.ready) return

    key(state.selectedSourceUrl) {
        CompositionLocalProvider(LocalViewModelStoreOwner provides viewModel) {
            val kinds = remember(state.kinds) {
                loadableExploreMainKinds(state.kinds)
            }
            val pagerState = rememberPagerState { kinds.size }
            val scope = rememberCoroutineScope()
            val sourceListScrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
            val currentKind = kinds.getOrNull(pagerState.currentPage)
            val selectedSource = state.sources.firstOrNull { it.url == state.selectedSourceUrl }
            val density = LocalDensity.current

            // 恢复该书源上次浏览的分类，并把之后的稳定翻页写回偏好。
            LaunchedEffect(kinds, state.selectedKindKey) {
                val savedIndex = kinds.indexOfFirst { exploreKindKey(it) == state.selectedKindKey }
                if (savedIndex > 0 && pagerState.currentPage != savedIndex) {
                    pagerState.scrollToPage(savedIndex)
                }
                snapshotFlow { pagerState.settledPage }
                    .drop(1)
                    .collect { page ->
                        kinds.getOrNull(page)?.let {
                            viewModel.onIntent(ExploreMainIntent.SelectKind(exploreKindKey(it)))
                        }
                    }
            }

            // 按真实列表滚动位置（firstVisibleItemIndex / firstVisibleItemScrollOffset）记录每个分类页的进度，
            // 彻底消除中段往回拉时顶栏提前变透明压字的问题：只要未滚回真正顶部，毛玻璃模糊始终稳固生效。
            val collapseRangeDp = 44.dp
            val tabScrollProgressMap = remember { mutableStateMapOf<Int, Float>() }

            // 切换排版视图或内容模式时重置记录，切回顶部展开态
            LaunchedEffect(layoutStyle, state.showContent) {
                tabScrollProgressMap.clear()
            }

            val signalTheme = SignalDesign.enabled
            val stickyHazeState = remember(flatUi, signalTheme) {
                if (!flatUi && !signalTheme) HazeState() else null
            }

            val statusBarTopDp = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
            val topBreathDp = 32.dp
            val titleActionRowHeightDp = 50.dp
            val tabRowHeightDp = if (kinds.isNotEmpty()) 44.dp else 0.dp
            val expandedHeaderHeightDp = statusBarTopDp + topBreathDp + titleActionRowHeightDp + tabRowHeightDp

            var sourceSheetVisible by remember { mutableStateOf(false) }
            var kindSheetVisible by remember { mutableStateOf(false) }

            Crossfade(
                targetState = state.showContent,
                label = "ExploreMainMode",
            ) { showContent ->
                if (!showContent) {
                    var sourceGroupMenuExpanded by remember { mutableStateOf(false) }
                    var rawSourceScrollProgress by remember { mutableFloatStateOf(0f) }
                    val sourceScrollProgress by animateFloatAsState(
                        targetValue = rawSourceScrollProgress.coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 120),
                        label = "ExploreSourceScrollProgress",
                    )
                    AppScaffold(
                        contentWindowInsets = WindowInsets(0),
                        alwaysDrawBehindBars = !flatUi,
                        topBar = {
                            UnifiedTabTopBar(
                                title = stringResource(R.string.discovery),
                                subtitle = sourceState.selectedGroup.ifEmpty { stringResource(R.string.all) },
                                searchQuery = sourceState.searchKey,
                                onSearchQueryChange = { query ->
                                    val searching = query.isNotEmpty()
                                    if (searching != sourceState.isSearch) {
                                        sourceViewModel.onIntent(ExploreIntent.ToggleSearch(searching))
                                    }
                                    sourceViewModel.onIntent(ExploreIntent.Search(query))
                                },
                                searchPlaceholder = stringResource(R.string.search),
                                searchLeadingInActions = true,
                                scrollProgress = sourceScrollProgress,
                                actions = {
                                    TopBarActionButton(
                                        onClick = {
                                            viewModel.onIntent(ExploreMainIntent.ShowContent(true))
                                        },
                                        imageVector = Icons.Filled.SwapHoriz,
                                        contentDescription = stringResource(R.string.explore_main_content),
                                    )
                                    TopBarOverflowMenu(
                                        expanded = sourceGroupMenuExpanded,
                                        onExpandedChange = { sourceGroupMenuExpanded = it },
                                    ) { dismiss ->
                                        RoundDropdownMenuItem(
                                            leadingIcon = { MenuItemIcon(Icons.Default.Group) },
                                            text = stringResource(R.string.all),
                                            onClick = {
                                                sourceViewModel.onIntent(ExploreIntent.SetGroup(""))
                                                dismiss()
                                            },
                                        )
                                        sourceState.groups.forEach { group ->
                                            RoundDropdownMenuItem(
                                                leadingIcon = { MenuItemIcon(Icons.AutoMirrored.Outlined.Label) },
                                                text = group,
                                                onClick = {
                                                    sourceViewModel.onIntent(ExploreIntent.SetGroup(group))
                                                    dismiss()
                                                },
                                            )
                                        }
                                    }
                                },
                            )
                        },
                    ) { padding ->
                        ExploreRouteScreen(
                            viewModel = sourceViewModel,
                            onOpenExploreShow = onOpenExploreShow,
                            onOpenLogin = onOpenLogin,
                            onOpenEdit = onOpenEdit,
                            onOpenSearch = onOpenSearch,
                            embeddedPadding = padding,
                            onScrollProgressChanged = { rawSourceScrollProgress = it },
                        )
                    }
                } else {
                    // 下沉滚动进度读取到顶栏内部，避免滚动每一帧都重组整个 AppScaffold 与 HorizontalPager（稳住 120Hz）
                    val collapseProgressProvider = {
                        (tabScrollProgressMap[pagerState.currentPage] ?: 0f).coerceIn(0f, 1f)
                    }
                    AppScaffold(
                        contentWindowInsets = WindowInsets(0),
                        // 内部已独立维护 stickyHazeState，关闭外层采样避免双层 hazeSource 嵌套冲突
                        disableContentSampling = true,
                    ) { _ ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            // 底层内容：列表从毛玻璃吸顶栏背后平滑滑过
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        stickyHazeState?.let { Modifier.hazeSource(it) } ?: Modifier
                                    ),
                            ) {
                                if (kinds.isEmpty() || selectedSource == null) {
                                    EmptyMessage(
                                        message = state.kindsError ?: stringResource(R.string.explore_empty),
                                        isLoading = state.kindsLoading,
                                        buttonText = if (state.kindsError != null) stringResource(R.string.refresh) else null,
                                        onButtonClick = { viewModel.onIntent(ExploreMainIntent.RetryKinds) },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(top = expandedHeaderHeightDp),
                                    )
                                } else {
                                    HorizontalPager(
                                        state = pagerState,
                                        modifier = Modifier.fillMaxSize(),
                                        beyondViewportPageCount = 0,
                                        key = { index ->
                                            kinds.getOrNull(index)?.let(::exploreKindKey)
                                                ?: "missing-kind:$index"
                                        },
                                    ) { page ->
                                        val kind = kinds.getOrNull(page) ?: return@HorizontalPager
                                        val pageViewModel: ExploreShowViewModel =
                                            koinViewModel(key = exploreKindKey(kind))
                                        LaunchedEffect(pageViewModel, selectedSource.url, kind.url) {
                                            pageViewModel.onIntent(
                                                ExploreShowIntent.InitData(
                                                    selectedSource.url,
                                                    kind.url,
                                                )
                                            )
                                        }
                                        ExploreShowRouteScreen(
                                            viewModel = pageViewModel,
                                            title = kind.title,
                                            onBack = {},
                                            onBookClick = onBookClick,
                                            embeddedInMain = true,
                                            embeddedPadding = PaddingValues(top = expandedHeaderHeightDp),
                                            embeddedScrollBehavior = null,
                                            sourceName = selectedSource.name,
                                            onScrollProgressChanged = { progress ->
                                                val prev = tabScrollProgressMap[page] ?: 0f
                                                if (kotlin.math.abs(prev - progress) >= 0.04f || progress == 0f || progress == 1f) {
                                                    tabScrollProgressMap[page] = progress
                                                }
                                            },
                                        )
                                    }
                                }
                            }

                            val onSearchSelectedSource = remember(selectedSource) {
                                {
                                    selectedSource?.let { source ->
                                        onOpenSearch(
                                            SearchScope(
                                                BookSourcePart(
                                                    bookSourceUrl = source.url,
                                                    bookSourceName = source.name,
                                                )
                                            ).toString()
                                        )
                                    }
                                    Unit
                                }
                            }
                            val onSwitchExploreMode = remember(viewModel) {
                                { viewModel.onIntent(ExploreMainIntent.ShowContent(false)) }
                            }
                            val onOpenSourceSheet = remember { { sourceSheetVisible = true } }
                            val onOpenKindSheet = remember { { kindSheetVisible = true } }
                            val onSelectExploreTab = remember(pagerState, scope) {
                                { index: Int ->
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                    Unit
                                }
                            }
                            // 顶层玻璃吸顶栏：左搜索 / 右切源+更多（绝不撞字），上滑无残影并切为白色高斯柔焦磨砂 + 圆形按钮
                            ExploreGlassStickyTopBar(
                                title = stringResource(R.string.discovery),
                                activeKindTitle = currentKind?.title,
                                sourceName = selectedSource?.name,
                                kinds = kinds,
                                selectedTabIndex = pagerState.targetPage,
                                collapseProgressProvider = collapseProgressProvider,
                                flatUi = flatUi,
                                hazeState = stickyHazeState,
                                onSearchClick = onSearchSelectedSource,
                                onSwitchModeClick = onSwitchExploreMode,
                                onMoreClick = onOpenSourceSheet,
                                onKindSheetClick = onOpenKindSheet,
                                onTabSelected = onSelectExploreTab,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .zIndex(2f),
                            )
                        }
                    }
                }
            }

            ExploreSourceSelectSheet(
                show = sourceSheetVisible,
                sources = state.sources,
                selectedSourceUrl = state.selectedSourceUrl,
                layoutStyle = layoutStyle,
                onDismissRequest = { sourceSheetVisible = false },
                onSelectSource = { source ->
                    viewModel.onIntent(ExploreMainIntent.SelectSource(source.url))
                },
                onSelectLayoutStyle = { style ->
                    ExploreLayoutStore.setStyle(style)
                },
            )
            ExploreKindSelectSheet(
                show = kindSheetVisible,
                sourceUrl = state.selectedSourceUrl,
                initialSelectedTitles = listOfNotNull(currentKind?.title),
                onDismissRequest = { kindSheetVisible = false },
                onKindsChanged = { viewModel.onIntent(ExploreMainIntent.RetryKinds) },
                onSelected = { selected ->
                    val index = kinds.indexOfFirst { it.url == selected.firstOrNull()?.url }
                    if (index >= 0) scope.launch { pagerState.animateScrollToPage(index) }
                },
            )
        }
    }
}

@Composable
private fun ExploreGlassStickyTopBar(
    title: String,
    activeKindTitle: String?,
    sourceName: String?,
    kinds: List<ExploreKind>,
    selectedTabIndex: Int,
    collapseProgressProvider: () -> Float,
    flatUi: Boolean,
    hazeState: HazeState?,
    onSearchClick: () -> Unit,
    onSwitchModeClick: () -> Unit,
    onMoreClick: () -> Unit,
    onKindSheetClick: () -> Unit,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LegadoTheme.isEInk) {
        EinkExploreStickyTopBar(
            title = title,
            sourceName = sourceName,
            kinds = kinds,
            selectedTabIndex = selectedTabIndex,
            flatUi = flatUi,
            onSearchClick = onSearchClick,
            onSwitchModeClick = onSwitchModeClick,
            onMoreClick = onMoreClick,
            onKindSheetClick = onKindSheetClick,
            onTabSelected = onTabSelected,
            modifier = modifier,
        )
        return
    }
    if (SignalDesign.enabled) {
        SignalExploreStickyTopBar(
            title = title,
            activeKindTitle = activeKindTitle,
            sourceName = sourceName,
            kinds = kinds,
            selectedTabIndex = selectedTabIndex,
            collapseProgressProvider = collapseProgressProvider,
            onSearchClick = onSearchClick,
            onSwitchModeClick = onSwitchModeClick,
            onMoreClick = onMoreClick,
            onKindSheetClick = onKindSheetClick,
            onTabSelected = onTabSelected,
            modifier = modifier,
        )
        return
    }
    val collapseProgress = collapseProgressProvider()
    val isDark = LegadoTheme.isDark
    val flatBarColor = resolveFlatBarSurfaceColor()
    val hasImageBg = LocalAppUiConfiguration.current.theme.hasBackgroundImage(isDark)
    val effectiveHasWallpaper = !LegadoTheme.isEInk && (hasImageBg || io.legado.app.ui.theme.LocalAppBackgroundRendered.current)
    val effectiveProgress = if (flatUi && !effectiveHasWallpaper) 0f else collapseProgress.coerceIn(0f, 1f)

    val exploreBarConfig = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscapeExploreBar = exploreBarConfig.screenWidthDp > exploreBarConfig.screenHeightDp
    val horizontalCutoutInsets = WindowInsets.displayCutout.union(WindowInsets.navigationBars)
        .only(WindowInsetsSides.Horizontal)
    // 静止态：左大标题（发现 + 书源名）与右侧按钮严格水平平行，横屏收紧顶部留白；
    // 上滑态：整行（标题与右侧按钮）同步向上位移到顶部紧贴状态栏的紧凑位置，标题平滑缩为紧凑分类名/发现。
    val collapseP = collapseProgress.coerceIn(0f, 1f)
    val topBreathSpacer = (if (isLandscapeExploreBar) 4.dp else 32.dp) * (1f - collapseP)
    // 扁平化下与发现书源列表页（UnifiedTabTopBar）严格对齐：统一无圆框纯图标按钮，切换不跳变。
    val useCircleButtons = !flatUi
    val displayTitle = if (collapseP > 0.65f) {
        activeKindTitle?.takeIf { it.isNotBlank() } ?: title
    } else {
        title
    }
    val titleFontSp = (if (isLandscapeExploreBar) 24f - 4f * collapseP else 30f - 9f * collapseP).sp
    val titleLineSp = (if (isLandscapeExploreBar) 28f - 4f * collapseP else 36f - 10f * collapseP).sp
    val subtitleAlpha = (1f - collapseP / 0.45f).coerceIn(0f, 1f)
    val animatedTitleColor = if (!flatUi && !effectiveHasWallpaper && isDark && effectiveProgress > 0.005f) {
        lerp(LegadoTheme.colorScheme.onSurface, Color.White, effectiveProgress)
    } else {
        LegadoTheme.colorScheme.onSurface
    }
    val animatedSubtitleColor = if (!flatUi && !effectiveHasWallpaper && isDark && effectiveProgress > 0.005f) {
        lerp(LegadoTheme.colorScheme.onSurfaceVariant, Color.White.copy(alpha = 0.82f), effectiveProgress)
    } else {
        LegadoTheme.colorScheme.onSurfaceVariant
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // 顶栏头部高度、渐进模糊与底边过渡与「书架 / 我的」完全像素级一致
        Box(modifier = Modifier.fillMaxWidth()) {
            if (flatUi && !effectiveHasWallpaper) {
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .windowInsetsPadding(horizontalCutoutInsets),
            ) {
                if (topBreathSpacer > 0.5.dp) {
                    Spacer(modifier = Modifier.height(topBreathSpacer))
                }
                // 主标题与右侧功能按钮严格同一行水平平行；上滑后随 topBreathSpacer 收缩一起平滑位移至顶部紧凑栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isLandscapeExploreBar) 44.dp else 50.dp)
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
                        text = displayTitle,
                        style = LegadoTheme.typography.headlineMedium.copy(
                            fontSize = titleFontSp,
                            lineHeight = titleLineSp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = animatedTitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!sourceName.isNullOrBlank() && subtitleAlpha > 0.02f) {
                        Spacer(modifier = Modifier.width(8.dp))
                        AppText(
                            text = sourceName,
                            style = LegadoTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = animatedSubtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(bottom = 4.dp)
                                .graphicsLayer { alpha = subtitleAlpha },
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExploreTopBarCircleButton(
                        icon = AppIcons.Search,
                        contentDescription = stringResource(R.string.search),
                        showCircleChrome = useCircleButtons,
                        scrollProgress = effectiveProgress,
                        isDark = isDark,
                        onClick = onSearchClick,
                    )
                    ExploreTopBarCircleButton(
                        icon = Icons.Filled.SwapHoriz,
                        contentDescription = stringResource(R.string.explore_source_list),
                        showCircleChrome = useCircleButtons,
                        scrollProgress = effectiveProgress,
                        isDark = isDark,
                        onClick = onSwitchModeClick,
                    )
                    ExploreTopBarCircleButton(
                        icon = AppIcons.MoreVert,
                        contentDescription = stringResource(R.string.explore_select_source),
                        showCircleChrome = useCircleButtons,
                        scrollProgress = effectiveProgress,
                        isDark = isDark,
                        onClick = onMoreClick,
                    )
                }
                }
            }
        }

        // 下方横向分类条独立在顶栏下方，确保「发现」顶栏毛玻璃区域高度与「书架 / 我的」完全一致
        if (kinds.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(horizontalCutoutInsets),
            ) {
                if (flatUi && !effectiveHasWallpaper) {
                    AppTabRow(
                        tabTitles = kinds.map { it.title },
                        selectedTabIndex = selectedTabIndex,
                        onTabSelected = onTabSelected,
                        horizontalPadding = 12.dp,
                        leadingAction = {
                            AppTabRowIconButton(
                                onClick = onKindSheetClick,
                                icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                contentDescription = stringResource(R.string.select_or_search_category),
                            )
                        },
                    )
                } else {
                    ExploreGlassKindBar(
                        kinds = kinds,
                        selectedTabIndex = selectedTabIndex,
                        scrollProgress = effectiveProgress,
                        isDark = isDark,
                        onKindSheetClick = onKindSheetClick,
                        onTabSelected = onTabSelected,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreGlassKindBar(
    kinds: List<ExploreKind>,
    selectedTabIndex: Int,
    scrollProgress: Float,
    isDark: Boolean,
    onKindSheetClick: () -> Unit,
    onTabSelected: (Int) -> Unit,
) {
    if (SignalDesign.enabled) {
        SignalExploreKindBar(
            kinds = kinds,
            selectedTabIndex = selectedTabIndex,
            onKindSheetClick = onKindSheetClick,
            onTabSelected = onTabSelected,
        )
        return
    }
    val p = scrollProgress.coerceIn(0f, 1f)
    val hasWallpaper = !LegadoTheme.isEInk &&
        (LocalAppUiConfiguration.current.theme.hasBackgroundImage(isDark) || io.legado.app.ui.theme.LocalAppBackgroundRendered.current)
    val globalGlass = isGlobalGlassBlurActive() || hasWallpaper
    val listState = rememberLazyListState()
    LaunchedEffect(selectedTabIndex) {
        if (selectedTabIndex in kinds.indices) {
            listState.animateScrollToItem(selectedTabIndex)
        }
    }
    // 发现页下方整排按钮（左侧 [≡] + 选中分类胶囊 + 右侧未选中胶囊）统一使用右侧分类胶囊的清透磨砂渲染，
    // 不再套用右上角圆形按钮的深色/高白边渲染，保持整行质感完全一致。
    val unifiedGlassBg = resolveThemedControlSurfaceColor(
        scrollProgress = p,
        baseLightAlpha = if (p > 0.08f || globalGlass) 0.28f else 0.78f,
        baseDarkAlpha = if (p > 0.08f || globalGlass) 0.22f else 0.70f,
    )
    val rowPillGlassBg = if (p > 0.08f || globalGlass) {
        unifiedGlassBg.copy(
            alpha = unifiedGlassBg.alpha * (if (globalGlass) 0.72f + 0.28f * p else p)
        )
    } else {
        Color.Transparent
    }
    val rowPillGlassBorder = when {
        (p > 0.10f || globalGlass) && isDark -> Color.White.copy(alpha = 0.18f)
        p > 0.10f || globalGlass -> Color.White.copy(alpha = 0.46f * (if (globalGlass) 0.6f + 0.4f * p else p))
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 左侧 [≡] 分类菜单按钮：与右侧分类胶囊完全一致的玻璃底色与细边渲染
        val menuBtnBg = if (p > 0.08f || globalGlass) rowPillGlassBg else unifiedGlassBg
        val menuBtnBorder = if (p > 0.10f || globalGlass) {
            rowPillGlassBorder
        } else if (isDark) {
            Color.White.copy(alpha = 0.16f)
        } else {
            LegadoTheme.colorScheme.outline.copy(alpha = 0.12f)
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(menuBtnBg, CircleShape)
                .border(0.6.dp, menuBtnBorder, CircleShape)
                .clickable(onClick = onKindSheetClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                contentDescription = stringResource(R.string.select_or_search_category),
                tint = LegadoTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
        }

        // 右侧横向分类胶囊条：选中项与未选中项统一使用相同玻璃材质与细边，仅以字重/文字对比度柔和区分当前选中分类
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            itemsIndexed(
                items = kinds,
                key = { index, kind -> "${index}_${kind.title}_${kind.url}" },
            ) { index, kind ->
                val selected = index == selectedTabIndex
                val pillBg by animateColorAsState(
                    targetValue = when {
                        p > 0.08f || globalGlass -> rowPillGlassBg
                        selected -> unifiedGlassBg
                        else -> Color.Transparent
                    },
                    label = "ExploreKindPillBg",
                )
                val pillBorder by animateColorAsState(
                    targetValue = when {
                        p > 0.10f || globalGlass -> rowPillGlassBorder
                        selected && isDark -> Color.White.copy(alpha = 0.18f)
                        selected -> LegadoTheme.colorScheme.outline.copy(alpha = 0.14f)
                        else -> Color.Transparent
                    },
                    label = "ExploreKindPillBorder",
                )
                val textColor by animateColorAsState(
                    targetValue = when {
                        selected -> LegadoTheme.colorScheme.onSurface
                        isDark -> Color.White.copy(alpha = 0.78f + 0.16f * p)
                        else -> lerp(LegadoTheme.colorScheme.onSurfaceVariant, LegadoTheme.colorScheme.onSurface, p)
                    },
                    label = "ExploreKindPillText",
                )
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(pillBg, CircleShape)
                        .border(0.6.dp, pillBorder, CircleShape)
                        .clickable { onTabSelected(index) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = kind.title,
                        style = LegadoTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreTopBarCircleButton(
    icon: ImageVector,
    contentDescription: String,
    showCircleChrome: Boolean,
    scrollProgress: Float,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val p = scrollProgress.coerceIn(0f, 1f)
    val hasWallpaper = !LegadoTheme.isEInk &&
        (LocalAppUiConfiguration.current.theme.hasBackgroundImage(isDark) || io.legado.app.ui.theme.LocalAppBackgroundRendered.current)
    val globalGlass = isGlobalGlassBlurActive() || hasWallpaper
    // 右上角搜索/切源/更多三个圆钮与下方「月榜 / 最近更新」完全统一通透磨砂玻璃材质（不再实心发白）
    val circleBg = if (showCircleChrome) {
        resolveThemedControlSurfaceColor(
            scrollProgress = p,
            baseLightAlpha = if (p > 0.08f || globalGlass) 0.28f else 0.78f,
            baseDarkAlpha = if (p > 0.08f || globalGlass) 0.22f else 0.70f,
        )
    } else {
        Color.Transparent
    }
    val circleBorder = if (showCircleChrome) {
        when {
            isDark -> Color.White.copy(alpha = if (p > 0.08f || globalGlass) 0.26f else 0.16f)
            p > 0.08f || globalGlass -> Color.White.copy(alpha = 0.56f)
            else -> LegadoTheme.colorScheme.outline.copy(alpha = 0.12f)
        }
    } else Color.Transparent
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(circleBg, CircleShape)
            .then(
                if (showCircleChrome) Modifier.border(0.65.dp, circleBorder, CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = LegadoTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun EinkExploreStickyTopBar(
    title: String,
    sourceName: String?,
    kinds: List<ExploreKind>,
    selectedTabIndex: Int,
    flatUi: Boolean,
    onSearchClick: () -> Unit,
    onSwitchModeClick: () -> Unit,
    onMoreClick: () -> Unit,
    onKindSheetClick: () -> Unit,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = LegadoTheme.isDark
    val paper = io.legado.app.ui.theme.EinkDesign.paper(dark)
    val paperAlt = io.legado.app.ui.theme.EinkDesign.paperAlt(dark)
    val ink = io.legado.app.ui.theme.EinkDesign.ink(dark)
    val border = io.legado.app.ui.theme.EinkDesign.border(dark)
    val hairline = io.legado.app.ui.theme.EinkDesign.hairline(dark)
    val listState = rememberLazyListState()
    LaunchedEffect(selectedTabIndex) {
        if (selectedTabIndex in kinds.indices) {
            listState.animateScrollToItem(selectedTabIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(paper)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(20.dp)
                        .background(ink)
                )
                AppText(
                    text = title,
                    style = LegadoTheme.typography.headlineSmall.copy(
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!sourceName.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (flatUi) Modifier.background(
                                    paperAlt,
                                    androidx.compose.foundation.shape.RoundedCornerShape(3.dp),
                                ) else Modifier.border(
                                    1.dp,
                                    border,
                                    androidx.compose.foundation.shape.RoundedCornerShape(3.dp),
                                )
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        AppText(
                            text = sourceName,
                            style = LegadoTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TopBarActionButton(
                    onClick = onSearchClick,
                    imageVector = AppIcons.Search,
                    contentDescription = stringResource(R.string.search),
                )
                TopBarActionButton(
                    onClick = onSwitchModeClick,
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = stringResource(R.string.explore_source_list),
                )
                TopBarActionButton(
                    onClick = onMoreClick,
                    imageVector = AppIcons.MoreVert,
                    contentDescription = stringResource(R.string.explore_select_source),
                )
            }
        }
        if (kinds.isNotEmpty()) {
            val chipShape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(chipShape)
                        .background(if (flatUi) paperAlt else paper)
                        .then(
                            if (flatUi) Modifier
                            else Modifier.border(1.dp, border, chipShape)
                        )
                        .clickable(onClick = onKindSheetClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                        contentDescription = stringResource(R.string.select_or_search_category),
                        tint = ink,
                        modifier = Modifier.size(18.dp),
                    )
                }
                LazyRow(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    contentPadding = PaddingValues(end = 4.dp),
                ) {
                    itemsIndexed(
                        items = kinds,
                        key = { index, kind -> "eink_${index}_${kind.title}_${kind.url}" },
                    ) { index, kind ->
                        val selected = index == selectedTabIndex
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(chipShape)
                                .background(
                                    when {
                                        selected -> ink
                                        flatUi -> Color.Transparent
                                        else -> paper
                                    }
                                )
                                .then(
                                    when {
                                        selected -> Modifier
                                        flatUi -> Modifier
                                        else -> Modifier.border(1.dp, hairline, chipShape)
                                    }
                                )
                                .clickable { onTabSelected(index) }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppText(
                                text = kind.title,
                                style = LegadoTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                                color = if (selected) paper else ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
        androidx.compose.material3.HorizontalDivider(
            thickness = if (flatUi) 0.5.dp else 1.25.dp,
            color = if (flatUi) hairline else border,
        )
    }
}

// ── Signal P5×ZZZ：发现页黑底斜切顶栏（替代毛玻璃顶栏） ─────────────────────
@Composable
private fun SignalExploreStickyTopBar(
    title: String,
    activeKindTitle: String?,
    sourceName: String?,
    kinds: List<ExploreKind>,
    selectedTabIndex: Int,
    collapseProgressProvider: () -> Float,
    onSearchClick: () -> Unit,
    onSwitchModeClick: () -> Unit,
    onMoreClick: () -> Unit,
    onKindSheetClick: () -> Unit,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val collapseP = collapseProgressProvider().coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xEE004CE0), Color(0xCC0036B0), Color(0x88002890))
                )
            )
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val topBreath = 8.dp * (1f - collapseP)
            if (topBreath > 0.5.dp) {
                Spacer(modifier = Modifier.height(topBreath))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(start = 12.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    AppText(
                        text = "◀",
                        style = LegadoTheme.typography.labelLarge,
                        color = SignalDesign.scarlet,
                        fontWeight = FontWeight.Black,
                    )
                    val titleShape = CutCornerShape(topEnd = 9.dp, bottomStart = 6.dp)
                    Box(
                        modifier = Modifier
                            .graphicsLayer { rotationZ = -2.2f }
                            .drawWithCache {
                                val outline = titleShape.createOutline(size, layoutDirection, this)
                                val shift = 3.dp.toPx()
                                onDrawBehind {
                                    translate(shift, shift) { drawOutline(outline, SignalDesign.p3rNavy) }
                                    translate(shift * 0.5f, shift * 0.5f) { drawOutline(outline, SignalDesign.scarlet) }
                                }
                            }
                            .clip(titleShape)
                            .background(Color.White)
                            .border(1.6.dp, SignalDesign.p3rNavy, titleShape)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    ) {
                        AppText(
                            text = if (collapseP > 0.65f) {
                                activeKindTitle?.takeIf { it.isNotBlank() } ?: title
                            } else title,
                            style = LegadoTheme.typography.headlineMedium.copy(
                                fontSize = (20f - 3f * collapseP).sp,
                                lineHeight = (24f - 3f * collapseP).sp,
                                fontWeight = FontWeight.Black,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            ),
                            color = SignalDesign.p3rNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!sourceName.isNullOrBlank()) {
                        val srcShape = CutCornerShape(topEnd = 6.dp, bottomStart = 6.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(srcShape)
                                .background(SignalDesign.p3rNavy)
                                .border(1.5.dp, SignalDesign.p3rCyan, srcShape)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            AppText(
                                text = sourceName,
                                style = LegadoTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                                color = SignalDesign.p3rCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SignalTopBarButton(AppIcons.Search, SignalDesign.scarlet, Color.White, onSearchClick)
                    SignalTopBarButton(Icons.Filled.SwapHoriz, Color.White, SignalDesign.p3rNavy, onSwitchModeClick)
                    SignalTopBarButton(AppIcons.MoreVert, Color.White, SignalDesign.p3rNavy, onMoreClick)
                }
            }
            if (kinds.isNotEmpty()) {
                SignalExploreKindBar(
                    kinds = kinds,
                    selectedTabIndex = selectedTabIndex,
                    onKindSheetClick = onKindSheetClick,
                    onTabSelected = onTabSelected,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(SignalDesign.p3rCyan, SignalDesign.p3rAzure, Color.Transparent)
                        )
                    )
            )
        }
    }
}

@Composable
private fun SignalTopBarButton(
    icon: ImageVector,
    background: Color,
    tint: Color,
    onClick: () -> Unit,
) {
    val shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp)
    Box(
        modifier = Modifier
            .size(36.dp)
            .drawWithCache {
                val outline = shape.createOutline(size, layoutDirection, this)
                onDrawBehind {
                    translate(3.dp.toPx(), 3.dp.toPx()) { drawOutline(outline, SignalDesign.p3rNavy) }
                }
            }
            .clip(shape)
            .background(background)
            .border(1.8.dp, SignalDesign.p3rNavy, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SignalExploreKindBar(
    kinds: List<ExploreKind>,
    selectedTabIndex: Int,
    onKindSheetClick: () -> Unit,
    onTabSelected: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedTabIndex) {
        if (selectedTabIndex in kinds.indices) {
            listState.animateScrollToItem(selectedTabIndex)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val menuShape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp)
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(menuShape)
                .background(SignalDesign.p3rNavy)
                .border(1.6.dp, SignalDesign.p3rCyan, menuShape)
                .clickable(onClick = onKindSheetClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                contentDescription = stringResource(R.string.select_or_search_category),
                tint = SignalDesign.p3rCyan,
                modifier = Modifier.size(18.dp),
            )
        }
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(end = 6.dp),
        ) {
            itemsIndexed(
                items = kinds,
                key = { index, kind -> "signal_${index}_${kind.title}_${kind.url}" },
            ) { index, kind ->
                val selected = index == selectedTabIndex
                val shape = CutCornerShape(topEnd = 9.dp, bottomStart = 6.dp)
                Box(
                    modifier = Modifier
                        .height(33.dp)
                        .graphicsLayer { rotationZ = if (selected) -2.4f else -1.2f }
                        .then(
                            if (selected) Modifier.drawWithCache {
                                val outline = shape.createOutline(size, layoutDirection, this)
                                val shift = 3.dp.toPx()
                                onDrawBehind {
                                    translate(shift, shift) { drawOutline(outline, SignalDesign.scarlet) }
                                }
                            } else Modifier
                        )
                        .clip(shape)
                        .background(if (selected) Color.White else Color(0xCC061C5E))
                        .border(
                            width = if (selected) 1.8.dp else 1.3.dp,
                            color = if (selected) SignalDesign.p3rNavy else SignalDesign.p3rCyan.copy(alpha = 0.72f),
                            shape = shape,
                        )
                        .clickable { onTabSelected(index) }
                        .padding(horizontal = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = kind.title,
                        style = LegadoTheme.typography.labelLarge.copy(
                            fontStyle = if (selected) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
                        ),
                        fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
                        color = if (selected) SignalDesign.p3rNavy else SignalDesign.p3rCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
