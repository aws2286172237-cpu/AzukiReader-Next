package io.legado.app.ui.about

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.BuildConfig
import io.legado.app.R
import io.legado.app.help.update.AppUpdate
import io.legado.app.help.update.InAppApkInstaller
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.button.PrimaryButton
import io.legado.app.ui.widget.components.button.SecondaryButton
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.text.MarkdownBlock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSheet(
    show: Boolean,
    updateInfo: AppUpdate.UpdateInfo,
    updateToVariant: String,
    mode: UpdateMode,
    downloadState: ApkDownloadState = ApkDownloadState.Idle,
    onDismissRequest: () -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit = {},
    onInstallApk: () -> Unit = {},
    onDownloadInBrowser: () -> Unit = onStartDownload,
) {
    val title = when (mode) {
        UpdateMode.UPDATE -> stringResource(R.string.check_update)
        UpdateMode.VIEW_LOG -> stringResource(R.string.about_installed_version_title)
    }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = title,
        animateContentSize = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (mode == UpdateMode.UPDATE) {
                Row(
                    modifier = Modifier.padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppText(
                        text = stringResource(R.string.about_current_version),
                        style = LegadoTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AppText(
                        text = BuildConfig.VERSION_NAME,
                        style = LegadoTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                Row(
                    modifier = Modifier.padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppText(
                        text = stringResource(R.string.about_new_version),
                        style = LegadoTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AppText(
                        text = updateInfo.tagName,
                        style = LegadoTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(
                    modifier = Modifier.padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppText(
                        text = "ABI",
                        style = LegadoTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AppText(
                        text = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
                        style = LegadoTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                Row(
                    modifier = Modifier.padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppText(
                        text = stringResource(R.string.about_update_channel),
                        style = LegadoTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AppText(
                        text = updateToVariant,
                        style = LegadoTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            } else {
                AppText(
                    text = BuildConfig.VERSION_NAME,
                    style = LegadoTheme.typography.headlineMedium,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }

            val updateLog = updateInfo.updateLog
            if (updateLog.isNotBlank()) {
                SelectionContainer {
                    MarkdownBlock(
                        content = updateLog,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (mode == UpdateMode.UPDATE) {
            Spacer(modifier = Modifier.height(12.dp))
            when (downloadState) {
                is ApkDownloadState.Idle -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SecondaryButton(
                            onClick = onDownloadInBrowser,
                            text = "外部下载",
                            modifier = Modifier.weight(1f),
                        )
                        PrimaryButton(
                            onClick = onStartDownload,
                            text = "包内下载更新",
                            modifier = Modifier.weight(1.4f),
                        )
                    }
                }
                is ApkDownloadState.Downloading -> {
                    val pct = (downloadState.progress * 100f).toInt()
                    val sizeText = if (downloadState.totalBytes > 0L) {
                        "${InAppApkInstaller.formatSize(downloadState.downloadedBytes)} / ${InAppApkInstaller.formatSize(downloadState.totalBytes)} ($pct%)"
                    } else {
                        "已下载 ${InAppApkInstaller.formatSize(downloadState.downloadedBytes)}"
                    }
                    AppText(
                        text = "正在下载安装包… $sizeText",
                        style = LegadoTheme.typography.labelMedium,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (downloadState.totalBytes > 0L) {
                        LinearProgressIndicator(
                            progress = { downloadState.progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SecondaryButton(
                        onClick = onCancelDownload,
                        text = stringResource(R.string.cancel),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                is ApkDownloadState.ReadyToInstall -> {
                    AppText(
                        text = "下载完成，点击下方按钮覆盖安装（保留数据）",
                        style = LegadoTheme.typography.labelMedium,
                        color = LegadoTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PrimaryButton(
                        onClick = onInstallApk,
                        text = "立即覆盖安装",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                is ApkDownloadState.Failed -> {
                    AppText(
                        text = "下载失败：${downloadState.message}",
                        style = LegadoTheme.typography.labelMedium,
                        color = LegadoTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SecondaryButton(
                            onClick = onDownloadInBrowser,
                            text = "外部下载",
                            modifier = Modifier.weight(1f),
                        )
                        PrimaryButton(
                            onClick = onStartDownload,
                            text = "重试下载",
                            modifier = Modifier.weight(1.4f),
                        )
                    }
                }
            }
        }
    }
}
