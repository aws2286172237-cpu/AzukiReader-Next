package io.legado.app.ui.config

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import io.legado.app.R
import io.legado.app.ui.theme.adaptiveContentPadding
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.SplicedColumnGroup
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.settingItem.ClickableSettingItem
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarActionButton
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigNavScreen(
    onBackClick: () -> Unit,
    onNavigateToOther: () -> Unit,
    onNavigateToRead: () -> Unit,
    onNavigateToManga: () -> Unit,
    onNavigateToReadAloud: () -> Unit,
    onNavigateToCover: () -> Unit,
    onNavigateToTheme: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToAi: () -> Unit,
    onNavigateToDownloadCache: () -> Unit,
    onNavigateToTranslation: () -> Unit,
    onNavigateToLab: () -> Unit,
    onNavigateToPrivate: () -> Unit,
    onNavigateToBubble: () -> Unit,
    onSearchSettings: () -> Unit,
    onNavigateToPerformance: () -> Unit = {},
) {
    if (io.legado.app.ui.theme.SignalDesign.enabled) {
        P3rSettingsScreen(
            onBackClick = onBackClick,
            onNavigateToOther = onNavigateToOther,
            onNavigateToRead = onNavigateToRead,
            onNavigateToManga = onNavigateToManga,
            onNavigateToReadAloud = onNavigateToReadAloud,
            onNavigateToCover = onNavigateToCover,
            onNavigateToTheme = onNavigateToTheme,
            onNavigateToBackup = onNavigateToBackup,
            onNavigateToAi = onNavigateToAi,
            onNavigateToDownloadCache = onNavigateToDownloadCache,
            onNavigateToTranslation = onNavigateToTranslation,
            onNavigateToLab = onNavigateToLab,
            onNavigateToPrivate = onNavigateToPrivate,
            onNavigateToBubble = onNavigateToBubble,
            onSearchSettings = onSearchSettings,
            onNavigateToPerformance = onNavigateToPerformance,
        )
        return
    }
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.setting),
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    TopBarNavigationButton(onClick = onBackClick)
                },
                actions = {
                    TopBarActionButton(
                        onClick = dropUnlessResumed(block = onSearchSettings),
                        imageVector = AppIcons.Search,
                        contentDescription = stringResource(R.string.settings_search_title),
                    )
                },
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = adaptiveContentPadding(
                top = paddingValues.calculateTopPadding(),
                bottom = 120.dp,
            ),
        ) {
            // 分组 1：外观与流畅度
            item(key = "settings-group-appearance") {
                SplicedColumnGroup(title = "外观与流畅度") {
                    ClickableSettingItem(
                        title = stringResource(R.string.theme_setting),
                        description = "主题配色、界面风格、字体、图标与导航栏",
                        imageVector = Icons.Outlined.Palette,
                        onClick = onNavigateToTheme,
                    )
                    ClickableSettingItem(
                        title = stringResource(R.string.wenku8_performance_title),
                        description = "玻璃模糊强度、屏幕刷新率与流畅模式",
                        imageVector = Icons.Outlined.Speed,
                        onClick = onNavigateToPerformance,
                    )
                }
            }

            // 分组 2：阅读与听书
            item(key = "settings-group-reading") {
                SplicedColumnGroup(title = "阅读与听书") {
                    ClickableSettingItem(
                        title = stringResource(R.string.read_config),
                        description = "翻页方式、点击区域、排版与阅读习惯",
                        imageVector = Icons.Outlined.MenuBook,
                        onClick = onNavigateToRead,
                    )
                    ClickableSettingItem(
                        title = stringResource(R.string.manga_config),
                        description = "条漫/翻页模式、缩放与画质设置",
                        imageVector = Icons.Outlined.CollectionsBookmark,
                        onClick = onNavigateToManga,
                    )
                    ClickableSettingItem(
                        title = stringResource(R.string.aloud_config),
                        description = "朗读引擎、多角色配音与听书控制条",
                        imageVector = Icons.Outlined.VolumeUp,
                        onClick = onNavigateToReadAloud,
                    )
                    ClickableSettingItem(
                        title = stringResource(R.string.cover_config),
                        description = "默认封面、显示样式与省流加载",
                        imageVector = Icons.Outlined.Image,
                        onClick = onNavigateToCover,
                    )
                    ClickableSettingItem(
                        title = stringResource(R.string.bubble_config),
                        description = stringResource(R.string.bubble_config_entry_summary),
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        onClick = onNavigateToBubble,
                    )
                }
            }

            // 分组 3：智能与翻译
            item(key = "settings-group-ai") {
                SplicedColumnGroup(title = "智能与翻译") {
                    ClickableSettingItem(
                        title = stringResource(R.string.ai_config),
                        description = "配置模型、章节总结与阅读提示词",
                        imageVector = Icons.Outlined.AutoAwesome,
                        onClick = onNavigateToAi,
                    )
                    ClickableSettingItem(
                        title = stringResource(R.string.translation_config),
                        description = "选择翻译服务与目标语言",
                        imageVector = Icons.Outlined.Translate,
                        onClick = onNavigateToTranslation,
                    )
                }
            }

            // 分组 4：存储、安全与系统
            item(key = "settings-group-system") {
                SplicedColumnGroup(title = "存储、安全与系统") {
                    ClickableSettingItem(
                        title = stringResource(R.string.download_cache_config),
                        description = "预下载章节、并发数与清理缓存",
                        imageVector = Icons.Outlined.CloudDownload,
                        onClick = onNavigateToDownloadCache,
                    )
                    ClickableSettingItem(
                        title = stringResource(R.string.backup_restore),
                        description = "WebDAV 云端同步与本地备份恢复",
                        imageVector = Icons.Outlined.Backup,
                        onClick = onNavigateToBackup,
                    )
                    ClickableSettingItem(
                        title = stringResource(R.string.privacy),
                        description = "私密书架密码锁、指纹验证与权限",
                        imageVector = Icons.Outlined.Lock,
                        onClick = onNavigateToPrivate,
                    )
                    ClickableSettingItem(
                        title = stringResource(R.string.other_setting),
                        description = "应用语言、自动刷新与高级杂项",
                        imageVector = Icons.Outlined.Tune,
                        onClick = onNavigateToOther,
                    )
                    ClickableSettingItem(
                        title = stringResource(R.string.lab_setting),
                        description = "墨水屏显示等前沿实验功能",
                        imageVector = Icons.Outlined.Science,
                        onClick = onNavigateToLab,
                    )
                }
            }
        }
    }
}
