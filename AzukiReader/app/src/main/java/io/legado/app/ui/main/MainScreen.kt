package io.legado.app.ui.main

import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Settings
import io.legado.app.core.designsystem.wenku8.dock.Wenku8DockItem
import io.legado.app.core.designsystem.wenku8.dock.Wenku8DockSlotWidth
import io.legado.app.core.designsystem.wenku8.dock.Wenku8GlassDock
import io.legado.app.core.designsystem.wenku8.dock.Wenku8DockUnderlay
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import java.io.File
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.legado.app.R
import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.feature.explore.ExploreMainRoute
import io.legado.app.ui.book.readaloud.ReadAloudBarCapsuleEndPadding
import io.legado.app.ui.book.readaloud.ReadAloudBarCapsuleSize
import io.legado.app.ui.book.readaloud.ReadAloudBarCapsuleSlot
import io.legado.app.ui.book.readaloud.ReadAloudPlayerOverlayBus
import io.legado.app.ui.book.readaloud.morph.ReadAloudMorphState
import io.legado.app.ui.main.bookshelf.BookShelfItem
import io.legado.app.ui.main.bookshelf.BookshelfRouteScreen
import io.legado.app.ui.main.bookshelf.BookshelfViewModel
import io.legado.app.ui.main.home.HomeRouteScreen
import io.legado.app.ui.main.my.MyRouteScreen
import io.legado.app.ui.main.my.PrefClickEvent
import io.legado.app.ui.main.rss.RssRouteScreen
import io.legado.app.ui.theme.AppMotion
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalBottomOverlayPadding
import io.legado.app.ui.theme.LocalMiuixBarBackdrop
import io.legado.app.ui.theme.ProvideAppContentColor
import io.legado.app.ui.theme.SignalDesign
import io.legado.app.ui.theme.SignalFloatingDock
import io.legado.app.ui.theme.SignalFloatingDockItem
import io.legado.app.ui.theme.appTabIconBounce
import io.legado.app.ui.widget.components.mochi.AppMochiNavigationBar
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.effect.glass.rememberMochiBackdrop
import ui.feice.mochi.effect.glass.mochiBackdropSource
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.icons.CouiIcons
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.ThemeResolver
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.FloatingBottomBar
import io.legado.app.ui.widget.components.FloatingBottomBarItem
import io.legado.app.ui.widget.components.GlassDefaults
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.coui.CouiFloatingNavigation
import io.legado.app.ui.widget.components.coui.LocalCouiFloatingNavigation
import io.legado.app.ui.widget.components.coui.rememberCouiCapsuleRenderer
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.menuItem.RoundDropdownMenu
import io.legado.app.ui.widget.components.menuItem.RoundDropdownMenuItem
import io.legado.app.ui.widget.components.navigation.AppNavigationBar
import io.legado.app.ui.widget.components.navigation.AppNavigationBarItem
import io.legado.app.ui.widget.components.pager.rememberPagerFlingPassThroughConnection
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.utils.sendToClip
import io.legado.app.utils.startActivityForBook
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.NavigationRailDefaults
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.basic.NavigationRail as MiuixNavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem as MiuixNavigationRailItem

