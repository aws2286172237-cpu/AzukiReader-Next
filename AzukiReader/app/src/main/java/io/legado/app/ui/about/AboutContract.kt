package io.legado.app.ui.about

import androidx.compose.runtime.Stable
import io.legado.app.help.update.AppUpdate
import io.legado.app.utils.FileDoc

@Stable
sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : ApkDownloadState {
        val progress: Float
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }
    data class ReadyToInstall(val filePath: String) : ApkDownloadState
    data class Failed(val message: String) : ApkDownloadState
}

@Stable
data class AboutUiState(
    val updateToVariant: String = "official_version",
    val sheet: AboutSheet = AboutSheet.None,
    val dialog: AboutDialog? = null,
    val crashLogFiles: List<FileDoc> = emptyList(),
    val downloadState: ApkDownloadState = ApkDownloadState.Idle,
)

sealed interface AboutSheet {
    data object None : AboutSheet
    data class Markdown(val title: String, val content: String) : AboutSheet
    data object CrashLogs : AboutSheet
    data class Update(
        val updateInfo: AppUpdate.UpdateInfo,
        val mode: UpdateMode = UpdateMode.UPDATE,
    ) : AboutSheet
}

enum class UpdateMode { UPDATE, VIEW_LOG }

sealed interface AboutDialog {
    data object CheckingUpdate : AboutDialog
}

sealed interface AboutIntent {
    data object DismissSheet : AboutIntent
    data object DismissDialog : AboutIntent
    data class ShowMdFile(val title: String, val fileName: String) : AboutIntent
    data object ShowCrashLogs : AboutIntent
    data object SaveLog : AboutIntent
    data object CreateHeapDump : AboutIntent
    data class OpenUrl(val url: String) : AboutIntent
    data object ClearCrashLogs : AboutIntent
    data class ReadCrashFile(val fileDoc: FileDoc) : AboutIntent
    data object CheckUpdate : AboutIntent
    data object StartDownload : AboutIntent
    data object CancelDownload : AboutIntent
    data object InstallDownloadedApk : AboutIntent
    data object DownloadInBrowser : AboutIntent
}

sealed interface AboutEffect {
    data class OpenUrl(val url: String) : AboutEffect
    data class ShowToast(val message: String) : AboutEffect
    data class StartDownload(val url: String, val fileName: String) : AboutEffect
}
