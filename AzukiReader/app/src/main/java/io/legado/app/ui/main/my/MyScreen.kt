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
import io.legado.app.ui.theme.SignalBackdrop
import io.legado.app.ui.theme.SignalDesign
import io.legado.app.ui.theme.SignalSlantedRow
import io.legado.app.ui.theme.SignalValueRow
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
            UnifiedTabTopBar(
                title = stringResource(R.string.my),
                showSearchBar = false,
                scrollProgress = myScrollProgress,
            )
        },
    ) { padding ->
        if (signalTheme) {
            // ── Signal P5×ZZZ：白底 + 左上红黑斜切装饰 + 红笔触大标题 + 斜切菜单行 ──
            SignalBackdrop(
                Modifier.fillMaxSize(),
            ) {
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
                    // 红笔触标题：黑色描边大字 + scarlet 强调块
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            stringResource(R.string.my),
                            color = SignalDesign.scarlet,
                            fontWeight = FontWeight.Black,
                            fontSize = 38.sp,
                            letterSpacing = (-1).sp,
                            modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 14.dp),
                        )
                        Box(
                            Modifier
                                .padding(start = 10.dp, top = 34.dp)
                                .background(SignalDesign.ink)
                                .fillMaxWidth(0.42f)
                                .height(6.dp)
                        )
                    }

                    // 分组 1：常用功能
                    SignalSlantedRow(
                        label = stringResource(R.string.setting),
                        description = "外观主题、阅读习惯、备份与隐私",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Settings, null, Modifier.width(22.dp)) },
                        onClick = onOpenSettings,
                    )
                    SignalSlantedRow(
                        label = stringResource(R.string.bookmark),
                        description = "查看收藏的全部书签与批注",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Bookmark, null, Modifier.width(22.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenAllBookmark) },
                    )
                    SignalSlantedRow(
                        label = stringResource(R.string.read_record),
                        description = "最近阅读历史与时长统计",
                        icon = { androidx.compose.material3.Icon(Icons.Default.History, null, Modifier.width(22.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenReadRecord) },
                    )
                    SignalSlantedRow(
                        label = stringResource(R.string.ai_chat),
                        description = "随身阅读问答与内容交流",
                        icon = { androidx.compose.material3.Icon(Icons.Default.AutoAwesome, null, Modifier.width(22.dp)) },
                        onClick = onNavigateToChat,
                    )

                    // 分组 2：书源与规则
                    SignalSlantedRow(
                        label = stringResource(R.string.book_source_manage),
                        description = stringResource(R.string.book_source_manage_desc),
                        icon = { androidx.compose.material3.Icon(Icons.Default.Source, null, Modifier.width(22.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenBookSourceManage) },
                    )
                    SignalSlantedRow(
                        label = stringResource(R.string.replace_purify),
                        description = "过滤正文广告与替换错别字",
                        icon = { androidx.compose.material3.Icon(Icons.Default.FindReplace, null, Modifier.width(22.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenReplaceRules) },
                    )
                    SignalSlantedRow(
                        label = stringResource(R.string.txt_toc_rule),
                        description = "本地 TXT 文件自动识别章节目录",
                        icon = { androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.Rule, null, Modifier.width(22.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenTxtTocRule) },
                    )
                    SignalSlantedRow(
                        label = stringResource(R.string.dict_rule),
                        description = "阅读时长按查词词典配置",
                        icon = { androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.LibraryBooks, null, Modifier.width(22.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenDictRule) },
                    )
                    SignalSlantedRow(
                        label = stringResource(R.string.highlight_tag_config),
                        description = "自定义正文划线与高亮标签颜色",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Sell, null, Modifier.width(22.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenHighlightTagRule) },
                    )

                    // 分组 3：传书与存储（Web 服务用值块行呈现开关状态）
                    SignalValueRow(
                        label = stringResource(R.string.web_service),
                        value = if (state.isWebServiceRun) "ON" else "OFF",
                        onClick = { onIntent(MyIntent.ToggleWebService) },
                    )
                    SignalSlantedRow(
                        label = stringResource(R.string.cache_management),
                        description = "管理离线缓存章节与空间占用",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Download, null, Modifier.width(22.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenBookCacheManage) },
                    )
                    SignalSlantedRow(
                        label = stringResource(R.string.file_manage),
                        description = "浏览和导入本地电子书文件",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Folder, null, Modifier.width(22.dp)) },
                        onClick = { onNavigate(PrefClickEvent.StartActivity(FileManageActivity::class.java)) },
                    )

                    // 分组 4：应用信息
                    SignalSlantedRow(
                        label = stringResource(R.string.about),
                        description = "版本号与项目说明",
                        icon = { androidx.compose.material3.Icon(Icons.Default.Info, null, Modifier.width(22.dp)) },
                        onClick = { onNavigate(PrefClickEvent.OpenAbout) },
                    )
                    SignalSlantedRow(
                        label = stringResource(R.string.exit),
                        description = "退出阅读器",
                        icon = { androidx.compose.material3.Icon(Icons.AutoMirrored.Filled.ExitToApp, null, Modifier.width(22.dp)) },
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