private val MainNavigationTabMinWidth = 76.dp

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class
)
@Composable
fun MainScreen(
    mainUiState: MainUiState,
    onIntent: (MainUiIntent) -> Unit,
    effects: kotlinx.coroutines.flow.Flow<MainEffect>,
    useRail: Boolean,
    /** 听书胶囊的形变状态：胶囊要排在悬浮底栏同一行，需要把锚点上报给同一个进度源。 */
    readAloudMorph: ReadAloudMorphState?,
    homePlaybackCapsuleEnabled: Boolean,
    capsuleAnchorPreview: io.legado.app.domain.model.PlaybackCapsuleState?,
    onOpenSettings: () -> Unit,
    onNavigateToChat: () -> Unit,
    onNavigateToSearch: (String?) -> Unit,
    onNavigateToScopedSearch: (String) -> Unit,
    onNavigateToRemoteImport: () -> Unit,
    onNavigateToLocalImport: () -> Unit,
    onNavigateToCache: (Long) -> Unit,
    onNavigateToBookCacheManage: () -> Unit,
    onOpenBookshelfBook: (BookShelfItem, String?) -> Unit,
    onNavigateToBackupSettings: () -> Unit,
    onNavigateToBookInfo: (name: String, author: String, bookUrl: String, origin: String?, coverPath: String?, sharedCoverKey: String?) -> Unit,
    onNavigateToExploreShow: (title: String?, sourceUrl: String, exploreUrl: String?) -> Unit,
    onNavigateToSourceLogin: (type: io.legado.app.ui.login.SourceLoginType, sourceUrl: String) -> Unit,
    onNavigateToBookSourceManage: () -> Unit,
    onNavigateToReplaceRules: () -> Unit,
    onNavigateToBookSourceEdit: (String?) -> Unit,
    onNavigateToRssSourceManage: () -> Unit,
    onNavigateToRssSourceEdit: (String?) -> Unit,
    onNavigateToRssSort: (sourceUrl: String, sortUrl: String?, key: String?) -> Unit,
    onNavigateToRssRead: (
        title: String?,
        origin: String,
        link: String?,
        openUrl: String?,
        startPage: Boolean
    ) -> Unit,
    onNavigateToRssFavorites: () -> Unit,
    onNavigateToRuleSub: () -> Unit,
    onNavigateToReadRecord: () -> Unit,
    onNavigateToReadRecordOverview: () -> Unit,
    onNavigateToHighlightTagRule: () -> Unit,
    onNavigateToDictRule: () -> Unit,
    onNavigateToTxtTocRule: () -> Unit,
    onNavigateToAllBookmark: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onMainDestinationChanged: () -> Unit = {},
    onNavigationRailWidthChanged: (androidx.compose.ui.unit.Dp) -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val effectsPolicy = io.legado.app.core.designsystem.wenku8.effects.rememberWenku8Effects()
    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(effects, context) {
        effects.collectLatest { effect ->
            when (effect) {
                is MainEffect.OpenUrl -> {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, effect.url.toUri())
                    )
                }

                is MainEffect.CopyUrl -> context.sendToClip(effect.url)
                is MainEffect.StartActivity -> {
                    context.startActivity(Intent(context, effect.destination).apply {
                        effect.configTag?.let { putExtra("configTag", it) }
                    })
                }

                MainEffect.ExitApp -> (context as? ComponentActivity)?.finish()
                MainEffect.NavigateToReadRecord -> onNavigateToReadRecord()
                MainEffect.NavigateToHighlightTagRule -> onNavigateToHighlightTagRule()
                MainEffect.NavigateToAbout -> onNavigateToAbout()
            }
        }
    }

    val customSecondaryColor = if (LegadoTheme.isDark) {
        mainUiState.secondaryThemeColorNight.takeIf { it != 0 }
            ?: mainUiState.secondaryThemeColor
    } else {
        mainUiState.secondaryThemeColor
    }
    val floatingBarSurfaceColor = if (mainUiState.deepPersonalizationActive && customSecondaryColor != 0) {
        Color(customSecondaryColor)
    } else {
        LegadoTheme.colorScheme.surface
    }
    val destinations = mainUiState.destinations

    val initialPage = remember(destinations, mainUiState.defaultHomePage) {
        val index = destinations.indexOfFirst {
            it.route == mainUiState.defaultHomePage
        }
        if (index != -1) index else 0
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { destinations.size }
    var lastSettledMainPage by remember(pagerState) { mutableIntStateOf(pagerState.settledPage) }
    val currentOnMainDestinationChanged by rememberUpdatedState(onMainDestinationChanged)
    LaunchedEffect(pagerState.settledPage) {
        if (lastSettledMainPage != pagerState.settledPage) {
            lastSettledMainPage = pagerState.settledPage
            currentOnMainDestinationChanged()
        }
    }
    val pagerNestedScrollConnection = rememberPagerFlingPassThroughConnection(
        state = pagerState,
        orientation = Orientation.Horizontal,
    )
    var bookshelfScrollToTopRequest by remember { mutableLongStateOf(0L) }
    fun requestBookshelfScrollToTop() {
        bookshelfScrollToTopRequest++
    }

    val isEInk = LegadoTheme.isEInk
    val wenku8PageMotion = LegadoTheme.isWenku8
    fun handleMainDestinationClick(index: Int, destination: MainDestination) {
        if (
            destination == MainDestination.Bookshelf &&
            pagerState.currentPage == index &&
            pagerState.targetPage == index
        ) {
            requestBookshelfScrollToTop()
            return
        }
        coroutineScope.launch {
            if (isEInk || wenku8PageMotion) {
                pagerState.requestScrollToPage(index)
            } else {
                val current = pagerState.currentPage
                val distance = kotlin.math.abs(index - current)
                // 跨多页跳转时先一步落到相邻页再平滑弹簧滑入，既保持连贯动效又避免连续扫过中间重页面引发掉帧
                if (distance > 1) {
                    val neighbor = if (index > current) index - 1 else index + 1
                    pagerState.scrollToPage(neighbor)
                }
                pagerState.animateScrollToPage(
                    page = index,
                    animationSpec = AppMotion.tabPagerSpring(),
                )
            }
        }
    }
    var previousDestinations by remember { mutableStateOf(destinations) }
    var lastSelectedDestination by remember { mutableStateOf(destinations.getOrNull(pagerState.currentPage)) }
    androidx.compose.runtime.SideEffect {
        if (previousDestinations != destinations && destinations.isNotEmpty()) {
            val target = preservedDestinationIndex(lastSelectedDestination, destinations)
            previousDestinations = destinations
            lastSelectedDestination = destinations[target]
            pagerState.requestScrollToPage(target)
        } else {
            lastSelectedDestination = destinations.getOrNull(pagerState.currentPage)
        }
    }
    val labelVisibilityMode = mainUiState.labelVisibilityMode
    val isUnlabeled = labelVisibilityMode == "unlabeled"
    val engine = LegadoTheme.composeEngine
    val isCoui = engine == ComposeEngine.Coui
    // 扁平化 / 墨水屏：强制贴底底栏，连 COUI 的强制悬浮一起覆盖。
    val flatUi = LocalFlatUiEnabled.current
    val useFloatingBottomBar = !flatUi && !isEInk && shouldUseHomePlaybackCapsule(
        onMainRoute = true, showBottomView = mainUiState.showBottomView,
        useFloatingBottomBar = true,
        useRail = useRail,
    )
    val themeSettings = LocalAppUiConfiguration.current.theme
    val globalGlassActive = !flatUi && themeSettings.globalGlassBlurEnabled
    // 严格跟随「全局透明玻璃模糊」开关：关闭后彻底移除底栏玻璃模糊，恢复图 2 纯白/主题融色洁净浮底；
    // 仅「暖纸档案」主题保留其自身效果策略。
    val useLiquidGlass = useFloatingBottomBar &&
            (globalGlassActive || (LegadoTheme.isWenku8 && (effectsPolicy.optics || effectsPolicy.blur))) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    var floatingFooterHeight by remember { mutableStateOf(0.dp) }
    val alwaysShowLabel = labelVisibilityMode == "labeled"
    val showLabel = !isUnlabeled
    val isMochi = engine == ComposeEngine.Mochi
    val useMiuixGlassNavigation = engine == ComposeEngine.Miuix && useLiquidGlass &&
        (themeSettings.useHyperOs4Components || globalGlassActive)
    val mochiPageBackdrop = if (isMochi && useLiquidGlass) rememberMochiBackdrop(LegadoTheme.colorScheme.background) else null
    // COUI 悬浮胶囊默认采用轻量高明度材质；开启全局透明玻璃模糊时复用 floatingBarBackdrop 实时模糊。
    val couiNavigation: CouiFloatingNavigation? = null
    val miuixPageBackdrop = if (engine == ComposeEngine.Miuix && useLiquidGlass) {
        rememberMiuixLayerBackdrop {
            drawRect(floatingBarSurfaceColor)
            drawContent()
        }
    } else null
    // Material / Wenku8 液态玻璃底栏，或 COUI 开启全局透明玻璃模糊时启用 LayerBackdrop 实时透明模糊。
    val floatingBarBackdrop = if (useLiquidGlass && (engine == ComposeEngine.Material || LegadoTheme.isWenku8 || (isCoui && globalGlassActive))) {
        rememberLayerBackdrop {
            drawRect(floatingBarSurfaceColor)
            drawContent()
        }
    } else null
    val mochiTabs = if (isMochi) {
        destinations.map { destination ->
            val label = stringResource(destination.labelId)
            val iconPath = mainUiState.customIconPath(destination)
            val selectedPath = mainUiState.selectedCustomIconPath(destination).ifEmpty { iconPath }
            MochiTabItem(
                label = label,
                selectedIcon = { tint -> ProvideAppContentColor(tint) {
                    NavigationIcon(destination, true, selectedPath, tint = tint)
                } },
                icon = { tint -> ProvideAppContentColor(tint) {
                    NavigationIcon(destination, false, iconPath, tint = tint)
                } },
            )
        }.toImmutableList()
    } else {
        persistentListOf()
    }
    val onMochiTabSelect: (Int) -> Unit = { index ->
        destinations.getOrNull(index)?.let { handleMainDestinationClick(index, it) }
    }

    // 仅在首屏稳定后再开启相邻页预加载，显著降低刚安装冷启动与首次进书架的卡顿掉帧
    var pagerBeyondViewportCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(750L)
        pagerBeyondViewportCount = 1
    }

    val navState = rememberWideNavigationRailState(
        initialValue = if (mainUiState.navExtended)
            WideNavigationRailValue.Expanded
        else
            WideNavigationRailValue.Collapsed
    )

    Row(
        modifier = Modifier.fillMaxSize()
    ) {
        if (useRail && mainUiState.showBottomView) {
            if (LegadoTheme.composeEngine == ComposeEngine.Miuix) {
                val miuixNavState = rememberNavigationRailState(
                    initialValue = if (mainUiState.navExtended) {
                        NavigationRailValue.Expanded
                    } else {
                        NavigationRailValue.Collapsed
                    }
                )
                LaunchedEffect(miuixNavState.currentValue) {
                    onIntent(MainUiIntent.SetNavigationRailExpanded(miuixNavState.isExpanded))
                }
                MiuixNavigationRail(
                    modifier = Modifier
                        .windowInsetsPadding(mainAdaptiveInsets.only(WindowInsetsSides.Start))
                        .onSizeChanged {
                            onNavigationRailWidthChanged(with(density) { it.width.toDp() })
                        },
                    state = miuixNavState,
                    header = {
                        FloatingActionButton(
                            modifier = Modifier
                                .align(Alignment.Start)
                                .padding(start = NavigationRailDefaults.ExpandedItemHorizontalMargin),
                            onClick = { onNavigateToSearch(null) },
                        ) {
                            AppIcon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                    }
                ) {
                    destinations.forEachIndexed { index, destination ->
                        val selected = pagerState.targetPage == index
                        var showGroupMenu by remember { mutableStateOf(false) }
                        val haptic = LocalHapticFeedback.current
                        val destinationLabel = stringResource(destination.labelId)
                        Box {
                            MiuixNavigationRailItem(
                                modifier = Modifier
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = destinationLabel
                                    }
                                    .then(
                                        if (destination == MainDestination.Bookshelf) {
                                            Modifier.combinedClickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {
                                                    handleMainDestinationClick(
                                                        index,
                                                        destination
                                                    )
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    showGroupMenu = true
                                                }
                                            )
                                        } else Modifier
                                    ),
                                selected = selected,
                                onClick = { handleMainDestinationClick(index, destination) },
                                icon = AppIcons.mainDestination(destination, selected),
                                label = destinationLabel,
                            )
                            if (destination == MainDestination.Bookshelf && showGroupMenu) {
                                BookshelfRailGroupMenuRoute(
                                    expanded = showGroupMenu,
                                    onDismissRequest = { showGroupMenu = false },
                                    onBeforeSelectGroup = {
                                        if (pagerState.currentPage != index) {
                                            if (wenku8PageMotion) pagerState.requestScrollToPage(index) else pagerState.scrollToPage(index)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            } else WideNavigationRail(
                modifier = Modifier
                    .windowInsetsPadding(mainAdaptiveInsets.only(WindowInsetsSides.Start))
                    .onSizeChanged {
                        onNavigationRailWidthChanged(with(density) { it.width.toDp() })
                    },
                state = navState,
                header = {
                    val expanded = navState.targetValue == WideNavigationRailValue.Expanded

                    Column {
                        MediumTonalButton(
                            modifier = Modifier.padding(start = 24.dp),
                            onClick = {
                                coroutineScope.launch {
                                    val targetExpanded = !expanded
                                    if (targetExpanded) navState.expand()
                                    else navState.collapse()
                                    onIntent(MainUiIntent.SetNavigationRailExpanded(targetExpanded))
                                }
                            },
                            icon = if (expanded) {
                                Icons.AutoMirrored.Filled.MenuOpen
                            } else {
                                Icons.Default.Menu
                            },
                            contentDescription = stringResource(
                                if (expanded) R.string.collapse else R.string.expand
                            ),
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        ExtendedFloatingActionButton(
                            modifier = Modifier.padding(start = 20.dp),
                            onClick = { onNavigateToSearch(null) },
                            expanded = expanded,
                            icon = { AppIcon(Icons.Default.Search, contentDescription = null) },
                            text = { AppText(stringResource(R.string.search)) }
                        )
                    }
                }
            ) {
                destinations.forEachIndexed { index, destination ->
                    val selected = pagerState.targetPage == index
                    var showGroupMenu by remember { mutableStateOf(false) }
                    val haptic = LocalHapticFeedback.current
                    val destinationLabel = stringResource(destination.labelId)

                    WideNavigationRailItem(
                        modifier = Modifier.semantics(mergeDescendants = true) {
                            contentDescription = destinationLabel
                        },
                        railExpanded = navState.targetValue == WideNavigationRailValue.Expanded,
                        selected = selected,
                        onClick = {
                            handleMainDestinationClick(index, destination)
                        },
                        icon = {
                            Box {
                                NavigationIcon(
                                    destination = destination,
                                    selected = selected,
                                    customIconPath = if (selected) {
                                        mainUiState.selectedCustomIconPath(destination)
                                            .ifEmpty { mainUiState.customIconPath(destination) }
                                    } else {
                                        mainUiState.customIconPath(destination)
                                    },
                                    modifier = if (destination == MainDestination.Bookshelf) {
                                        Modifier.combinedClickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                handleMainDestinationClick(index, destination)
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                showGroupMenu = true
                                            }
                                        )
                                    } else Modifier
                                )

                                if (destination == MainDestination.Bookshelf && showGroupMenu) {
                                    BookshelfRailGroupMenuRoute(
                                        expanded = showGroupMenu,
                                        onDismissRequest = { showGroupMenu = false },
                                        onBeforeSelectGroup = {
                                            if (pagerState.currentPage != index) {
                                                if (wenku8PageMotion) pagerState.requestScrollToPage(index) else pagerState.scrollToPage(index)
                                            }
                                        }
                                    )
                                }
                            }
                        },
                        label = if (labelVisibilityMode != "unlabeled") {
                            { AppText(stringResource(destination.labelId)) }
                        } else null
                    )
                }
            }
        }

        AppScaffold(
            modifier = Modifier.weight(1f),
            disableContentSampling = useFloatingBottomBar,
            bottomBar = if (!useRail && mainUiState.showBottomView && !useFloatingBottomBar) {
                {
                    val hasImageBg = themeSettings.hasBackgroundImage(LegadoTheme.isDark)
                    if (isMochi && !flatUi && !hasImageBg) AppMochiNavigationBar(
                        mochiTabs, pagerState.targetPage, onMochiTabSelect,
                        showLabel = showLabel, alwaysShowLabel = alwaysShowLabel,
                    ) else {
                        AppNavigationBar(
                            showLabel = showLabel,
                            alwaysShowLabel = alwaysShowLabel
                        ) {
                            destinations.forEachIndexed { index, destination ->
                                val selected = pagerState.targetPage == index
                                val customIconPath = mainUiState.customIconPath(destination)
                                val selectedCustomIconPath =
                                    mainUiState.selectedCustomIconPath(destination)
                                val destinationLabel = stringResource(destination.labelId)
                                AppNavigationBarItem(
                                    modifier = Modifier.semantics(mergeDescendants = true) {
                                        contentDescription = destinationLabel
                                    },
                                    selected = selected,
                                    onClick = {
                                        handleMainDestinationClick(index, destination)
                                    },
                                    labelString = stringResource(destination.labelId),
                                    iconVector = AppIcons.mainDestination(destination, selected),
                                    m3Icon = {
                                        NavigationIcon(
                                            destination = destination,
                                            selected = selected,
                                            customIconPath = if (selected) {
                                                selectedCustomIconPath.ifEmpty { customIconPath }
                                            } else customIconPath,
                                            modifier = Modifier.size(if (selected) 26.dp else 24.dp),
                                        )
                                    },
                                    m3IndicatorColor = GlassDefaults.glassColor(
                                        noBlurColor = LegadoTheme.colorScheme.secondaryContainer,
                                        blurAlpha = GlassDefaults.ThickBlurAlpha
                                    ),
                                    m3ShowLabel = showLabel,
                                    m3AlwaysShowLabel = alwaysShowLabel,
                                    useCustomIcon =
                                        customIconPath.isNotEmpty() || selectedCustomIconPath.isNotEmpty(),
                                )
                            }
                        }
                    }
                }
            } else null,
            // Floating content draws to the window edge; only scrollable content's end padding
            // reserves the measured overlay (including the system inset it actually handles).
            contentWindowInsets =
                if (useFloatingBottomBar) WindowInsets(0)
                else mainAdaptiveInsets.only(WindowInsetsSides.Bottom)
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
            ) {
                val hasPageBackdrop = floatingBarBackdrop != null || miuixPageBackdrop != null || mochiPageBackdrop != null
                val mainHasImageBg = !isEInk && themeSettings.hasBackgroundImage(LegadoTheme.isDark)
                val mainHasLiveVideoBg = !isEInk &&
                    io.legado.app.feature.theme.store.ThemeStoreRepository.activeTheme.collectAsStateWithLifecycle().value.let {
                        it.hasVideoWallpaper && it.dynamicWallpaperEnabled
                    }
                Box(
                    modifier = Modifier.mochiBackdropSource(mochiPageBackdrop).then(
                        when {
                            floatingBarBackdrop != null -> Modifier.layerBackdrop(floatingBarBackdrop)
                            miuixPageBackdrop != null -> Modifier.miuixLayerBackdrop(miuixPageBackdrop)
                            couiNavigation != null -> Modifier.couiBackdrop(couiNavigation.backdrop)
                            else -> Modifier
                        },
                    ),
                ) {
                    // 把壁纸铺进主 Pager 的 backdrop 录制层，避免「发现」等关闭内部采样的 Tab 底层透出暗色底色导致悬浮底栏变黑。
                    if (hasPageBackdrop && mainHasImageBg && !mainHasLiveVideoBg) {
                        val isDarkTheme = LegadoTheme.isDark
                        val bgPath = if (isDarkTheme) themeSettings.backgroundImageDark else themeSettings.backgroundImageLight
                        val bgBlur = if (isDarkTheme) themeSettings.backgroundImageDarkBlurring else themeSettings.backgroundImageBlurring
                        if (!bgPath.isNullOrBlank()) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                coil3.compose.AsyncImage(
                                    model = bgPath,
                                    contentDescription = null,
                                    imageLoader = org.koin.compose.koinInject(),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(if (bgBlur > 0) Modifier.blur(bgBlur.dp) else Modifier),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(io.legado.app.ui.theme.resolveWallpaperScrimColor(isDarkTheme))
                                )
                            }
                        }
                    }
                    io.legado.app.core.designsystem.wenku8.effects.Wenku8MainPager(
                        state = pagerState,
                        key = { destinations[it].route },
                        pageNestedScrollConnection = pagerNestedScrollConnection,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                with(sharedTransitionScope) {
                                    if (this != null) Modifier.skipToLookaheadSize() else Modifier
                                }
                            ),
                        userScrollEnabled = true,
                        // 冷启动首帧为 0，稳定后再切至 1 预加载相邻页，兼顾启动丝滑与切 Tab 流畅
                        beyondViewportPageCount = pagerBeyondViewportCount
                    ) { page ->
                        val destination = destinations.getOrNull(page) ?: return@Wenku8MainPager
                        val pageLifecycleOwner = rememberMainPageLifecycleOwner(
                            isActive = page == pagerState.currentPage
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    if (!isEInk && !wenku8PageMotion) {
                                        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                            .let { kotlin.math.abs(it).coerceIn(0f, 1f) }
                                        val s = 1f - 0.018f * pageOffset
                                        scaleX = s
                                        scaleY = s
                                        alpha = 1f - 0.12f * pageOffset
                                    }
                                },
                        ) {
                        CompositionLocalProvider(
                            LocalLifecycleOwner provides pageLifecycleOwner,
                            io.legado.app.core.designsystem.wenku8.chrome.LocalWenku8NavigationOrdinal provides (page + 1),
                            LocalBottomOverlayPadding provides
                                if (useFloatingBottomBar) floatingFooterHeight + 12.dp else 0.dp,
                        ) {
                            when (destination) {
                            MainDestination.Home -> HomeRouteScreen(
                                onOpenBook = { book ->
                                    context.startActivityForBook(book)
                                },
                                onNavigateToBookInfo = { name, author, bookUrl, origin, coverPath, sharedCoverKey ->
                                    onNavigateToBookInfo(
                                        name ?: "",
                                        author ?: "",
                                        bookUrl,
                                        origin,
                                        coverPath,
                                        sharedCoverKey,
                                    )
                                },
                                onOpenExploreShow = onNavigateToExploreShow,
                                onOpenBackupSettings = onNavigateToBackupSettings,
                                onNavigateToReadRecord = onNavigateToReadRecord,
                                onNavigateToReadRecordOverview = onNavigateToReadRecordOverview,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                            )

                            MainDestination.Bookshelf -> BookshelfRouteScreen(
                                scrollToTopRequest = bookshelfScrollToTopRequest,
                                onScrollToTopRequestHandled = { handledRequest ->
                                    if (bookshelfScrollToTopRequest == handledRequest) {
                                        bookshelfScrollToTopRequest = 0L
                                    }
                                },
                                onBookClick = { book, sharedCoverKey ->
                                    onOpenBookshelfBook(book, sharedCoverKey)
                                },
                                onBookLongClick = { book, sharedCoverKey ->
                                    onNavigateToBookInfo(
                                        book.name,
                                        book.author,
                                        book.bookUrl,
                                        book.origin,
                                        book.getDisplayCover(),
                                        sharedCoverKey
                                    )
                                },
                                onNavigateToSearch = { query -> onNavigateToSearch(query) },
                                onNavigateToRemoteImport = onNavigateToRemoteImport,
                                onNavigateToLocalImport = onNavigateToLocalImport,
                                onNavigateToCache = onNavigateToCache,
                                onNavigateToSettings = onOpenSettings,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                            )

                                MainDestination.Explore -> ExploreMainRoute(
                                onOpenExploreShow = onNavigateToExploreShow,
                                    onBookClick = { book, sharedCoverKey ->
                                        onNavigateToBookInfo(
                                            book.name,
                                            book.author,
                                            book.bookUrl,
                                            book.origin,
                                            book.coverUrl,
                                            sharedCoverKey,
                                        )
                                    },
                                onOpenLogin = { sourceUrl ->
                                    onNavigateToSourceLogin(
                                        io.legado.app.ui.login.SourceLoginType.BookSource,
                                        sourceUrl,
                                    )
                                },
                                onOpenEdit = onNavigateToBookSourceEdit,
                                onOpenSearch = onNavigateToScopedSearch,
                            )
                            MainDestination.Rss -> RssRouteScreen(
                                onOpenSort = { sourceUrl, sortUrl, key ->
                                    onNavigateToRssSort(sourceUrl, sortUrl, key)
                                },
                                onOpenRead = { title, origin, link, openUrl, startPage ->
                                    onNavigateToRssRead(title, origin, link, openUrl, startPage)
                                },
                                onOpenFavorites = onNavigateToRssFavorites,
                                onOpenRuleSub = onNavigateToRuleSub,
                                onOpenLogin = { sourceUrl ->
                                    onNavigateToSourceLogin(
                                        io.legado.app.ui.login.SourceLoginType.RssSource,
                                        sourceUrl,
                                    )
                                },
                                onOpenSourceEdit = onNavigateToRssSourceEdit,
                                onOpenSourceManage = onNavigateToRssSourceManage,
                            )
                            MainDestination.Bookmarks -> io.legado.app.ui.book.bookmark.AllBookmarkRouteScreen(
                                embeddedInNavigation = true,
                                onBack = { handleMainDestinationClick(destinations.indexOf(MainDestination.Bookshelf), MainDestination.Bookshelf) },
                            )
                            MainDestination.My -> MyRouteScreen(
                                onOpenSettings = onOpenSettings,
                                onNavigateToChat = onNavigateToChat,
                                onNavigate = { event ->
                                    when (event) {
                                        PrefClickEvent.OpenBookCacheManage -> onNavigateToBookCacheManage()
                                        PrefClickEvent.OpenBookSourceManage -> onNavigateToBookSourceManage()
                                        PrefClickEvent.OpenReplaceRules -> onNavigateToReplaceRules()
                                        PrefClickEvent.OpenReadRecord -> onNavigateToReadRecord()
                                        PrefClickEvent.OpenDictRule -> onNavigateToDictRule()
                                        PrefClickEvent.OpenTxtTocRule -> onNavigateToTxtTocRule()
                                        PrefClickEvent.OpenAllBookmark -> onNavigateToAllBookmark()
                                        else -> onIntent(MainUiIntent.HandlePreferenceClick(event))
                                    }
                                }
                            )
                        }
                        }
                        }
                    }
                }

                if (useFloatingBottomBar) {
                    // 扁平化时不要底栏下方的边缘模糊，贴底纯色即可。
                    //
                    // Wenku8DockUnderlay 是「阅读档案」专属的全宽渐变 + 背景采样，
                    // 它只按 effectsPolicy.edgeBlur 判断、不看当前引擎，于是 COUI / Miuix /
                    // Mochi 的悬浮底栏下方也会被铺一层 52dp 高的黑色渐变模糊。叠在 COUI 的
                    // 半透明浮动材料上，就是那圈灰蓝和左右圆角外的暗边杂影。
                    // 这里限定只有档案风格才画。
                    if (!flatUi && LegadoTheme.isWenku8 && effectsPolicy.edgeBlur) {
                        Wenku8DockUnderlay(floatingBarBackdrop, Modifier.align(Alignment.BottomCenter))
                    }
                    var readAloudCapsuleShown by remember { mutableStateOf(false) }
                    var playbackControlsExpanded by rememberSaveable { mutableStateOf(false) }
                    val expansion by animateFloatAsState(
                        targetValue = if (playbackControlsExpanded && readAloudCapsuleShown) 1f else 0f,
                        animationSpec = spring(
                            dampingRatio = 1f,
                            stiffness = 260f,
                            visibilityThreshold = 0.0001f
                        ),
                        label = "homePlaybackControls",
                    )
                    CompositionLocalProvider(
                        LocalMochiBackdrop provides mochiPageBackdrop,
                        LocalMiuixBarBackdrop provides miuixPageBackdrop,
                        LocalCouiFloatingNavigation provides couiNavigation,
                    ) {
                        FloatingNavigationContainer(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            onHeightChanged = { floatingFooterHeight = it },
                        ) {
                            val gap = if (isCoui) 12.dp else ReadAloudBarCapsuleEndPadding
                            val capsuleReserve by animateDpAsState(
                                targetValue = if (readAloudCapsuleShown) ReadAloudBarCapsuleSize + gap else 0.dp,
                                // 入场前立即留出空间；退场后逐步归还，避免停播时导航宽度跳变。
                                animationSpec = if (readAloudCapsuleShown) snap() else spring(
                                    dampingRatio = 1f,
                                    stiffness = 260f
                                ),
                                label = "homePlaybackReserve",
                            )
                            val playbackStacked = capsuleReserve > 0.dp && maxWidth - capsuleReserve < 48.dp * destinations.size + 12.dp
                            val navigationAvailableWidth =
                                (maxWidth - if (playbackStacked) 0.dp else capsuleReserve).coerceAtLeast(0.dp)
                            // 保留原导航项的自然宽度和居中位置，不把没有胶囊的底栏拉满。
                            val normalNavigationWidth = (Wenku8DockSlotWidth * destinations.size + 12.dp).coerceAtMost(navigationAvailableWidth)
                            val navigationStartInset =
                                (navigationAvailableWidth - normalNavigationWidth) / 2
                            val expandedCapsuleWidth = (maxWidth - ReadAloudBarCapsuleSize - gap)
                                .coerceAtLeast(ReadAloudBarCapsuleSize)
                            val capsuleWidth = ReadAloudBarCapsuleSize +
                                    (expandedCapsuleWidth - ReadAloudBarCapsuleSize) * expansion
                            val navigationWidth = normalNavigationWidth +
                                    (ReadAloudBarCapsuleSize.coerceAtMost(maxWidth) - normalNavigationWidth) * expansion
                            if (!playbackControlsExpanded && expansion <= .05f) {
                                // 悬浮底栏按引擎分发：只有「暖纸档案」用 Wenku8 玻璃坞，
                                // 其余引擎交给 FloatingBottomBar（它内部已按 Miuix / COUI /
                                // Mochi / Material 各自处理胶囊形状、背板与高亮）。
                                if (LegadoTheme.isWenku8) {
                                    Wenku8GlassDock(
                                        items = destinations.mapIndexed { index, destination ->
                                            val isSelected = pagerState.targetPage == index
                                            val iconPath = mainUiState.customIconPath(destination)
                                            val selectedIconPath = mainUiState.selectedCustomIconPath(destination)
                                            Wenku8DockItem(
                                                id = destination.route,
                                                label = stringResource(if (destination == MainDestination.My) R.string.setting else destination.labelId),
                                                icon = when (destination) {
                                                    MainDestination.Home -> Icons.Outlined.Home
                                                    MainDestination.Bookshelf -> Icons.AutoMirrored.Outlined.MenuBook
                                                    MainDestination.Explore -> Icons.Outlined.Explore
                                                    MainDestination.Rss -> Icons.Outlined.RssFeed
                                                    MainDestination.Bookmarks -> Icons.Outlined.BookmarkBorder
                                                    MainDestination.My -> Icons.Outlined.Settings
                                                },
                                                customIconPath = if (isSelected) {
                                                    selectedIconPath.ifEmpty { iconPath }
                                                } else {
                                                    iconPath
                                                },
                                            )
                                        }.toImmutableList(),
                                        selectedIndex = pagerState.targetPage,
                                        onSelected = { index -> destinations.getOrNull(index)?.let { handleMainDestinationClick(index, it) } },
                                        backdrop = floatingBarBackdrop.takeIf { effectsPolicy.optics || effectsPolicy.blur },
                                        reduceMotion = !effectsPolicy.motion,
                                        showLabel = showLabel,
                                        modifier = Modifier.align(Alignment.BottomStart)
                                            .offset(x = navigationStartInset).width(normalNavigationWidth),
                                    )
                                } else if (SignalDesign.enabled) {
                                    SignalFloatingDock(
                                        modifier = Modifier.align(Alignment.BottomStart)
                                            .offset(x = navigationStartInset).width(normalNavigationWidth),
                                    ) {
                                        destinations.forEachIndexed { index, destination ->
                                            val selected = pagerState.targetPage == index
                                            val customIconPath = mainUiState.customIconPath(destination)
                                            val selectedCustomIconPath =
                                                mainUiState.selectedCustomIconPath(destination)
                                            val labelText = stringResource(
                                                if (destination == MainDestination.My) R.string.setting else destination.labelId
                                            )
                                            SignalFloatingDockItem(
                                                selected = selected,
                                                label = labelText,
                                                showLabel = showLabel,
                                                onClick = { handleMainDestinationClick(index, destination) },
                                            ) {
                                                NavigationIcon(
                                                    destination = destination,
                                                    selected = selected,
                                                    customIconPath = if (selected) {
                                                        selectedCustomIconPath.ifEmpty { customIconPath }
                                                    } else {
                                                        customIconPath
                                                    },
                                                    modifier = Modifier.size(if (selected) 21.dp else 20.dp),
                                                    tint = if (selected) SignalDesign.p3rNavy else SignalDesign.p3rIce.copy(alpha = 0.80f),
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    FloatingBottomBar(
                                        selectedIndex = { pagerState.targetPage },
                                        onSelected = { index ->
                                            destinations.getOrNull(index)?.let { handleMainDestinationClick(index, it) }
                                        },
                                        backdrop = floatingBarBackdrop,
                                        tabsCount = destinations.size,
                                        isBlurEnabled = useLiquidGlass,
                                        hasCustomIcons = destinations.any { destination ->
                                            mainUiState.customIconPath(destination).isNotEmpty() ||
                                                mainUiState.selectedCustomIconPath(destination).isNotEmpty()
                                        },
                                        modifier = Modifier.align(Alignment.BottomStart)
                                            .offset(x = navigationStartInset).width(normalNavigationWidth),
                                    ) {
                                        val isDark = LegadoTheme.isDark
                                        val appThemeKey = LocalAppUiConfiguration.current.theme.appTheme
                                        val isPureWhiteOrNeutral = appThemeKey == ThemeResolver.APP_THEME_PURE_WHITE ||
                                            appThemeKey == "3" ||
                                            appThemeKey == "4" ||
                                            appThemeKey == "13"
                                        val selectedTint = when {
                                            isPureWhiteOrNeutral -> if (isDark) Color.White else Color(0xFF111111)
                                            else -> LegadoTheme.colorScheme.primary
                                        }
                                        val unselectedTint = if (isDark) {
                                            Color.White.copy(alpha = 0.76f)
                                        } else {
                                            Color(0xFF1F2229)
                                        }
                                        destinations.forEachIndexed { index, destination ->
                                            val selected = pagerState.targetPage == index
                                            val customIconPath = mainUiState.customIconPath(destination)
                                            val selectedCustomIconPath =
                                                mainUiState.selectedCustomIconPath(destination)
                                            val tabItemColor = if (selected) selectedTint else unselectedTint
                                            FloatingBottomBarItem(
                                                onClick = {
                                                    handleMainDestinationClick(index, destination)
                                                },
                                                selected = selected,
                                            ) {
                                                NavigationIcon(
                                                    destination = destination,
                                                    selected = selected,
                                                    customIconPath = if (selected) {
                                                        selectedCustomIconPath.ifEmpty { customIconPath }
                                                    } else {
                                                        customIconPath
                                                    },
                                                    modifier = Modifier.size(if (selected) 22.dp else 21.dp),
                                                    tint = tabItemColor,
                                                )
                                                if (showLabel) {
                                                    AppText(
                                                        text = stringResource(
                                                            if (destination == MainDestination.My) {
                                                                R.string.setting
                                                            } else {
                                                                destination.labelId
                                                            }
                                                        ),
                                                        color = tabItemColor,
                                                        fontSize = 10.5.sp,
                                                        lineHeight = 13.sp,
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                androidx.compose.material3.IconButton(
                                    onClick = { playbackControlsExpanded = false },
                                    modifier = Modifier.align(Alignment.BottomStart).size(54.dp),
                                ) {
                                    androidx.compose.material3.Icon(Icons.Default.Menu, stringResource(R.string.wenku8_restore_navigation))
                                }
                            }
                            // 打开听书播放页：与阅读器共用同一条全局请求通道。
                            ReadAloudBarCapsuleSlot(
                                enabled = homePlaybackCapsuleEnabled,
                                onOpenPlayer = { ReadAloudPlayerOverlayBus.request(it) },
                                morph = readAloudMorph,
                                anchorPreview = capsuleAnchorPreview,
                                // 与悬浮底栏共用同一份 backdrop，液态玻璃开关一致。
                                backdrop = floatingBarBackdrop,
                                isBlurEnabled = useLiquidGlass,
                                controlsExpanded = playbackControlsExpanded,
                                expansion = expansion,
                                width = capsuleWidth,
                                expandedWidth = expandedCapsuleWidth,
                                onControlsExpandedChange = { playbackControlsExpanded = it },
                                onOccupiedWidthChanged = { readAloudCapsuleShown = it > 0 },
                                modifier = Modifier.align(Alignment.BottomEnd)
                                    .padding(bottom = if (playbackStacked) 66.dp else 0.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberMainPageLifecycleOwner(isActive: Boolean): LifecycleOwner {
    val parentLifecycle = LocalLifecycleOwner.current.lifecycle
    val currentActive by rememberUpdatedState(isActive)
    val owner = remember(parentLifecycle) { MainPageLifecycleOwner() }

    DisposableEffect(parentLifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            owner.update(parentLifecycle.currentState, currentActive)
        }
        parentLifecycle.addObserver(observer)
        owner.update(parentLifecycle.currentState, currentActive)
        onDispose {
            parentLifecycle.removeObserver(observer)
            owner.destroy()
        }
    }

    LaunchedEffect(isActive, parentLifecycle) {
        owner.update(parentLifecycle.currentState, isActive)
    }

    return owner
}

private class MainPageLifecycleOwner : LifecycleOwner {

    private val registry = LifecycleRegistry(this)

    override val lifecycle: Lifecycle = registry

    fun update(parentState: Lifecycle.State, isActive: Boolean) {
        registry.currentState = when {
            parentState == Lifecycle.State.DESTROYED -> Lifecycle.State.DESTROYED
            parentState == Lifecycle.State.INITIALIZED -> Lifecycle.State.INITIALIZED
            parentState == Lifecycle.State.CREATED -> Lifecycle.State.CREATED
            isActive -> parentState
            else -> Lifecycle.State.STARTED
        }
    }

    fun destroy() {
        registry.currentState = Lifecycle.State.DESTROYED
    }
}

@Composable
private fun BookshelfRailGroupMenuRoute(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onBeforeSelectGroup: suspend () -> Unit,
    viewModel: BookshelfViewModel = koinViewModel()
) {
    val groupState by viewModel.groupSelectorState.collectAsStateWithLifecycle()
    BookshelfRailGroupMenu(
        expanded = expanded,
        state = groupState,
        onDismissRequest = onDismissRequest,
        onSelectGroup = { groupId ->
            onBeforeSelectGroup()
            viewModel.onIntent(
                io.legado.app.ui.main.bookshelf.BookshelfIntent.ChangeGroup(groupId)
            )
        },
    )
}

@Composable
private fun BookshelfRailGroupMenu(
    expanded: Boolean,
    state: io.legado.app.ui.main.bookshelf.BookshelfGroupSelectorState,
    onDismissRequest: () -> Unit,
    onSelectGroup: suspend (Long) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()

    RoundDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest
    ) { dismiss ->
        state.groups.forEachIndexed { groupIndex, group ->
            RoundDropdownMenuItem(
                text = group.groupName,
                onClick = {
                    coroutineScope.launch {
                        onSelectGroup(group.groupId)
                        dismiss()
                    }
                },
                trailingIcon = {
                    if (state.selectedGroupIndex == groupIndex) {
                        AppIcon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun NavigationIcon(
    destination: MainDestination,
    selected: Boolean,
    customIconPath: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    useCouiIcons: Boolean = false,
) {
    val customModel: Any? = remember(customIconPath) {
        if (customIconPath.isBlank()) null
        else if (customIconPath.startsWith("/")) File(customIconPath).takeIf { it.isFile }
        else customIconPath
    }
    if (customModel != null) {
        AsyncImage(
            model = customModel,
            contentDescription = null,
            modifier = modifier
                .appTabIconBounce(selected)
                .size(if (useCouiIcons) 24.dp else 40.dp)
        )
    } else {
        Crossfade(
            targetState = selected,
            animationSpec = AppMotion.tabCrossfadeSpec(),
            label = "navIconCrossfade",
        ) { isSelected ->
            val icon = if (useCouiIcons) {
                when (destination) {
                    MainDestination.Home -> CouiIcons.Filled.Grid
                    MainDestination.Bookshelf -> CouiIcons.Filled.BookOpen
                    MainDestination.Explore -> if (isSelected) CouiIcons.Filled.WandSpark else CouiIcons.Outlined.WandSpark
                    MainDestination.Rss -> if (isSelected) CouiIcons.Filled.CloudLink else CouiIcons.Outlined.CloudLink
                    MainDestination.Bookmarks -> Icons.Outlined.BookmarkBorder
                    MainDestination.My -> CouiIcons.Filled.UserCircle
                }
            } else AppIcons.mainDestination(destination, isSelected)
            AppIcon(
                icon,
                contentDescription = null,
                modifier = (if (useCouiIcons) modifier.size(24.dp) else modifier)
                    .appTabIconBounce(selected),
                tint = tint,
            )
        }
    }
}
