package io.legado.app.feature.explore

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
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

            // 追踪列表上滑距离，驱动「发现」大字上移渐隐 + 分类条玻璃吸顶（绝不拦截任何滚动手势）
            val collapseRangeDp = 56.dp
            val collapseRangePx = with(density) { collapseRangeDp.toPx() }
            var collapseOffsetPx by remember { mutableFloatStateOf(0f) }

            // 切换分类、排版视图或书源时平滑恢复顶部展开态
            LaunchedEffect(pagerState.currentPage, layoutStyle, state.showContent) {
                collapseOffsetPx = 0f
            }

            val headerSyncConnection = remember(collapseRangePx) {
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource,
                    ): Offset {
                        // 向上滚动列表时 consumed.y < 0 -> collapseOffsetPx 增加；向下滚动时减小
                        val deltaY = consumed.y
                        if (deltaY != 0f) {
                            collapseOffsetPx = (collapseOffsetPx - deltaY)
                                .coerceIn(0f, collapseRangePx)
                        }
                        return Offset.Zero
                    }
                }
            }

            val stickyHazeState = remember(flatUi) {
                if (!flatUi) HazeState() else null
            }

            val statusBarTopDp = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
            val actionRowHeightDp = 48.dp
            val tabRowHeightDp = if (kinds.isNotEmpty()) 48.dp else 0.dp
            val expandedHeaderHeightDp = statusBarTopDp + actionRowHeightDp + collapseRangeDp + tabRowHeightDp

            var sourceSheetVisible by remember { mutableStateOf(false) }
            var kindSheetVisible by remember { mutableStateOf(false) }

            Crossfade(
                targetState = state.showContent,
                label = "ExploreMainMode",
            ) { showContent ->
                if (!showContent) {
                    var sourceGroupMenuExpanded by remember { mutableStateOf(false) }
                    var sourceListScrolled by remember { mutableStateOf(false) }
                    val sourceScrollTracker = remember {
                        object : NestedScrollConnection {
                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource,
                            ): Offset {
                                if (consumed.y < -1f) sourceListScrolled = true
                                else if (consumed.y > 1f && available.y > 1f) sourceListScrolled = false
                                return Offset.Zero
                            }
                        }
                    }
                    AppScaffold(
                        modifier = Modifier.nestedScroll(sourceScrollTracker),
                        contentWindowInsets = WindowInsets(0),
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
                                isScrolled = sourceListScrolled,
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
                        )
                    }
                } else {
                    val collapseProgress = (collapseOffsetPx / collapseRangePx).coerceIn(0f, 1f)
                    AppScaffold(
                        modifier = Modifier.nestedScroll(headerSyncConnection),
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
                                        )
                                    }
                                }
                            }

                            // 顶层玻璃吸顶栏：左搜索 / 右切源+更多（绝不撞字），上滑渐隐大字并吸顶分类条
                            ExploreGlassStickyTopBar(
                                title = stringResource(R.string.discovery),
                                sourceName = selectedSource?.name,
                                kinds = kinds,
                                selectedTabIndex = pagerState.targetPage,
                                collapseProgress = collapseProgress,
                                collapseOffsetPx = collapseOffsetPx,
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
    sourceName: String?,
    kinds: List<ExploreKind>,
    selectedTabIndex: Int,
    collapseProgress: Float,
    collapseOffsetPx: Float,
    flatUi: Boolean,
    hazeState: HazeState?,
    onSearchClick: () -> Unit,
    onSwitchModeClick: () -> Unit,
    onMoreClick: () -> Unit,
    onKindSheetClick: () -> Unit,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = LegadoTheme.colorScheme.background
    val isSticky = collapseProgress > 0.04f
    val headerBgColor = when {
        flatUi -> bgColor
        isSticky -> bgColor.copy(alpha = 0.72f + 0.14f * (1f - collapseProgress))
        else -> bgColor.copy(alpha = 0.92f)
    }
    val glassModifier = if (!flatUi && isSticky && hazeState != null) {
        Modifier
            .responsiveHazeEffect(state = hazeState)
            .background(headerBgColor)
    } else {
        Modifier.background(headerBgColor)
    }

    val expandedTitleHeight = 56.dp * (1f - collapseProgress)
    val collapsedTitleAlpha = ((collapseProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val largeTitleAlpha = (1f - collapseProgress * 1.15f).coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(glassModifier)
                .statusBarsPadding(),
        ) {
            // 第一行：分边按钮排位 —— 最左搜索，中间收起态小字，最右切源 + 更多/布局
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopBarActionButton(
                    onClick = onSearchClick,
                    imageVector = AppIcons.Search,
                    contentDescription = stringResource(R.string.search),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                        .graphicsLayer { alpha = collapsedTitleAlpha },
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = if (!sourceName.isNullOrBlank()) "$title · $sourceName" else title,
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = LegadoTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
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

            // 第二行：可随滚动上移渐隐的「发现」大标题 + 当前书源名
            if (expandedTitleHeight > 0.5.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(expandedTitleHeight)
                        .clipToBounds(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .align(Alignment.BottomStart)
                            .padding(bottom = 8.dp)
                            .graphicsLayer {
                                translationY = -collapseOffsetPx * 0.42f
                                alpha = largeTitleAlpha
                            },
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        AppText(
                            text = title,
                            style = LegadoTheme.typography.headlineMedium.copy(
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = LegadoTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        if (!sourceName.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(10.dp))
                            AppText(
                                text = sourceName,
                                style = LegadoTheme.typography.bodyMedium,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(bottom = 3.dp),
                            )
                        }
                    }

                    // 上滑时在顶部边界施加柔和渐隐遮罩，隐约露出字脚与柔影过渡
                    if (collapseProgress > 0.02f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(20.dp)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            headerBgColor,
                                            Color.Transparent,
                                        )
                                    )
                                ),
                        )
                    }
                }
            }

            // 第三行：横向分类条，顺势随大字收起后与动作行融为一体吸顶
            if (kinds.isNotEmpty()) {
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
            }
        }

        // 非扁平吸顶时底部叠加一层柔和渐隐光影，让滑过的列表自然穿入玻璃之下
        if (!flatUi && isSticky) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.05f * collapseProgress),
                                Color.Transparent,
                            )
                        )
                    ),
            )
        }
    }
}
