package io.legado.app.ui.main.bookshelf

import android.content.ClipData
import android.content.res.Configuration
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed as lazyItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import io.legado.app.feature.bookshelf.archive.Wenku8ShelfCatalogueHeading
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.ui.res.stringArrayResource
import io.legado.app.ui.widget.components.image.cover.CoilBookCover
import io.legado.app.feature.bookshelf.archive.BookshelfShowcaseStore
import io.legado.app.feature.bookshelf.archive.BookshelfShowcaseStyle
import io.legado.app.feature.bookshelf.archive.CurvedSpineArcShelf
import io.legado.app.feature.bookshelf.archive.DualMarqueeBookshelfCard
import io.legado.app.feature.bookshelf.ring.MagazineBookRingShelf
import io.legado.app.feature.bookshelf.archive.MangaHeroShelf
import io.legado.app.feature.bookshelf.archive.WineRedBigCoverShelf
import io.legado.app.feature.bookshelf.archive.horizontalBleed
import io.legado.app.feature.bookshelf.archive.systemHorizontalBleed
import io.legado.app.feature.bookshelf.ring.RingBook
import io.legado.app.feature.bookshelf.carousel3d.BookshelfCarousel3D
import io.legado.app.feature.bookshelf.carousel3d.CarouselBookItem
import io.legado.app.feature.bookshelf.carousel3d.CarouselMode
import io.legado.app.feature.bookshelf.archive.PolaroidStackBookshelfCard
import io.legado.app.ui.widget.components.image.cover.BookCoverImage
import io.legado.app.feature.bookshelf.archive.Wenku8ShelfCatalogueRow
import io.legado.app.feature.bookshelf.archive.Wenku8ShelfDiscoveryHeader
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.data.entities.BookGroup
import io.legado.app.feature.bookshelf.drawer.BookshelfGroupDrawer
import io.legado.app.domain.model.PrivateUnlockTarget
import io.legado.app.domain.model.settings.hasBackgroundImage
import coil3.ImageLoader
import io.legado.app.help.coil.CoverExtras
import io.legado.app.help.security.BiometricUnlockLauncher
import io.legado.app.ui.book.group.GroupEditSheet
import io.legado.app.ui.book.info.GroupSelectSheet
import io.legado.app.ui.main.bookCoverSharedElementKey
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalBottomOverlayPadding
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.LocalHazeState
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.theme.adaptiveContentPaddingBookshelf
import io.legado.app.ui.theme.adaptiveHorizontalPadding
import io.legado.app.ui.theme.isGlobalGlassBlurActive
import io.legado.app.ui.theme.rememberGlobalGlassHazeStyle
import io.legado.app.ui.theme.rememberImageSeedColor
import io.legado.app.ui.theme.rememberThemeOverride
import io.legado.app.ui.theme.resolveFlatBarSurfaceColor
import io.legado.app.ui.theme.resolveGlobalGlassSurfaceColor
import io.legado.app.ui.widget.components.topbar.ColorOsProgressiveTopBackdrop
import io.legado.app.ui.widget.components.topbar.LocalUnifiedTopBarCircleButtons
import io.legado.app.ui.widget.components.topbar.LocalUnifiedTopBarScrollProgress
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import io.legado.app.ui.widget.components.AppPullToRefresh
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.SearchBar
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.button.series.SmallPlainButton
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.card.TextCard
import io.legado.app.ui.widget.components.checkBox.AppCheckbox
import io.legado.app.ui.widget.components.divider.PillHeaderDivider
import io.legado.app.ui.widget.components.filePicker.FilePickerSheet
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.image.cover.bookshelfSharedCoverSourceId
import io.legado.app.ui.widget.components.importComponents.SourceInputDialog
import io.legado.app.ui.widget.components.lazylist.FastScrollLazyVerticalGrid
import io.legado.app.ui.widget.components.list.TopFloatingStickyItem
import io.legado.app.ui.widget.components.log.AppLogSheet
import io.legado.app.ui.widget.components.menuItem.RoundDropdownMenu
import io.legado.app.ui.widget.components.menuItem.RoundDropdownMenuItem
import io.legado.app.ui.widget.components.privacy.PrivateLockedPage
import io.legado.app.ui.widget.components.privacy.findFragmentActivity
import io.legado.app.ui.widget.components.progressIndicator.AppCircularProgressIndicator
import io.legado.app.ui.widget.components.reorderAccessibility
import io.legado.app.ui.widget.components.tabRow.AppTabRow
import io.legado.app.ui.widget.components.tabRow.AppTabRowIconButton
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarScrollBehavior
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarOverflowMenu
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.ui.theme.isMiuixHyperOs4Enabled
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class,
    ExperimentalAnimationApi::class
)
@Composable
fun BookshelfRouteScreen(
    viewModel: BookshelfViewModel = koinViewModel(),
    scrollToTopRequest: Long = 0L,
    onScrollToTopRequestHandled: (Long) -> Unit = {},
    onBookClick: (BookShelfItem, String?) -> Unit,
    onBookLongClick: (book: BookShelfItem, sharedCoverKey: String?) -> Unit,
    onNavigateToSearch: (String) -> Unit,
    onNavigateToRemoteImport: () -> Unit,
    onNavigateToLocalImport: () -> Unit,
    onNavigateToCache: (Long) -> Unit,
    onNavigateToSettings: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val allGroups by viewModel.allGroupsFlow.collectAsStateWithLifecycle()
    // 打开书籍会立刻把最后阅读时间落库，排序随之变化：退场动画期间若让书架跟着重排，
    // 正参与共享转场的封面会和它所在的格子错位。因此只在「转场目标是离开书架」时渲染
    // 离开前那一版列表；目标一旦回到可见（正常返回、预测性返回都算），立刻恢复用最新
    // 排序 —— 重排发生在书架不可见的时候，回到书架时看到的已经是排好的结果。
    val transition = animatedVisibilityScope?.transition
    // 判据是「目标不再是可见」而不是「已经退完」：打开书会立刻落库最后阅读时间，列表 Flow
    // 在**动画进行中**就重发一次。用 PostExit 的话整块网格正好在动画那 420ms 里跟着重排、
    // 每张封面重建 Coil 请求——用户看到的「从书架打开卡、从详情页打开丝滑」差的就是这一条。
    val isLeavingShelf = transition != null && transition.targetState != EnterExitState.Visible
    var leavingShelfState by remember { mutableStateOf<BookshelfUiState?>(null) }
    LaunchedEffect(isLeavingShelf) {
        if (isLeavingShelf) return@LaunchedEffect
        // 可见期间持续跟随最新状态，快照因此不会残留成过期版本（例如点了私密书但没跳转）
        snapshotFlow { state }.collect { leavingShelfState = it }
    }
    BookshelfScreen(
        uiState = if (isLeavingShelf) leavingShelfState ?: state else state,
        onIntent = viewModel::onIntent,
        effects = viewModel.effects,
        allGroups = allGroups,
        scrollToTopRequest = scrollToTopRequest,
        onScrollToTopRequestHandled = onScrollToTopRequestHandled,
        onBookClick = onBookClick,
        onBookLongClick = onBookLongClick,
        onNavigateToSearch = onNavigateToSearch,
        onNavigateToRemoteImport = onNavigateToRemoteImport,
        onNavigateToLocalImport = onNavigateToLocalImport,
        onNavigateToCache = onNavigateToCache,
        onNavigateToSettings = onNavigateToSettings,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
}

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class,
    ExperimentalAnimationApi::class
)
@Composable
fun BookshelfScreen(
    uiState: BookshelfUiState,
    onIntent: (BookshelfIntent) -> Unit,
    effects: kotlinx.coroutines.flow.Flow<BookshelfEffect>,
    allGroups: List<io.legado.app.data.entities.BookGroup>,
    scrollToTopRequest: Long = 0L,
    onScrollToTopRequestHandled: (Long) -> Unit = {},
    onBookClick: (BookShelfItem, String?) -> Unit,
    onBookLongClick: (book: BookShelfItem, sharedCoverKey: String?) -> Unit,
    onNavigateToSearch: (String) -> Unit,
    onNavigateToRemoteImport: () -> Unit,
    onNavigateToLocalImport: () -> Unit,
    onNavigateToCache: (Long) -> Unit,
    // 私密功能需要本地密码，未设置时引导去设置页
    onNavigateToSettings: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val scope = rememberCoroutineScope()

    ReportDrawnWhen { !uiState.isInitialLoading }

    val clipboardManager = LocalClipboard.current
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    // 资源串在 composable 作用域内解析：LocalContext.current.getString 不感知配置变化，
    // 语言/字体缩放切换后可能拿到过期值（LocalContextGetResourceValueCall）。
    val unlockTitle = stringResource(R.string.private_unlock_title)
    val unlockSubtitle = stringResource(R.string.private_unlock_subtitle)
    val unlockUsePassword = stringResource(R.string.private_unlock_use_password)

    /** 系统生物验证框必须由 FragmentActivity 承载；拿不到宿主就直接用应用内密码 */
    fun launchBiometricUnlock(target: PrivateUnlockTarget) {
        val activity = context.findFragmentActivity()
        if (activity == null) {
            onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.PrivatePassword(target)))
            return
        }
        BiometricUnlockLauncher.launch(
            activity = activity,
            title = unlockTitle,
            subtitle = unlockSubtitle,
            negativeButtonText = unlockUsePassword,
            onPassword = { password ->
                onIntent(BookshelfIntent.UnlockPrivateWithBiometricPassword(target, password))
            },
            onFallback = {
                onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.PrivatePassword(target)))
            },
            onError = { message ->
                scope.launch { snackbarHostState.showSnackbar(message) }
            },
        )
    }

    /**
     * 点击脱敏的私密书籍：等同于点了一次"验证"。
     *
     * 验证通过后由 ViewModel 打开阅读，而不是在这里直接调 onBookClick——解锁是异步的，
     * 要等列表重新包含这本书再打开，否则事件会早于状态更新而丢失。
     */
    val requestBookUnlock: (String) -> Unit = { bookUrl ->
        onIntent(BookshelfIntent.RequestPrivateUnlock(PrivateUnlockTarget.Book(bookUrl)))
    }

    /**
     * 打开书籍的统一出口。
     *
     * 不在这里撤销授权：撤销的所有权已经移到阅读器入口的私密闸门——
     * 它是"授权存活到离开阅读器为止"的唯一事实来源。在这里提前撤销会让紧随其后的
     * 闸门把刚验证过的用户再拦一次。
     */
    val openBook: (BookShelfItem, String?) -> Unit = { book, sharedCoverKey ->
        onBookClick(book, sharedCoverKey)
    }

    LaunchedEffect(Unit) {
        effects.collect { effect ->
            when (effect) {
                is BookshelfEffect.ShowSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = effect.actionLabel,
                        withDismissAction = true
                    )
                    if (result == SnackbarResult.ActionPerformed && effect.url != null) {
                        clipboardManager.setClipEntry(
                            ClipEntry(
                                ClipData.newPlainText(
                                    "url",
                                    effect.url
                                )
                            )
                        )
                    }
                }

                is BookshelfEffect.RequestBiometricUnlock -> launchBiometricUnlock(effect.target)

                BookshelfEffect.NavigateToLocalPasswordSettings -> onNavigateToSettings()
            }
        }
    }

    // 解锁是"一致性关键"的动作：等这本书不再是锁定态、且重新出现在列表里之后再打开，
    // 否则事件会早于状态更新而丢失。
    //
    // 两个坑都在 key 与判定上：
    // 1. privateAccess 必须进 key。"每次都要验证"频率下，验证成功只把目标写进
    //    grantedBookUrls，列表内容一眼不变——只拿列表当 key 的话这次授权压根不会触发重启；
    // 2. 判定用"这本书还锁不锁"而不是 privateAccess.isUnlocked，后者的只在
    //    "本次进程验证一次"频率下才置位，用它当门槛会让"每次都要验证"的用户永远打不开。
    LaunchedEffect(
        uiState.pendingOpenBookUrl,
        uiState.privateAccess,
        uiState.items,
        uiState.visibleGroupBooks
    ) {
        val url = uiState.pendingOpenBookUrl ?: return@LaunchedEffect
        val bookUi = uiState.items.firstOrNull { it.book.bookUrl == url }
            ?: uiState.visibleGroupBooks[uiState.selectedGroupId]
                ?.firstOrNull { it.book.bookUrl == url }
            ?: return@LaunchedEffect
        if (uiState.isBookLocked(bookUi)) return@LaunchedEffect
        onIntent(BookshelfIntent.ConsumePendingOpenBook)
        openBook(bookUi.book, null)
    }

    LaunchedEffect(uiState.pendingUploadUrl) {
        val url = uiState.pendingUploadUrl ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "上传成功: $url",
            actionLabel = "复制链接",
            withDismissAction = true,
        )
        if (result == SnackbarResult.ActionPerformed) {
            clipboardManager.setClipEntry(
                ClipEntry(ClipData.newPlainText("url", url))
            )
        }
        onIntent(BookshelfIntent.UploadResultConsumed)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                val groupId = uiState.groups.getOrNull(uiState.selectedGroupIndex)?.groupId ?: -1L
                onIntent(BookshelfIntent.ImportFromUri(it, groupId))
            }
        }
    )

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri ->
            uri?.let { onIntent(BookshelfIntent.ExportToUri(it, uiState.items)) }
        }
    )

    val activeOverlay = uiState.activeOverlay
    val showGroupMenu = activeOverlay == BookshelfOverlay.GroupMenu
    val isEditMode = uiState.isEditMode
    val selectedBookUrls = uiState.selectedBookUrls
    val isInFolderRoot = uiState.isInFolderRoot
    val bookGroupStyle = uiState.bookGroupStyle

    val transitionState = remember { SeekableTransitionState(isInFolderRoot) }
    val folderTransition = rememberTransition(transitionState, label = "FolderTransition")
    LaunchedEffect(isInFolderRoot) {
        if (transitionState.targetState != isInFolderRoot) {
            transitionState.animateTo(isInFolderRoot)
        }
    }

    val groupOrderKey = remember(uiState.groups) { uiState.groups.map { it.groupId } }
    val pagerState = key(groupOrderKey) {
        rememberPagerState(
            initialPage = uiState.selectedGroupIndex.coerceAtLeast(0),
            pageCount = { uiState.groups.size }
        )
    }
    val folderGridState = rememberLazyGridState()
    val standaloneSearchGridState = rememberLazyGridState()
    val standaloneSearchListState = rememberLazyListState()
    val groupGridStates = mutableMapOf<Long, LazyGridState>()
    val groupListStates = mutableMapOf<Long, LazyListState>()
    uiState.groups.forEach { group ->
        key(group.groupId) {
            groupGridStates[group.groupId] = rememberLazyGridState()
            groupListStates[group.groupId] = rememberLazyListState()
        }
    }
    val latestGroups by rememberUpdatedState(uiState.groups)
    val latestSelectedGroupId by rememberUpdatedState(uiState.selectedGroupId)

    LaunchedEffect(uiState.selectedGroupIndex, uiState.groups.size) {
        if (uiState.groups.isNotEmpty()
            && uiState.selectedGroupIndex in uiState.groups.indices
            && pagerState.currentPage != uiState.selectedGroupIndex
        ) {
            pagerState.scrollToPage(uiState.selectedGroupIndex)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val groups = latestGroups
                if (groups.isNotEmpty() && page in groups.indices) {
                    val targetGroupId = groups[page].groupId
                    if (latestSelectedGroupId != targetGroupId) {
                        onIntent(BookshelfIntent.ChangeGroup(targetGroupId))
                    }
                }
            }
    }

    val currentTabGroupId by remember {
        derivedStateOf {
            uiState.groups.getOrNull(pagerState.settledPage)?.groupId ?: BookGroup.IdAll
        }
    }
    val searchGroupExists by remember {
        derivedStateOf { uiState.allGroups.any { it.groupId == uiState.selectedGroupId } }
    }
    val currentGroupId by remember {
        derivedStateOf {
            if (uiState.isSearch && searchGroupExists) {
                uiState.selectedGroupId
            } else {
                currentTabGroupId
            }
        }
    }
    val isUsingStandaloneSearchGroup by remember {
        derivedStateOf {
            uiState.isSearch && uiState.groups.none { it.groupId == currentGroupId }
        }
    }
    val isShowingFolderRoot =
        bookGroupStyle == 2 && isInFolderRoot && !isUsingStandaloneSearchGroup
    LaunchedEffect(scrollToTopRequest) {
        if (scrollToTopRequest > 0L) {
            val targetGridState = when {
                isShowingFolderRoot -> folderGridState
                isUsingStandaloneSearchGroup -> standaloneSearchGridState
                else -> groupGridStates[currentGroupId]
            }
            val targetListState = when {
                isUsingStandaloneSearchGroup -> standaloneSearchListState
                else -> groupListStates[currentGroupId]
            }
            try {
                targetGridState?.animateScrollToItem(0)
                targetListState?.animateScrollToItem(0)
            } finally {
                onScrollToTopRequestHandled(scrollToTopRequest)
            }
        }
    }
    val currentGroupBookCount by remember { derivedStateOf { uiState.currentGroupBookCount } }

    val clearSelection = {
        onIntent(BookshelfIntent.ClearSelection)
    }
    val exitEditMode = {
        onIntent(BookshelfIntent.ExitEditMode)
    }
    val toggleEditMode = {
        onIntent(BookshelfIntent.ToggleEditMode)
    }
    val toggleBookSelection: (String) -> Unit = { bookUrl ->
        onIntent(BookshelfIntent.ToggleBookSelection(bookUrl))
    }

    LaunchedEffect(pagerState.currentPage, isInFolderRoot) {
        clearSelection()
    }

    BackHandler(enabled = isEditMode) {
        if (selectedBookUrls.isNotEmpty()) {
            clearSelection()
        } else {
            exitEditMode()
        }
    }

    val currentGroupName by remember { derivedStateOf { uiState.currentGroupName } }

    PredictiveBackHandler(enabled = bookGroupStyle == 2 && !isInFolderRoot && !isEditMode) { progress ->
        try {
            progress.collect { backEvent ->
                transitionState.seekTo(backEvent.progress, targetState = true)
            }
            onIntent(BookshelfIntent.SetInFolderRoot(true))
            transitionState.animateTo(true)
        } catch (e: CancellationException) {
            transitionState.animateTo(false)
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val bookshelfFolderLayoutMode = if (isLandscape) {
        uiState.settings.bookshelfFolderLayoutModeLandscape
    } else {
        uiState.settings.bookshelfFolderLayoutModePortrait
    }
    val bookshelfFolderLayoutGrid = if (isLandscape) {
        uiState.settings.bookshelfFolderLayoutGridLandscape
    } else {
        uiState.settings.bookshelfFolderLayoutGridPortrait
    }
    val bookshelfFolderLayoutList = if (isLandscape) {
        uiState.settings.bookshelfFolderLayoutListLandscape
    } else {
        uiState.settings.bookshelfFolderLayoutListPortrait
    }
    val currentMenuGroupId by remember {
        derivedStateOf { if (uiState.isSearch) uiState.selectedGroupId else currentTabGroupId }
    }
    val editStickySummary by remember {
        derivedStateOf {
            if (uiState.isEditMode) {
                BookshelfEditStickySummary(
                    selectedCount = uiState.selectedBookUrls.size,
                    currentGroupTotalCount = currentGroupBookCount,
                    groupName = currentGroupName,
                    showGroupName = uiState.bookGroupStyle != 0
                )
            } else {
                null
            }
        }
    }

    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val showAlternateSearchInMenu = LegadoTheme.composeEngine == ComposeEngine.Coui ||
            isMiuixHyperOs4Enabled()
    var showTopBarMenu by remember { mutableStateOf(false) }
    val toggleShelfFilter = {
        toggleBookshelfFilter(
            isSearch = uiState.isSearch,
            selectedGroupId = uiState.selectedGroupId,
            currentTabGroupId = currentTabGroupId,
            onIntent = onIntent,
        )
    }
    val onSearchClick = {
        if (uiState.settings.bookshelfSearchActionDirectToSearch) {
            onNavigateToSearch(uiState.searchKey.trim())
        } else {
            toggleShelfFilter()
        }
    }
    val onAlternateSearch = {
        if (uiState.settings.bookshelfSearchActionDirectToSearch) {
            toggleShelfFilter()
        } else {
            onNavigateToSearch(uiState.searchKey.trim())
        }
    }

    val currentLayoutMode = if (isLandscape) {
        uiState.settings.bookshelfLayoutModeLandscape
    } else {
        uiState.settings.bookshelfLayoutModePortrait
    }
    val selectedTabIndex = pagerState.currentPage.coerceIn(0, (uiState.groups.size - 1).coerceAtLeast(0))
    val currentDisplayGroupName = if (uiState.isSearch) {
        uiState.allGroups.firstOrNull { it.groupId == uiState.selectedGroupId }?.groupName
    } else {
        uiState.groups.getOrNull(selectedTabIndex)?.groupName
    } ?: stringResource(R.string.all)
    val currentVisibleGroup = uiState.groups.getOrNull(selectedTabIndex)
    val currentPageHasBooks = when {
        isUsingStandaloneSearchGroup -> uiState.items.isNotEmpty()
        currentVisibleGroup != null -> (uiState.visibleGroupBooks[currentVisibleGroup.groupId]?.isNotEmpty() == true)
        else -> false
    }
    // 恢复单行融入底色的极简搜索顶栏（左菜单/分组 ☰ + 中轻盈圆角搜索框 + 右四宫格切换 ⊞ & 更多）
    val hideStandaloneTopBar = false

    val toggleLayoutModeAction: () -> Unit = {
        val nextMode = if (currentLayoutMode == 0) 1 else 0
        onIntent(
            BookshelfIntent.UpdateSetting { settings ->
                if (isLandscape) settings.copy(bookshelfLayoutModeLandscape = nextMode)
                else settings.copy(bookshelfLayoutModePortrait = nextMode)
            }
        )
    }

    val groupDropdownContent: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit = { dismiss ->
        uiState.groups.forEachIndexed { index, group ->
            val isSelected = if (uiState.isSearch) {
                uiState.selectedGroupId == group.groupId
            } else {
                selectedTabIndex == index
            }
            RoundDropdownMenuItem(
                text = group.groupName,
                onClick = {
                    if (uiState.isSearch || uiState.selectedGroupId != group.groupId) {
                        onIntent(BookshelfIntent.ChangeGroup(group.groupId))
                    }
                    if (bookGroupStyle == 2) {
                        onIntent(BookshelfIntent.SetInFolderRoot(false))
                    }
                    scope.launch {
                        if (index in uiState.groups.indices) {
                            pagerState.animateScrollToPage(index)
                        }
                    }
                    dismiss()
                },
                trailingIcon = {
                    if (isSelected) {
                        AppIcon(
                            Icons.Default.Check,
                            null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )
        }
        if (uiState.isSearch) {
            val allGroup = uiState.allGroups.firstOrNull { it.groupId == BookGroup.IdAll }
            val hiddenGroups = uiState.allGroups.filter { !it.show && it.groupId != BookGroup.IdAll }
            if (allGroup != null || hiddenGroups.isNotEmpty()) {
                PillHeaderDivider(
                    title = "${stringResource(R.string.all)} / ${stringResource(R.string.hide)}"
                )
                allGroup?.let { group ->
                    RoundDropdownMenuItem(
                        text = group.groupName,
                        onClick = {
                            onIntent(BookshelfIntent.ChangeGroup(group.groupId))
                            dismiss()
                        },
                        trailingIcon = {
                            if (uiState.selectedGroupId == group.groupId) {
                                AppIcon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                            }
                        }
                    )
                }
                hiddenGroups.forEach { group ->
                    RoundDropdownMenuItem(
                        text = group.groupName,
                        onClick = {
                            onIntent(BookshelfIntent.ChangeGroup(group.groupId))
                            dismiss()
                        },
                        trailingIcon = {
                            if (uiState.selectedGroupId == group.groupId) {
                                AppIcon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                            }
                        }
                    )
                }
            }
        }
        RoundDropdownMenuItem(
            text = stringResource(R.string.group_manage),
            onClick = {
                dismiss()
                onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.GroupManageSheet))
            },
            leadingIcon = { AppIcon(Icons.Outlined.ViewCarousel, null, modifier = Modifier.size(18.dp)) },
        )
    }

    // 统一玻璃开启与关闭时的数量与高度（固定精简为 6 项，无蓝字插行；次级工具收纳进与「布局设置」同款的分类底部面板）
    val overflowMenuContent: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit = { dismiss ->
        RoundDropdownMenuItem(
            text = "切换分组（$currentDisplayGroupName）",
            onClick = {
                dismiss()
                onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.GroupMenu))
            },
            leadingIcon = { AppIcon(Icons.Default.Menu, null) },
        )
        RoundDropdownMenuItem(
            text = if (currentLayoutMode != 0) "切换列表视图" else "切换网格视图",
            onClick = { dismiss(); toggleLayoutModeAction() },
            leadingIcon = {
                AppIcon(
                    if (currentLayoutMode != 0) Icons.AutoMirrored.Filled.FormatListBulleted else Icons.Default.GridView,
                    null,
                )
            },
        )
        RoundDropdownMenuItem(
            text = stringResource(R.string.layout_setting),
            onClick = {
                onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.ConfigSheet))
                dismiss()
            },
            leadingIcon = { AppIcon(Icons.Outlined.ViewCarousel, null) }
        )
        RoundDropdownMenuItem(
            text = stringResource(R.string.update_toc),
            onClick = {
                onIntent(BookshelfIntent.RefreshToc(uiState.items))
                dismiss()
            },
            leadingIcon = { AppIcon(Icons.Default.Refresh, null) }
        )
        RoundDropdownMenuItem(
            text = "添加与书单",
            onClick = {
                onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.AddBookSheet))
                dismiss()
            },
            leadingIcon = { AppIcon(Icons.Default.Save, null) }
        )
        RoundDropdownMenuItem(
            text = "更多管理",
            onClick = {
                onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.MoreManageSheet))
                dismiss()
            },
            leadingIcon = { AppIcon(Icons.Default.Bookmarks, null) }
        )
    }

    BookshelfGroupDrawer(
        enabled = bookGroupStyle == 3,
        groups = uiState.groups,
        selectedGroupId = uiState.selectedGroupId,
        onSelectGroup = { onIntent(BookshelfIntent.ChangeGroup(it)) },
        onManageGroups = {
            onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.GroupManageSheet))
        },
    ) { openGroupDrawer, drawerTriggerFocus ->
    val catalogueTrailingActions: @Composable RowScope.() -> Unit = {
        // 分组下拉（全部 ▾）
        Box {
            Row(
                modifier = Modifier
                    .focusRequester(drawerTriggerFocus)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) {
                        if (bookGroupStyle == 3 && openGroupDrawer != null) {
                            openGroupDrawer()
                        } else {
                            onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.GroupMenu))
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                AppText(
                    text = currentDisplayGroupName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                AppIcon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.group_manage),
                    tint = LegadoTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            RoundDropdownMenu(
                expanded = showGroupMenu,
                onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) },
                content = groupDropdownContent,
            )
        }
        // 搜索 🔍
        IconButton(
            onClick = onSearchClick,
            modifier = Modifier.size(34.dp),
        ) {
            AppIcon(
                imageVector = AppIcons.Search,
                contentDescription = stringResource(R.string.search),
                tint = LegadoTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
        }
        // 视图切换 / 更多 ⋮
        Box {
            IconButton(
                onClick = { showTopBarMenu = true },
                modifier = Modifier.size(34.dp),
            ) {
                AppIcon(
                    imageVector = AppIcons.MoreVert,
                    contentDescription = stringResource(R.string.more_menu),
                    tint = LegadoTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
            RoundDropdownMenu(
                expanded = showTopBarMenu,
                onDismissRequest = { showTopBarMenu = false },
                content = overflowMenuContent,
            )
        }
    }

    val bookshelfFlatUi = LocalFlatUiEnabled.current
    // 「见山大封面」：仅该风格把整页背景换成「封面主色 → 底色」的渐变（见山 shelfTint 的 --sky/--aura/--fade）。
    // 顶栏、底栏、上滑全局模糊全部沿用仓库原有逻辑，不做任何改动。
    val showcaseStyleState by BookshelfShowcaseStore.style.collectAsStateWithLifecycle()
    val wineImmersive = showcaseStyleState == BookshelfShowcaseStyle.WineRedBigCover && !LegadoTheme.isEInk
    val wineDark = LegadoTheme.isDark
    var wineAura by remember { mutableStateOf<Color?>(null) }
    val wineTint by animateColorAsState(
        targetValue = wineAura ?: Color.Transparent,
        animationSpec = tween(240),
        label = "wineAura",
    )
    val wineStatusBarPx = WindowInsets.statusBars.getTop(LocalDensity.current)
    // 「漫画书架」块顶边在窗口中的 y：下拉时整块下移、封面离开顶栏，顶栏需从浅色字切回深色字（仿 3D 书架下拉态）。
    var mangaHeroTopPx by remember { mutableFloatStateOf(0f) }
    // 漫画书架取色 surface 与内容区顶边（窗口坐标）：下拉时把「内容区顶边 → 书架块顶边」之间露出的区域
    // （下拉头 + 顶栏区 + 状态栏条）填成同一 surface 色，整块连续、不再出现浅灰底 / 白色状态栏条分层。
    var mangaSurface by remember { mutableStateOf<Color?>(null) }
    var mangaBoxTopPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val mangaPullFillDp by remember(density) {
        derivedStateOf {
            with(density) { (mangaHeroTopPx - mangaBoxTopPx).coerceAtLeast(0f).toDp() }
        }
    }
    // 顶栏内容浅色程度：块顶在状态栏下 24dp 内 → 1（封面在顶栏下），下移到 80dp 以外 → 0（顶栏落在页面底色上）。
    val mangaHeroLightAtRest by remember(wineStatusBarPx, density) {
        derivedStateOf {
            val startPx = wineStatusBarPx + with(density) { 24.dp.toPx() }
            val endPx = wineStatusBarPx + with(density) { 80.dp.toPx() }
            1f - ((mangaHeroTopPx - startPx) / (endPx - startPx)).coerceIn(0f, 1f)
        }
    }
    val updateMangaHeroTop: (Float) -> Unit = remember {
        { rawY ->
            val clamped = kotlin.math.round(rawY.coerceAtLeast(mangaBoxTopPx))
            if (kotlin.math.abs(mangaHeroTopPx - clamped) >= 1f) {
                mangaHeroTopPx = clamped
            }
        }
    }
    AppScaffold(
        contentWindowInsets = WindowInsets(0),
        alwaysDrawBehindBars = !bookshelfFlatUi,
        showArchiveGrid = false,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .padding(bottom = 72.dp)
            )
        },
        topBar = if (hideStandaloneTopBar) null else {
            {
                val visibleGroup = uiState.groups.getOrNull(pagerState.currentPage)
                val scrollRangePx = with(LocalDensity.current) { 64.dp.toPx() }.coerceAtLeast(1f)
                fun listProgress(listState: androidx.compose.foundation.lazy.LazyListState?): Float {
                    if (listState == null) return 0f
                    return if (listState.firstVisibleItemIndex > 0) 1f
                    else (listState.firstVisibleItemScrollOffset / scrollRangePx).coerceIn(0f, 1f)
                }
                fun gridProgress(gridState: androidx.compose.foundation.lazy.grid.LazyGridState?): Float {
                    if (gridState == null) return 0f
                    return if (gridState.firstVisibleItemIndex > 0) 1f
                    else (gridState.firstVisibleItemScrollOffset / scrollRangePx).coerceIn(0f, 1f)
                }
                val topBarScrollProgress by remember(
                    uiState.groups.isEmpty(),
                    uiState.isSearch,
                    isShowingFolderRoot,
                    isUsingStandaloneSearchGroup,
                    uiState.selectedGroupLocked,
                    visibleGroup,
                    scrollRangePx,
                ) {
                    derivedStateOf {
                        when {
                            uiState.groups.isEmpty() && !uiState.isSearch -> 0f
                            isShowingFolderRoot -> gridProgress(folderGridState)
                            isUsingStandaloneSearchGroup -> if (uiState.selectedGroupLocked) 0f else maxOf(
                                gridProgress(standaloneSearchGridState),
                                listProgress(standaloneSearchListState),
                            )
                            visibleGroup != null && !uiState.isGroupLocked(visibleGroup) -> maxOf(
                                gridProgress(groupGridStates[visibleGroup.groupId]),
                                listProgress(groupListStates[visibleGroup.groupId]),
                            )
                            else -> 0f
                        }
                    }
                }
                BookshelfTopBar(
                    uiState = uiState,
                    scrollProgress = topBarScrollProgress,
                    // 漫画书架：顶栏静止时压在深色封面上，标题与按钮直接用浅色。
                    // 漫画书架：封面在顶栏下方时标题/按钮用浅色（进度 1）；下拉把封面拉离顶栏后按位移渐变回深色（仿 3D 书架下拉态）。
                    lightContentAtRest = if (showcaseStyleState == BookshelfShowcaseStyle.MangaHero &&
                        uiState.settings.wenku8ShowArchiveShelf && !uiState.isSearch && !uiState.isEditMode &&
                        !(io.legado.app.ui.theme.LocalAppBackgroundRendered.current && !LegadoTheme.isEInk)
                    ) mangaHeroLightAtRest else 0f,
                    isGridMode = currentLayoutMode != 0,
                    currentGroupName = currentDisplayGroupName,
                    showGroupMenu = showGroupMenu,
                    onToggleLayoutMode = toggleLayoutModeAction,
                    onToggleGroupMenu = { open ->
                        if (bookGroupStyle == 3 && openGroupDrawer != null && open) {
                            openGroupDrawer()
                        } else if (open) {
                            onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.GroupMenu))
                        } else {
                            onIntent(BookshelfIntent.DismissOverlay)
                        }
                    },
                    groupDropdownContent = groupDropdownContent,
                    onSearchClick = onSearchClick,
                    onSearchLongClick = onAlternateSearch.takeUnless { showAlternateSearchInMenu },
                    onSearchQueryChange = { onIntent(BookshelfIntent.SetSearchKey(it)) },
                    onSearchSubmit = { rawQuery ->
                        rawQuery.trim()
                            .takeIf { it.isNotEmpty() }
                            ?.let(onNavigateToSearch)
                    },
                    onClearSearch = { onIntent(BookshelfIntent.SetSearchKey("")) },
                    onExitEditMode = exitEditMode,
                    drawerTriggerFocus = drawerTriggerFocus,
                    actions = {
                        AnimatedVisibility(visible = isEditMode) {
                            TopBarActionButton(
                                onClick = { onIntent(BookshelfIntent.SelectAllVisible) },
                                imageVector = Icons.Default.SelectAll,
                                contentDescription = stringResource(R.string.select_all)
                            )
                        }
                        AnimatedVisibility(visible = isEditMode) {
                            TopBarActionButton(
                                onClick = { onIntent(BookshelfIntent.InvertVisibleSelection) },
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.revert_selection)
                            )
                        }
                        AnimatedVisibility(visible = isEditMode) {
                            TopBarActionButton(
                                onClick = {
                                    if (selectedBookUrls.isNotEmpty()) {
                                        onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.BatchDownloadConfirmDialog))
                                    }
                                },
                                imageVector = Icons.Default.Download,
                                contentDescription = stringResource(R.string.action_download)
                            )
                        }
                        AnimatedVisibility(visible = isEditMode) {
                            TopBarActionButton(
                                onClick = {
                                    if (selectedBookUrls.isNotEmpty()) {
                                        onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.GroupSelectSheet))
                                    }
                                },
                                imageVector = Icons.Default.Bookmarks,
                                contentDescription = stringResource(R.string.move_to_group)
                            )
                        }
                        AnimatedVisibility(visible = isEditMode && uiState.privateAccess.hasPassword) {
                            val selected = uiState.items.filter { it.book.bookUrl in selectedBookUrls }
                            val targetPrivate = selected.none { it.isPrivate }
                            TopBarActionButton(
                                onClick = {
                                    if (selectedBookUrls.isNotEmpty()) {
                                        onIntent(
                                            BookshelfIntent.SetBooksPrivate(
                                                selectedBookUrls,
                                                targetPrivate
                                            )
                                        )
                                    }
                                },
                                imageVector = Icons.Default.Lock,
                                contentDescription = stringResource(
                                    if (targetPrivate) {
                                        R.string.private_mark_book
                                    } else {
                                        R.string.private_unmark_book
                                    }
                                )
                            )
                        }

                        AnimatedVisibility(visible = isEditMode) {
                            TopBarActionButton(
                                onClick = {
                                    if (selectedBookUrls.isNotEmpty()) {
                                        onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.DeleteBooksConfirmDialog))
                                    }
                                },
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.delete_selected)
                            )
                        }

                        if (!isEditMode) {
                            TopBarOverflowMenu(
                                expanded = showTopBarMenu,
                                onExpandedChange = { showTopBarMenu = it },
                                content = overflowMenuContent,
                            )
                        }
                    },
                )
            }
        }
    ) { paddingValues ->
        // uiState 是普通参数而不是快照状态：用 remember { derivedStateOf { … } } 会把首次
        // 组合时的 uiState 永久缓存下来，之后分组开关（enableRefresh）改了也读不到，
        // 于是"允许下拉刷新"关掉后依然能下拉。这里直接读取，随重组刷新即可。
        val currentGroup = if (uiState.isSearch) {
            uiState.allGroups.firstOrNull { it.groupId == currentGroupId }
        } else {
            uiState.groups.getOrNull(pagerState.settledPage)
        }
        val pullToRefreshEnabled = (currentGroup?.enableRefresh ?: true) && !isEditMode

        // 「见山大封面」：背景画在下拉刷新容器之外，下拉/上滑时整页底色保持连续，
        // 顶栏静止时直接透出底色，上滑后由全局 ColorOsProgressiveTopBackdrop 做毛玻璃。
        // 背景层按主屏横向 inset 反向出血，贴到屏幕物理边缘（曲面屏 / 两侧 cutout 机型不再露白边）。
        Box(Modifier.fillMaxSize().onGloballyPositioned {
            val top = kotlin.math.round(it.positionInWindow().y)
            if (kotlin.math.abs(mangaBoxTopPx - top) >= 1f) {
                mangaBoxTopPx = top
            }
        }) {
            val hasCustomWallpaper = LocalAppUiConfiguration.current.theme.hasBackgroundImage(wineDark) ||
                io.legado.app.ui.theme.LocalAppBackgroundRendered.current
            if (wineImmersive && !hasCustomWallpaper) {
                Box(
                    Modifier
                        .matchParentSize()
                        .horizontalBleed(systemHorizontalBleed())
                        .drawBehind {
                            drawJianshanShelfBackground(
                                tint = wineTint,
                                dark = wineDark,
                                statusBarPx = wineStatusBarPx,
                            )
                        }
                )
            }
            // 漫画书架：下拉时「内容区顶边 → 书架块顶边」之间露出的区域填成取色 surface，
            // 画在下拉容器之下、页面底色之上；顶栏与下拉指示器仍在其上层。静止时高度为 0，不绘制。
            if (showcaseStyleState == BookshelfShowcaseStyle.MangaHero && !hasCustomWallpaper && mangaPullFillDp > 0.dp) {
                val pullColor = mangaSurface ?: MaterialTheme.colorScheme.surface
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(mangaPullFillDp)
                        .background(pullColor)
                )
            }
            AppPullToRefresh(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { onIntent(BookshelfIntent.RefreshBooks(uiState.items)) },
                enabled = pullToRefreshEnabled,
                topPadding = paddingValues.calculateTopPadding(),
                scrollBehavior = null
            ) {
                folderTransition.AnimatedContent(
                transitionSpec = {
                    val easing = FastOutSlowInEasing
                    val duration = 480
                    if (targetState) {
                        (fadeIn(animationSpec = tween(duration, easing = easing)) +
                                scaleIn(
                                    initialScale = 1.2f,
                                    animationSpec = tween(duration, easing = easing)
                                ))
                            .togetherWith(fadeOut(animationSpec = tween(duration, easing = easing)) +
                                    scaleOut(
                                        targetScale = 0.8f,
                                        animationSpec = tween(duration, easing = easing)
                                    )
                            )
                    } else {
                        (fadeIn(animationSpec = tween(duration, easing = easing)) +
                                scaleIn(
                                    initialScale = 0.8f,
                                    animationSpec = tween(duration, easing = easing)
                                ))
                            .togetherWith(fadeOut(animationSpec = tween(duration, easing = easing)) +
                                    scaleOut(
                                        targetScale = 1.2f,
                                        animationSpec = tween(duration, easing = easing)
                                    )
                            )
                    }
                }
            ) { isRoot ->
                if (uiState.groups.isEmpty() && !uiState.isSearch) {
                    if (!uiState.isInitialLoading) {
                        EmptyMessage(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    top = paddingValues.calculateTopPadding(),
                                    bottom = 120.dp.coerceAtLeast(LocalBottomOverlayPadding.current)
                                ),
                            messageResId = R.string.bookshelf_empty
                        )
                    }
                } else if (bookGroupStyle == 2 && isRoot && !isUsingStandaloneSearchGroup) {
                    val folderColumns =
                        if (bookshelfFolderLayoutMode == 0) bookshelfFolderLayoutList else bookshelfFolderLayoutGrid
                    val isGridMode = bookshelfFolderLayoutMode != 0
                    // 分组网格与书籍网格共用同一套尺寸开关，避免同一开关在两层页面表现不一致
                    val folderCells = if (isGridMode && !uiState.settings.bookshelfGridFixedColumns) {
                        GridCells.Adaptive(minSize = (uiState.settings.bookshelfGridCoverWidth + 8).dp)
                    } else {
                        GridCells.Fixed(folderColumns.coerceAtLeast(1))
                    }
                    FastScrollLazyVerticalGrid(
                        columns = folderCells,
                        state = folderGridState,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                with(sharedTransitionScope) {
                                    if (this != null) Modifier.skipToLookaheadSize() else Modifier
                                }
                            ),
                        contentPadding = adaptiveContentPaddingBookshelf(
                            top = paddingValues.calculateTopPadding(),
                            bottom = (if (uiState.useRaisedBottomInset) 120.dp else 8.dp)
                                .coerceAtLeast(LocalBottomOverlayPadding.current),
                            horizontal = 4.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isGridMode) 8.dp else 0.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isGridMode) 8.dp else 0.dp),
                        showFastScroll = uiState.settings.showBookshelfFastScroller
                    ) {
                        itemsIndexed(
                            uiState.groups,
                            key = { _, it -> it.groupId }) { index, group ->
                            // 私密分组在文件夹根目录也不露出预览封面与书籍数量
                            val groupLocked = uiState.isGroupLocked(group)
                            val countText = if (uiState.settings.showBookCount && !groupLocked) {
                                uiState.groupBookCounts[group.groupId]?.let {
                                    stringResource(R.string.book_count, it)
                                }
                            } else {
                                null
                            }
                            val previewBooks = if (groupLocked) {
                                emptyList()
                            } else {
                                uiState.groupPreviews[group.groupId] ?: emptyList()
                            }
                            if (bookshelfFolderLayoutMode == 0) {
                                BookGroupItemList(
                                    settings = uiState.settings,
                                    group = group,
                                    previewBooks = previewBooks,
                                    countText = countText,
                                    isCompact = uiState.settings.bookshelfLayoutCompact,
                                    titleMaxLines = uiState.settings.bookshelfTitleMaxLines,
                                    coverShadow = uiState.settings.bookshelfCoverShadow,
                                    onClick = {
                                        scope.launch { pagerState.scrollToPage(index) }
                                        onIntent(BookshelfIntent.SetInFolderRoot(false))
                                    },
                                    onLongClick = {
                                        onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.GroupEditSheet(group.groupId)))
                                    },
                                    onBookClick = { book -> openBook(book, null) }
                                )
                            } else {
                                BookGroupItemGrid(
                                    settings = uiState.settings,
                                    group = group,
                                    previewBooks = previewBooks,
                                    countText = countText,
                                    gridStyle = uiState.settings.bookshelfGridLayout,
                                    titleSmallFont = uiState.settings.bookshelfTitleSmallFont,
                                    titleCenter = uiState.settings.bookshelfTitleCenter,
                                    titleMaxLines = uiState.settings.bookshelfTitleMaxLines,
                                    coverShadow = uiState.settings.bookshelfCoverShadow,
                                    onClick = {
                                        scope.launch { pagerState.scrollToPage(index) }
                                        onIntent(BookshelfIntent.SetInFolderRoot(false))
                                    },
                                    onLongClick = {
                                        onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.GroupEditSheet(group.groupId)))
                                    }
                                )
                            }
                        }
                    }
                } else {
                    // 注意：锁定态只替换"某个分组自己的内容区"，不能替换整个分页容器，
                    // 否则用户会被卡在锁定页里、连相邻分组都切不过去。
                    if (isUsingStandaloneSearchGroup) {
                        if (uiState.selectedGroupLocked) {
                            PrivateGroupLockedPage(
                                groupId = uiState.selectedGroupId,
                                uiState = uiState,
                                onIntent = onIntent
                            )
                        } else {
                            BookshelfPage(
                                gridState = standaloneSearchGridState,
                                listState = standaloneSearchListState,
                                paddingValues = paddingValues,
                                books = uiState.items,
                                uiState = uiState,
                                selectedBookUrls = selectedBookUrls,
                                canReorderBooks = false,
                                onConfigure = { onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.ConfigSheet)) },
                                onToggleShelf = {
                                    onIntent(
                                        BookshelfIntent.UpdateSetting {
                                            it.copy(wenku8ShowArchiveShelf = !it.wenku8ShowArchiveShelf)
                                        }
                                    )
                                },
                                onToggleBookSelection = { toggleBookSelection(it.book.bookUrl) },
                                draggingBooks = null,
                                pendingSavedBooks = null,
                                onDragStarted = {},
                                onMoveBook = { _, _, _ -> },
                                onDragFinished = {},
                                onGlobalSearch = { onNavigateToSearch(uiState.searchKey.trim()) },
                                onBookClick = openBook,
                                onBookLongClick = onBookLongClick,
                                onLockedBookClick = requestBookUnlock,
                                isCurrentPage = true,
                                sharedCoverGroupId = currentGroupId,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                hideTopBar = hideStandaloneTopBar,
                                catalogueTrailingActions = if (hideStandaloneTopBar) catalogueTrailingActions else null,
                                onWineAuraChanged = { wineAura = it },
                                onMangaHeroTopChanged = updateMangaHeroTop,
                                onMangaSurfaceChanged = { mangaSurface = it },
                            )
                        }
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    with(sharedTransitionScope) {
                                        if (this != null) Modifier.skipToLookaheadSize() else Modifier
                                    }
                                ),
                            beyondViewportPageCount = 0,
                            key = { if (it < uiState.groups.size) uiState.groups[it].groupId else it }
                        ) { pageIndex ->
                            val group = uiState.groups.getOrNull(pageIndex)
                            if (group != null) {
                                // 锁定 ↔ 解锁之间交叉淡化。只锁这个分组的内容区，
                                // 左右相邻分组仍可正常滑动切换。
                                Crossfade(
                                    targetState = uiState.isGroupLocked(group),
                                    animationSpec = tween(220),
                                ) { locked ->
                                    if (locked) {
                                        PrivateGroupLockedPage(
                                            groupId = group.groupId,
                                            uiState = uiState,
                                            onIntent = onIntent
                                        )
                                    } else {
                                        val isSelectedGroup =
                                            group.groupId == uiState.selectedGroupId
                                        val books = uiState.visibleGroupBooks[group.groupId]
                                            ?: persistentListOf()
                                        val canReorderBooks = isEditMode &&
                                                !uiState.isSearch &&
                                                (group.bookSort.takeIf { it >= 0 }
                                                    ?: uiState.bookshelfSort) == 3 &&
                                                isSelectedGroup
                                        BookshelfPage(
                                            gridState = groupGridStates.getValue(group.groupId),
                                            listState = groupListStates.getValue(group.groupId),
                                            paddingValues = paddingValues,
                                            books = books,
                                            uiState = uiState,
                                            selectedBookUrls = selectedBookUrls,
                                            canReorderBooks = canReorderBooks,
                                            onConfigure = { onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.ConfigSheet)) },
                                            onToggleShelf = {
                                                onIntent(
                                                    BookshelfIntent.UpdateSetting {
                                                        it.copy(wenku8ShowArchiveShelf = !it.wenku8ShowArchiveShelf)
                                                    }
                                                )
                                            },
                                            onToggleBookSelection = { toggleBookSelection(it.book.bookUrl) },
                                            draggingBooks = if (isSelectedGroup) {
                                                uiState.draggingBooks
                                            } else {
                                                null
                                            },
                                            pendingSavedBooks = if (isSelectedGroup) {
                                                uiState.pendingSavedBooks
                                            } else {
                                                null
                                            },
                                            onDragStarted = {
                                                if (isSelectedGroup) onIntent(
                                                    BookshelfIntent.StartDragging(
                                                        it
                                                    )
                                                )
                                            },
                                            onMoveBook = { from, to, currentBooks ->
                                                if (isSelectedGroup) {
                                                    onIntent(
                                                        BookshelfIntent.MoveDragging(
                                                            from,
                                                            to,
                                                            currentBooks
                                                        )
                                                    )
                                                }
                                            },
                                            onDragFinished = {
                                                if (isSelectedGroup) onIntent(BookshelfIntent.FinishDragging)
                                            },
                                            onGlobalSearch = { onNavigateToSearch(uiState.searchKey.trim()) },
                                            onBookClick = openBook,
                                            onBookLongClick = onBookLongClick,
                                            onLockedBookClick = requestBookUnlock,
                                            isCurrentPage = isSelectedGroup,
                                            sharedCoverGroupId = group.groupId,
                                            sharedTransitionScope = sharedTransitionScope,
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            hideTopBar = hideStandaloneTopBar,
                                            catalogueTrailingActions = if (hideStandaloneTopBar) catalogueTrailingActions else null,
                                onWineAuraChanged = { wineAura = it },
                                onMangaHeroTopChanged = updateMangaHeroTop,
                                onMangaSurfaceChanged = { mangaSurface = it },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            TopFloatingStickyItem(
                item = editStickySummary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = paddingValues.calculateTopPadding() + 6.dp),
            ) { summary ->
                val closeDescription = stringResource(R.string.close)
                Box {
                    NormalCard(
                        cornerRadius = 32.dp,
                        containerColor = LegadoTheme.colorScheme.surfaceContainer,
                        contentColor = LegadoTheme.colorScheme.onCardContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(all = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextCard(
                                icon = AppIcons.Close,
                                modifier = Modifier.semantics {
                                    contentDescription = closeDescription
                                    role = Role.Button
                                },
                                backgroundColor = LegadoTheme.colorScheme.surfaceContainerHighest,
                                cornerRadius = 16.dp,
                                verticalPadding = 8.dp,
                                horizontalPadding = 8.dp,
                                onClick = exitEditMode
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            AppText(
                                text = stringResource(
                                    R.string.bookshelf_selected_count,
                                    summary.selectedCount
                                ),
                                style = LegadoTheme.typography.labelSmallEmphasized
                            )
                            AppText(
                                text = " · ${
                                    stringResource(
                                        R.string.bookshelf_total_count,
                                        summary.currentGroupTotalCount
                                    )
                                }",
                                style = LegadoTheme.typography.labelSmallEmphasized
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            if (summary.showGroupName && !summary.groupName.isNullOrBlank()) {
                                TextCard(
                                    text = summary.groupName,
                                    textStyle = LegadoTheme.typography.labelSmallEmphasized,
                                    backgroundColor = LegadoTheme.colorScheme.surfaceContainerHighest,
                                    cornerRadius = 16.dp,
                                    verticalPadding = 8.dp,
                                    horizontalPadding = 12.dp,
                                    modifier = Modifier.semantics {
                                        role = Role.Button
                                    },
                                    onClick = {
                                        onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.GroupMenu))
                                    }
                                )
                            }
                        }
                    }


                    if (summary.showGroupName) {
                        RoundDropdownMenu(
                            expanded = showGroupMenu,
                            onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) }
                        ) { dismiss ->
                            uiState.groups.forEach { group ->
                                RoundDropdownMenuItem(
                                    text = group.groupName,
                                    onClick = {
                                        val targetIndex =
                                            uiState.groups.indexOfFirst { it.groupId == group.groupId }
                                        if (targetIndex >= 0) {
                                            scope.launch {
                                                if (pagerState.currentPage != targetIndex) {
                                                    pagerState.animateScrollToPage(targetIndex)
                                                }
                                            }
                                        }
                                        if (uiState.isSearch || uiState.selectedGroupId != group.groupId) {
                                            onIntent(BookshelfIntent.ChangeGroup(group.groupId))
                                        }
                                        if (bookGroupStyle == 2) {
                                            onIntent(BookshelfIntent.SetInFolderRoot(false))
                                        }
                                        dismiss()
                                    },
                                    trailingIcon = {
                                        if (currentMenuGroupId == group.groupId) {
                                            AppIcon(
                                                Icons.Default.Check,
                                                null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

        }
    }

    }

    BookshelfOverlays(
        activeOverlay = activeOverlay,
        uiState = uiState,
        onIntent = onIntent,
        allGroups = allGroups,
        selectedBookUrls = selectedBookUrls,
        importLauncher = importLauncher,
        exportLauncher = exportLauncher,
        clearSelection = clearSelection,
        onNavigateToLocalImport = onNavigateToLocalImport,
        onNavigateToRemoteImport = onNavigateToRemoteImport,
        onNavigateToCache = onNavigateToCache,
        onAlternateSearch = onAlternateSearch,
        onToggleEditMode = toggleEditMode,
    )
}

internal fun toggleBookshelfFilter(
    isSearch: Boolean,
    selectedGroupId: Long,
    currentTabGroupId: Long,
    onIntent: (BookshelfIntent) -> Unit,
) {
    val active = !isSearch
    onIntent(BookshelfIntent.SetSearchMode(active))
    if (!active && selectedGroupId != currentTabGroupId) {
        onIntent(BookshelfIntent.ChangeGroup(currentTabGroupId))
    }
}

/**
 * 见山 body.onShelf 的整页底色（仅「见山大封面」风格使用）：
 * 1. `--sky`：白（深色 #0B151D）与封面主色按 32%（深色 20%）混合；
 * 2. 自状态栏底部起向下渐隐到 `--fade`（#F7F9FC / 深 #0B1218），85vh 处完全变淡；
 * 3. 左上 (24%, 36%) 一层 37% 主色椭圆光晕（90%×42%，85% 处消散）。
 * tint 透明（封面主色尚未提取 / 无封面）时退化为纯底色。
 */
private fun DrawScope.drawJianshanShelfBackground(tint: Color, dark: Boolean, statusBarPx: Int) {
    if (size.width <= 0f || size.height <= 0f) return
    val base = if (dark) Color(0xFF0B151D) else Color.White
    val fade = if (dark) Color(0xFF0B1218) else Color(0xFFF7F9FC)
    val weight = (if (dark) 0.20f else 0.32f) * tint.alpha
    fun mix(a: Float, b: Float) = a + (b - a) * weight
    val sky = Color(
        red = mix(base.red, tint.red),
        green = mix(base.green, tint.green),
        blue = mix(base.blue, tint.blue),
    )
    val statusFraction = (statusBarPx / size.height).coerceIn(0f, 0.2f)
    drawRect(
        Brush.verticalGradient(
            0f to sky,
            statusFraction to sky,
            0.85f to fade,
        )
    )
    if (tint.alpha > 0.01f) {
        val center = Offset(size.width * 0.24f, size.height * 0.36f)
        val radiusX = size.width * 0.90f * 0.85f
        val scaleY = (size.height * 0.42f * 0.85f) / radiusX
        val glow = Brush.radialGradient(
            colors = listOf(tint.copy(alpha = 0.37f * tint.alpha), Color.Transparent),
            center = center,
            radius = radiusX,
        )
        scale(1f, scaleY, pivot = center) {
            drawRect(
                brush = glow,
                topLeft = Offset(0f, center.y * (1f - 1f / scaleY)),
                size = Size(size.width, size.height / scaleY),
            )
        }
    }
}

@Composable
private fun BookshelfTopBar(
    uiState: BookshelfUiState,
    scrollProgress: Float,
    /** 书架顶部是深色封面（漫画书架）时的静止态浅色程度 0..1：1 = 标题/按钮用浅色；下拉封面离开顶栏后渐变到 0。 */
    lightContentAtRest: Float = 0f,
    @Suppress("UNUSED_PARAMETER") isGridMode: Boolean,
    currentGroupName: String,
    showGroupMenu: Boolean,
    @Suppress("UNUSED_PARAMETER") onToggleLayoutMode: () -> Unit,
    onToggleGroupMenu: (Boolean) -> Unit,
    groupDropdownContent: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
    onSearchClick: () -> Unit,
    onSearchLongClick: (() -> Unit)?,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onClearSearch: () -> Unit,
    onExitEditMode: () -> Unit,
    drawerTriggerFocus: FocusRequester,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val searchContentDescription = stringResource(R.string.search)
    val filterContentDescription = stringResource(R.string.bookshelf_filter)
    val searchFirst = uiState.settings.bookshelfSearchActionDirectToSearch
    val exitEditModeDescription = stringResource(R.string.cancel_select)
    val isDark = LegadoTheme.isDark
    val isEInk = LegadoTheme.isEInk
    val flatUi = LocalFlatUiEnabled.current
    val themeSettings = LocalAppUiConfiguration.current.theme
    val hasImageBg = themeSettings.hasBackgroundImage(isDark)
    val isPureWhiteLight = !isDark && themeSettings.appTheme == ThemeResolver.APP_THEME_PURE_WHITE
    val hazeState = LocalHazeState.current
    val effectiveProgress = if (flatUi || isEInk) 0f else scrollProgress.coerceIn(0f, 1f)
    // 内容色进度与毛玻璃进度解耦：深色封面静止时内容直接用浅色（progress = 1），毛玻璃仍跟滚动走；
    // 漫画书架下拉时 lightContentAtRest 随位移降到 0，内容色平滑回到深色。
    val contentProgress = if (flatUi || isEInk) effectiveProgress else maxOf(lightContentAtRest, effectiveProgress)
    val searchPillBg = when {
        hasImageBg -> (if (isDark) Color(0xFF1C1C1E) else Color.White).copy(alpha = if (flatUi) 0.54f else 0.72f)
        flatUi -> LegadoTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.10f else 0.055f)
        !isDark -> Color.White.copy(alpha = 0.94f - 0.14f * effectiveProgress)
        else -> lerp(LegadoTheme.colorScheme.surfaceContainerHigh, Color(0xFF262629).copy(alpha = 0.76f), effectiveProgress)
    }
    val effectiveHasWallpaper = hasImageBg || io.legado.app.ui.theme.LocalAppBackgroundRendered.current
    val useWhiteScrolledInk = !flatUi && !effectiveHasWallpaper && (isDark || lightContentAtRest > 0.005f)
    val inkProgress = if (isDark) contentProgress else lightContentAtRest
    val titleColor = if (useWhiteScrolledInk && inkProgress > 0.005f) {
        lerp(LegadoTheme.colorScheme.onSurface, Color.White, inkProgress)
    } else {
        LegadoTheme.colorScheme.onSurface
    }
    val subtitleColor = if (useWhiteScrolledInk && inkProgress > 0.005f) {
        lerp(LegadoTheme.colorScheme.onSurfaceVariant, Color.White.copy(alpha = 0.84f), inkProgress)
    } else {
        LegadoTheme.colorScheme.onSurfaceVariant
    }
    val groupSubtitle = remember(currentGroupName, uiState.upBooksCount) {
        val groupPart = currentGroupName.takeIf { it.isNotBlank() && it != "全部" }
        val updatePart = if (uiState.upBooksCount > 0) "${uiState.upBooksCount}更新" else null
        listOfNotNull(groupPart, updatePart).joinToString(" · ")
    }
    val placeholderText = remember(currentGroupName) {
        if (currentGroupName.isNotBlank() && currentGroupName != "全部") {
            "在「$currentGroupName」中搜索"
        } else {
            "搜索书名或作者"
        }
    }

    // 严格对齐图 2（书签）双行极简顶栏：
    // - 第 1 行（固定 46dp）：右侧「搜索 🔍」+「更多 ⋮」（分组切换与视图切换统一收纳进 ⋮ 菜单）；
    // - 第 2 行（固定 44dp，padding start 20dp）：左对齐「书架」大标题 + 可选副标题，与书签/发现/首页/订阅像素级重合；
    // - 进入内联搜索态时展开圆角搜索输入框。
    Box(modifier = Modifier.fillMaxWidth()) {
        if (isEInk) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(io.legado.app.ui.theme.EinkDesign.paper(isDark))
            )
            if (scrollProgress > 0.05f) {
                androidx.compose.material3.HorizontalDivider(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    thickness = if (flatUi) 0.5.dp else 1.25.dp,
                    color = if (flatUi) {
                        io.legado.app.ui.theme.EinkDesign.hairline(isDark)
                    } else {
                        io.legado.app.ui.theme.EinkDesign.border(isDark)
                    },
                )
            }
        } else if (flatUi && !(hasImageBg || io.legado.app.ui.theme.LocalAppBackgroundRendered.current)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(resolveFlatBarSurfaceColor())
            )
        } else {
            ColorOsProgressiveTopBackdrop(
                scrollProgress = effectiveProgress,
                hazeState = hazeState,
                isDark = isDark,
                modifier = Modifier.matchParentSize(),
            )
        }
        val topBarConfig = LocalConfiguration.current
        val isLandscapeTopBar = topBarConfig.screenWidthDp > topBarConfig.screenHeightDp
        val horizontalCutoutInsets = WindowInsets.displayCutout.union(WindowInsets.navigationBars)
            .only(WindowInsetsSides.Horizontal)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .windowInsetsPadding(horizontalCutoutInsets)
        ) {
            if (uiState.isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TopBarNavigationButton(
                        onClick = onExitEditMode,
                        imageVector = AppIcons.Close,
                        contentDescription = exitEditModeDescription,
                    )
                    AppText(
                        text = uiState.title.ifEmpty { stringResource(R.string.bookshelf) },
                        style = LegadoTheme.typography.titleMedium,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        actions()
                    }
                }
            } else {
                // 静止态：左「书架」大标题与右侧按钮（🔍 ⋮）严格水平平行；
                // 上滑态：整行（标题与右侧按钮）同步向上位移到顶部紧贴状态栏的紧凑栏位置。
                val collapseP = scrollProgress.coerceIn(0f, 1f)
                val topBreathSpacer = (if (isLandscapeTopBar) 4.dp else 32.dp) * (1f - collapseP)
                val titleFontSp = (if (isLandscapeTopBar) 24f - 4f * collapseP else 30f - 9f * collapseP).sp
                val titleLineSp = (if (isLandscapeTopBar) 28f - 4f * collapseP else 36f - 10f * collapseP).sp
                if (topBreathSpacer > 0.5.dp) {
                    Spacer(modifier = Modifier.height(topBreathSpacer))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isLandscapeTopBar) 44.dp else 50.dp)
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
                            text = stringResource(R.string.bookshelf),
                            style = LegadoTheme.typography.headlineMedium.copy(
                                fontSize = titleFontSp,
                                lineHeight = titleLineSp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (groupSubtitle.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            AppText(
                                text = groupSubtitle,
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
                        LocalUnifiedTopBarCircleButtons provides (!flatUi || hasImageBg || io.legado.app.ui.theme.LocalAppBackgroundRendered.current),
                        LocalUnifiedTopBarScrollProgress provides contentProgress,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TopBarActionButton(
                                onClick = onSearchClick,
                                onLongClick = onSearchLongClick,
                                onLongClickLabel = if (searchFirst) filterContentDescription else searchContentDescription,
                                imageVector = if (uiState.isSearch) AppIcons.Close else AppIcons.Search,
                                contentDescription = if (uiState.isSearch) {
                                    stringResource(R.string.close)
                                } else if (searchFirst) {
                                    searchContentDescription
                                } else {
                                    filterContentDescription
                                },
                            )
                            Box(modifier = Modifier.focusRequester(drawerTriggerFocus)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    content = actions,
                                )
                                RoundDropdownMenu(
                                    expanded = showGroupMenu,
                                    onDismissRequest = { onToggleGroupMenu(false) },
                                    content = groupDropdownContent,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 内联过滤/搜索态展开轻盈搜索框
                AnimatedVisibility(visible = uiState.isSearch) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 4.dp, bottom = 10.dp)
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(searchPillBg, CircleShape)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppIcon(
                            imageVector = AppIcons.Search,
                            contentDescription = null,
                            tint = LegadoTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (uiState.searchKey.isEmpty()) {
                                AppText(
                                    text = placeholderText,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = uiState.searchKey,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = LegadoTheme.typography.bodyMedium.copy(
                                    color = LegadoTheme.colorScheme.onSurface,
                                    fontSize = 14.sp,
                                ),
                                cursorBrush = SolidColor(LegadoTheme.colorScheme.primary),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Search
                                ),
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                    onSearch = { onSearchSubmit(uiState.searchKey) }
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        IconButton(
                            onClick = {
                                if (uiState.searchKey.isNotEmpty()) onClearSearch() else onSearchClick()
                            },
                            modifier = Modifier.size(28.dp),
                        ) {
                            AppIcon(
                                imageVector = AppIcons.Close,
                                contentDescription = stringResource(R.string.clear),
                                tint = LegadoTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookshelfOverlays(
    activeOverlay: BookshelfOverlay?,
    uiState: BookshelfUiState,
    onIntent: (BookshelfIntent) -> Unit,
    allGroups: List<BookGroup>,
    selectedBookUrls: Set<String>,
    importLauncher: ManagedActivityResultLauncher<Array<String>, Uri?>,
    exportLauncher: ManagedActivityResultLauncher<String, Uri?>,
    clearSelection: () -> Unit,
    onNavigateToLocalImport: () -> Unit,
    onNavigateToRemoteImport: () -> Unit,
    onNavigateToCache: (Long) -> Unit,
    onAlternateSearch: () -> Unit,
    onToggleEditMode: () -> Unit,
) {
    BookshelfConfigSheet(
        show = activeOverlay == BookshelfOverlay.ConfigSheet,
        settings = uiState.settings,
        onUpdate = { onIntent(BookshelfIntent.UpdateSetting(it)) },
        enableCustomTagColors = uiState.enableCustomTagColors,
        customTagColors = uiState.customTagColors,
        themeColor = uiState.themeColor,
        onCustomTagColorsEnabledChange = {
            onIntent(BookshelfIntent.SetCustomTagColorsEnabled(it))
        },
        onCustomTagColorsChange = {
            onIntent(BookshelfIntent.SetCustomTagColors(it))
        },
        onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) }
    )

    BookshelfAddBookSheet(
        show = activeOverlay == BookshelfOverlay.AddBookSheet,
        onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) },
        onAddLocal = onNavigateToLocalImport,
        onAddUrl = { onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.AddUrlDialog)) },
        onAddRemote = onNavigateToRemoteImport,
        onImportBookshelf = { onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.ImportSheet)) },
        onExportBookshelf = { onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.ExportSheet)) },
    )

    BookshelfMoreManageSheet(
        show = activeOverlay == BookshelfOverlay.MoreManageSheet,
        searchFirst = uiState.settings.bookshelfSearchActionDirectToSearch,
        onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) },
        onGroupManage = { onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.GroupManageSheet)) },
        onAlternateSearch = onAlternateSearch,
        onSelectionMode = onToggleEditMode,
        onBookshelfManagement = {
            val groupId = uiState.groups.getOrNull(uiState.selectedGroupIndex)?.groupId ?: -1L
            onNavigateToCache(groupId)
        },
        onOpenLog = { onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.LogSheet)) },
    )

    GroupManageSheet(
        show = activeOverlay == BookshelfOverlay.GroupManageSheet,
        onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) }
    )

    // 应用内密码解锁：生物不可用、用户点了"使用密码"，或设备不支持时的统一兜底
    if (activeOverlay is BookshelfOverlay.PrivatePassword) {
        val target = activeOverlay.target
        var password by remember(target) { mutableStateOf("") }
        AppAlertDialog(
            show = true,
            onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) },
            title = stringResource(R.string.private_unlock_password_title),
            content = {
                AppTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.private_unlock_password_title),
                    backgroundColor = LegadoTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmText = stringResource(R.string.ok),
            onConfirm = {
                onIntent(BookshelfIntent.SubmitPrivatePassword(target, password))
            },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { onIntent(BookshelfIntent.DismissOverlay) },
        )
    }

    if (activeOverlay is BookshelfOverlay.GroupEditSheet) {
        val editGroup = allGroups.firstOrNull { it.groupId == activeOverlay.groupId }
        if (editGroup != null) {
            GroupEditSheet(
                show = true,
                group = editGroup,
                onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) }
            )
        }
    }

    GroupSelectSheet(
        show = activeOverlay == BookshelfOverlay.GroupSelectSheet,
        groups = allGroups.filter { it.groupId > 0 },
        currentGroupId = 0L,
        onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) },
        onConfirm = { groupId ->
            onIntent(BookshelfIntent.MoveBooksToGroup(selectedBookUrls, groupId))
            onIntent(BookshelfIntent.DismissOverlay)
            clearSelection()
        }
    )

    SourceInputDialog(
        show = activeOverlay == BookshelfOverlay.AddUrlDialog,
        title = stringResource(R.string.add_book_url),
        onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) },
        onConfirm = { url ->
            onIntent(BookshelfIntent.AddBookByUrl(url))
            onIntent(BookshelfIntent.DismissOverlay)
        }
    )

    FilePickerSheet(
        show = activeOverlay == BookshelfOverlay.ImportSheet,
        onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) },
        title = stringResource(R.string.import_bookshelf),
        onSelectSysFile = { types ->
            importLauncher.launch(types)
            onIntent(BookshelfIntent.DismissOverlay)
        },
        onManualInput = {
            onIntent(BookshelfIntent.ShowOverlay(BookshelfOverlay.AddUrlDialog))
        },
        allowExtensions = arrayOf("json", "txt")
    )

    FilePickerSheet(
        show = activeOverlay == BookshelfOverlay.ExportSheet,
        onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) },
        title = stringResource(R.string.export_bookshelf),
        onSelectSysDir = {
            onIntent(BookshelfIntent.DismissOverlay)
            exportLauncher.launch("bookshelf.json")
        },
        onUpload = {
            onIntent(BookshelfIntent.DismissOverlay)
            onIntent(BookshelfIntent.UploadBookshelf(uiState.items))
        }
    )

    AppLogSheet(
        show = activeOverlay == BookshelfOverlay.LogSheet,
        onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) }
    )

    AppAlertDialog(
        show = activeOverlay == BookshelfOverlay.BatchDownloadConfirmDialog,
        onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) },
        title = stringResource(R.string.draw),
        text = stringResource(R.string.sure_cache_book),
        confirmText = stringResource(android.R.string.ok),
        onConfirm = {
            onIntent(BookshelfIntent.DismissOverlay)
            onIntent(BookshelfIntent.DownloadBooks(selectedBookUrls))
        },
        dismissText = stringResource(android.R.string.cancel),
        onDismiss = { onIntent(BookshelfIntent.DismissOverlay) }
    )

    if (activeOverlay == BookshelfOverlay.DeleteBooksConfirmDialog) {
        // 勾选态只活在这次弹窗里：每次打开都从"不删源文件"起步
        var deleteOriginal by remember { mutableStateOf(false) }
        val hasLocalBook = remember(uiState.items, selectedBookUrls) {
            uiState.items.any { it.book.isLocal && it.book.bookUrl in selectedBookUrls }
        }
        AppAlertDialog(
            show = true,
            onDismissRequest = { onIntent(BookshelfIntent.DismissOverlay) },
            title = stringResource(R.string.delete_selected),
            text = stringResource(R.string.bookshelf_selected_count, selectedBookUrls.size),
            content = {
                if (hasLocalBook) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppCheckbox(
                            checked = deleteOriginal,
                            onCheckedChange = { deleteOriginal = it }
                        )
                        AppText(
                            text = stringResource(R.string.delete_book_file),
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            },
            confirmText = stringResource(R.string.delete),
            onConfirm = {
                onIntent(BookshelfIntent.DeleteBooks(selectedBookUrls, deleteOriginal))
                onIntent(BookshelfIntent.DismissOverlay)
            },
            dismissText = stringResource(R.string.cancel),
            onDismiss = { onIntent(BookshelfIntent.DismissOverlay) }
        )
    }

    val loadingDescription = uiState.loadingText ?: stringResource(R.string.loading)
    AppAlertDialog(
        show = uiState.isLoading,
        onDismissRequest = {},
        content = {
            Column(
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = loadingDescription },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppCircularProgressIndicator()
                uiState.loadingText?.let {
                    AppText(
                        text = it,
                        modifier = Modifier.padding(top = 16.dp),
                        style = LegadoTheme.typography.bodyMedium,
                    )
                }
            }
        },
    )
}

