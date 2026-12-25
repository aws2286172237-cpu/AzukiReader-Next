package io.legado.app.feature.theme.store

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import io.legado.app.help.config.ThemePackageManager
import io.legado.app.ui.theme.AppBackground
import io.legado.app.ui.theme.EinkDesign
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppBackgroundRendered
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.ColorOsProgressiveTopBackdrop
import io.legado.app.ui.widget.components.topbar.rememberLazyListScrollProgress
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun ThemeStoreSheet(
    show: Boolean,
    onDismiss: () -> Unit,
    onThemeApplied: () -> Unit = {},
) {
    if (!show) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val packageManager: ThemePackageManager = koinInject()

    val sources by ThemeStoreRepository.sources.collectAsStateWithLifecycle()
    val activeSourceId by ThemeStoreRepository.activeSourceId.collectAsStateWithLifecycle()
    val downloaded by ThemeStoreRepository.downloaded.collectAsStateWithLifecycle()
    val activeSource = remember(sources, activeSourceId) {
        sources.firstOrNull { it.id == activeSourceId } ?: ThemeStoreRepository.defaultSource
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = 在线, 1 = 已下载
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("all") }
    var catalog by remember { mutableStateOf<List<ThemeStoreCatalogItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    var showSourceSheet by remember { mutableStateOf(false) }
    var showAddSourceDialog by remember { mutableStateOf(false) }
    var showUploadDialog by remember { mutableStateOf(false) }
    val activeStoreTheme by ThemeStoreRepository.activeTheme.collectAsStateWithLifecycle()

    var downloadingId by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    val importLocalZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = ThemeStoreRepository.importLocalThemeFile(context, uri, packageManager)
            result.onSuccess { summary ->
                val tip = if (summary.hasUnsupportedVideoOnly) {
                    "已导入主题配色（动态视频壁纸暂不支持，已应用配色与外观）"
                } else {
                    "本地主题包已导入并应用，同时已保存到主题列表"
                }
                Toast.makeText(context, tip, Toast.LENGTH_LONG).show()
                onThemeApplied()
            }.onFailure { err ->
                Toast.makeText(context, "导入失败：${err.localizedMessage ?: "支持 .zip / .fpt / .sukisu 主题包"}", Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(activeSource.id, refreshNonce) {
        isLoading = true
        loadError = null
        val res = ThemeStoreRepository.fetchCatalog(activeSource)
        isLoading = false
        res.onSuccess { list ->
            catalog = list
        }.onFailure { err ->
            catalog = emptyList()
            loadError = err.localizedMessage ?: "加载主题目录失败"
        }
    }

    val filteredOnline = remember(catalog, query, selectedFilter) {
        val q = query.trim().lowercase()
        catalog.filter { item ->
            val matchFilter = when (selectedFilter) {
                "all" -> true
                "adaptive" -> item.isAdaptive || item.category.equals("adaptive", ignoreCase = true)
                "dynamic" -> item.isDynamic || item.category.equals("dynamic", ignoreCase = true)
                else -> item.category.equals(selectedFilter, ignoreCase = true)
            }
            val matchQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.author.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.tags.any { it.lowercase().contains(q) }
            matchFilter && matchQuery
        }
    }

    val filteredDownloaded = remember(downloaded, query) {
        val q = query.trim().lowercase()
        downloaded.filter { item ->
            q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.author.lowercase().contains(q) ||
                item.description.lowercase().contains(q)
        }.sortedByDescending { it.downloadedAt }
    }

    val isEInk = LegadoTheme.isEInk
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val pageBg = if (isEInk) EinkDesign.paper(isDark) else LegadoTheme.colorScheme.background
    val cardBg = if (isEInk) EinkDesign.paperAlt(isDark) else LegadoTheme.colorScheme.surfaceContainerLow
    val cardBorder = if (isEInk && !flatUi) BorderStroke(1.dp, EinkDesign.border(isDark)) else null
    val cardShape = RoundedCornerShape(if (isEInk) 6.dp else 18.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        androidx.compose.runtime.SideEffect {
            dialogWindow?.let { win ->
                win.setDimAmount(0f)
                win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                @Suppress("DEPRECATION")
                win.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                win.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    win.isStatusBarContrastEnforced = false
                    win.isNavigationBarContrastEnforced = false
                }
                androidx.core.view.WindowCompat.setDecorFitsSystemWindows(win, false)
                val ctrl = androidx.core.view.WindowCompat.getInsetsController(win, win.decorView)
                ctrl.isAppearanceLightStatusBars = !isDark
                ctrl.isAppearanceLightNavigationBars = !isDark
            }
        }
        AppBackground(darkTheme = isDark, enabled = !isEInk) {
            val hasWallpaper = LocalAppBackgroundRendered.current && !isEInk
            val rawAlpha = io.legado.app.ui.theme.LocalAppUiConfiguration.current.theme.containerOpacity.coerceIn(20, 100) / 100f
            val storeThemeAlpha = if (hasWallpaper) rawAlpha.coerceIn(0.20f, 0.92f) else 1f
            val effectivePageBg = if (hasWallpaper) Color.Transparent else pageBg
            val effectiveCardBg = if (hasWallpaper) {
                LegadoTheme.colorScheme.surfaceContainer.copy(alpha = storeThemeAlpha)
            } else cardBg
            val effectiveCardBorder = if (hasWallpaper) {
                BorderStroke(0.6.dp, Color.White.copy(alpha = if (isDark) 0.16f else 0.36f))
            } else cardBorder
            val listState = rememberLazyListState()
            val scrollProgress = rememberLazyListScrollProgress(listState)
            val hazeState = remember { HazeState() }
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(effectivePageBg),
            ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!isEInk) Modifier.hazeSource(hazeState) else Modifier),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusBarTop + 64.dp,
                    bottom = navBarBottom + 20.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Source selector card
                item(key = "source_card") {
                    Surface(
                        shape = cardShape,
                        color = effectiveCardBg,
                        border = effectiveCardBorder,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .clickable { showSourceSheet = true },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AppIcon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = LegadoTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                AppText(
                                    text = "来源",
                                    style = LegadoTheme.typography.titleSmall,
                                    color = LegadoTheme.colorScheme.onSurface,
                                )
                                AppText(
                                    text = activeSource.name,
                                    style = LegadoTheme.typography.bodySmall,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            AppIcon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = LegadoTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Prominent quick actions: Upload & Import (both share identical glass surface, blur & opacity)
                item(key = "quick_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(if (isEInk) 6.dp else 14.dp),
                            color = effectiveCardBg,
                            border = effectiveCardBorder,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(if (isEInk) 6.dp else 14.dp))
                                .clickable { showUploadDialog = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                AppIcon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    contentDescription = null,
                                    tint = LegadoTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                AppText(
                                    text = "上传主题包",
                                    style = LegadoTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = LegadoTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(if (isEInk) 6.dp else 14.dp),
                            color = effectiveCardBg,
                            border = effectiveCardBorder,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(if (isEInk) 6.dp else 14.dp))
                                .clickable { importLocalZipLauncher.launch(arrayOf("*/*")) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                AppIcon(
                                    imageVector = Icons.Rounded.FileOpen,
                                    contentDescription = null,
                                    tint = LegadoTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                AppText(
                                    text = "导入本地包",
                                    style = LegadoTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = LegadoTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Online / Downloaded tabs
                item(key = "tabs") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StoreFilterPill(
                            label = "在线",
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                        )
                        StoreFilterPill(
                            label = "已下载 (${downloaded.size})",
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                        )
                    }
                }

                // Search bar
                item(key = "search") {
                    AppTextField(
                        value = query,
                        onValueChange = { query = it },
                        backgroundColor = if (hasWallpaper) effectiveCardBg else Color.Unspecified,
                        shape = RoundedCornerShape(if (isEInk) 6.dp else 14.dp),
                        placeholder = {
                            AppText(
                                text = "搜索主题、作者或标签",
                                style = LegadoTheme.typography.bodyMedium,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        leadingIcon = {
                            AppIcon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = LegadoTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Category filter chips (Online tab)
                if (selectedTab == 0) {
                    item(key = "filters") {
                        val filters = listOf(
                            "all" to "全部",
                            "adaptive" to "自适应",
                            "dynamic" to "动态",
                            "eink" to "墨水屏",
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filters, key = { it.first }) { (key, label) ->
                                StoreFilterPill(
                                    label = label,
                                    selected = selectedFilter == key,
                                    onClick = { selectedFilter = key },
                                )
                            }
                        }
                    }
                }

                // Count / Status line
                item(key = "count") {
                    val count = if (selectedTab == 0) filteredOnline.size else filteredDownloaded.size
                    val countShape = RoundedCornerShape(999.dp)
                    Surface(
                        shape = countShape,
                        color = if (hasWallpaper) effectiveCardBg else Color.Transparent,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                    ) {
                        AppText(
                            text = "$count 个主题",
                            style = LegadoTheme.typography.labelMedium,
                            color = if (hasWallpaper) LegadoTheme.colorScheme.onSurface else LegadoTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                horizontal = if (hasWallpaper) 10.dp else 4.dp,
                                vertical = if (hasWallpaper) 4.dp else 0.dp,
                            ),
                        )
                    }
                }

                if (selectedTab == 0) {
                    if (isLoading) {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = if (isEInk) EinkDesign.ink(isDark) else LegadoTheme.colorScheme.primary,
                                )
                            }
                        }
                    } else if (loadError != null) {
                        item(key = "error") {
                            StoreEmptyCard(
                                title = "无法加载主题目录",
                                message = "$loadError\n你可以点击右上角刷新、切换来源，或点击文件图标导入本地 .zip 主题包。",
                                primaryActionLabel = "添加自定义来源",
                                onPrimaryAction = { showAddSourceDialog = true },
                                cardShape = cardShape,
                                cardBg = effectiveCardBg,
                                cardBorder = effectiveCardBorder,
                            )
                        }
                    } else if (filteredOnline.isEmpty()) {
                        item(key = "empty_online") {
                            StoreEmptyCard(
                                title = "当前来源暂无主题",
                                message = "点击「上传主题包」可选择你做好的本地 .zip 主题包或已保存主题，直接上架到 AzukiReader 主题商店，让所有人下载使用！",
                                primaryActionLabel = "上传主题包到商店",
                                onPrimaryAction = {
                                    showUploadDialog = true
                                },
                                cardShape = cardShape,
                                cardBg = effectiveCardBg,
                                cardBorder = effectiveCardBorder,
                            )
                        }
                    } else {
                        items(filteredOnline, key = { it.id }) { item ->
                            val existing = downloaded.firstOrNull { it.id == item.id }
                            val isBusy = downloadingId == item.id
                            OnlineThemeCard(
                                item = item,
                                isDownloaded = existing != null,
                                isDownloading = isBusy,
                                progress = if (isBusy) downloadProgress else 0f,
                                cardShape = cardShape,
                                cardBg = effectiveCardBg,
                                cardBorder = effectiveCardBorder,
                                onDownloadAndApply = {
                                    if (downloadingId != null) return@OnlineThemeCard
                                    downloadingId = item.id
                                    downloadProgress = 0f
                                    scope.launch {
                                        val dlResult = ThemeStoreRepository.downloadTheme(
                                            item = item,
                                            sourceName = activeSource.name,
                                            onProgress = { downloadProgress = it },
                                        )
                                        dlResult.onSuccess { record ->
                                                val applyRes = ThemeStoreRepository.applyDownloadedTheme(record, packageManager)
                                            applyRes.onSuccess { summary ->
                                                val tip = if (summary.hasUnsupportedVideoOnly) {
                                                    "已应用「${record.name}」配色（视频壁纸暂不支持）"
                                                } else {
                                                    "已应用主题：${record.name}"
                                                }
                                                Toast.makeText(context, tip, Toast.LENGTH_SHORT).show()
                                                onThemeApplied()
                                            }.onFailure { err ->
                                                Toast.makeText(context, "应用失败：${err.localizedMessage ?: "主题包格式不兼容"}", Toast.LENGTH_LONG).show()
                                            }
                                        }.onFailure { err ->
                                            Toast.makeText(context, "下载失败：${err.localizedMessage ?: "网络异常"}", Toast.LENGTH_LONG).show()
                                        }
                                        downloadingId = null
                                    }
                                },
                                onApplyExisting = {
                                    val rec = existing ?: return@OnlineThemeCard
                                    scope.launch {
                                        val applyRes = ThemeStoreRepository.applyDownloadedTheme(rec, packageManager)
                                        applyRes.onSuccess {
                                            Toast.makeText(context, "已应用主题：${rec.name}", Toast.LENGTH_SHORT).show()
                                            onThemeApplied()
                                        }.onFailure { err ->
                                            Toast.makeText(context, "应用失败：${err.localizedMessage ?: "主题包损坏"}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                            )
                        }
                    }
                } else {
                    if (filteredDownloaded.isEmpty()) {
                        item(key = "empty_downloaded") {
                            StoreEmptyCard(
                                title = "还没有已下载主题",
                                message = "在「在线」页下载主题包，或点右上角文件图标导入本地 .zip 主题包。",
                                primaryActionLabel = "去在线看看",
                                onPrimaryAction = { selectedTab = 0 },
                                cardShape = cardShape,
                                cardBg = effectiveCardBg,
                                cardBorder = effectiveCardBorder,
                            )
                        }
                    } else {
                        items(filteredDownloaded, key = { it.id }) { rec ->
                            DownloadedThemeCard(
                                record = rec,
                                cardShape = cardShape,
                                cardBg = effectiveCardBg,
                                cardBorder = effectiveCardBorder,
                                onApply = {
                                    scope.launch {
                                        val applyRes = ThemeStoreRepository.applyDownloadedTheme(rec, packageManager)
                                        applyRes.onSuccess {
                                            Toast.makeText(context, "已应用主题：${rec.name}", Toast.LENGTH_SHORT).show()
                                            onThemeApplied()
                                        }.onFailure { err ->
                                            Toast.makeText(context, "应用失败：${err.localizedMessage ?: "主题包损坏"}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                onDelete = {
                                    ThemeStoreRepository.deleteDownloaded(rec.id)
                                    Toast.makeText(context, "已删除：${rec.name}", Toast.LENGTH_SHORT).show()
                                },
                            )
                        }
                    }
                }
            }

            // Frosted progressive top bar extending seamlessly behind the status bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
            ) {
                if (isEInk || (flatUi && !hasWallpaper)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(pageBg),
                    )
                } else {
                    ColorOsProgressiveTopBackdrop(
                        scrollProgress = scrollProgress,
                        hazeState = hazeState,
                        isDark = isDark,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val useGlassBtn = !isEInk && (hasWallpaper || !flatUi)
                    val btnShape = RoundedCornerShape(999.dp)
                    val btnBg = if (useGlassBtn) {
                        (if (isDark) Color.Black else Color.White).copy(alpha = if (isDark) 0.22f else 0.28f)
                    } else Color.Transparent
                    val btnBorder = if (useGlassBtn) {
                        BorderStroke(0.65.dp, Color.White.copy(alpha = if (isDark) 0.26f else 0.56f))
                    } else null
                    @Composable
                    fun StoreBarButton(
                        icon: androidx.compose.ui.graphics.vector.ImageVector,
                        desc: String,
                        onClick: () -> Unit,
                    ) {
                        Surface(
                            shape = btnShape,
                            color = btnBg,
                            border = btnBorder,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(btnShape)
                                .clickable(onClick = onClick),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AppIcon(
                                    imageVector = icon,
                                    contentDescription = desc,
                                    tint = LegadoTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    StoreBarButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        desc = "返回",
                        onClick = onDismiss,
                    )
                    AppText(
                        text = "主题商店",
                        style = LegadoTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = LegadoTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    )
                    StoreBarButton(
                        icon = Icons.Rounded.CloudUpload,
                        desc = "上传主题到商店",
                        onClick = { showUploadDialog = true },
                    )
                    StoreBarButton(
                        icon = Icons.Rounded.FileOpen,
                        desc = "导入本地主题包",
                        onClick = { importLocalZipLauncher.launch(arrayOf("*/*")) },
                    )
                    StoreBarButton(
                        icon = Icons.Rounded.Refresh,
                        desc = "刷新",
                        onClick = { refreshNonce++ },
                    )
                }
            }
        }
        }
    }

    val sheetTheme = io.legado.app.ui.theme.LocalAppUiConfiguration.current.theme
    val sheetHasWallpaper = !isEInk && (
        activeStoreTheme.hasVideoWallpaper ||
        !sheetTheme.backgroundImageLight.isNullOrBlank() ||
        !sheetTheme.backgroundImageDark.isNullOrBlank()
    )
    val sheetCardAlpha = (sheetTheme.containerOpacity.coerceIn(20, 100) / 100f).coerceIn(0.28f, 0.88f)
    // Source selector bottom sheet (matches screenshot "主题来源")
    AppModalBottomSheet(
        show = showSourceSheet,
        onDismissRequest = { showSourceSheet = false },
        title = "主题来源",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            sources.forEach { src ->
                val isSelected = src.id == activeSource.id
                val rowShape = RoundedCornerShape(if (isEInk) 6.dp else 14.dp)
                Surface(
                    shape = rowShape,
                    color = when {
                        isEInk -> EinkDesign.paperAlt(isDark)
                        sheetHasWallpaper -> LegadoTheme.colorScheme.surfaceContainerHigh.copy(alpha = sheetCardAlpha)
                        else -> LegadoTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (isEInk && (!flatUi || isSelected)) {
                        BorderStroke(1.dp, if (isSelected) EinkDesign.ink(isDark) else EinkDesign.hairline(isDark))
                    } else null,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .clickable {
                            ThemeStoreRepository.selectSource(src.id)
                            showSourceSheet = false
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = src.name,
                                style = LegadoTheme.typography.titleSmall,
                                color = LegadoTheme.colorScheme.onSurface,
                            )
                            AppText(
                                text = "${if (src.isBuiltIn) "内置" else "自定义"} · ${src.hostLabel}",
                                style = LegadoTheme.typography.bodySmall,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (isSelected) {
                            AppIcon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "当前来源",
                                tint = if (isEInk) EinkDesign.ink(isDark) else LegadoTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (!src.isBuiltIn) {
                            IconButton(
                                onClick = { ThemeStoreRepository.deleteCustomSource(src.id) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                AppIcon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "删除来源",
                                    tint = if (isEInk) EinkDesign.ink(isDark) else LegadoTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            val addShape = RoundedCornerShape(if (isEInk) 6.dp else 14.dp)
            Surface(
                shape = addShape,
                color = when {
                    isEInk -> EinkDesign.paperAlt(isDark)
                    sheetHasWallpaper -> LegadoTheme.colorScheme.surfaceContainerHigh.copy(alpha = sheetCardAlpha)
                    else -> LegadoTheme.colorScheme.surfaceContainerHigh
                },
                border = if (isEInk && !flatUi) BorderStroke(1.dp, EinkDesign.border(isDark)) else null,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(addShape)
                    .clickable {
                        showSourceSheet = false
                        showAddSourceDialog = true
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppIcon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = LegadoTheme.colorScheme.onSurface,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(
                            text = "添加自定义来源",
                            style = LegadoTheme.typography.titleSmall,
                            color = LegadoTheme.colorScheme.onSurface,
                        )
                        AppText(
                            text = "填写 HTTPS 目录地址（JSON）",
                            style = LegadoTheme.typography.bodySmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showAddSourceDialog) {
        AddCustomSourceDialog(
            onDismiss = { showAddSourceDialog = false },
            onConfirm = { name, url ->
                val res = ThemeStoreRepository.addCustomSource(name, url)
                res.onSuccess {
                    showAddSourceDialog = false
                    Toast.makeText(context, "已添加来源：${it.name}", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.localizedMessage ?: "地址格式无效", Toast.LENGTH_SHORT).show()
                }
            },
        )
    }

    if (showUploadDialog) {
        UploadThemeSheet(
            packageManager = packageManager,
            onDismiss = { showUploadDialog = false },
            onUploaded = {
                showUploadDialog = false
                ThemeStoreRepository.selectSource(ThemeStoreRepository.azukiOfficialSource.id)
                selectedTab = 0
                selectedFilter = "all"
                refreshNonce++
            },
        )
    }
}

@Composable
private fun StoreFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val isEInk = LegadoTheme.isEInk
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val hasWallpaper = LocalAppBackgroundRendered.current && !isEInk
    val pillAlpha = (io.legado.app.ui.theme.LocalAppUiConfiguration.current.theme.containerOpacity.coerceIn(20, 95) / 100f).coerceIn(0.35f, 0.72f)
    val shape = RoundedCornerShape(if (isEInk) 4.dp else 999.dp)
    val bg = when {
        isEInk && selected -> EinkDesign.ink(isDark)
        isEInk -> EinkDesign.paperAlt(isDark)
        selected && hasWallpaper -> LegadoTheme.colorScheme.primaryContainer.copy(alpha = (pillAlpha + 0.14f).coerceAtMost(0.88f))
        hasWallpaper -> LegadoTheme.colorScheme.surfaceContainerHigh.copy(alpha = pillAlpha)
        selected -> LegadoTheme.colorScheme.primaryContainer
        else -> LegadoTheme.colorScheme.surfaceContainerHigh
    }
    val fg = when {
        isEInk && selected -> EinkDesign.paper(isDark)
        isEInk -> EinkDesign.ink(isDark)
        selected -> LegadoTheme.colorScheme.onPrimaryContainer
        else -> LegadoTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = shape,
        color = bg,
        border = if (isEInk && (!flatUi || selected)) {
            BorderStroke(1.dp, if (selected) EinkDesign.ink(isDark) else EinkDesign.hairline(isDark))
        } else null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        AppText(
            text = label,
            style = LegadoTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun StoreEmptyCard(
    title: String,
    message: String,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    cardShape: RoundedCornerShape,
    cardBg: Color,
    cardBorder: BorderStroke?,
) {
    Surface(
        shape = cardShape,
        color = cardBg,
        border = cardBorder,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppText(
                text = title,
                style = LegadoTheme.typography.titleSmall,
                color = LegadoTheme.colorScheme.onSurface,
            )
            AppText(
                text = message,
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )
            MediumTonalButton(
                onClick = onPrimaryAction,
                text = primaryActionLabel,
            )
        }
    }
}

@Composable
private fun OnlineThemeCard(
    item: ThemeStoreCatalogItem,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    progress: Float,
    cardShape: RoundedCornerShape,
    cardBg: Color,
    cardBorder: BorderStroke?,
    onDownloadAndApply: () -> Unit,
    onApplyExisting: () -> Unit,
) {
    val isEInk = LegadoTheme.isEInk
    val isDark = LegadoTheme.isDark
    Surface(
        shape = cardShape,
        color = cardBg,
        border = cardBorder,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (item.previewUrl.isNotBlank()) {
                val context = LocalContext.current
                val imageModel = remember(item.previewUrl, item.requiresSukisuToken) {
                    val token = if (item.requiresSukisuToken) {
                        SukisuDeviceAccess.cachedTokenForUrl(item.previewUrl)
                    } else null
                    val builder = ImageRequest.Builder(context)
                        .data(item.previewUrl)
                    if (!token.isNullOrBlank()) {
                        builder.httpHeaders(
                            NetworkHeaders.Builder()
                                .set(SukisuDeviceAccess.TOKEN_HEADER, token)
                                .build()
                        )
                    }
                    builder.build()
                }
                AsyncImage(
                    model = imageModel,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AppText(
                        text = item.name,
                        style = LegadoTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = LegadoTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    AppText(
                        text = "v${item.version}",
                        style = LegadoTheme.typography.labelSmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AppText(
                    text = item.author,
                    style = LegadoTheme.typography.labelMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
                if (item.description.isNotBlank()) {
                    AppText(
                        text = item.description,
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        color = if (isEInk) EinkDesign.ink(isDark) else LegadoTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isDownloaded) {
                        MediumTonalButton(
                            onClick = onApplyExisting,
                            selected = true,
                            text = "应用主题",
                            modifier = Modifier.weight(1f),
                        )
                        MediumTonalButton(
                            onClick = onDownloadAndApply,
                            enabled = !isDownloading,
                            icon = Icons.Rounded.Refresh,
                            text = "重新下载",
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        MediumTonalButton(
                            onClick = onDownloadAndApply,
                            enabled = !isDownloading,
                            selected = true,
                            icon = Icons.Rounded.Download,
                            text = if (isDownloading) "下载中..." else "下载并应用",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadedThemeCard(
    record: DownloadedThemeRecord,
    cardShape: RoundedCornerShape,
    cardBg: Color,
    cardBorder: BorderStroke?,
    onApply: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = cardShape,
        color = cardBg,
        border = cardBorder,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (record.previewUrl.isNotBlank()) {
                val context = LocalContext.current
                val imageModel = remember(record.previewUrl) {
                    val token = SukisuDeviceAccess.cachedTokenForUrl(record.previewUrl)
                    val builder = ImageRequest.Builder(context)
                        .data(record.previewUrl)
                    if (!token.isNullOrBlank()) {
                        builder.httpHeaders(
                            NetworkHeaders.Builder()
                                .set(SukisuDeviceAccess.TOKEN_HEADER, token)
                                .build()
                        )
                    }
                    builder.build()
                }
                AsyncImage(
                    model = imageModel,
                    contentDescription = record.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppText(
                    text = record.name,
                    style = LegadoTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = LegadoTheme.colorScheme.onSurface,
                )
                AppText(
                    text = "${record.author.ifBlank { "未知作者" }} · v${record.version} · ${record.sourceName}",
                    style = LegadoTheme.typography.labelSmall,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MediumTonalButton(
                        onClick = onApply,
                        selected = true,
                        text = "应用",
                        modifier = Modifier.weight(1f),
                    )
                    MediumTonalButton(
                        onClick = onDelete,
                        icon = Icons.Rounded.Delete,
                        text = "删除",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AddCustomSourceDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, url: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    AppAlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = "添加自定义来源",
        confirmText = "添加",
        confirmEnabled = url.isNotBlank(),
        onConfirm = { onConfirm(name, url) },
        dismissText = "取消",
        onDismiss = onDismiss,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "来源名称（可选）",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                AppTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = "HTTPS 目录地址（如 https://.../themes.json）",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

@Composable
private fun UploadThemeSheet(
    packageManager: ThemePackageManager,
    onDismiss: () -> Unit,
    onUploaded: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // 0 = 选择本地已导出的主题包 (.zip), 1 = 从「已保存的主题」中选择
    var sourceTab by remember { mutableIntStateOf(0) }
    var selectedLocalUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var selectedLocalFileName by remember { mutableStateOf("") }
    var savedThemes by remember { mutableStateOf<List<io.legado.app.help.config.SavedTheme>>(emptyList()) }
    var selectedSavedTheme by remember { mutableStateOf<io.legado.app.help.config.SavedTheme?>(null) }

    LaunchedEffect(Unit) {
        savedThemes = runCatching { packageManager.loadSavedThemes() }.getOrDefault(emptyList())
    }

    var name by remember { mutableStateOf("") }
    var author by remember { mutableStateOf(ThemeStoreUploader.savedAuthor()) }
    var description by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var githubRepo by remember { mutableStateOf(ThemeStoreUploader.savedGithubRepo()) }
    var githubToken by remember { mutableStateOf(ThemeStoreUploader.savedGithubToken()) }
    var customPreviewUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var showAdvanced by remember { mutableStateOf(false) }
    var isUploading by remember { mutableStateOf(false) }
    var stageMessage by remember { mutableStateOf<String?>(null) }
    val fieldShape = RoundedCornerShape(14.dp)
    val fieldBg = LegadoTheme.colorScheme.surfaceContainerHigh

    val pickZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedLocalUri = uri
            val fileName = runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null,
                )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            }.getOrNull() ?: uri.lastPathSegment.orEmpty()
            selectedLocalFileName = fileName.ifBlank { "已选择本地主题包" }
            val inferredName = fileName.substringBeforeLast('.').trim()
            if (name.isBlank() && inferredName.isNotBlank()) {
                name = inferredName
            }
        }
    }

    val pickPreviewLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) customPreviewUri = uri
    }

    val resolvedUploadSource: ThemeUploadSource? = when (sourceTab) {
        0 -> selectedLocalUri?.let { ThemeUploadSource.LocalPackageUri(it, selectedLocalFileName) }
        else -> selectedSavedTheme?.let { ThemeUploadSource.SavedThemeEntry(it) }
    }

    AppModalBottomSheet(
        show = true,
        onDismissRequest = { if (!isUploading) onDismiss() },
        title = "上传主题包到商店",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppText(
                text = "选择你已做好的本地 .zip 主题包或已保存主题，直接上架到主题商店（无需切换当前使用的主题）。",
                style = LegadoTheme.typography.bodySmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
            )

            // 选择上传来源方式：本地 .zip 包 或 已保存的主题
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StoreFilterPill(
                    label = "本地主题包 (.zip)",
                    selected = sourceTab == 0,
                    onClick = { sourceTab = 0 },
                )
                StoreFilterPill(
                    label = "已保存的主题 (${savedThemes.size})",
                    selected = sourceTab == 1,
                    onClick = { sourceTab = 1 },
                )
            }

            if (sourceTab == 0) {
                MediumTonalButton(
                    onClick = { pickZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                    icon = Icons.Rounded.FileOpen,
                    selected = selectedLocalUri != null,
                    text = if (selectedLocalUri != null) {
                        "已选：$selectedLocalFileName（点击更换）"
                    } else {
                        "选择本地做好的 .zip 主题包"
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                if (savedThemes.isEmpty()) {
                    AppText(
                        text = "暂无已保存的主题，你可以先在「主题管理」保存主题，或切换到「本地主题包 (.zip)」选择文件。",
                        style = LegadoTheme.typography.bodySmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(savedThemes, key = { it.name }) { saved ->
                            val picked = selectedSavedTheme?.name == saved.name
                            StoreFilterPill(
                                label = saved.name,
                                selected = picked,
                                onClick = {
                                    selectedSavedTheme = saved
                                    if (name.isBlank() || savedThemes.any { it.name == name }) {
                                        name = saved.name
                                    }
                                },
                            )
                        }
                    }
                }
            }

            AppTextField(
                value = name,
                onValueChange = { name = it },
                label = "主题名称",
                backgroundColor = fieldBg,
                shape = fieldShape,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            AppTextField(
                value = author,
                onValueChange = { author = it },
                label = "作者昵称（可不填）",
                backgroundColor = fieldBg,
                shape = fieldShape,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            AppTextField(
                value = description,
                onValueChange = { description = it },
                label = "一句话介绍（可不填）",
                backgroundColor = fieldBg,
                shape = fieldShape,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            MediumTonalButton(
                onClick = { pickPreviewLauncher.launch("image/*") },
                icon = Icons.Rounded.Image,
                text = if (customPreviewUri != null) "已选预览图（点击更换）" else "自定义预览图（默认自动提取包内壁纸）",
                modifier = Modifier.fillMaxWidth(),
            )
            Surface(
                shape = fieldShape,
                color = LegadoTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(fieldShape)
                    .clickable { showAdvanced = !showAdvanced },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(
                            text = "高级设置（发布到商店用）",
                            style = LegadoTheme.typography.labelLarge,
                            color = LegadoTheme.colorScheme.onSurface,
                        )
                        AppText(
                            text = if (githubToken.isBlank()) "首次发布需填写 GitHub Token" else "已保存发布凭据，点此修改或加标签",
                            style = LegadoTheme.typography.labelSmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AppText(
                        text = if (showAdvanced) "收起" else "展开",
                        style = LegadoTheme.typography.labelMedium,
                        color = LegadoTheme.colorScheme.primary,
                    )
                }
            }
            if (showAdvanced) {
                AppTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = "标签（逗号分隔，如：二次元, 动态）",
                    backgroundColor = fieldBg,
                    shape = fieldShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                AppTextField(
                    value = githubRepo,
                    onValueChange = { githubRepo = it },
                    label = "商店仓库（默认官方库）",
                    backgroundColor = fieldBg,
                    shape = fieldShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                AppTextField(
                    value = githubToken,
                    onValueChange = { githubToken = it },
                    label = "GitHub Token（仅保存在本机）",
                    backgroundColor = fieldBg,
                    shape = fieldShape,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (stageMessage != null) {
                AppText(
                    text = stageMessage.orEmpty(),
                    style = LegadoTheme.typography.labelMedium,
                    color = LegadoTheme.colorScheme.primary,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MediumTonalButton(
                    onClick = {
                        if (isUploading) return@MediumTonalButton
                        val src = resolvedUploadSource
                        if (src == null) {
                            Toast.makeText(context, "请先选择要分享的主题包或已保存主题", Toast.LENGTH_SHORT).show()
                            return@MediumTonalButton
                        }
                        isUploading = true
                        stageMessage = "正在准备分享文件..."
                        scope.launch {
                            val res = ThemeStoreUploader.shareThemeSource(
                                context = context,
                                source = src,
                                themeName = name.ifBlank { "我的主题" },
                                packageManager = packageManager,
                            )
                            isUploading = false
                            stageMessage = null
                            res.onFailure { err ->
                                Toast.makeText(context, "准备失败：${err.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isUploading && resolvedUploadSource != null,
                    icon = Icons.Rounded.Share,
                    text = "分享主题包",
                    modifier = Modifier.weight(1f),
                )
                MediumTonalButton(
                    onClick = {
                        if (isUploading) return@MediumTonalButton
                        val src = resolvedUploadSource
                        if (src == null) {
                            Toast.makeText(context, "请先选择本地 .zip 主题包或已保存主题", Toast.LENGTH_SHORT).show()
                            return@MediumTonalButton
                        }
                        if (githubToken.isBlank()) {
                            showAdvanced = true
                            Toast.makeText(context, "请先在「高级设置」里填写 GitHub Token", Toast.LENGTH_SHORT).show()
                            return@MediumTonalButton
                        }
                        isUploading = true
                        scope.launch {
                            val res = ThemeStoreUploader.uploadThemeSourceToGithubStore(
                                context = context,
                                source = src,
                                input = ThemeUploadInput(
                                    name = name,
                                    author = author,
                                    description = description,
                                    tagsText = tags,
                                    customPreviewUri = customPreviewUri,
                                    githubToken = githubToken,
                                    githubRepo = githubRepo,
                                ),
                                packageManager = packageManager,
                                onStage = { stageMessage = it },
                            )
                            isUploading = false
                            stageMessage = null
                            res.onSuccess { item ->
                                Toast.makeText(context, "已成功上架主题：${item.name}！所有人均可下载使用", Toast.LENGTH_LONG).show()
                                onUploaded()
                            }.onFailure { err ->
                                Toast.makeText(context, err.localizedMessage ?: "上传失败", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isUploading && resolvedUploadSource != null && name.isNotBlank(),
                    selected = true,
                    icon = Icons.Rounded.CloudUpload,
                    text = if (isUploading) "上传中..." else "上传上架",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
