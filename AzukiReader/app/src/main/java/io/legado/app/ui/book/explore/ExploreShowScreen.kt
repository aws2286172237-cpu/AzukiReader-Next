package io.legado.app.ui.book.explore

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import io.legado.app.ui.theme.SignalBackdrop
import io.legado.app.ui.theme.SignalDesign
import io.legado.app.ui.theme.AppMotion
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed as staggeredItemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.text.AppText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.data.entities.SearchBook
import io.legado.app.domain.model.BookShelfState
import io.legado.app.ui.main.bookCoverSharedElementKey
import io.legado.app.ui.theme.LocalBottomOverlayPadding
import io.legado.app.ui.util.rememberGuardedNavigation
import io.legado.app.ui.util.rememberInteractiveLifecycle
import io.legado.app.ui.widget.components.AppPullToRefresh
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.LoadMoreFooter
import io.legado.app.ui.widget.components.book.SearchBookGridItem
import io.legado.app.ui.widget.components.book.SearchBookListItem
import io.legado.app.ui.widget.components.book.SearchBookPreviewSheet
import io.legado.app.ui.widget.components.conflict.BookshelfConflictSheet
import io.legado.app.ui.widget.components.explore.ExploreKindSelectSheet
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.settingItem.CompactClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.CompactSliderSettingItem
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarScrollBehavior
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.ui.widget.components.topbar.TopBarTextActionButton
import io.legado.app.utils.toastOnUi
import org.koin.androidx.compose.koinViewModel
import splitties.init.appCtx

private enum class BookFilterState(val id: Int) {
    SHOW_ALL(0),
    HIDE_IN_SHELF(1),
    HIDE_SAME_NAME_AUTHOR(2),
    SHOW_NOT_IN_SHELF_ONLY(3);

    companion object {
        fun fromId(id: Int) = entries.getOrElse(id) { SHOW_ALL }
    }
}

@SuppressLint("LocalContextConfigurationRead", "ConfigurationScreenWidthHeight")
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class
)
@Composable
fun ExploreShowRouteScreen(
    viewModel: ExploreShowViewModel = koinViewModel(),
    title: String = "",
    onBack: () -> Unit,
    onBookClick: (SearchBook, String?) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    embeddedInMain: Boolean = false,
    embeddedPadding: PaddingValues = PaddingValues(0.dp),
    embeddedScrollBehavior: GlassTopAppBarScrollBehavior? = null,
    sourceName: String? = null,
    onScrollProgressChanged: (Float) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // 本页还在退场动画里时 ViewModel 可能才把「打开书籍简介」的 effect 推上来，
    // 这里挡掉，避免转场途中又压一层详情页。
    val allowNavigation = rememberGuardedNavigation()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ExploreShowEffect.OpenBookInfo -> if (allowNavigation()) onBookClick(
                    SearchBook(
                        name = effect.name,
                        author = effect.author,
                        bookUrl = effect.bookUrl,
                        origin = effect.origin ?: "",
                        coverUrl = effect.coverPath,
                    ),
                    effect.sharedCoverKey,
                )

                is ExploreShowEffect.ShowMessage -> appCtx.toastOnUi(effect.message)
                ExploreShowEffect.SourceDeleted -> if (!embeddedInMain) onBack()
            }
        }
    }

    ExploreShowScreen(
        state = state,
        onIntent = viewModel::onIntent,
        title = title,
        onBack = onBack,
        onBookClick = onBookClick,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        embeddedInMain = embeddedInMain,
        embeddedPadding = embeddedPadding,
        embeddedScrollBehavior = embeddedScrollBehavior,
        sourceName = sourceName,
        onScrollProgressChanged = onScrollProgressChanged,
    )
}