private data class BookshelfEditStickySummary(
    val selectedCount: Int,
    val currentGroupTotalCount: Int,
    val groupName: String?,
    val showGroupName: Boolean,
)

/**
 * 私密分组的锁定态内容区。
 *
 * 只替换"这个分组自己的内容"，不动分页容器——否则用户会被卡在锁定页里，
 * 连相邻分组都切不过去。提示块复用 [PrivateLockedPage]，与详情页脱敏态是同一套呈现。
 */
@Composable
private fun PrivateGroupLockedPage(
    groupId: Long,
    uiState: BookshelfUiState,
    onIntent: (BookshelfIntent) -> Unit,
) {
    PrivateLockedPage(
        title = stringResource(R.string.private_locked_group_title),
        description = stringResource(
            if (uiState.privateAccess.hasPassword) {
                R.string.private_locked_group_desc
            } else {
                R.string.private_content_no_password
            }
        ),
        actionText = stringResource(
            if (uiState.privateAccess.hasPassword) {
                R.string.private_verify_and_view
            } else {
                R.string.set_local_password
            }
        ),
        onAction = {
            onIntent(BookshelfIntent.RequestPrivateUnlock(PrivateUnlockTarget.Group(groupId)))
        }
    )
}

@Composable
fun BookshelfPage(
    gridState: LazyGridState,
    listState: LazyListState = rememberLazyListState(),
    paddingValues: PaddingValues,
    books: ImmutableList<BookUiItem>,
    uiState: BookshelfUiState,
    selectedBookUrls: ImmutableSet<String>,
    canReorderBooks: Boolean,
    onConfigure: () -> Unit = {},
    onToggleShelf: () -> Unit = {},
    onToggleBookSelection: (BookUiItem) -> Unit,
    draggingBooks: ImmutableList<BookUiItem>?,
    pendingSavedBooks: ImmutableList<BookUiItem>?,
    onDragStarted: (ImmutableList<BookUiItem>) -> Unit,
    onMoveBook: (fromIndex: Int, toIndex: Int, currentBooks: ImmutableList<BookUiItem>) -> Unit,
    onDragFinished: () -> Unit,
    onGlobalSearch: () -> Unit,
    onBookClick: (BookShelfItem, String?) -> Unit,
    onBookLongClick: (BookShelfItem, String?) -> Unit,
    /** 点击处于脱敏状态的私密书籍：请求验证，验证通过后自动打开阅读 */
    onLockedBookClick: (String) -> Unit = {},
    isCurrentPage: Boolean = true,
    sharedCoverGroupId: Long,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    hideTopBar: Boolean = false,
    catalogueTrailingActions: (@Composable RowScope.() -> Unit)? = null,
    /** 「见山大封面」：书架封面主色回传，由外层绘制整页背景。 */
    onWineAuraChanged: (Color?) -> Unit = {},
    /** 「漫画书架」：书架块顶边在窗口中的 y（px）回传，外层据此在下拉时切换顶栏内容颜色。 */
    onMangaHeroTopChanged: (Float) -> Unit = {},
    /** 「漫画书架」：当前书取色 surface 回传，外层用它填充下拉露出的区域。 */
    onMangaSurfaceChanged: (Color) -> Unit = {},
) {
    if (books.isEmpty()) {
        if (!isCurrentPage) return
        if (uiState.isSearch) {
            EmptyMessage(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = paddingValues.calculateTopPadding(),
                        bottom = 120.dp.coerceAtLeast(LocalBottomOverlayPadding.current)
                    ),
                message = stringResource(R.string.bookshelf_empty_global_search),
                buttonText = stringResource(R.string.global_search),
                onButtonClick = onGlobalSearch
            )
        } else if (!uiState.isInitialLoading) {
            EmptyMessage(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = paddingValues.calculateTopPadding(),
                        bottom = 120.dp.coerceAtLeast(LocalBottomOverlayPadding.current)
                    ),
                messageResId = R.string.bookshelf_empty
            )
        }
        return
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val bookshelfLayoutMode = if (isLandscape) {
        uiState.settings.bookshelfLayoutModeLandscape
    } else {
        uiState.settings.bookshelfLayoutModePortrait
    }
    val bookshelfLayoutGrid = if (isLandscape) {
        uiState.settings.bookshelfLayoutGridLandscape
    } else {
        uiState.settings.bookshelfLayoutGridPortrait
    }
    val bookshelfLayoutList = if (isLandscape) {
        uiState.settings.bookshelfLayoutListLandscape
    } else {
        uiState.settings.bookshelfLayoutListPortrait
    }
    val discoveryLayout = !uiState.isEditMode
    val columns = if (bookshelfLayoutMode == 0) bookshelfLayoutList else bookshelfLayoutGrid
    val isGridMode = bookshelfLayoutMode != 0
    // 关闭「固定列数」时列数由封面宽度推出：单元格最小宽度 = 封面 + 左右各 4dp 内边距。
    val gridCells = if (discoveryLayout && !isGridMode) {
        GridCells.Adaptive(340.dp)
    } else if (isGridMode && !uiState.settings.bookshelfGridFixedColumns) {
        GridCells.Adaptive(minSize = (uiState.settings.bookshelfGridCoverWidth + 8).dp)
    } else {
        GridCells.Fixed(columns.coerceAtLeast(1))
    }
    val bookItemGridStyle = uiState.settings.bookshelfGridLayout
    val bookItemIsCompact = uiState.settings.bookshelfLayoutCompact
    val bookItemTitleSmallFont = uiState.settings.bookshelfTitleSmallFont
    val bookItemTitleCenter = uiState.settings.bookshelfTitleCenter
    val bookItemTitleMaxLines = uiState.settings.bookshelfTitleMaxLines
    val bookItemCoverShadow = uiState.settings.bookshelfCoverShadow
    val showFastScroll = uiState.settings.showBookshelfFastScroller
    val listContentDescription = stringResource(R.string.bookshelf)
    val totalHorizontalPadding =
        if (LegadoTheme.composeEngine == ComposeEngine.Miuix) 12.dp else 16.dp
    val gridContentHorizontalPadding = totalHorizontalPadding / 2
    val gridInnerHorizontalPadding = totalHorizontalPadding / 2
    val hapticFeedback = LocalHapticFeedback.current
    val displayBooks = draggingBooks ?: pendingSavedBooks ?: books
    val reorderableState = rememberReorderableLazyGridState(gridState) { from, to ->
        if (canReorderBooks) {
            onMoveBook(from.index, to.index, displayBooks)
            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }
    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            onDragFinished()
        }
    }

    val catalogueTitle = stringResource(R.string.private_hidden_label)
    val sortEntries = stringArrayResource(R.array.bookshelf_px_array)
    val effectiveSort = uiState.groups.firstOrNull { it.groupId == sharedCoverGroupId }
        ?.bookSort?.takeIf { it >= 0 } ?: uiState.bookshelfSort
    val sortLabel = sortEntries.getOrElse(effectiveSort) { sortEntries.first() }
    val archiveCover: @Composable (Int, Modifier, String?, Boolean) -> Unit = { index, modifier, source, volume ->
        val item = displayBooks[index]
        if (uiState.isBookLocked(item)) {
            Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Lock, catalogueTitle)
            }
        } else {
            CoilBookCover(name = item.book.name, author = item.book.author,
                path = item.book.getDisplayCover(), bookUrl = item.book.bookUrl,
                preferCache = true, modifier = modifier, radius = if (volume) 4.dp else 8.dp,
                showLoadingPlaceholder = !volume, blankWhileLoading = volume,
                sharedTransitionScope = if (source != null) sharedTransitionScope else null,
                animatedVisibilityScope = if (source != null) animatedVisibilityScope else null,
                sharedCoverKey = source?.let { bookCoverSharedElementKey(item.book.bookUrl, it) })
        }
    }
    val fullBleedBookCover: @Composable (Int, Modifier) -> Unit = { index, modifier ->
        val item = displayBooks[index]
        if (uiState.isBookLocked(item)) {
            Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Lock, catalogueTitle)
            }
        } else {
            BookCoverImage(
                name = item.book.name,
                author = item.book.author,
                path = item.book.getDisplayCover(),
                bookUrl = item.book.bookUrl,
                preferCache = true,
                modifier = modifier,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                showLoadingPlaceholder = true,
            )
        }
    }
    fun openArchive(index: Int, details: Boolean, source: String? = bookshelfSharedCoverSourceId(sharedCoverGroupId)) {
        val item = displayBooks[index]
        // source 为 null 时不给共享元素 key：3D 书架的封面画在「绘制期投影 + graphicsLayer 平移」
        // 里，布局坐标系和实际可见位置对不上，共享元素会从错误矩形起飞/降落
        // （返回时就是封面脱离书壳、单独飘在左侧半空的成因）。
        val coverKey = source?.let { bookCoverSharedElementKey(item.book.bookUrl, it) }
        if (details) onBookLongClick(item.book, coverKey)
        else if (uiState.isBookLocked(item)) onLockedBookClick(item.book.bookUrl)
        else onBookClick(item.book, coverKey)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                with(sharedTransitionScope) {
                    if (this != null) Modifier.skipToLookaheadSize() else Modifier
                }
            )
    ) {
        io.legado.app.core.designsystem.wenku8.effects.Wenku8RevealScope(sharedCoverGroupId, ready = !uiState.isInitialLoading) {
        val shelfSubtitle: (Int) -> String = { idx ->
            val item = displayBooks[idx]
            if (uiState.isBookLocked(item)) {
                ""
            } else {
                val author = item.book.author.trim()
                val chapter = item.book.durChapterTitle?.trim().orEmpty()
                when {
                    author.isNotEmpty() && chapter.isNotEmpty() -> "$author · $chapter"
                    author.isNotEmpty() -> author
                    else -> chapter
                }
            }
        }
        // 3D 书架只有 1 本时：副标题改成参考图 3 的「作者 · 已读 n/m 章」，不再拼长章节名与页码挤在一行。
        val singleShelfSubtitle: (Int) -> String = { idx ->
            val item = displayBooks[idx]
            if (uiState.isBookLocked(item)) {
                ""
            } else {
                val progress = "已读 ${item.book.durChapterIndex}/${item.book.totalChapterNum} 章"
                item.book.author.trim().takeIf { it.isNotEmpty() }?.let { "$it · $progress" } ?: progress
            }
        }
        val showcaseStyle by BookshelfShowcaseStore.style.collectAsStateWithLifecycle()
        val autoMotionEnabled by BookshelfShowcaseStore.autoMotionEnabled.collectAsStateWithLifecycle()
        val useMarqueeShelf = showcaseStyle == BookshelfShowcaseStyle.DualMarquee
        val usePolaroidShelf = showcaseStyle == BookshelfShowcaseStyle.PolaroidStack
        val useRingShelf = showcaseStyle == BookshelfShowcaseStyle.MagazineRing ||
            showcaseStyle == BookshelfShowcaseStyle.WineRedBigCover ||
            showcaseStyle == BookshelfShowcaseStyle.MangaHero
        val useRichCarouselShelf = showcaseStyle == BookshelfShowcaseStyle.CoverFlowFlip ||
            showcaseStyle == BookshelfShowcaseStyle.TurbineBookDial
        val isEInkTheme = LegadoTheme.isEInk
        val anyTopShelfEnabled = uiState.settings.wenku8ShowArchiveShelf && !uiState.isSearch
        // 「见山大封面」：列表视图下书架撑满首屏，「书籍列表」标题与书目行下移到首屏之下，上滑可见；
        // 网格视图下书架下方的「书籍列表」标题 + 双排网格整块隐藏（编辑模式除外）。
        val hideCatalogueForShowcase = discoveryLayout && isGridMode && anyTopShelfEnabled &&
            showcaseStyle == BookshelfShowcaseStyle.WineRedBigCover
        // 悬浮底栏占位，供书架在顶栏与底栏之间做垂直居中。
        val shelfBottomInset = (if (uiState.useRaisedBottomInset) 128.dp else 32.dp)
            .coerceAtLeast(LocalBottomOverlayPadding.current + 16.dp)
        val windowHeightDp = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
        // 见山书架按 configuration.screenHeightDp 撑满首屏；真实窗口若更高（含系统栏差异），
        // 书架项末尾补足差额 + 底栏占位，使「书籍列表」恰好从首屏底边之外开始。
        val shelfFoldSpacer = shelfBottomInset +
            (windowHeightDp - LocalConfiguration.current.screenHeightDp.dp).coerceAtLeast(0.dp)
        val sharedShelfCount = displayBooks.size.coerceAtMost(
            uiState.settings.wenku8ArchiveShelfBookCount.coerceIn(1, 100)
        )
        val carousel3DBooks = remember(
            useRichCarouselShelf,
            displayBooks,
            sharedShelfCount,
            uiState.privateAccess,
            uiState.privateSettings.verifyOnOpenBook,
            catalogueTitle,
        ) {
            if (!useRichCarouselShelf) {
                emptyList()
            } else {
                displayBooks.take(sharedShelfCount).mapIndexed { idx, item ->
                    val book = item.book
                    val locked = uiState.isBookLocked(item)
                    CarouselBookItem(
                        id = book.bookUrl,
                        title = if (locked) catalogueTitle else book.name,
                        author = if (locked) "" else book.author,
                        coverUrl = if (locked) null else book.getDisplayCover(),
                        progress = if (locked) 0f else if (book.totalChapterNum > 0) {
                            ((book.durChapterIndex + 1f) / book.totalChapterNum).coerceIn(0f, 1f)
                        } else 0f,
                        currentChapter = if (locked) "" else book.durChapterTitle.orEmpty(),
                        totalChapterNum = if (locked) 0 else book.totalChapterNum,
                        subtitle = shelfSubtitle(idx),
                        intro = if (locked) "" else book.intro.orEmpty(),
                        isLocked = locked,
                    )
                }
            }
        }
        val carousel3DBookCover: @Composable (CarouselBookItem, Modifier) -> Unit = { book, m ->
            if (book.isLocked) {
                Box(
                    m.background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Lock, catalogueTitle)
                }
            } else {
                CoilBookCover(
                    name = book.title,
                    author = book.author,
                    path = book.coverUrl,
                    bookUrl = book.id,
                    preferCache = true,
                    radius = 2.dp,
                    modifier = m,
                    showLoadingPlaceholder = false,
                    sharedTransitionScope = null,
                    animatedVisibilityScope = null,
                )
            }
        }
        val onCarousel3DOpen: (CarouselBookItem) -> Unit = { item ->
            val idx = displayBooks.indexOfFirst { it.book.bookUrl == item.id }
            if (idx >= 0) openArchive(idx, false, null)
        }
        val onCarousel3DLongClick: (CarouselBookItem) -> Unit = { item ->
            val idx = displayBooks.indexOfFirst { it.book.bookUrl == item.id }
            if (idx >= 0) openArchive(idx, true, null)
        }
        val ringBooks = remember(
            useRingShelf,
            displayBooks,
            sharedShelfCount,
            uiState.privateAccess,
            uiState.privateSettings.verifyOnOpenBook,
            catalogueTitle,
        ) {
            if (!useRingShelf) {
                emptyList()
            } else {
                displayBooks.take(sharedShelfCount.coerceAtMost(16)).map { item ->
                    val book = item.book
                    val locked = uiState.isBookLocked(item)
                    RingBook(
                        id = book.bookUrl,
                        title = if (locked) catalogueTitle else book.name,
                        author = if (locked) "" else book.author,
                        coverUrl = if (locked) null else book.getDisplayCover(),
                        progress = if (locked) 0f else if (book.totalChapterNum > 0) {
                            ((book.durChapterIndex + 1f) / book.totalChapterNum).coerceIn(0f, 1f)
                        } else 0f,
                        chapterLabel = if (locked) "" else (book.durChapterTitle ?: "共 ${book.totalChapterNum} 章"),
                        intro = if (locked) "" else book.intro.orEmpty(),
                    )
                }
            }
        }
        val ringLockedIds = remember(
            useRingShelf,
            displayBooks,
            sharedShelfCount,
            uiState.privateAccess,
            uiState.privateSettings.verifyOnOpenBook,
        ) {
            if (!useRingShelf) {
                emptySet()
            } else {
                displayBooks.take(sharedShelfCount.coerceAtMost(16))
                    .filter { uiState.isBookLocked(it) }
                    .mapTo(HashSet()) { it.book.bookUrl }
            }
        }
        val ringBookCover: @Composable (RingBook, Modifier) -> Unit = { book, m ->
            if (book.id in ringLockedIds) {
                Box(
                    m.background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Lock, catalogueTitle)
                }
            } else {
                // 书卡环卡片经 graphicsLayer 做绘制期 3D 变换，严禁挂 sharedTransitionScope / sharedBound
                CoilBookCover(
                    name = book.title,
                    author = book.author,
                    path = book.coverUrl,
                    bookUrl = book.id,
                    preferCache = true,
                    radius = 2.dp,
                    modifier = m,
                    showLoadingPlaceholder = false,
                    sharedTransitionScope = null,
                    animatedVisibilityScope = null,
                )
            }
        }
        val ringHeroCover: @Composable (RingBook, Modifier) -> Unit = { book, m ->
            val idx = displayBooks.indexOfFirst { it.book.bookUrl == book.id }
            if (idx >= 0) fullBleedBookCover(idx, m) else ringBookCover(book, m)
        }
        // 「漫画书架」背景取色：与书籍简介页 BookInfoColorTheme 完全同一套
        // （rememberImageSeedColor → rememberThemeOverride），封面下半部过渡到该色板的 surface。
        val imageLoader = koinInject<ImageLoader>()
        val mangaHeroTheme: @Composable (RingBook) -> ColorScheme? = { book ->
            val idx = displayBooks.indexOfFirst { it.book.bookUrl == book.id }
            val origin = if (idx >= 0) displayBooks[idx].book.origin else null
            val seed = rememberImageSeedColor(
                imageLoader = imageLoader,
                data = book.coverUrl,
                requestKey = listOf(book.coverUrl, origin),
            ) {
                extras[CoverExtras.SourceOrigin] = origin
            }
            rememberThemeOverride(seed)?.colorScheme
        }
        val onRingBookClick: (RingBook) -> Unit = { ringBook ->
            val idx = displayBooks.indexOfFirst { it.book.bookUrl == ringBook.id }
            if (idx >= 0) openArchive(idx, false, null)
        }
        val onRingBookLongClick: (RingBook) -> Unit = { ringBook ->
            val idx = displayBooks.indexOfFirst { it.book.bookUrl == ringBook.id }
            if (idx >= 0) openArchive(idx, true, null)
        }
        val marqueeCollapseRangePx = with(LocalDensity.current) { 185.dp.toPx() }.coerceAtLeast(1f)
        var marqueeCollapsePx by remember { mutableFloatStateOf(0f) }
        val marqueeScope = rememberCoroutineScope()
        // 「漫画书架」的「更多」入口：滚到紧随书架之后的书籍列表（第 0 项是书架本体）
        val showAllBooks: () -> Unit = {
            marqueeScope.launch {
                if (isGridMode) gridState.animateScrollToItem(1) else listState.animateScrollToItem(1)
            }
        }
        val marqueeCollapseProgress = (marqueeCollapsePx / marqueeCollapseRangePx).coerceIn(0f, 1f)
        val isMarqueeActive = discoveryLayout && anyTopShelfEnabled && useMarqueeShelf && !canReorderBooks
        val marqueeStageNestedScroll = remember(marqueeCollapseRangePx, isMarqueeActive, isGridMode) {
            object : NestedScrollConnection {
                private fun isAtTop(): Boolean = if (isGridMode) {
                    gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                } else {
                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                }

                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (!isMarqueeActive) return Offset.Zero
                    val dy = available.y
                    if (dy < 0f && marqueeCollapsePx < marqueeCollapseRangePx && isAtTop()) {
                        val old = marqueeCollapsePx
                        val next = (old - dy).coerceIn(0f, marqueeCollapseRangePx)
                        marqueeCollapsePx = next
                        return Offset(0f, -(next - old))
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (!isMarqueeActive) return Offset.Zero
                    val dy = available.y
                    if (dy > 0f && marqueeCollapsePx > 0f && isAtTop()) {
                        val old = marqueeCollapsePx
                        val next = (old - dy).coerceIn(0f, marqueeCollapseRangePx)
                        marqueeCollapsePx = next
                        return Offset(0f, -(next - old))
                    }
                    return Offset.Zero
                }

                override suspend fun onPostFling(
                    consumed: androidx.compose.ui.unit.Velocity,
                    available: androidx.compose.ui.unit.Velocity,
                ): androidx.compose.ui.unit.Velocity {
                    if (isMarqueeActive && isAtTop() &&
                        marqueeCollapsePx > 1f && marqueeCollapsePx < marqueeCollapseRangePx - 1f
                    ) {
                        val target = if (marqueeCollapsePx >= marqueeCollapseRangePx * 0.42f) {
                            marqueeCollapseRangePx
                        } else {
                            0f
                        }
                        marqueeScope.launch {
                            androidx.compose.animation.core.animate(
                                initialValue = marqueeCollapsePx,
                                targetValue = target,
                                animationSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = 0.88f,
                                    stiffness = 420f,
                                ),
                            ) { value, _ ->
                                marqueeCollapsePx = value
                            }
                        }
                    }
                    return androidx.compose.ui.unit.Velocity.Zero
                }
            }
        }

            val isSignalTheme = LegadoTheme.isSignal
        if (discoveryLayout && !isGridMode && !canReorderBooks) {
            // 统一单 LazyColumn：承载 3D 书架 / 双排位移书封 / 拍立得叠卡手势代理区
            val showShelf = anyTopShelfEnabled
            // 漫画书架：hero 直接顶到状态栏（参考图 KiokuYomi），不留顶栏白底；其余风格从顶栏下方开始。
            val mangaHeroStyle = showcaseStyle == BookshelfShowcaseStyle.MangaHero
            val mangaThemeCfg = LocalAppUiConfiguration.current.theme
            val hasCustomBgForManga = !LegadoTheme.isEInk && (
                mangaThemeCfg.hasBackgroundImage(LegadoTheme.isDark) ||
                    io.legado.app.ui.theme.LocalAppBackgroundRendered.current
            )
            val listTopPadding = if (showShelf && mangaHeroStyle && !hasCustomBgForManga) 0.dp else
                paddingValues.calculateTopPadding() + when {
                    !showShelf -> 10.dp
                    useMarqueeShelf || usePolaroidShelf -> 0.dp
                    else -> 2.dp
                }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isMarqueeActive) Modifier.nestedScroll(marqueeStageNestedScroll) else Modifier)
                    .semantics {
                        contentDescription = listContentDescription
                        testTagsAsResourceId = true
                    }
                    .testTag("bookshelf_list")
                    .then(
                        with(sharedTransitionScope) {
                            if (this != null) Modifier.skipToLookaheadSize() else Modifier
                        }
                    ),
                contentPadding = PaddingValues(
                    top = listTopPadding,
                    bottom = (if (uiState.useRaisedBottomInset) 128.dp else 32.dp)
                        .coerceAtLeast(LocalBottomOverlayPadding.current + 16.dp),
                ),
            ) {
                if (showShelf) {
                    item(
                        key = "shelf-${showcaseStyle.key}-header"
                    ) {
                        when (showcaseStyle) {
                            BookshelfShowcaseStyle.DualMarquee -> {
                                DualMarqueeBookshelfCard(
                                    count = sharedShelfCount,
                                    title = { if (uiState.isBookLocked(displayBooks[it])) catalogueTitle else displayBooks[it].book.name },
                                    subtitle = shelfSubtitle,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    autoAnimate = autoMotionEnabled,
                                    collapseProgress = marqueeCollapseProgress,
                                    onOpen = { openArchive(it, false, null) },
                                    onLongOpen = { openArchive(it, true, null) },
                                    cover = { idx, mod -> archiveCover(idx, mod, null, false) },
                                )
                            }
                            BookshelfShowcaseStyle.CurvedSpineArc -> {
                                CurvedSpineArcShelf(
                                    count = sharedShelfCount,
                                    title = { if (uiState.isBookLocked(displayBooks[it])) catalogueTitle else displayBooks[it].book.name },
                                    subtitle = shelfSubtitle,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    onOpen = { openArchive(it, false, null) },
                                    onLongOpen = { openArchive(it, true, null) },
                                    cover = { idx, mod -> fullBleedBookCover(idx, mod) },
                                )
                                Spacer(Modifier.height(if (uiState.useRaisedBottomInset) 6.dp else 14.dp))
                            }
                            BookshelfShowcaseStyle.TurbineBookDial -> {
                                BookshelfCarousel3D(
                                    books = carousel3DBooks,
                                    mode = CarouselMode.CYLINDER_GALLERY,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    onOpenBook = onCarousel3DOpen,
                                    onLongClickBook = onCarousel3DLongClick,
                                    modifier = Modifier.fillMaxWidth(),
                                    cover = carousel3DBookCover,
                                )
                                Spacer(Modifier.height(if (uiState.useRaisedBottomInset) 6.dp else 14.dp))
                            }
                            BookshelfShowcaseStyle.CoverFlowFlip -> {
                                BookshelfCarousel3D(
                                    books = carousel3DBooks,
                                    mode = CarouselMode.COVER_FLOW_FLIP,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    autoPlayOrbit = autoMotionEnabled,
                                    onOpenBook = onCarousel3DOpen,
                                    onLongClickBook = onCarousel3DLongClick,
                                    modifier = Modifier.fillMaxWidth(),
                                    cover = carousel3DBookCover,
                                )
                                Spacer(Modifier.height(if (uiState.useRaisedBottomInset) 6.dp else 14.dp))
                            }
                            BookshelfShowcaseStyle.PolaroidStack -> {
                                PolaroidStackBookshelfCard(
                                    count = sharedShelfCount,
                                    title = { if (uiState.isBookLocked(displayBooks[it])) catalogueTitle else displayBooks[it].book.name },
                                    subtitle = shelfSubtitle,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    onOpen = { openArchive(it, false, null) },
                                    onLongOpen = { openArchive(it, true, null) },
                                    cover = { idx, mod -> fullBleedBookCover(idx, mod) },
                                )
                                Spacer(Modifier.height(if (uiState.useRaisedBottomInset) 6.dp else 14.dp))
                            }
                            BookshelfShowcaseStyle.MagazineRing -> {
                                MagazineBookRingShelf(
                                    books = ringBooks,
                                    modifier = Modifier.fillMaxWidth(),
                                    onBookClick = onRingBookClick,
                                    cover = ringBookCover,
                                    autoPlay = autoMotionEnabled,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    onBookLongClick = onRingBookLongClick,
                                )
                                Spacer(Modifier.height(if (uiState.useRaisedBottomInset) 6.dp else 14.dp))
                            }
                            BookshelfShowcaseStyle.WineRedBigCover -> {
                                WineRedBigCoverShelf(
                                    books = ringBooks,
                                    onBookClick = onRingBookClick,
                                    onBookLongClick = onRingBookLongClick,
                                    cover = ringBookCover,
                                    modifier = Modifier.fillMaxWidth(),
                                    topInset = listTopPadding,
                                    bottomInset = shelfBottomInset,
                                    onAuraChanged = onWineAuraChanged,
                                )
                                // 书架项补上底栏占位，使「书籍列表」正好从首屏底边之外开始（上滑即见）。
                                Spacer(Modifier.height(shelfFoldSpacer))
                            }
                            BookshelfShowcaseStyle.MangaHero -> {
                                // hero + 书架区 = 一块，书籍列表紧跟其后（不再撑满首屏留大片空白）。
                                MangaHeroShelf(
                                    books = ringBooks,
                                    onBookClick = onRingBookClick,
                                    onBookLongClick = onRingBookLongClick,
                                    heroCover = ringHeroCover,
                                    cover = ringBookCover,
                                    modifier = Modifier.fillMaxWidth(),
                                    onShowAll = showAllBooks,
                                    onAuraChanged = onWineAuraChanged,
                                    heroTheme = mangaHeroTheme,
                                    onTopChanged = onMangaHeroTopChanged,
                                    onSurfaceChanged = onMangaSurfaceChanged,
                                )
                            }
                            BookshelfShowcaseStyle.Archive3D -> {
                                key(
                                    uiState.settings.wenku8ArchiveShelfBookCount,
                                    uiState.settings.bookshelfInfiniteLoop,
                                ) {
                                    io.legado.app.feature.bookshelf.archive.Wenku8ArchiveShelf(
                                        count = sharedShelfCount,
                                        initialIndex = 0,
                                        key = { displayBooks[it].book.bookUrl },
                                        title = { if (uiState.isBookLocked(displayBooks[it])) catalogueTitle else displayBooks[it].book.name },
                                        author = { if (uiState.isBookLocked(displayBooks[it])) "" else displayBooks[it].book.author },
                                        subtitle = if (sharedShelfCount <= 1) singleShelfSubtitle else shelfSubtitle,
                                        onSettled = {},
                                        onOpen = { openArchive(it, false, null) },
                                        onLongOpen = { openArchive(it, true, null) },
                                        infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                        focusedBook = { fullBleedBookCover(it, Modifier.fillMaxSize()) },
                                    ) { fullBleedBookCover(it, Modifier.fillMaxSize()) }
                                }
                                // 对齐图 1 排版：悬浮底栏下进一步收紧间隔，确保首屏底栏上方完整露出第 1 本书
                                Spacer(Modifier.height(if (uiState.useRaisedBottomInset) 6.dp else 14.dp))
                            }
                        }
                    }
                }
                // Signal P3R 风格：将「选择下一段故事」下移到 3D 书架舞台之后（对齐图 2 排版：顶部直接展现 3D 书架，下方接故事选择与书籍列表）
                if (isSignalTheme && !uiState.isSearch) {
                    item(key = "signal-story-select") {
                        SignalCharacterSelectHeader(
                            books = displayBooks,
                            isLocked = uiState::isBookLocked,
                            onBookClick = { item ->
                                if (uiState.isBookLocked(item)) {
                                    onLockedBookClick(item.book.bookUrl)
                                } else {
                                    onBookClick(item.book, null)
                                }
                            },
                            onBookLongClick = { item -> onBookLongClick(item.book, null) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                if (isEInkTheme && uiState.settings.showEinkQuickResume && !uiState.isSearch && displayBooks.isNotEmpty()) {
                item(key = "eink-quick-resume") {
                    val topItem = displayBooks.first()
                    val topBook = topItem.book
                    val locked = uiState.isBookLocked(topItem)
                    val total = topBook.totalChapterNum.coerceAtLeast(1)
                    val pct = ((topBook.durChapterIndex + 1f) / total).coerceIn(0f, 1f)
                    val pctLabel = "${(pct * 100).toInt()}% (${topBook.durChapterIndex + 1}/$total)"
                    io.legado.app.ui.theme.EinkBookshelfQuickResumeCard(
                        bookName = if (locked) catalogueTitle else topBook.name,
                        author = if (locked) "" else topBook.author,
                        chapterTitle = if (locked) "" else topBook.durChapterTitle.orEmpty(),
                        progressText = pctLabel,
                        progressRatio = pct,
                        cover = { coverMod -> archiveCover(0, coverMod, null, false) },
                        onResume = { openArchive(0, false, null) },
                        onBookInfo = { openArchive(0, true, null) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
            // 「书籍列表」标题 + 书目行：见山风格下位于首屏之下（书架项已撑满首屏），上滑可见。
                item(key = "shelf-catalogue-heading") {
                    val rowCutoutInsets = WindowInsets.displayCutout.union(WindowInsets.navigationBars)
                        .only(WindowInsetsSides.Horizontal)
                    Wenku8ShelfCatalogueHeading(
                        showShelf = showShelf,
                        sortLabel = sortLabel,
                        onSort = onConfigure,
                        onToggleShelf = onToggleShelf,
                        bookCountBadge = if (uiState.settings.showBookCount) displayBooks.size else null,
                        modifier = Modifier
                            .windowInsetsPadding(rowCutoutInsets)
                            .padding(horizontal = 16.dp),
                        trailingActions = catalogueTrailingActions,
                    )
                }
                lazyItemsIndexed(
                    items = displayBooks,
                    key = { index, item -> "${index}_${item.book.bookUrl}" },
                ) { index, bookUi ->
                    val bookLocked = uiState.isBookLocked(bookUi)
                    val s = uiState.settings
                    Wenku8ShelfCatalogueRow(
                        title = if (bookLocked) catalogueTitle else bookUi.book.name,
                        author = if (bookLocked) catalogueTitle else bookUi.book.author,
                        progress = if (bookLocked) null else bookUi.book.durChapterTitle,
                        latestChapter = if (!bookLocked && s.showBookIntro && s.bookshelfShowLatestChapter) {
                            bookUi.book.latestChapterTitle
                        } else null,
                        intro = if (!bookLocked && s.showBookIntro && s.bookshelfShowIntro) {
                            bookUi.book.intro
                        } else null,
                        introMaxLines = s.bookshelfIntroMaxLines,
                        unreadCount = if (!bookLocked && s.showUnread) bookUi.book.getUnreadChapterNum() else 0,
                        coverWidthDp = s.bookshelfListCoverWidth.coerceIn(40, 88).dp,
                        coverShadow = s.bookshelfCoverShadow,
                        compact = s.bookshelfLayoutCompact,
                        showDivider = s.bookshelfShowDivider,
                        titleMaxLines = s.bookshelfTitleMaxLines,
                        order = index,
                        modifier = Modifier
                            .animateItem(
                                fadeInSpec = androidx.compose.animation.core.tween(180),
                                placementSpec = io.legado.app.ui.theme.AppMotion.itemPlacementSpec(),
                                fadeOutSpec = androidx.compose.animation.core.tween(130),
                            )
                            .windowInsetsPadding(
                                WindowInsets.displayCutout.union(WindowInsets.navigationBars)
                                    .only(WindowInsetsSides.Horizontal)
                            )
                            .padding(horizontal = 16.dp),
                        onClick = { openArchive(index, false) },
                        onLongClick = { openArchive(index, true) },
                    ) { archiveCover(index, it, bookshelfSharedCoverSourceId(sharedCoverGroupId), false) }
                }
            }
        } else {
        // 「漫画书架」在网格分支：通栏 hero 要顶到列表顶（0）并贴到屏幕两边。
        // adaptiveContentPaddingBookshelf 会给 top / horizontal 各加一段固定留白（Miuix +12/6dp，Material +8/4dp），
        // 用同一函数反算：top 传负值抵消，horizontal 交给 MangaHeroShelf 反向出血（v5 四周白边的根因）。
        val mangaGridThemeCfg = LocalAppUiConfiguration.current.theme
        val mangaHasCustomBg = !LegadoTheme.isEInk && (
            mangaGridThemeCfg.hasBackgroundImage(LegadoTheme.isDark) ||
                io.legado.app.ui.theme.LocalAppBackgroundRendered.current
        )
        val mangaGridHeader = discoveryLayout && anyTopShelfEnabled &&
            showcaseStyle == BookshelfShowcaseStyle.MangaHero && !mangaHasCustomBg
        val adaptiveGridExtraTop = adaptiveContentPaddingBookshelf(0.dp, 0.dp, 0.dp).calculateTopPadding()
        val mangaGridBleed = adaptiveContentPaddingBookshelf(0.dp, 0.dp, 18.dp)
            .calculateLeftPadding(LocalLayoutDirection.current)
        FastScrollLazyVerticalGrid(
            columns = gridCells,
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .then(if (isMarqueeActive) Modifier.nestedScroll(marqueeStageNestedScroll) else Modifier)
                .semantics {
                    contentDescription = listContentDescription
                    testTagsAsResourceId = true
                }
                .testTag("bookshelf_list")
                .then(
                    with(sharedTransitionScope) {
                        if (this != null) Modifier.skipToLookaheadSize() else Modifier
                    }
                ),
            contentPadding = adaptiveContentPaddingBookshelf(
                top = if (mangaGridHeader) {
                    -adaptiveGridExtraTop
                } else {
                    paddingValues.calculateTopPadding()
                },
                bottom = (if (uiState.useRaisedBottomInset) 128.dp else 24.dp)
                    .coerceAtLeast(LocalBottomOverlayPadding.current + 16.dp),
                horizontal = if (discoveryLayout) 18.dp else 8.dp
            ),
            // 列表模式同样支持每行多本：卡片宽度被切分后，相邻卡片的边框会贴成一条线，
            // 所以水平方向也要留间距，取与网格一致的 8dp（垂直方向由卡片自身 4dp 内边距提供）。
            verticalArrangement = Arrangement.spacedBy(if (isGridMode) 8.dp else 0.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            showFastScroll = showFastScroll
        ) {
            if (isEInkTheme && uiState.settings.showEinkQuickResume && !uiState.isSearch && displayBooks.isNotEmpty()) {
                item(
                    key = "eink-grid-quick-resume",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    val topItem = displayBooks.first()
                    val topBook = topItem.book
                    val locked = uiState.isBookLocked(topItem)
                    val total = topBook.totalChapterNum.coerceAtLeast(1)
                    val pct = ((topBook.durChapterIndex + 1f) / total).coerceIn(0f, 1f)
                    val pctLabel = "${(pct * 100).toInt()}% (${topBook.durChapterIndex + 1}/$total)"
                    io.legado.app.ui.theme.EinkBookshelfQuickResumeCard(
                        bookName = if (locked) catalogueTitle else topBook.name,
                        author = if (locked) "" else topBook.author,
                        chapterTitle = if (locked) "" else topBook.durChapterTitle.orEmpty(),
                        progressText = pctLabel,
                        progressRatio = pct,
                        cover = { coverMod -> archiveCover(0, coverMod, null, false) },
                        onResume = { openArchive(0, false, null) },
                        onBookInfo = { openArchive(0, true, null) },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
            if (discoveryLayout) {
                item(
                    key = "wenku8-${showcaseStyle.key}-header",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    Wenku8ShelfDiscoveryHeader(
                        showShelf = anyTopShelfEnabled,
                        sortLabel = sortLabel,
                        onSort = onConfigure,
                        onToggleShelf = onToggleShelf,
                        showHeading = !hideCatalogueForShowcase,
                    ) {
                        when (showcaseStyle) {
                            BookshelfShowcaseStyle.DualMarquee -> {
                                DualMarqueeBookshelfCard(
                                    count = sharedShelfCount,
                                    title = { if (uiState.isBookLocked(displayBooks[it])) catalogueTitle else displayBooks[it].book.name },
                                    subtitle = shelfSubtitle,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    autoAnimate = autoMotionEnabled,
                                    collapseProgress = marqueeCollapseProgress,
                                    onOpen = { openArchive(it, false, null) },
                                    onLongOpen = { openArchive(it, true, null) },
                                    fullBleedHorizontalPadding = 18.dp,
                                    cover = { idx, mod -> archiveCover(idx, mod, null, false) },
                                )
                            }
                            BookshelfShowcaseStyle.CurvedSpineArc -> {
                                CurvedSpineArcShelf(
                                    count = sharedShelfCount,
                                    title = { if (uiState.isBookLocked(displayBooks[it])) catalogueTitle else displayBooks[it].book.name },
                                    subtitle = shelfSubtitle,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    onOpen = { openArchive(it, false, null) },
                                    onLongOpen = { openArchive(it, true, null) },
                                    cover = { idx, mod -> fullBleedBookCover(idx, mod) },
                                )
                            }
                            BookshelfShowcaseStyle.TurbineBookDial -> {
                                BookshelfCarousel3D(
                                    books = carousel3DBooks,
                                    mode = CarouselMode.CYLINDER_GALLERY,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    onOpenBook = onCarousel3DOpen,
                                    onLongClickBook = onCarousel3DLongClick,
                                    modifier = Modifier.fillMaxWidth(),
                                    cover = carousel3DBookCover,
                                )
                            }
                            BookshelfShowcaseStyle.CoverFlowFlip -> {
                                BookshelfCarousel3D(
                                    books = carousel3DBooks,
                                    mode = CarouselMode.COVER_FLOW_FLIP,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    autoPlayOrbit = autoMotionEnabled,
                                    onOpenBook = onCarousel3DOpen,
                                    onLongClickBook = onCarousel3DLongClick,
                                    modifier = Modifier.fillMaxWidth(),
                                    cover = carousel3DBookCover,
                                )
                            }
                            BookshelfShowcaseStyle.PolaroidStack -> {
                                PolaroidStackBookshelfCard(
                                    count = sharedShelfCount,
                                    title = { if (uiState.isBookLocked(displayBooks[it])) catalogueTitle else displayBooks[it].book.name },
                                    subtitle = shelfSubtitle,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    onOpen = { openArchive(it, false, null) },
                                    onLongOpen = { openArchive(it, true, null) },
                                    cover = { idx, mod -> fullBleedBookCover(idx, mod) },
                                )
                            }
                            BookshelfShowcaseStyle.MagazineRing -> {
                                MagazineBookRingShelf(
                                    books = ringBooks,
                                    modifier = Modifier.fillMaxWidth(),
                                    onBookClick = onRingBookClick,
                                    cover = ringBookCover,
                                    autoPlay = autoMotionEnabled,
                                    infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                    onBookLongClick = onRingBookLongClick,
                                )
                            }
                            BookshelfShowcaseStyle.WineRedBigCover -> {
                                WineRedBigCoverShelf(
                                    books = ringBooks,
                                    onBookClick = onRingBookClick,
                                    onBookLongClick = onRingBookLongClick,
                                    cover = ringBookCover,
                                    modifier = Modifier.fillMaxWidth(),
                                    topInset = paddingValues.calculateTopPadding(),
                                    bottomInset = shelfBottomInset,
                                    onAuraChanged = onWineAuraChanged,
                                )
                            }
                            BookshelfShowcaseStyle.MangaHero -> {
                                MangaHeroShelf(
                                    books = ringBooks,
                                    onBookClick = onRingBookClick,
                                    onBookLongClick = onRingBookLongClick,
                                    heroCover = ringHeroCover,
                                    cover = ringBookCover,
                                    modifier = Modifier.fillMaxWidth(),
                                    // 等于网格实际横向 contentPadding（18dp + 引擎固定留白），通栏封面才能贴到屏幕两边
                                    horizontalBleed = mangaGridBleed,
                                    onShowAll = showAllBooks,
                                    onAuraChanged = onWineAuraChanged,
                                    heroTheme = mangaHeroTheme,
                                    onTopChanged = onMangaHeroTopChanged,
                                    onSurfaceChanged = onMangaSurfaceChanged,
                                )
                            }
                            BookshelfShowcaseStyle.Archive3D -> {
                                key(
                                    uiState.settings.wenku8ArchiveShelfBookCount,
                                    uiState.settings.bookshelfInfiniteLoop,
                                ) {
                                    io.legado.app.feature.bookshelf.archive.Wenku8ArchiveShelf(
                                        count = sharedShelfCount, initialIndex = 0,
                                        key = { displayBooks[it].book.bookUrl },
                                        title = { if (uiState.isBookLocked(displayBooks[it])) catalogueTitle else displayBooks[it].book.name },
                                        author = { if (uiState.isBookLocked(displayBooks[it])) "" else displayBooks[it].book.author },
                                        subtitle = if (sharedShelfCount <= 1) singleShelfSubtitle else shelfSubtitle,
                                        onSettled = {}, onOpen = { openArchive(it, false, null) },
                                        onLongOpen = { openArchive(it, true, null) },
                                        infiniteLoop = uiState.settings.bookshelfInfiniteLoop,
                                        focusedBook = { fullBleedBookCover(it, Modifier.fillMaxSize()) },
                                    ) { fullBleedBookCover(it, Modifier.fillMaxSize()) }
                                }
                            }
                        }
                    }
                }
            }
            if (isSignalTheme && !uiState.isSearch) {
                item(
                    key = "signal-story-select",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    SignalCharacterSelectHeader(
                        books = displayBooks,
                        isLocked = uiState::isBookLocked,
                        onBookClick = { item ->
                            if (uiState.isBookLocked(item)) {
                                onLockedBookClick(item.book.bookUrl)
                            } else {
                                onBookClick(item.book, null)
                            }
                        },
                        onBookLongClick = { item -> onBookLongClick(item.book, null) },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
            if (!hideCatalogueForShowcase) itemsIndexed(displayBooks, key = { _, item -> item.book.bookUrl }) { index, bookUi ->
                val isSelected = selectedBookUrls.contains(bookUi.book.bookUrl)
                val sharedCoverKey = bookCoverSharedElementKey(
                    bookUi.book.bookUrl,
                    bookshelfSharedCoverSourceId(sharedCoverGroupId)
                )
                ReorderableItem(
                    state = reorderableState,
                    key = bookUi.book.bookUrl,
                    enabled = canReorderBooks
                ) { isDragging ->
                    val bookLocked = uiState.isBookLocked(bookUi)
                    if (discoveryLayout && !isGridMode) {
                        val s = uiState.settings
                        Wenku8ShelfCatalogueRow(
                            title = if (bookLocked) catalogueTitle else bookUi.book.name,
                            author = if (bookLocked) catalogueTitle else bookUi.book.author,
                            progress = if (bookLocked) null else bookUi.book.durChapterTitle,
                            latestChapter = if (!bookLocked && s.showBookIntro && s.bookshelfShowLatestChapter) {
                                bookUi.book.latestChapterTitle
                            } else null,
                            intro = if (!bookLocked && s.showBookIntro && s.bookshelfShowIntro) {
                                bookUi.book.intro
                            } else null,
                            introMaxLines = s.bookshelfIntroMaxLines,
                            unreadCount = if (!bookLocked && s.showUnread) bookUi.book.getUnreadChapterNum() else 0,
                            coverWidthDp = s.bookshelfListCoverWidth.coerceIn(40, 88).dp,
                            coverShadow = s.bookshelfCoverShadow,
                            compact = s.bookshelfLayoutCompact,
                            showDivider = s.bookshelfShowDivider,
                            titleMaxLines = s.bookshelfTitleMaxLines,
                            order = index,
                            onClick = { openArchive(index, false) },
                            onLongClick = { openArchive(index, true) },
                        ) { archiveCover(index, it, bookshelfSharedCoverSourceId(sharedCoverGroupId), false) }
                        return@ReorderableItem
                    }
                    // 锁定 ⇄ 解锁的过渡在 BookItem 内部完成：封面走模糊深度、文字走占位替换。
                    // 不在这一层整体模糊，是因为整体 blur 会把封面圆角与阴影一起糊掉。
                    BookItem(
                        settings = uiState.settings,
                        customTagColors = if (uiState.enableCustomTagColors) {
                            uiState.customTagColors
                        } else {
                            persistentListOf()
                        },
                        bookUi = bookUi,
                        modifier = Modifier
                            .reorderAccessibility(
                                index = index,
                                itemCount = displayBooks.size,
                                enabled = canReorderBooks,
                            ) { from, to ->
                                onDragStarted(displayBooks)
                                onMoveBook(from, to, displayBooks)
                                onDragFinished()
                            }
                            .then(
                                if (canReorderBooks) {
                                    Modifier.longPressDraggableHandle(
                                        onDragStarted = {
                                            onDragStarted(displayBooks)
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.GestureThresholdActivate
                                            )
                                        },
                                        onDragStopped = {
                                            hapticFeedback.performHapticFeedback(
                                                HapticFeedbackType.GestureEnd
                                            )
                                        }
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .graphicsLayer {
                                alpha = if (isDragging) 0.5f else 1f
                            },
                        layoutMode = bookshelfLayoutMode,
                        isSelected = isSelected,
                        gridStyle = bookItemGridStyle,
                        isCompact = bookItemIsCompact,
                        isUpdating = uiState.updatingBooks.contains(bookUi.book.bookUrl),
                        locked = bookLocked,
                        titleSmallFont = bookItemTitleSmallFont,
                        titleCenter = bookItemTitleCenter,
                        titleMaxLines = bookItemTitleMaxLines,
                        coverShadow = bookItemCoverShadow,
                        isSearchMode = uiState.isSearch,
                        searchKey = uiState.searchKey,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        sharedCoverKey = sharedCoverKey,
                        onClick = {
                            if (uiState.isEditMode) {
                                onToggleBookSelection(bookUi)
                            } else if (bookLocked) {
                                onLockedBookClick(bookUi.book.bookUrl)
                            } else {
                                onBookClick(bookUi.book, sharedCoverKey)
                            }
                        },
                        onLongClick = if (canReorderBooks) {
                            null
                        } else {
                            {
                                if (uiState.isEditMode) {
                                    onToggleBookSelection(bookUi)
                                } else {
                                    // 长按一律进详情页：脱敏渲染在详情页内完成，
                                    // 不给"长按只弹验证、进不去详情"的分叉
                                    onBookLongClick(bookUi.book, sharedCoverKey)
                                }
                            }
                        }
                    )
                }
            }
        }
        }
    }
    }
}
