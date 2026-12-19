package io.legado.app.help.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import io.legado.app.help.http.okHttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

sealed interface InstallLaunchResult {
    data object Launched : InstallLaunchResult
    data object NeedUnknownSourcePermission : InstallLaunchResult
    data class Failed(val message: String) : InstallLaunchResult
}

object InAppApkInstaller {

    private fun updatesDir(context: Context): File {
        val base = context.getExternalFilesDir("updates") ?: File(context.cacheDir, "updates")
        if (!base.exists()) base.mkdirs()
        return base
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
        return if (cleaned.endsWith(".apk", ignoreCase = true)) cleaned else "$cleaned.apk"
    }

    /**
     * Streams the APK into app-private external files dir (covered by FileProvider external-files-path),
     * verifies the archive is readable, and returns the final [File].
     */
    suspend fun downloadApk(
        context: Context,
        url: String,
        fileName: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = updatesDir(context)
        val safeName = sanitizeFileName(fileName)
        val target = File(dir, safeName)
        val temp = File(dir, "$safeName.part")
        if (temp.exists()) temp.delete()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AzukiReader-Updater")
            .build()

        val call = okHttpClient.newCall(request)
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("下载失败 (HTTP ${response.code})")
                }
                val body = response.body
                val total = body.contentLength()
                var downloaded = 0L
                var lastEmit = 0L
                body.byteStream().use { input ->
                    FileOutputStream(temp).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L || (total > 0 && downloaded >= total)) {
                                lastEmit = now
                                onProgress(downloaded, total)
                            }
                        }
                        output.flush()
                    }
                }
            }
            if (temp.length() <= 0L) {
                throw IllegalStateException("下载文件为空")
            }
            // Verify APK archive metadata before replacing target / triggering installer.
            val archiveInfo = context.packageManager.getPackageArchiveInfo(temp.absolutePath, 0)
                ?: throw IllegalStateException("安装包损坏或无法解析")
            if (archiveInfo.packageName != context.packageName) {
                throw IllegalStateException("安装包签名或包名不匹配 (${archiveInfo.packageName})")
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            target
        } catch (e: CancellationException) {
            temp.delete()
            throw e
        } catch (e: Throwable) {
            temp.delete()
            throw e
        }
    }

    fun installApk(context: Context, apkFile: File): InstallLaunchResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return InstallLaunchResult.Failed("安装包不存在或已清理")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            return runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                InstallLaunchResult.NeedUnknownSourcePermission
            }.getOrElse {
                InstallLaunchResult.Failed("请先在系统设置中允许安装未知应用")
            }
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileProvider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            InstallLaunchResult.Launched
        }.getOrElse { err ->
            InstallLaunchResult.Failed(err.localizedMessage ?: "无法唤起系统安装器")
        }
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}
