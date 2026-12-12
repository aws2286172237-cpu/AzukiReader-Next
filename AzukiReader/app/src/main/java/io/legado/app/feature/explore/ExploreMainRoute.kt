package io.legado.app.feature.explore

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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

            val stickyHazeState = remember(flatUi) {
                if (!flatUi) HazeState() else null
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
                    val rawCollapseProgress = (tabScrollProgressMap[pagerState.currentPage] ?: 0f)
                        .coerceIn(0f, 1f)
                    val collapseProgress by animateFloatAsState(
                        targetValue = rawCollapseProgress,
                        animationSpec = tween(durationMillis = 120),
                        label = "ExploreHeaderCollapseProgress",
                    )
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
                                                tabScrollProgressMap[page] = progress
                                            },
                                        )
                                    }
                                }
                            }

                            // 顶层玻璃吸顶栏：左搜索 / 右切源+更多（绝不撞字），上滑无残影并切为白色高斯柔焦磨砂 + 圆形按钮
                            ExploreGlassStickyTopBar(
                                title = stringResource(R.string.discovery),
                                activeKindTitle = currentKind?.title,
                                sourceName = selectedSource?.name,
                                kinds = kinds,
                                selectedTabIndex = pagerState.targetPage,
                                collapseProgress = collapseProgress,
                                flatUi = flatUi,
                                hazeState = stickyHazeState,
                                onSearchClick = {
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
                                },
                                onSwitchModeClick = {
                                    viewModel.onIntent(ExploreMainIntent.ShowContent(false))
                                },
                                onMoreClick = { sourceSheetVisible = true },
                                onKindSheetClick = { kindSheetVisible = true },
                                onTabSelected = { index ->
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                },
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
    collapseProgress: Float,
    flatUi: Boolean,
    hazeState: HazeState?,
    onSearchClick: () -> Unit,
    onSwitchModeClick: () -> Unit,
    onMoreClick: () -> Unit,
    onKindSheetClick: () -> Unit,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LegadoTheme.isDark
    val flatBarColor = resolveFlatBarSurfaceColor()
    val hasImageBg = LocalAppUiConfiguration.current.theme.hasBackgroundImage(isDark)
    val effectiveProgress = if (flatUi) 0f else collapseProgress.coerceIn(0f, 1f)

    // 静止态：左大标题（发现 + 书源名）与右侧按钮严格水平平行，上方留 32dp 舒展间距；
    // 上滑态：整行（标题与右侧按钮）同步向上位移到顶部紧贴状态栏的紧凑位置，标题平滑缩为紧凑分类名/发现。
    val collapseP = collapseProgress.coerceIn(0f, 1f)
    val topBreathSpacer = 32.dp * (1f - collapseP)
    val useCircleButtons = !flatUi
    val displayTitle = if (collapseP > 0.65f) {
        activeKindTitle?.takeIf { it.isNotBlank() } ?: title
    } else {
        title
    }
    val titleFontSp = (30f - 9f * collapseP).sp
    val titleLineSp = (36f - 10f * collapseP).sp
    val subtitleAlpha = (1f - collapseP / 0.45f).coerceIn(0f, 1f)
    val animatedTitleColor = if (!flatUi && effectiveProgress > 0.005f) {
        lerp(LegadoTheme.colorScheme.onSurface, Color.White, effectiveProgress)
    } else {
        LegadoTheme.colorScheme.onSurface
    }
    val animatedSubtitleColor = if (!flatUi && effectiveProgress > 0.005f) {
        lerp(LegadoTheme.colorScheme.onSurfaceVariant, Color.White.copy(alpha = 0.82f), effectiveProgress)
    } else {
        LegadoTheme.colorScheme.onSurfaceVariant
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // 底层背景：扁平化为纯白通栏（有壁纸时透明）；非扁平化复刻 ColorOS 16 渐进式模糊 + 顶部柔和暗渐变遮罩（零硬边界）
        if (flatUi) {
            if (!hasImageBg) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(flatBarColor)
                )
            }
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
                .statusBarsPadding(),
        ) {
            if (topBreathSpacer > 0.5.dp) {
                Spacer(modifier = Modifier.height(topBreathSpacer))
            }
            // 主标题与右侧功能按钮严格同一行水平平行；上滑后随 topBreathSpacer 收缩一起平滑位移至顶部紧凑栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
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

            // 下方横向分类条：非扁平模式下为通透玻璃胶囊（配合背后常驻渐进模糊层，零 isAttached 崩溃风险）
            if (kinds.isNotEmpty()) {
                if (flatUi) {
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
    val p = scrollProgress.coerceIn(0f, 1f)
    val globalGlass = isGlobalGlassBlurActive()
    val listState = rememberLazyListState()
    LaunchedEffect(selectedTabIndex) {
        if (selectedTabIndex in kinds.indices) {
            listState.animateScrollToItem(selectedTabIndex)
        }
    }
    val glassSheenBrush = remember(isDark, globalGlass) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (isDark) 0.16f else if (globalGlass) 0.46f else 0.28f),
            1f to Color.White.copy(alpha = if (isDark) 0.03f else 0.06f),
        )
    }
    val themedControlBg = resolveThemedControlSurfaceColor(scrollProgress = p)
    val themedUnselectedBg = resolveThemedControlSurfaceColor(
        scrollProgress = p,
        baseLightAlpha = if (globalGlass) 0.34f else 0.22f,
        baseDarkAlpha = if (globalGlass) 0.24f else 0.16f,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 左侧 [≡] 分类菜单按钮：与当前主题背景自然融色，开启全局玻璃时通透发光
        val menuBtnBorder = when {
            globalGlass -> Color.White.copy(alpha = if (isDark) 0.26f else 0.78f)
            isDark -> Color.White.copy(alpha = 0.16f + 0.12f * p)
            else -> lerp(LegadoTheme.colorScheme.outline.copy(alpha = 0.12f), Color.White.copy(alpha = 0.64f), p)
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(themedControlBg, CircleShape)
                .background(glassSheenBrush, CircleShape)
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

        // 右侧横向分类胶囊条：选中胶囊与背景主题融色，开启全局玻璃/上滑时呈现通透磨砂玻璃质感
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
                        selected -> themedControlBg
                        p > 0.08f || globalGlass -> themedUnselectedBg.copy(
                            alpha = themedUnselectedBg.alpha * (if (globalGlass) 0.55f + 0.45f * p else p)
                        )
                        else -> Color.Transparent
                    },
                    label = "ExploreKindPillBg",
                )
                val pillBorder by animateColorAsState(
                    targetValue = when {
                        selected && globalGlass -> Color.White.copy(alpha = if (isDark) 0.28f else 0.80f)
                        selected && isDark -> Color.White.copy(alpha = 0.22f)
                        selected -> lerp(LegadoTheme.colorScheme.outline.copy(alpha = 0.12f), Color.White.copy(alpha = 0.68f), p)
                        (p > 0.12f || globalGlass) && isDark -> Color.White.copy(alpha = 0.14f)
                        p > 0.12f || globalGlass -> Color.White.copy(alpha = 0.46f * (if (globalGlass) 0.5f + 0.5f * p else p))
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
                        .then(if (selected) Modifier.background(glassSheenBrush, CircleShape) else Modifier)
                        .border(0.6.dp, pillBorder, CircleShape)
                        .clickable { onTabSelected(index) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = kind.title,
                        style = LegadoTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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
    val globalGlass = isGlobalGlassBlurActive()
    val circleBg = if (showCircleChrome) {
        resolveThemedControlSurfaceColor(scrollProgress = p)
    } else {
        Color.Transparent
    }
    val circleBorder = if (showCircleChrome) {
        when {
            globalGlass -> Color.White.copy(alpha = if (isDark) 0.28f else 0.80f)
            isDark -> Color.White.copy(alpha = 0.16f + 0.12f * p)
            else -> lerp(LegadoTheme.colorScheme.outline.copy(alpha = 0.12f), Color.White.copy(alpha = 0.68f), p)
        }
    } else Color.Transparent
    val glassSheenBrush = remember(isDark, globalGlass) {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (isDark) 0.16f else if (globalGlass) 0.46f else 0.28f),
            1f to Color.White.copy(alpha = if (isDark) 0.03f else 0.06f),
        )
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .then(
                if (showCircleChrome) {
                    Modifier.shadow(
                        elevation = (2.5f * (1f - 0.45f * p)).dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.08f),
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(circleBg, CircleShape)
            .then(if (showCircleChrome) Modifier.background(glassSheenBrush, CircleShape) else Modifier)
            .then(
                if (showCircleChrome) Modifier.border(0.6.dp, circleBorder, CircleShape)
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
