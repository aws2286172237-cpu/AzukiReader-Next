package io.legado.app.feature.theme.store

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import io.legado.app.domain.gateway.ThemeSettingsGateway
import io.legado.app.help.config.ThemePackageManager
import io.legado.app.help.http.okHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.koin.core.context.GlobalContext
import splitties.init.appCtx
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ThemeUploadInput(
    val name: String,
    val author: String,
    val description: String,
    val version: String = "1.0",
    val tagsText: String = "",
    val customPreviewUri: Uri? = null,
    val githubToken: String = "",
    val githubRepo: String = ThemeStoreUploader.DEFAULT_GITHUB_REPO,
)

object ThemeStoreUploader {
    const val DEFAULT_GITHUB_REPO = "aws2286172237-cpu/AzukiReader-Next"
    const val ZIP_VIDEO_ENTRY = "assets/background/video.mp4"

    private const val PREFS_NAME = "azuki_theme_uploader"
    private const val KEY_AUTHOR = "last_author"
    private const val KEY_GITHUB_TOKEN = "github_token"
    private const val KEY_GITHUB_REPO = "github_repo"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val prefs by lazy {
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun savedAuthor(): String = prefs.getString(KEY_AUTHOR, "").orEmpty()
    fun savedGithubToken(): String = prefs.getString(KEY_GITHUB_TOKEN, "").orEmpty()
    fun savedGithubRepo(): String = prefs.getString(KEY_GITHUB_REPO, DEFAULT_GITHUB_REPO)
        ?.takeIf { it.isNotBlank() } ?: DEFAULT_GITHUB_REPO

    fun savePrefs(author: String, token: String, repo: String) {
        prefs.edit()
            .putString(KEY_AUTHOR, author.trim())
            .putString(KEY_GITHUB_TOKEN, token.trim())
            .putString(KEY_GITHUB_REPO, repo.trim().ifBlank { DEFAULT_GITHUB_REPO })
            .apply()
    }

    /** 将当前正在使用的主题（含壁纸、动态视频壁纸、配色、透明度、模糊度、字体）打包成单个 .zip 文件。 */
    suspend fun buildCurrentThemeZip(
        context: Context,
        themeName: String,
        packageManager: ThemePackageManager,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val outDir = File(context.cacheDir, "theme_uploads").apply { mkdirs() }
            val safeFileName = themeName.trim()
                .replace(Regex("[^a-zA-Z0-9\\u4e00-\\u9fa5._-]"), "_")
                .ifBlank { "azuki_theme" }
            val baseZip = File(outDir, "${safeFileName}_base.zip")
            if (baseZip.exists()) baseZip.delete()
            packageManager.exportPackage(
                uri = Uri.fromFile(baseZip),
                themeName = themeName.trim().ifBlank { "Azuki 主题" },
            ).getOrThrow()

            val activeVideo = ThemeStoreRepository.activeTheme.value.videoWallpaperPath
                ?.let(::File)
                ?.takeIf { it.isFile }
            if (activeVideo == null) {
                val finalZip = File(outDir, "$safeFileName.zip")
                if (finalZip.exists()) finalZip.delete()
                check(baseZip.renameTo(finalZip)) { "生成主题包失败" }
                return@runCatching finalZip
            }

            // 将动态视频壁纸一并打入 .zip，别人下载或导入该包也能直接播放动态壁纸
            val finalZip = File(outDir, "$safeFileName.zip")
            ZipOutputStream(BufferedOutputStream(FileOutputStream(finalZip))).use { zos ->
                ZipInputStream(BufferedInputStream(baseZip.inputStream())).use { zis ->
                    var entry = zis.nextEntry
                    val buf = ByteArray(32 * 1024)
                    while (entry != null) {
                        if (entry.name != ZIP_VIDEO_ENTRY) {
                            zos.putNextEntry(ZipEntry(entry.name))
                            while (true) {
                                val n = zis.read(buf)
                                if (n <= 0) break
                                zos.write(buf, 0, n)
                            }
                            zos.closeEntry()
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
                zos.putNextEntry(ZipEntry(ZIP_VIDEO_ENTRY))
                activeVideo.inputStream().use { it.copyTo(zos, 64 * 1024) }
                zos.closeEntry()
            }
            baseZip.delete()
            finalZip
        }
    }

    /** 一键导出当前主题包并调起系统分享（无需 Token 也能直接发给所有人使用）。 */
    suspend fun exportAndShareCurrentTheme(
        context: Context,
        themeName: String,
        packageManager: ThemePackageManager,
    ): Result<File> = withContext(Dispatchers.IO) {
        buildCurrentThemeZip(context, themeName, packageManager).map { zipFile ->
            val authority = "${context.packageName}.fileProvider"
            val shareUri = runCatching {
                FileProvider.getUriForFile(context, authority, zipFile)
            }.getOrElse {
                FileProvider.getUriForFile(context, "${context.packageName}.provider", zipFile)
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, themeName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(Intent.createChooser(intent, "分享主题包").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            zipFile
        }
    }

    /** 直接将当前主题打包并上传到 GitHub 主题商店仓库（更新 themes.json，全网用户即刻可见可用）。 */
    suspend fun uploadCurrentThemeToGithubStore(
        context: Context,
        input: ThemeUploadInput,
        packageManager: ThemePackageManager,
        onStage: (String) -> Unit = {},
    ): Result<ThemeStoreCatalogItem> = withContext(Dispatchers.IO) {
        runCatching {
            val name = input.name.trim()
            require(name.isNotBlank()) { "请填写主题名称" }
            val token = input.githubToken.trim()
            require(token.isNotBlank()) { "请填写仓库 GitHub Token（或点击下方「打包并分享」直接分享主题包）" }
            val repo = input.githubRepo.trim().ifBlank { DEFAULT_GITHUB_REPO }
            require('/' in repo) { "仓库格式应为 用户名/仓库名" }

            savePrefs(input.author, token, repo)

            onStage("正在打包当前主题与壁纸资源...")
            val zipFile = buildCurrentThemeZip(context, name, packageManager).getOrThrow()
            try {
                val zipBytes = zipFile.readBytes()
                val sha256 = MessageDigest.getInstance("SHA-256")
                    .digest(zipBytes)
                    .joinToString("") { "%02x".format(it) }

                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val shortId = UUID.randomUUID().toString().take(6)
                val themeId = "azuki_${stamp}_$shortId"
                val pkgRepoPath = "themes/packages/$themeId.zip"

                onStage("正在上传主题包 (${zipBytes.size / 1024} KB)...")
                githubPutFile(
                    repo = repo,
                    token = token,
                    path = pkgRepoPath,
                    bytes = zipBytes,
                    commitMessage = "feat(theme-store): upload theme $name ($themeId)",
                )

                val previewBytes = buildPreviewJpegBytes(context, input.customPreviewUri)
                var previewDownloadUrl = ""
                if (previewBytes != null && previewBytes.isNotEmpty()) {
                    onStage("正在上传主题预览图...")
                    val previewRepoPath = "themes/previews/$themeId.jpg"
                    githubPutFile(
                        repo = repo,
                        token = token,
                        path = previewRepoPath,
                        bytes = previewBytes,
                        commitMessage = "feat(theme-store): upload preview for $name ($themeId)",
                    )
                    previewDownloadUrl = "https://raw.githubusercontent.com/$repo/main/$previewRepoPath"
                }

                onStage("正在更新商店目录 themes.json...")
                val (existingCatalogText, existingSha) = githubGetFileTextAndSha(repo, token, "themes.json")
                val rootObj = runCatching {
                    if (existingCatalogText.isNullOrBlank()) JSONObject() else JSONObject(existingCatalogText)
                }.getOrDefault(JSONObject())
                if (!rootObj.has("version")) rootObj.put("version", 1)
                if (!rootObj.has("name")) rootObj.put("name", "AzukiReader 社区主题目录")
                val themesArr = rootObj.optJSONArray("themes") ?: JSONArray()

                val hasVideo = ThemeStoreRepository.activeTheme.value.hasVideoWallpaper
                val tags = input.tagsText.split(',', '，', ' ', '#')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .let { if (hasVideo && "动态" !in it) it + "动态" else it }
                val category = if (hasVideo) "dynamic" else "adaptive"
                val downloadUrl = "https://raw.githubusercontent.com/$repo/main/$pkgRepoPath"

                val newEntry = JSONObject().apply {
                    put("id", themeId)
                    put("name", name)
                    put("author", input.author.trim().ifBlank { "Azuki 用户" })
                    put("description", input.description.trim())
                    put("version", input.version.trim().ifBlank { "1.0" })
                    put("previewUrl", previewDownloadUrl)
                    put("downloadUrl", downloadUrl)
                    put("sha256", sha256)
                    put("category", category)
                    put("tags", JSONArray().apply { tags.forEach(::put) })
                    put("updatedAt", System.currentTimeMillis())
                }

                // 新主题排在最前面，所有人打开即见
                val updatedArr = JSONArray().apply {
                    put(newEntry)
                    for (i in 0 until themesArr.length()) {
                        themesArr.optJSONObject(i)?.let(::put)
                    }
                }
                rootObj.put("themes", updatedArr)

                githubPutFile(
                    repo = repo,
                    token = token,
                    path = "themes.json",
                    bytes = rootObj.toString(2).toByteArray(Charsets.UTF_8),
                    commitMessage = "feat(theme-store): publish $name to catalog",
                    existingSha = existingSha,
                )

                ThemeStoreCatalogItem(
                    id = themeId,
                    name = name,
                    author = input.author.trim().ifBlank { "Azuki 用户" },
                    description = input.description.trim(),
                    version = input.version.trim().ifBlank { "1.0" },
                    previewUrl = previewDownloadUrl,
                    downloadUrl = downloadUrl,
                    downloadMirrors = emptyList(),
                    sha256 = sha256,
                    tags = tags,
                    category = category,
                    requiresSukisuToken = false,
                    isAdaptive = !hasVideo,
                    isDynamic = hasVideo,
                )
            } finally {
                zipFile.delete()
            }
        }
    }

    private fun buildPreviewJpegBytes(context: Context, customUri: Uri?): ByteArray? = runCatching {
        val rawBitmap: Bitmap? = when {
            customUri != null -> context.contentResolver.openInputStream(customUri)?.use(BitmapFactory::decodeStream)
            else -> {
                val themeSettings = GlobalContext.get().get<ThemeSettingsGateway>().currentSettings
                val path = themeSettings.backgroundImageLight
                    ?.takeIf { File(it).isFile }
                    ?: themeSettings.backgroundImageDark?.takeIf { File(it).isFile }
                path?.let(BitmapFactory::decodeFile)
            }
        }
        val bmp = rawBitmap ?: return@runCatching null
        val maxEdge = 960
        val ratio = minOf(1f, maxEdge.toFloat() / maxOf(bmp.width, bmp.height).coerceAtLeast(1))
        val scaled = if (ratio < 0.99f) {
            Bitmap.createScaledBitmap(
                bmp,
                (bmp.width * ratio).toInt().coerceAtLeast(1),
                (bmp.height * ratio).toInt().coerceAtLeast(1),
                true,
            )
        } else bmp
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 84, out)
        if (scaled !== bmp) scaled.recycle()
        bmp.recycle()
        out.toByteArray()
    }.getOrNull()

    private fun githubGetFileTextAndSha(repo: String, token: String, path: String): Pair<String?, String?> {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$repo/contents/$path")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "AzukiReader-ThemeStore/1.0")
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (response.code == 404) return null to null
            if (!response.isSuccessful) {
                error("读取仓库文件失败 (HTTP ${response.code})")
            }
            val obj = JSONObject(response.body.string())
            val sha = obj.optString("sha").takeIf { it.isNotBlank() }
            val b64 = obj.optString("content").replace("\n", "").replace("\r", "")
            val text = if (b64.isNotBlank()) {
                String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8)
            } else null
            return text to sha
        }
    }

    private fun githubPutFile(
        repo: String,
        token: String,
        path: String,
        bytes: ByteArray,
        commitMessage: String,
        existingSha: String? = null,
    ) {
        val payload = JSONObject().apply {
            put("message", commitMessage)
            put("content", Base64.encodeToString(bytes, Base64.NO_WRAP))
            if (!existingSha.isNullOrBlank()) {
                put("sha", existingSha)
            }
        }
        val request = Request.Builder()
            .url("https://api.github.com/repos/$repo/contents/$path")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "AzukiReader-ThemeStore/1.0")
            .put(payload.toString().toRequestBody(jsonMediaType))
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val detail = runCatching { JSONObject(response.body.string()).optString("message") }.getOrNull().orEmpty()
                error("GitHub 上传失败 (HTTP ${response.code}) ${detail}".trim())
            }
        }
    }
}
