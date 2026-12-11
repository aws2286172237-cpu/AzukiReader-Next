package io.legado.app.feature.explore

import androidx.compose.animation.Crossfade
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

            // 追踪列表上滑距离，驱动紧凑大标题收起 + 白色高斯柔焦吸顶栏（绝不拦截任何滚动手势）
            val collapseRangeDp = 42.dp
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
            val actionRowHeightDp = 50.dp
            val tabRowHeightDp = if (kinds.isNotEmpty()) 44.dp else 0.dp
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
    val bgColor = LegadoTheme.colorScheme.background
    val flatBarColor = resolveFlatBarSurfaceColor()
    val hasImageBg = LocalAppUiConfiguration.current.theme.hasBackgroundImage(isDark)
    val isSticky = collapseProgress > 0.08f
    val globalGlassActive = isGlobalGlassBlurActive()

    // 吸顶时采用全引擎通用的干净高斯柔焦白色磨砂模糊（深色模式为中性深炭磨砂；
    // 开启全局透明玻璃模糊并选彩色主题时柔和混入 10% 主题色），底层封面柔和雾化绝不出现脏乱透字。
    val frostSolidColor = if (globalGlassActive) {
        resolveGlobalGlassSurfaceColor(alpha = 1f)
    } else if (isDark) {
        Color(0xFF141416)
    } else {
        Color.White
    }
    val frostTintColor = frostSolidColor.copy(alpha = if (isDark) 0.80f else 0.82f)
    val frostStyle = if (globalGlassActive) {
        rememberGlobalGlassHazeStyle(blurRadiusDp = 26, tintAlpha = if (isDark) 0.74f else 0.76f)
    } else {
        HazeLegado.custom(
            containerColor = frostSolidColor,
            blurRadius = 26,
            blurAlpha = if (isDark) 74 else 78,
        )
    }
    val surfaceModifier = when {
        hasImageBg && isSticky && !flatUi && hazeState != null -> Modifier
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = frostStyle,
            )
            .background(frostTintColor.copy(alpha = (0.30f * collapseProgress).coerceIn(0f, 0.30f)))
        hasImageBg && isSticky -> Modifier.background(bgColor.copy(alpha = 0.54f))
        hasImageBg -> Modifier.background(Color.Transparent)
        flatUi -> Modifier.background(flatBarColor)
        isSticky && hazeState != null -> Modifier
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = frostStyle,
            )
            .background(frostTintColor.copy(alpha = (0.35f * collapseProgress).coerceIn(0f, 0.35f)))
        isSticky -> Modifier.background(frostTintColor.copy(alpha = 0.94f))
        else -> Modifier.background(bgColor)
    }

    // 严格互斥两段式显隐，彻底根除半截被截断重影文字：
    // 展开大标题在 0..0.42 区间内干净消失；居中简洁标题在 0.52..1.0 区间内优雅淡入。
    val expandedTitleHeight = 42.dp * (1f - collapseProgress).coerceIn(0f, 1f)
    val largeTitleAlpha = (1f - collapseProgress / 0.42f).coerceIn(0f, 1f)
    val collapsedTitleAlpha = ((collapseProgress - 0.52f) / 0.48f).coerceIn(0f, 1f)
    // 非扁平化模式全站顶栏功能按钮统一包裹精致纯白圆形外圈，与底部悬浮白胶囊呼应；扁平模式无圆框。
    val useCircleButtons = !flatUi
    val stickyCenterTitle = activeKindTitle?.takeIf { it.isNotBlank() } ?: title

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(surfaceModifier)
                .statusBarsPadding(),
        ) {
            // 第一行：左搜索 / 中吸顶居中简洁标题 / 右切源 + 更多（非扁平化统一纯白圆形按钮）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExploreTopBarCircleButton(
                    icon = AppIcons.Search,
                    contentDescription = stringResource(R.string.search),
                    showCircleChrome = useCircleButtons,
                    isDark = isDark,
                    onClick = onSearchClick,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .graphicsLayer { alpha = collapsedTitleAlpha },
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = stickyCenterTitle,
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = LegadoTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExploreTopBarCircleButton(
                        icon = Icons.Filled.SwapHoriz,
                        contentDescription = stringResource(R.string.explore_source_list),
                        showCircleChrome = useCircleButtons,
                        isDark = isDark,
                        onClick = onSwitchModeClick,
                    )
                    ExploreTopBarCircleButton(
                        icon = AppIcons.MoreVert,
                        contentDescription = stringResource(R.string.explore_select_source),
                        showCircleChrome = useCircleButtons,
                        isDark = isDark,
                        onClick = onMoreClick,
                    )
                }
            }

            // 第二行：紧凑大标题 + 书源名（上滑即干净收起淡出，绝无半截重影）
            if (expandedTitleHeight > 1.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(expandedTitleHeight)
                        .clipToBounds(),
                ) {
                    if (largeTitleAlpha > 0.02f) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .align(Alignment.CenterStart)
                                .graphicsLayer { alpha = largeTitleAlpha },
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
                                Spacer(modifier = Modifier.width(8.dp))
                                AppText(
                                    text = sourceName,
                                    style = LegadoTheme.typography.bodySmall,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .padding(bottom = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 第三行：横向分类条，顺势吸顶融入柔焦磨砂栏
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

        // 吸顶底部柔和过渡羽化带，让下方滚动封面自然柔焦融入
        if (!flatUi && isSticky) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                (if (isDark) Color(0xFF141416) else Color.White).copy(alpha = 0.28f * collapseProgress),
                                Color.Transparent,
                            )
                        )
                    ),
            )
        }
    }
}

@Composable
private fun ExploreTopBarCircleButton(
    icon: ImageVector,
    contentDescription: String,
    showCircleChrome: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val circleBg = if (showCircleChrome) {
        if (isDark) Color(0xFF262629).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f)
    } else {
        Color.Transparent
    }
    val circleBorder = if (showCircleChrome) {
        BorderStroke(
            width = 0.5.dp,
            color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f),
        )
    } else null
    Surface(
        shape = CircleShape,
        color = circleBg,
        border = circleBorder,
        shadowElevation = if (showCircleChrome) 3.dp else 0.dp,
        tonalElevation = 0.dp,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = LegadoTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