@SuppressLint("LocalContextConfigurationRead", "ConfigurationScreenWidthHeight")
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class
)
@Composable
fun ExploreShowScreen(
    state: ExploreShowUiState,
    onIntent: (ExploreShowIntent) -> Unit,
    title: String = "",
    onBack: () -> Unit,
    onBookClick: (SearchBook, String?) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    embeddedInMain: Boolean = false,
    embeddedPadding: PaddingValues = PaddingValues(0.dp),
    embeddedScrollBehavior: GlassTopAppBarScrollBehavior? = null,
    sourceName: String? = null,
    onScrollProgressChanged: (Float) -> Unit = {},
) {

    var previewBook by remember { mutableStateOf<SearchBook?>(null) }
    var previewSharedCoverKey by remember { mutableStateOf<String?>(null) }
    var showJumpPageDialog by remember { mutableStateOf(false) }
    var jumpPageInput by remember { mutableStateOf("") }
    val layoutStyle by ExploreLayoutStore.style.collectAsStateWithLifecycle()

    val filterStateId = state.filterStateId
    val books = remember(state.books, filterStateId) {
        val filter = BookFilterState.fromId(filterStateId)
        when (filter) {
            BookFilterState.SHOW_ALL -> state.books
            BookFilterState.HIDE_IN_SHELF -> state.books.filter { it.shelfState != BookShelfState.IN_SHELF }
            BookFilterState.HIDE_SAME_NAME_AUTHOR -> state.books.filter { it.shelfState != BookShelfState.SAME_NAME_AUTHOR }
            BookFilterState.SHOW_NOT_IN_SHELF_ONLY -> state.books.filter { it.shelfState == BookShelfState.NOT_IN_SHELF }
        }
    }
    val defaultScrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val scrollBehavior = if (embeddedInMain) embeddedScrollBehavior else defaultScrollBehavior
    // 退场动画还没收尾时这一屏仍盖在发现页之上，列表项若继续响应点击，点标签的落点
    // 就会被翻译成「打开这一坐标上的那本书」。所以整页的点击都要跟着生命周期走。
    val isInteractive = rememberInteractiveLifecycle()
    val showLoadMoreFooter = !state.isRefreshing &&
        (state.isLoading || state.errorMsg != null || state.isEnd)
    val canLoadMore = state.books.isNotEmpty() &&
        !state.isLoading &&
        !state.isRefreshing &&
        !state.isEnd &&
        state.errorMsg == null

    // Auto-load next page when filter removes all books on the current page
    // but the ViewModel hasn't reached the end of data yet.
    LaunchedEffect(books.isEmpty(), state.isLoading, state.isEnd, state.books.size) {
        if (books.isEmpty() && !state.isLoading && !state.isEnd && state.books.isNotEmpty()) {
            onIntent(ExploreShowIntent.ForceLoadNext)
        }
    }

    AppModalBottomSheet(
        show = state.sheet == ExploreShowSheet.GridCount,
        onDismissRequest = { onIntent(ExploreShowIntent.DismissSheet) }
    ) {
        ExploreLayoutPickerStrip(
            selectedStyle = layoutStyle,
            onSelectStyle = { style ->
                ExploreLayoutStore.setStyle(style)
            },
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        Spacer(modifier = Modifier.height(24.dp))
    }

    ExploreKindSelectSheet(
        show = state.sheet == ExploreShowSheet.KindSelect,
        onDismissRequest = { onIntent(ExploreShowIntent.DismissSheet) },
        sourceUrl = state.sourceUrl,
        onSelected = { selectedKinds ->
            selectedKinds.firstOrNull()?.let { kind ->
                onIntent(ExploreShowIntent.SwitchKind(kind))
            }
        }
    )

    BookshelfConflictSheet(
        conflict = state.bookshelfConflict,
        isResolving = state.isResolvingBookshelfConflict,
        onDismissRequest = { onIntent(ExploreShowIntent.DismissBookshelfConflict) },
        onOpenExistingBook = { onIntent(ExploreShowIntent.OpenBookshelfConflictBook(it)) },
        onCoexist = { existingBookUrl, options ->
            onIntent(ExploreShowIntent.CoexistWithBookshelfConflict(existingBookUrl, options))
        },
        onMigrate = { existingBookUrl, options ->
            onIntent(ExploreShowIntent.MigrateBookshelfConflict(existingBookUrl, options))
        },
    )

    val resultContent: @Composable (PaddingValues) -> Unit = { paddingValues ->
        val topPad = paddingValues.calculateTopPadding()
        val overlayBottom = LocalBottomOverlayPadding.current
        val bottomPad = paddingValues.calculateBottomPadding() + when {
            embeddedInMain && overlayBottom > 0.dp -> overlayBottom
            embeddedInMain -> 10.dp
            else -> 20.dp
        }
        val activeCategoryTitle = state.selectedKindTitle ?: title
        val openBook: (SearchBook, String?) -> Unit = remember(onIntent) {
            { book, coverKey -> onIntent(ExploreShowIntent.OpenBook(book, coverKey)) }
        }
        val openPreview: (SearchBook, String?) -> Unit = remember {
            { book, coverKey ->
                previewBook = book
                previewSharedCoverKey = coverKey
            }
        }
        val loadMoreCallback: () -> Unit = remember(onIntent) {
            { onIntent(ExploreShowIntent.LoadMore) }
        }
        val footerSlot: @Composable () -> Unit = {
            ExploreShowLoadMoreFooter(
                state = state,
                onRetry = { onIntent(ExploreShowIntent.LoadMore) },
                onLoadMore = { onIntent(ExploreShowIntent.ForceLoadNext) },
                onDeleteSource = if (!state.sourceUrl.isNullOrBlank()) {
                    { onIntent(ExploreShowIntent.DeleteCurrentSource) }
                } else null,
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (SignalDesign.enabled) {
                SignalBackdrop(Modifier.fillMaxSize()) {}
            }
            AppPullToRefresh(
                modifier = Modifier.fillMaxSize(),
            isRefreshing = state.isRefreshing,
            onRefresh = { onIntent(ExploreShowIntent.Refresh) },
            topPadding = topPad,
            scrollBehavior = scrollBehavior
        ) {
            // 切换排版视图时采用轻量 GPU 缩放淡入淡出过渡，兼具连贯手感与低内存开销。
            AnimatedContent(
                targetState = layoutStyle,
                transitionSpec = { AppMotion.layoutSwitchTransform() },
                label = "exploreLayoutSwitch",
            ) { currentLayout ->
                when (currentLayout) {
                    ExploreLayoutStyle.BENTO_WALL -> ExploreBentoWallView(
                        books = books,
                        topPadding = topPad,
                        bottomPadding = bottomPad,
                        canLoadMore = canLoadMore,
                        showLoadMoreFooter = showLoadMoreFooter,
                        isInteractive = isInteractive,
                        onLoadMore = loadMoreCallback,
                        onBookClick = openBook,
                        onBookLongClick = openPreview,
                        loadMoreFooter = footerSlot,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onScrollProgressChanged = onScrollProgressChanged,
                    )

                    ExploreLayoutStyle.FOCUS_CAROUSEL -> ExploreFocusCarouselView(
                        books = books,
                        categoryTitle = activeCategoryTitle,
                        sourceName = sourceName ?: books.firstOrNull()?.book?.originName,
                        topPadding = topPad,
                        bottomPadding = bottomPad,
                        canLoadMore = canLoadMore,
                        showLoadMoreFooter = showLoadMoreFooter,
                        isInteractive = isInteractive,
                        onLoadMore = loadMoreCallback,
                        onBookClick = openBook,
                        onBookLongClick = openPreview,
                        loadMoreFooter = footerSlot,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onScrollProgressChanged = onScrollProgressChanged,
                        loadingPreviewUrls = state.loadingPreviewUrls,
                        onRequestBookPreview = { book ->
                            onIntent(ExploreShowIntent.FetchBookPreview(book))
                        },
                    )

                    ExploreLayoutStyle.WATERFALL -> ExploreWaterfallView(
                        books = books,
                        topPadding = topPad,
                        bottomPadding = bottomPad,
                        canLoadMore = canLoadMore,
                        showLoadMoreFooter = showLoadMoreFooter,
                        isInteractive = isInteractive,
                        onLoadMore = loadMoreCallback,
                        onBookClick = openBook,
                        onBookLongClick = openPreview,
                        loadMoreFooter = footerSlot,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onScrollProgressChanged = onScrollProgressChanged,
                    )

                    ExploreLayoutStyle.CAPSULE_LIST -> ExploreCapsuleListView(
                        books = books,
                        topPadding = topPad,
                        bottomPadding = bottomPad,
                        canLoadMore = canLoadMore,
                        showLoadMoreFooter = showLoadMoreFooter,
                        isInteractive = isInteractive,
                        onLoadMore = loadMoreCallback,
                        onBookClick = openBook,
                        onBookLongClick = openPreview,
                        loadMoreFooter = footerSlot,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onScrollProgressChanged = onScrollProgressChanged,
                    )

                    ExploreLayoutStyle.POSTER_GRID -> ExplorePosterGridView(
                        books = books,
                        topPadding = topPad,
                        bottomPadding = bottomPad,
                        canLoadMore = canLoadMore,
                        showLoadMoreFooter = showLoadMoreFooter,
                        isInteractive = isInteractive,
                        onLoadMore = loadMoreCallback,
                        onBookClick = openBook,
                        onBookLongClick = openPreview,
                        loadMoreFooter = footerSlot,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onScrollProgressChanged = onScrollProgressChanged,
                    )

                    ExploreLayoutStyle.PERSPECTIVE_FLOW -> ExplorePerspectiveFlowView(
                        books = books,
                        topPadding = topPad,
                        bottomPadding = bottomPad,
                        canLoadMore = canLoadMore,
                        showLoadMoreFooter = showLoadMoreFooter,
                        isInteractive = isInteractive,
                        onLoadMore = loadMoreCallback,
                        onBookClick = openBook,
                        onBookLongClick = openPreview,
                        loadMoreFooter = footerSlot,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onScrollProgressChanged = onScrollProgressChanged,
                    )
                }
            }
        }
        }
    }

    if (embeddedInMain) {
        resultContent(embeddedPadding)
    } else {
        AppScaffold(
            modifier = Modifier.nestedScroll(defaultScrollBehavior.nestedScrollConnection),
            topBar = {
                GlassMediumFlexibleTopAppBar(
                    title = state.selectedKindTitle ?: title,
                    navigationIcon = { TopBarNavigationButton(onClick = onBack) },
                    actions = {
                        // 5 种发现排版视图切换入口。
                        TopBarActionButton(
                            onClick = {
                                onIntent(ExploreShowIntent.ShowSheet(ExploreShowSheet.GridCount))
                            },
                            imageVector = Icons.Default.GridView,
                            contentDescription = stringResource(R.string.a11y_switch_layout)
                        )
                        TopBarActionButton(
                            onClick = { onIntent(ExploreShowIntent.ShowSheet(ExploreShowSheet.KindSelect)) },
                            imageVector = AppIcons.Filter,
                            contentDescription = stringResource(R.string.select_or_search_category)
                        )
                        if (state.canJumpPage) {
                            TopBarTextActionButton(
                                onClick = {
                                    jumpPageInput = state.currentPage.toString()
                                    showJumpPageDialog = true
                                },
                                text = state.currentPage.toString(),
                                contentDescription = stringResource(R.string.explore_jump_page),
                            )
                        }
                    },
                    scrollBehavior = defaultScrollBehavior
                )
            }
        ) { paddingValues -> resultContent(paddingValues) }
    }

    if (showJumpPageDialog) {
        val jumpPage = jumpPageInput.toIntOrNull()
        AppAlertDialog(
            show = true,
            onDismissRequest = { showJumpPageDialog = false },
            title = stringResource(R.string.explore_jump_page),
            content = {
                AppTextField(
                    value = jumpPageInput,
                    onValueChange = { input ->
                        jumpPageInput = input.filter(Char::isDigit).take(4)
                    },
                    placeholder = { AppText(stringResource(R.string.explore_jump_page_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmEnabled = jumpPage != null && jumpPage >= 1,
            onConfirm = {
                if (jumpPage != null && jumpPage >= 1) {
                    onIntent(ExploreShowIntent.JumpToPage(jumpPage))
                }
                showJumpPageDialog = false
            },
        )
    }

    val previewShelfState = previewBook?.let { book ->
        books.find { it.book.bookUrl == book.bookUrl }?.shelfState
            ?: BookShelfState.NOT_IN_SHELF
    }
    SearchBookPreviewSheet(
        data = previewBook,
        shelfState = previewShelfState,
        sharedCoverKey = previewSharedCoverKey,
        onDismissRequest = { previewBook = null },
        onOpenDetail = { book, sharedCoverKey ->
            if (isInteractive) {
                previewBook = null
                onBookClick(book, sharedCoverKey)
            }
        },
        onAddToShelf = { book ->
            onIntent(ExploreShowIntent.AddToShelf(book))
        },
    )
}

@Composable
private fun ExploreShowLoadMoreFooter(
    state: ExploreShowUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onDeleteSource: (() -> Unit)? = null,
) {
    LoadMoreFooter(
        isLoading = state.isLoading,
        errorMsg = state.errorMsg,
        isEnd = state.isEnd,
        onRetry = onRetry,
        onLoadMore = onLoadMore,
        autoLoad = false,
        onDeleteSource = onDeleteSource,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ExploreBookItem(
    book: SearchBook,
    shelfState: BookShelfState,
    onClick: () -> Unit,
    onLongClick: ((SearchBook, String?) -> Unit)? = null,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedCoverKey: String? = null,
    /** 页面处于退场转场时置 false：不挂 clickable，点击直接漏给下一屏。 */
    enabled: Boolean = true,
) {
    SearchBookListItem(
        book = book,
        shelfState = shelfState,
        onClick = if (enabled) onClick else null,
        onLongClick = if (enabled) onLongClick else null,
        modifier = modifier,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        sharedCoverKey = sharedCoverKey,
        adaptCoverAspectRatio = true,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ExploreBookGridItem(
    book: SearchBook,
    onClick: () -> Unit,
    shelfState: BookShelfState,
    onLongClick: ((SearchBook, String?) -> Unit)? = null,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedCoverKey: String? = null,
    /** 页面处于退场转场时置 false：clickable 关掉，点击直接漏给下一屏。 */
    enabled: Boolean = true,
) {
    SearchBookGridItem(
        book = book,
        shelfState = shelfState,
        onClick = onClick,
        onLongClick = if (enabled) onLongClick else null,
        modifier = modifier.padding(4.dp),
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        sharedCoverKey = sharedCoverKey,
        adaptCoverAspectRatio = true,
        enabled = enabled,
    )
}
