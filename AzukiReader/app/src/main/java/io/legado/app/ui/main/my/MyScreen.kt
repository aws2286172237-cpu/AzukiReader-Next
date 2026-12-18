package io.legado.app.ui.main.my

import android.Manifest
import android.annotation.SuppressLint
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Source
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.R
import io.legado.app.ui.file.FileManageActivity
import io.legado.app.ui.theme.LocalBottomOverlayPadding
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.P3rCommuRow
import io.legado.app.ui.theme.P3rOceanStageBackdrop
import io.legado.app.ui.theme.SignalDesign
import io.legado.app.ui.theme.adaptiveContentPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.button.series.SmallPlainButton
import io.legado.app.ui.widget.components.coui.appVerticalScroll
import io.legado.app.ui.widget.components.settingItem.ClickableSettingItem
import io.legado.app.ui.widget.components.settingItem.SwitchSettingItem
import io.legado.app.ui.widget.components.topbar.UnifiedTabTopBar
import io.legado.app.ui.widget.components.topbar.rememberScrollStateProgress
import kotlinx.coroutines.flow.collectLatest
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@SuppressLint("InlinedApi") // 仅 API 37+ 缺少权限时才发出该 effect，权限名常量会被内联
@Composable
fun MyRouteScreen(
    viewModel: MyViewModel = koinViewModel(),
    onOpenSettings: () -> Unit,
    onNavigateToChat: () -> Unit,
    onNavigate: (PrefClickEvent) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onIntent(MyIntent.StartWebService)
        } else {
            Toast.makeText(
                context,
                R.string.web_service_local_network_permission_denied,
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                MyEffect.RequestLocalNetworkPermission -> localNetworkPermissionLauncher.launch(
                    Manifest.permission.ACCESS_LOCAL_NETWORK
                )
            }
        }
    }
    MyScreen(
        state = uiState,
        onIntent = viewModel::onIntent,
        onOpenSettings = onOpenSettings,
        onNavigateToChat = onNavigateToChat,
        onNavigate = onNavigate,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MyScreen(
    state: MyUiState,
    onIntent: (MyIntent) -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateToChat: () -> Unit,
    onNavigate: (PrefClickEvent) -> Unit,
) {
    val flatUi = LocalFlatUiEnabled.current
    val signalTheme = SignalDesign.enabled
    val scrollState = rememberScrollState()
    val myScrollProgress = rememberScrollStateProgress(scrollState)
    AppScaffold(
        contentWindowInsets = WindowInsets(0),
        alwaysDrawBehindBars = !flatUi,
        topBar = {
            if (!signalTheme) {
                UnifiedTabTopBar(
                    title = stringResource(R.string.my),
                    showSearchBar = false,
                    scrollProgress = myScrollProgress,
                )
            }
        },
    ) { padding ->
        if (signalTheme) {
            // ── 1:1 Persona 3 Reload COMMU LIST (视频 3 00:25)：全屏深海蓝水波舞台 + -2.8° 倾斜双色列表条 ──
            P3rOceanStageBackdrop(
                modifier = Modifier.fillMaxSize(),
                watermark = "PROFILE",
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .appVerticalScroll(scrollState)
                        .statusBarsPadding()
                        .padding(
                            adaptiveContentPadding(
                                top = 12.dp,
                                bottom = 124.dp.coerceAtLeast(LocalBottomOverlayPadding.current),
                            )
                        ),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    // 视频 3 00:25 顶部斜体纯白 LIST 标题 + 绯红箭头
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "COMMU  //  LIST",
                                color = SignalDesign.p3rCyan,
                                fontWeight = FontWeight.Black,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                fontSize = 11.sp,
                                letterSpacing = 1.4.sp,
                            )
                            Text(
                                text = stringResource(R.string.my),
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                fontSize = 36.sp,
                                letterSpacing = (-1).sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(SignalDesign.p3rNavy)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "SEES // 14",
                                color = SignalDesign.p3rCyan,
                                fontWeight = FontWeight.Black,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                fontSize = 11.sp,
                            )
                        }
                    }

                    // 01 设置：首项纯白弹射 + 绯红/深蓝双阴影（1:1 视频 3 00:25 愚者 RANK 2）
                    P3rCommuRow(
                        index = 0,
                        label = stringResource(R.string.setting),
                        description = "P3R 动感菜单 · 主题配色、阅读、AI 与系统",
                        selected = true,
                        badge = "SYSTEM",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Settings, null, Modifier.width(20.dp)) },
                        onClick = onOpenSettings,
                    )
                    P3rCommuRow(
                        index = 1,
                        label = stringResource(R.string.bookmark),
                        description = "查看收藏的全部书签与批注",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Bookmark, null, Modifier.width(20.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenAllBookmark) },
                    )
                    P3rCommuRow(
                        index = 2,
                        label = stringResource(R.string.read_record),
                        description = "最近阅读历史与时长统计",
                        icon = { androidx.compose.material3.Icon(Icons.Default.History, null, Modifier.width(20.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenReadRecord) },
                    )
                    P3rCommuRow(
                        index = 3,
                        label = stringResource(R.string.ai_chat),
                        description = "随身阅读问答与内容交流",
                        badge = "AI",
                        icon = { androidx.compose.material3.Icon(Icons.Default.AutoAwesome, null, Modifier.width(20.dp)) },
                        onClick = onNavigateToChat,
                    )
                    P3rCommuRow(
                        index = 4,
                        label = stringResource(R.string.book_source_manage),
                        description = stringResource(R.string.book_source_manage_desc),
                        icon = { androidx.compose.material3.Icon(Icons.Default.Source, null, Modifier.width(20.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenBookSourceManage) },
                    )
                    P3rCommuRow(
                        index = 5,
                        label = stringResource(R.string.replace_purify),
                        description = "过滤正文广告与替换错别字",
                        icon = { androidx.compose.material3.Icon(Icons.Default.FindReplace, null, Modifier.width(20.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenReplaceRules) },
                    )
                    P3rCommuRow(
                        index = 6,
                        label = stringResource(R.string.txt_toc_rule),
                        description = "本地 TXT 文件自动识别章节目录",
                        icon = { androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.Rule, null, Modifier.width(20.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenTxtTocRule) },
                    )
                    P3rCommuRow(
                        index = 7,
                        label = stringResource(R.string.dict_rule),
                        description = "阅读时长按查词词典配置",
                        icon = { androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.LibraryBooks, null, Modifier.width(20.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenDictRule) },
                    )
                    P3rCommuRow(
                        index = 8,
                        label = stringResource(R.string.highlight_tag_config),
                        description = "自定义正文划线与高亮标签颜色",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Sell, null, Modifier.width(20.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenHighlightTagRule) },
                    )
                    P3rCommuRow(
                        index = 9,
                        label = stringResource(R.string.web_service),
                        description = if (state.isWebServiceRun) "局域网传书服务运行中 · 点击关闭" else "局域网网页传书与书源编辑 · 点击开启",
                        selected = state.isWebServiceRun,
                        badge = if (state.isWebServiceRun) "ON" else "OFF",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Web, null, Modifier.width(20.dp)) },
                        onClick = { onIntent(MyIntent.ToggleWebService) },
                    )
                    P3rCommuRow(
                        index = 10,
                        label = stringResource(R.string.cache_management),
                        description = "管理离线缓存章节与空间占用",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Download, null, Modifier.width(20.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenBookCacheManage) },
                    )
                    P3rCommuRow(
                        index = 11,
                        label = stringResource(R.string.file_manage),
                        description = "浏览和导入本地电子书文件",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Folder, null, Modifier.width(20.dp)) },
                        onClick = { onNavigate(PrefClickEvent.StartActivity(FileManageActivity::class.java)) },
                    )
                    P3rCommuRow(
                        index = 12,
                        label = stringResource(R.string.about),
                        description = "版本号与项目说明",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Info, null, Modifier.width(20.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenAbout) },
                    )
                    P3rCommuRow(
                        index = 13,
                        label = stringResource(R.string.exit),
                        description = "退出阅读器",
                        icon = { androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.ExitToApp, null, Modifier.width(20.dp)) },
                        onClick = { onNavigate(PrefClickEvent.ExitApp) },
                    )
                }
            }
            return@AppScaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .appVerticalScroll(scrollState)
                .padding(
                    adaptiveContentPadding(
                        top = padding.calculateTopPadding(),
                        bottom = 120.dp.coerceAtLeast(LocalBottomOverlayPadding.current),
                    )
                ),
        ) {
            // 分组 1：常用功能（最常点击的设置、书签、记录、AI 放最前面）
            SplicedColumnGroup(title = "常用功能") {
                ClickableSettingItem(
                    title = stringResource(R.string.setting),
                    description = "外观主题、阅读习惯、备份与隐私",
                    imageVector = Icons.Default.Settings,
                    onClick = onOpenSettings,
                )
                ClickableSettingItem(
                    title = stringResource(R.string.bookmark),
                    description = "查看收藏的全部书签与批注",
                    imageVector = Icons.Default.Bookmark,
                    onClick = { onNavigate(PrefClickEvent.OpenAllBookmark) },
                )
                ClickableSettingItem(
                    title = stringResource(R.string.read_record),
                    description = "最近阅读历史与时长统计",
                    imageVector = Icons.Default.History,
                    onClick = { onNavigate(PrefClickEvent.OpenReadRecord) },
                )
                ClickableSettingItem(
                    title = stringResource(R.string.ai_chat),
                    description = "随身阅读问答与内容交流",
                    imageVector = Icons.Default.AutoAwesome,
                    onClick = onNavigateToChat,
                )
            }

            // 分组 2：书源与规则
            SplicedColumnGroup(title = stringResource(R.string.rule_segment)) {
                ClickableSettingItem(
                    title = stringResource(R.string.book_source_manage),
                    description = stringResource(R.string.book_source_manage_desc),
                    imageVector = Icons.Default.Source,
                    onClick = { onNavigate(PrefClickEvent.OpenBookSourceManage) },
                )
                ClickableSettingItem(
                    title = stringResource(R.string.replace_purify),
                    description = "过滤正文广告与替换错别字",
                    imageVector = Icons.Default.FindReplace,
                    onClick = { onNavigate(PrefClickEvent.OpenReplaceRules) },
                )
                ClickableSettingItem(
                    title = stringResource(R.string.txt_toc_rule),
                    description = "本地 TXT 文件自动识别章节目录",
                    imageVector = Icons.AutoMirrored.Filled.Rule,
                    onClick = { onNavigate(PrefClickEvent.OpenTxtTocRule) },
                )
                ClickableSettingItem(
                    title = stringResource(R.string.dict_rule),
                    description = "阅读时长按查词词典配置",
                    imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                    onClick = { onNavigate(PrefClickEvent.OpenDictRule) },
                )
                ClickableSettingItem(
                    title = stringResource(R.string.highlight_tag_config),
                    description = "自定义正文划线与高亮标签颜色",
                    imageVector = Icons.Default.Sell,
                    onClick = { onNavigate(PrefClickEvent.OpenHighlightTagRule) },
                )
            }

            // 分组 3：传书与存储
            SplicedColumnGroup(title = "传书与存储") {
                WebServiceSettingBlock(
                    uiState = state,
                    onToggleWebService = { onIntent(MyIntent.ToggleWebService) },
                    onNavigate = onNavigate,
                )
                ClickableSettingItem(
                    title = stringResource(R.string.cache_management),
                    description = "管理离线缓存章节与空间占用",
                    imageVector = Icons.Default.Download,
                    onClick = { onNavigate(PrefClickEvent.OpenBookCacheManage) },
                )
                ClickableSettingItem(
                    title = stringResource(R.string.file_manage),
                    description = "浏览和导入本地电子书文件",
                    imageVector = Icons.Default.Folder,
                    onClick = { onNavigate(PrefClickEvent.StartActivity(FileManageActivity::class.java)) },
                )
            }

            // 分组 4：应用信息
            SplicedColumnGroup(title = "应用信息") {
                ClickableSettingItem(
                    title = stringResource(R.string.about),
                    description = "版本号与项目说明",
                    imageVector = Icons.Default.Info,
                    onClick = { onNavigate(PrefClickEvent.OpenAbout) },
                )
                ClickableSettingItem(
                    title = stringResource(R.string.exit),
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    onClick = { onNavigate(PrefClickEvent.ExitApp) },
                )
            }
        }
    }
}

@Composable
fun WebServiceSettingBlock(
    uiState: MyUiState,
    onToggleWebService: () -> Unit,
    onNavigate: (PrefClickEvent) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SwitchSettingItem(
            title = stringResource(R.string.web_service),
            description = if (uiState.isWebServiceRun) {
                uiState.webServiceAddress
            } else {
                stringResource(R.string.web_service_desc)
            },
            imageVector = Icons.Default.Web,
            checked = uiState.isWebServiceRun,
            onCheckedChange = { onToggleWebService() },
        )

        AnimatedVisibility(
            visible = uiState.isWebServiceRun,
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                SmallPlainButton(
                    onClick = { onNavigate(PrefClickEvent.CopyUrl(uiState.webServiceAddress)) },
                    icon = Icons.Default.ContentCopy,
                    text = stringResource(R.string.copy_url),
                )

                Spacer(modifier = Modifier.width(12.dp))

                SmallPlainButton(
                    onClick = { onNavigate(PrefClickEvent.OpenUrl(uiState.webServiceAddress)) },
                    icon = Icons.Default.OpenInBrowser,
                    text = stringResource(R.string.open_in_browser),
                )
            }
        }
    }
}
