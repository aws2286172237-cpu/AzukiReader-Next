package io.legado.app.ui.config.themeConfig

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.domain.model.settings.AppShellSettings
import io.legado.app.ui.main.MainDestination
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.isGlobalGlassBlurActive
import io.legado.app.ui.theme.resolveOverlayGlassTileColor
import io.legado.app.ui.widget.components.card.ReorderableSelectionItem
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.settingItem.CompactClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.CompactDropdownSettingItem
import io.legado.app.utils.move
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun MainNavigationSettingsSheet(
    show: Boolean,
    settings: AppShellSettings,
    onDismissRequest: () -> Unit,
    onSetVisible: (String, Boolean) -> Unit,
    onSetOrder: (String) -> Unit,
    onSetDefault: (String) -> Unit,
    onRequestNavigationIcon: (String) -> Unit,
    onClearNavigationIcon: (String) -> Unit,
    onSetLabelVisibilityMode: (String) -> Unit,
) {
    var showNavigationIcons by remember(show) { mutableStateOf(false) }
    // 「我的」固定常驻底栏末尾，不再出现在「首页与导航」开关与排序列表中
    var navigationItems by remember(show) {
        mutableStateOf(
            MainDestination.ordered(settings.mainNavigationOrder)
                .filter { it != MainDestination.My }
        )
    }
    fun serializeOrder(items: List<MainDestination>): String =
        (items.filter { it != MainDestination.My } + MainDestination.My).joinToString(",") { it.route }

    val navigationListState = rememberLazyListState()
    val reorderableState =
        rememberReorderableLazyListState(navigationListState) { from, to ->
            navigationItems = navigationItems.toMutableList().apply {
                move(from.index, to.index)
            }
        }

    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            onSetOrder(serializeOrder(navigationItems))
        }
    }

    fun isRouteVisible(route: String): Boolean = when (route) {
        MainDestination.Home.route -> settings.showHome
        MainDestination.Bookshelf.route -> settings.showBookshelf
        MainDestination.Bookmarks.route -> settings.showBookmarks
        MainDestination.Explore.route -> settings.showDiscovery
        MainDestination.Rss.route -> settings.showRss
        else -> true
    }

    fun setVisibilityForRoute(route: String, visible: Boolean) {
        if (route == MainDestination.My.route) return
        onSetVisible(route, visible)
        if (!visible) {
            val item = navigationItems.find { it.route == route } ?: return
            navigationItems = navigationItems.filter { it.route != route } + item
            onSetOrder(serializeOrder(navigationItems))
        }
    }

    val visibleItems = navigationItems.filter { isRouteVisible(it.route) }
    val hiddenItems = navigationItems.filter { !isRouteVisible(it.route) }
    val defaultHomeChoices = visibleItems.ifEmpty { listOf(MainDestination.My) }
    val selectedDefault = settings.defaultHomePage.takeIf { route ->
        defaultHomeChoices.any { it.route == route }
    } ?: defaultHomeChoices.first().route
    val tileColor = if (isGlobalGlassBlurActive()) {
        resolveOverlayGlassTileColor()
    } else {
        LegadoTheme.colorScheme.onSheetContent
    }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.main_navigation_settings),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CompactDropdownSettingItem(
                title = stringResource(R.string.default_home_page),
                selectedValue = selectedDefault,
                displayEntries = defaultHomeChoices.map { stringResource(it.labelId) }.toTypedArray(),
                entryValues = defaultHomeChoices.map { it.route }.toTypedArray(),
                color = tileColor,
                onValueChange = onSetDefault,
            )
            LazyColumn(
                state = navigationListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(
                    items = visibleItems,
                    key = { it.route },
                ) { destination ->
                    ReorderableSelectionItem(
                        state = reorderableState,
                        key = destination.route,
                        reorderIndex = visibleItems.indexOf(destination),
                        reorderItemCount = visibleItems.size,
                        onMoveItem = { from, to ->
                            val fromItem = visibleItems[from]
                            val toItem = visibleItems[to]
                            navigationItems = navigationItems.toMutableList().apply {
                                move(indexOf(fromItem), indexOf(toItem))
                            }
                            onSetOrder(serializeOrder(navigationItems))
                        },
                        title = stringResource(destination.labelId),
                        isEnabled = true,
                        containerColor = tileColor,
                        onEnabledChange = {
                            setVisibilityForRoute(destination.route, false)
                        },
                    )
                }
                if (hiddenItems.isNotEmpty()) {
                    items(
                        items = hiddenItems,
                        key = { it.route },
                    ) { destination ->
                        ReorderableSelectionItem(
                            state = reorderableState,
                            key = destination.route,
                            title = stringResource(destination.labelId),
                            isEnabled = false,
                            canReorder = false,
                            containerColor = tileColor,
                            onEnabledChange = {
                                setVisibilityForRoute(destination.route, true)
                            },
                        )
                    }
                }
            }
        }
    }

    NavIconManageSheet(
        show = showNavigationIcons,
        settings = settings,
        onDismissRequest = { showNavigationIcons = false },
        onSelectIcon = onRequestNavigationIcon,
        onClearIcon = onClearNavigationIcon,
    )
}
