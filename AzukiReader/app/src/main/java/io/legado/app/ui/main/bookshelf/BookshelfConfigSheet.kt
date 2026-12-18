package io.legado.app.ui.main.bookshelf

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.domain.gateway.AppShellSettingsGateway
import io.legado.app.domain.model.settings.BookshelfSettings
import io.legado.app.feature.bookshelf.archive.BookshelfShowcaseStore
import io.legado.app.feature.bookshelf.archive.BookshelfShowcaseStyle
import io.legado.app.ui.config.themeConfig.TagColorPair
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.isGlobalGlassBlurActive
import io.legado.app.ui.theme.resolveOverlayGlassTileColor
import io.legado.app.ui.widget.components.divider.PillHeaderDivider
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.settingItem.CompactClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.CompactDropdownSettingItem
import io.legado.app.ui.widget.components.settingItem.CompactSliderSettingItem
import io.legado.app.ui.widget.components.settingItem.CompactSwitchSettingItem
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookshelfConfigSheet(
    show: Boolean,
    settings: BookshelfSettings,
    onUpdate: ((BookshelfSettings) -> BookshelfSettings) -> Unit,
    @Suppress("UNUSED_PARAMETER") enableCustomTagColors: Boolean,
    @Suppress("UNUSED_PARAMETER") customTagColors: List<TagColorPair>,
    @Suppress("UNUSED_PARAMETER") themeColor: Int,
    @Suppress("UNUSED_PARAMETER") onCustomTagColorsEnabledChange: (Boolean) -> Unit,
    @Suppress("UNUSED_PARAMETER") onCustomTagColorsChange: (List<TagColorPair>) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val itemTileColor = if (isGlobalGlassBlurActive()) {
        resolveOverlayGlassTileColor()
    } else {
        LegadoTheme.colorScheme.surface
    }

    AppModalBottomSheet(
        title = stringResource(R.string.bookshelf_layout),
        show = show,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 分组 1：顶部书架展示风格（清晰置顶，不再藏在分组里）
            PillHeaderDivider(title = "书架展示风格")

            val showcaseStyle by BookshelfShowcaseStore.style.collectAsStateWithLifecycle()
            val autoMotionEnabled by BookshelfShowcaseStore.autoMotionEnabled.collectAsStateWithLifecycle()

            CompactSwitchSettingItem(
                title = "书架风格分栏",
                description = "开启后顶部展示 3D / 动态书架，关闭则仅显示纯书籍列表",
                checked = settings.wenku8ShowArchiveShelf,
                color = itemTileColor,
                onCheckedChange = { value ->
                    onUpdate { it.copy(wenku8ShowArchiveShelf = value) }
                },
            )

            CompactSwitchSettingItem(
                title = "显示「正在阅读」",
                description = "墨水屏模式下在书架顶部显示快速续读卡片",
                checked = settings.showEinkQuickResume,
                color = itemTileColor,
                onCheckedChange = { value ->
                    onUpdate { it.copy(showEinkQuickResume = value) }
                },
            )

            AnimatedVisibility(visible = settings.wenku8ShowArchiveShelf) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BookshelfShowcaseStyleSelector(
                        selectedStyle = showcaseStyle,
                        onSelectStyle = { BookshelfShowcaseStore.setStyle(it) },
                    )

                    CompactSliderSettingItem(
                        title = "分栏显示书籍数量",
                        description = "对全部 7 种书架风格生效（按当前排序取前 N 本）",
                        value = settings.wenku8ArchiveShelfBookCount.coerceIn(1, 100).toFloat(),
                        valueRange = 1f..100f,
                        steps = 98,
                        onValueChange = { value ->
                            onUpdate { it.copy(wenku8ArchiveShelfBookCount = value.toInt().coerceIn(1, 100)) }
                        },
                    )

                    CompactSwitchSettingItem(
                        title = "书架轮播/位移无限循环",
                        description = "开启后藏书较少也会首尾相连循环展示",
                        checked = settings.bookshelfInfiniteLoop,
                        color = itemTileColor,
                        onCheckedChange = { value ->
                            onUpdate { it.copy(bookshelfInfiniteLoop = value) }
                        },
                    )

                    CompactSwitchSettingItem(
                        title = "书架自动动画",
                        description = "开启后倾斜书环、唱片书墙、双排位移自动运转；关闭后仅响应手动滑动",
                        checked = autoMotionEnabled,
                        color = itemTileColor,
                        onCheckedChange = { enabled ->
                            BookshelfShowcaseStore.setAutoMotionEnabled(enabled)
                        },
                    )
                }
            }

            // 分组 2：分组与排序
            PillHeaderDivider(title = "分组与排序")

            CompactDropdownSettingItem(
                title = stringResource(R.string.group_style),
                selectedValue = settings.bookGroupStyle.toString(),
                displayEntries = stringArrayResource(R.array.group_style),
                entryValues = Array(stringArrayResource(R.array.group_style).size) { it.toString() },
                onValueChange = { value ->
                    onUpdate { it.copy(bookGroupStyle = value.toInt()) }
                },
            )

            CompactSwitchSettingItem(
                title = stringResource(R.string.hide_empty_groups),
                checked = settings.hideEmptyGroups,
                color = itemTileColor,
                onCheckedChange = { value ->
                    onUpdate { it.copy(hideEmptyGroups = value) }
                },
            )

            CompactDropdownSettingItem(
                title = stringResource(R.string.sort),
                selectedValue = settings.bookshelfSort.toString(),
                displayEntries = stringArrayResource(R.array.bookshelf_px_array),
                entryValues = Array(stringArrayResource(R.array.bookshelf_px_array).size) { it.toString() },
                onValueChange = { value ->
                    onUpdate { it.copy(bookshelfSort = value.toInt()) }
                },
            )

            CompactDropdownSettingItem(
                title = stringResource(R.string.sort_order),
                selectedValue = settings.bookshelfSortOrder.toString(),
                displayEntries = arrayOf(
                    stringResource(R.string.ascending_order),
                    stringResource(R.string.descending_order),
                ),
                entryValues = arrayOf("0", "1"),
                onValueChange = { value ->
                    onUpdate { it.copy(bookshelfSortOrder = value.toInt()) }
                },
            )

            // 分组 3：列表与网格布局（只保留真正实时生效、不与主题风格冲突的精简项）
            PillHeaderDivider(title = stringResource(R.string.bookshelf_section_layout))

            val layoutMode =
                if (isLandscape) settings.bookshelfLayoutModeLandscape
                else settings.bookshelfLayoutModePortrait
            val folderLayoutMode =
                if (isLandscape) settings.bookshelfFolderLayoutModeLandscape
                else settings.bookshelfFolderLayoutModePortrait

            AnimatedVisibility(visible = settings.bookGroupStyle == 2) {
                CompactDropdownSettingItem(
                    title = stringResource(R.string.folder_layout_mode),
                    description = stringResource(if (isLandscape) R.string.screen_landscape else R.string.screen_portrait),
                    selectedValue = folderLayoutMode.toString(),
                    displayEntries = arrayOf(
                        stringResource(R.string.layout_mode_list),
                        stringResource(R.string.layout_mode_grid),
                    ),
                    entryValues = arrayOf("0", "1"),
                    onValueChange = { value ->
                        onUpdate {
                            if (isLandscape) {
                                it.copy(bookshelfFolderLayoutModeLandscape = value.toInt())
                            } else {
                                it.copy(bookshelfFolderLayoutModePortrait = value.toInt())
                            }
                        }
                    },
                )
            }

            CompactDropdownSettingItem(
                title = stringResource(R.string.wenku8_edit_layout),
                description = stringResource(if (isLandscape) R.string.screen_landscape else R.string.screen_portrait),
                selectedValue = layoutMode.coerceIn(0, 1).toString(),
                displayEntries = arrayOf(
                    stringResource(R.string.layout_mode_list),
                    stringResource(R.string.layout_mode_grid),
                ),
                entryValues = arrayOf("0", "1"),
                onValueChange = { value ->
                    onUpdate {
                        if (isLandscape) {
                            it.copy(bookshelfLayoutModeLandscape = value.toInt())
                        } else {
                            it.copy(bookshelfLayoutModePortrait = value.toInt())
                        }
                    }
                },
            )

            // 网格视图专属设置
            AnimatedVisibility(visible = layoutMode == 1) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactDropdownSettingItem(
                        title = stringResource(R.string.grid_style),
                        selectedValue = settings.bookshelfGridLayout.toString(),
                        displayEntries = stringArrayResource(R.array.bookshelf_grid_layout),
                        entryValues = Array(stringArrayResource(R.array.bookshelf_grid_layout).size) { it.toString() },
                        onValueChange = { value ->
                            onUpdate { it.copy(bookshelfGridLayout = value.toInt()) }
                        },
                    )

                    val gridCount =
                        if (isLandscape) settings.bookshelfLayoutGridLandscape else settings.bookshelfLayoutGridPortrait
                    CompactSwitchSettingItem(
                        title = stringResource(R.string.bookshelf_grid_fixed_columns),
                        description = stringResource(R.string.bookshelf_grid_fixed_columns_summary),
                        checked = settings.bookshelfGridFixedColumns,
                        color = itemTileColor,
                        onCheckedChange = { checked ->
                            onUpdate { current ->
                                val next = current.copy(bookshelfGridFixedColumns = checked)
                                if (!next.bookshelfGridFixedColumns && !next.bookshelfGridFixedCoverWidth) {
                                    next.copy(bookshelfGridFixedCoverWidth = true)
                                } else next
                            }
                        },
                    )

                    AnimatedVisibility(visible = settings.bookshelfGridFixedColumns) {
                        CompactSliderSettingItem(
                            title = stringResource(R.string.number_rows_columns),
                            value = gridCount.toFloat(),
                            valueRange = 1f..8f,
                            steps = 6,
                            onValueChange = { value ->
                                onUpdate {
                                    if (isLandscape) {
                                        it.copy(bookshelfLayoutGridLandscape = value.toInt())
                                    } else {
                                        it.copy(bookshelfLayoutGridPortrait = value.toInt())
                                    }
                                }
                            },
                        )
                    }

                    CompactSwitchSettingItem(
                        title = stringResource(R.string.bookshelf_grid_fixed_cover_width),
                        description = stringResource(R.string.bookshelf_grid_fixed_cover_width_summary),
                        checked = settings.bookshelfGridFixedCoverWidth,
                        color = itemTileColor,
                        onCheckedChange = { checked ->
                            onUpdate { current ->
                                val next = current.copy(bookshelfGridFixedCoverWidth = checked)
                                if (!next.bookshelfGridFixedColumns && !next.bookshelfGridFixedCoverWidth) {
                                    next.copy(bookshelfGridFixedColumns = true)
                                } else next
                            }
                        },
                    )

                    AnimatedVisibility(visible = settings.bookshelfGridFixedCoverWidth) {
                        CompactSliderSettingItem(
                            title = stringResource(R.string.grid_cover_width),
                            value = settings.bookshelfGridCoverWidth.toFloat(),
                            valueRange = 48f..150f,
                            steps = 101,
                            onValueChange = { value ->
                                onUpdate { it.copy(bookshelfGridCoverWidth = value.toInt()) }
                            },
                        )
                    }

                    CompactSwitchSettingItem(
                        title = stringResource(R.string.compact_title_font),
                        checked = settings.bookshelfTitleSmallFont,
                        color = itemTileColor,
                        onCheckedChange = { value ->
                            onUpdate { it.copy(bookshelfTitleSmallFont = value) }
                        },
                    )

                    CompactSwitchSettingItem(
                        title = stringResource(R.string.center_aligned_title),
                        checked = settings.bookshelfTitleCenter,
                        color = itemTileColor,
                        onCheckedChange = { value ->
                            onUpdate { it.copy(bookshelfTitleCenter = value) }
                        },
                    )
                }
            }

            // 列表视图专属设置（全部已实时接入 Wenku8ShelfCatalogueRow）
            AnimatedVisibility(visible = layoutMode != 1) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactSliderSettingItem(
                        title = stringResource(R.string.list_cover_width),
                        value = settings.bookshelfListCoverWidth.coerceIn(40, 88).toFloat(),
                        valueRange = 40f..88f,
                        steps = 47,
                        onValueChange = { value ->
                            onUpdate { it.copy(bookshelfListCoverWidth = value.toInt()) }
                        },
                    )

                    CompactSwitchSettingItem(
                        title = stringResource(R.string.compact_details),
                        checked = settings.bookshelfLayoutCompact,
                        color = itemTileColor,
                        onCheckedChange = { value ->
                            onUpdate { it.copy(bookshelfLayoutCompact = value) }
                        },
                    )

                    CompactSwitchSettingItem(
                        title = stringResource(R.string.show_divider_line),
                        checked = settings.bookshelfShowDivider,
                        color = itemTileColor,
                        onCheckedChange = { value ->
                            onUpdate { it.copy(bookshelfShowDivider = value) }
                        },
                    )

                    CompactSwitchSettingItem(
                        title = stringResource(R.string.show_more_info),
                        checked = settings.showBookIntro,
                        color = itemTileColor,
                        onCheckedChange = { value ->
                            onUpdate { it.copy(showBookIntro = value) }
                        },
                    )

                    AnimatedVisibility(visible = settings.showBookIntro) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CompactSwitchSettingItem(
                                title = stringResource(R.string.show_latest_chapter),
                                checked = settings.bookshelfShowLatestChapter,
                                color = itemTileColor,
                                onCheckedChange = { value ->
                                    onUpdate { it.copy(bookshelfShowLatestChapter = value) }
                                },
                            )

                            CompactSwitchSettingItem(
                                title = stringResource(R.string.show_synopsis),
                                checked = settings.bookshelfShowIntro,
                                color = itemTileColor,
                                onCheckedChange = { value ->
                                    onUpdate { it.copy(bookshelfShowIntro = value) }
                                },
                            )

                            AnimatedVisibility(visible = settings.bookshelfShowIntro) {
                                CompactSliderSettingItem(
                                    title = stringResource(R.string.synopsis_lines),
                                    description = if (settings.bookshelfIntroMaxLines == 0) {
                                        stringResource(R.string.show_all_synopsis)
                                    } else {
                                        stringResource(R.string.show_lines_synopsis, settings.bookshelfIntroMaxLines)
                                    },
                                    value = settings.bookshelfIntroMaxLines.toFloat(),
                                    valueRange = 0f..6f,
                                    steps = 5,
                                    onValueChange = { value ->
                                        onUpdate { it.copy(bookshelfIntroMaxLines = value.toInt()) }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            CompactSliderSettingItem(
                title = stringResource(R.string.max_title_lines),
                value = settings.bookshelfTitleMaxLines.coerceIn(1, 5).toFloat(),
                valueRange = 1f..5f,
                steps = 3,
                onValueChange = { value ->
                    onUpdate { it.copy(bookshelfTitleMaxLines = value.toInt()) }
                },
            )

            CompactSwitchSettingItem(
                title = stringResource(R.string.cover_shadow),
                checked = settings.bookshelfCoverShadow,
                color = itemTileColor,
                onCheckedChange = { value ->
                    onUpdate { it.copy(bookshelfCoverShadow = value) }
                },
            )

            // 分组 4：角标与操作
            PillHeaderDivider(title = "角标与操作")

            CompactSwitchSettingItem(
                title = stringResource(R.string.show_unread),
                checked = settings.showUnread,
                color = itemTileColor,
                onCheckedChange = { value ->
                    onUpdate { it.copy(showUnread = value) }
                },
            )

            CompactSwitchSettingItem(
                title = stringResource(R.string.show_book_count),
                checked = settings.showBookCount,
                color = itemTileColor,
                onCheckedChange = { value ->
                    onUpdate { it.copy(showBookCount = value) }
                },
            )

            CompactSwitchSettingItem(
                title = stringResource(R.string.search_filter_first),
                description = stringResource(R.string.bookshelf_search_button_hint),
                checked = settings.bookshelfSearchActionDirectToSearch,
                color = itemTileColor,
                onCheckedChange = { value ->
                    onUpdate { it.copy(bookshelfSearchActionDirectToSearch = value) }
                },
            )

            CompactSwitchSettingItem(
                title = stringResource(R.string.show_bookshelf_fast_scroller),
                checked = settings.showBookshelfFastScroller,
                color = itemTileColor,
                onCheckedChange = { value ->
                    onUpdate { it.copy(showBookshelfFastScroller = value) }
                },
            )

            val appShellGateway = koinInject<AppShellSettingsGateway>()
            val shellScope = rememberCoroutineScope()
            val hideBottomBarLabels =
                LocalAppUiConfiguration.current.appShell.labelVisibilityMode == "unlabeled"
            CompactSwitchSettingItem(
                title = "隐藏底部导航栏文字",
                description = "开启后主界面悬浮底栏仅显示图标",
                checked = hideBottomBarLabels,
                color = itemTileColor,
                onCheckedChange = { hide ->
                    shellScope.launch {
                        appShellGateway.update {
                            it.copy(labelVisibilityMode = if (hide) "unlabeled" else "auto")
                        }
                    }
                },
            )

            CompactSliderSettingItem(
                title = stringResource(R.string.bookshelf_update_limit),
                description = if (settings.bookshelfRefreshingLimit <= 0) {
                    stringResource(R.string.refresh_limit_unlimited)
                } else {
                    stringResource(R.string.refresh_limit_books, settings.bookshelfRefreshingLimit)
                },
                value = settings.bookshelfRefreshingLimit.toFloat(),
                valueRange = 0f..100f,
                steps = 99,
                onValueChange = { value ->
                    onUpdate { it.copy(bookshelfRefreshingLimit = value.toInt()) }
                },
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun BookshelfShowcaseStyleSelector(
    selectedStyle: BookshelfShowcaseStyle,
    onSelectStyle: (BookshelfShowcaseStyle) -> Unit,
) {
    val firstRow = remember {
        listOf(
            BookshelfShowcaseStyle.Archive3D to "3D 书架",
            BookshelfShowcaseStyle.MagazineRing to "倾斜书环",
            BookshelfShowcaseStyle.CoverFlowFlip to "唱片书墙",
        )
    }
    val secondRow = remember {
        listOf(
            BookshelfShowcaseStyle.TurbineBookDial to "曲面画廊",
            BookshelfShowcaseStyle.CurvedSpineArc to "弧形书脊",
        )
    }
    val thirdRow = remember {
        listOf(
            BookshelfShowcaseStyle.DualMarquee to "双排位移",
            BookshelfShowcaseStyle.PolaroidStack to "凌乱叠书",
        )
    }
    val fourthRow = remember {
        listOf(
            BookshelfShowcaseStyle.WineRedBigCover to "见山大封面",
            BookshelfShowcaseStyle.MangaHero to "漫画书架",
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppText(
            text = "选择书架风格",
            style = LegadoTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = LegadoTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        listOf(firstRow, secondRow, thirdRow, fourthRow).forEach { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowOptions.forEach { (style, label) ->
                    val selected = style == selectedStyle
                    val isSignal = io.legado.app.ui.theme.SignalDesign.enabled
                    val shape = if (isSignal) io.legado.app.ui.theme.SignalDesign.shapes.small else RoundedCornerShape(14.dp)
                    val bgColor = when {
                        isSignal && selected -> Color.White
                        isSignal -> Color(0xFF041547)
                        isGlobalGlassBlurActive() -> resolveOverlayGlassTileColor(selected = selected)
                        selected -> LegadoTheme.colorScheme.primary.copy(alpha = 0.14f)
                        else -> LegadoTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                    }
                    val borderColor = when {
                        isSignal && selected -> io.legado.app.ui.theme.SignalDesign.scarlet
                        isSignal -> io.legado.app.ui.theme.SignalDesign.p3rCyan.copy(alpha = 0.68f)
                        selected -> LegadoTheme.colorScheme.primary.copy(alpha = 0.65f)
                        else -> LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    }
                    val textColor = when {
                        isSignal && selected -> io.legado.app.ui.theme.SignalDesign.p3rNavy
                        isSignal -> io.legado.app.ui.theme.SignalDesign.p3rCyan
                        selected -> LegadoTheme.colorScheme.primary
                        else -> LegadoTheme.colorScheme.onSurfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(shape)
                            .background(bgColor)
                            .border(if (selected) 1.5.dp else 0.8.dp, borderColor, shape)
                            .clickable(role = Role.RadioButton) { onSelectStyle(style) },
                        contentAlignment = Alignment.Center,
                    ) {
                        AppText(
                            text = label,
                            fontSize = 13.sp,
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
}

/**
 * 书架「添加与书单」分类底部面板（与「书架布局」同款分组质感，完整收录所有添加与书单导入导出功能）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookshelfAddBookSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onAddLocal: () -> Unit,
    onAddUrl: () -> Unit,
    onAddRemote: () -> Unit,
    onImportBookshelf: () -> Unit,
    onExportBookshelf: () -> Unit,
) {
    val tileColor = if (isGlobalGlassBlurActive()) {
        resolveOverlayGlassTileColor()
    } else {
        LegadoTheme.colorScheme.onSheetContent
    }
    AppModalBottomSheet(
        title = "添加与书单",
        show = show,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillHeaderDivider(title = "添加书籍")
            CompactClickableSettingItem(
                title = stringResource(R.string.book_local),
                description = "从手机本地导入 TXT / EPUB 等书籍文件",
                imageVector = Icons.Default.Save,
                color = tileColor,
                onClick = {
                    onDismissRequest()
                    onAddLocal()
                },
            )
            CompactClickableSettingItem(
                title = stringResource(R.string.add_url),
                description = "通过书籍详情页网址添加至书架",
                imageVector = Icons.Default.Link,
                color = tileColor,
                onClick = {
                    onDismissRequest()
                    onAddUrl()
                },
            )
            CompactClickableSettingItem(
                title = stringResource(R.string.add_remote_book),
                description = "连接 WebDAV / 局域网远程书库",
                imageVector = Icons.Default.Wifi,
                color = tileColor,
                onClick = {
                    onDismissRequest()
                    onAddRemote()
                },
            )

            PillHeaderDivider(title = "书单导入与导出")
            CompactClickableSettingItem(
                title = stringResource(R.string.import_bookshelf),
                description = "从书单文件批量导入书籍",
                imageVector = Icons.Default.CloudDownload,
                color = tileColor,
                onClick = {
                    onDismissRequest()
                    onImportBookshelf()
                },
            )
            CompactClickableSettingItem(
                title = stringResource(R.string.export_bookshelf),
                description = "导出或上传当前书架书单",
                imageVector = Icons.Default.UploadFile,
                color = tileColor,
                onClick = {
                    onDismissRequest()
                    onExportBookshelf()
                },
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

/**
 * 书架「更多管理」分类底部面板（与「书架布局」同款分组质感，完整收录分组管理、筛选、批量选择、书架管理与日志）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookshelfMoreManageSheet(
    show: Boolean,
    searchFirst: Boolean,
    onDismissRequest: () -> Unit,
    onGroupManage: () -> Unit,
    onAlternateSearch: () -> Unit,
    onSelectionMode: () -> Unit,
    onBookshelfManagement: () -> Unit,
    onOpenLog: () -> Unit,
) {
    val tileColor = if (isGlobalGlassBlurActive()) {
        resolveOverlayGlassTileColor()
    } else {
        LegadoTheme.colorScheme.onSheetContent
    }
    AppModalBottomSheet(
        title = "更多管理",
        show = show,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillHeaderDivider(title = "分组与筛选")
            CompactClickableSettingItem(
                title = stringResource(R.string.group_manage),
                description = "新建、排序、隐藏或编辑书架分组",
                imageVector = Icons.Default.Bookmarks,
                color = tileColor,
                onClick = {
                    onDismissRequest()
                    onGroupManage()
                },
            )
            CompactClickableSettingItem(
                title = stringResource(if (searchFirst) R.string.bookshelf_filter else R.string.search),
                description = if (searchFirst) "按书名或作者快速筛选当前书架" else "进入全网搜书查找新书",
                imageVector = if (searchFirst) AppIcons.Filter else AppIcons.Search,
                color = tileColor,
                onClick = {
                    onDismissRequest()
                    onAlternateSearch()
                },
            )

            PillHeaderDivider(title = "批量与维护")
            CompactClickableSettingItem(
                title = stringResource(R.string.selection_mode),
                description = "多选书籍批量分组、下载或移除",
                imageVector = Icons.Default.Edit,
                color = tileColor,
                onClick = {
                    onDismissRequest()
                    onSelectionMode()
                },
            )
            CompactClickableSettingItem(
                title = stringResource(R.string.bookshelf_management),
                description = "进入缓存管理与书架批量整理",
                imageVector = Icons.Default.GridView,
                color = tileColor,
                onClick = {
                    onDismissRequest()
                    onBookshelfManagement()
                },
            )
            CompactClickableSettingItem(
                title = stringResource(R.string.log),
                description = "查看应用运行日志与调试信息",
                imageVector = Icons.Default.History,
                color = tileColor,
                onClick = {
                    onDismissRequest()
                    onOpenLog()
                },
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
