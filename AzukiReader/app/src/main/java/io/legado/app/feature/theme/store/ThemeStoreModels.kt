/*
 * AzukiReader 主题商店数据模型与仓库。
 *
 * 支持三种主题目录与主题包格式：
 * 1. SukiSU Nova（catalog.json schema 1 + 匿名只读设备凭证 + .sukisu）
 * 2. FinaSU（/api/themes + .fpt）
 * 3. AzukiReader 社区目录（themes.json + 原生 .zip）及自定义 HTTPS 目录
 *
 * FinaSU 与 SukiSU Nova 目录解析规则参考 LyraVoid/FinaSU（GPL-3.0）、
 * SukiSU-Nova/SukiSU-Nova（GPL-3.0）及 Maple_Code（GPL-3.0）。
 */
package io.legado.app.feature.theme.store

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import io.legado.app.help.config.ThemePackageManager
import io.legado.app.help.http.okHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import splitties.init.appCtx
import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.UUID

enum class ThemeStoreDialect {
    AUTO,
    AZUKI,
    FINASU,
    SUKISU,
}

data class ThemeStoreSource(
    val id: String,
    val name: String,
    val url: String,
    val isBuiltIn: Boolean = false,
    val dialect: ThemeStoreDialect = ThemeStoreDialect.AUTO,
    val fallbackUrls: List<String> = emptyList(),
    val displayHost: String? = null,
) {
    val hostLabel: String
        get() = displayHost?.takeIf { it.isNotBlank() }
            ?: runCatching { URI(url).host }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: url

    val allCatalogUrls: List<String>
        get() = buildList {
            add(url)
            fallbackUrls.forEach { if (it.isNotBlank() && it !in this) add(it) }
        }
}

data class ThemeStoreCatalogItem(
    val id: String,
    val name: String,
    val author: String,
    val description: String,
    val version: String,
    val previewUrl: String,
    val downloadUrl: String,
    val downloadMirrors: List<String>,
    val sha256: String,
    val tags: List<String>,
    val category: String,
    val requiresSukisuToken: Boolean = false,
    val isAdaptive: Boolean = false,
    val isDynamic: Boolean = false,
) {
    val allDownloadUrls: List<String>
        get() = buildList {
            if (downloadUrl.isNotBlank()) add(downloadUrl)
            downloadMirrors.forEach { if (it.isNotBlank() && it !in this) add(it) }
        }
}

data class DownloadedThemeRecord(
    val id: String,
    val name: String,
    val author: String,
    val version: String,
    val description: String,
    val previewUrl: String,
    val packagePath: String,
    val downloadedAt: Long,
    val sourceName: String,
)

data class ActiveStoreThemeState(
    val id: String = "",
    val name: String = "",
    val author: String = "",
    val previewUrl: String = "",
    val videoWallpaperPath: String? = null,
    val dynamicWallpaperEnabled: Boolean = true,
) {
    val isActive: Boolean get() = name.isNotBlank()
    val hasVideoWallpaper: Boolean
        get() = !videoWallpaperPath.isNullOrBlank() && File(videoWallpaperPath).isFile
}

object ThemeStoreRepository {
    private const val PREFS_NAME = "azuki_theme_store"
    private const val KEY_CUSTOM_SOURCES = "custom_sources_json"
    private const val KEY_ACTIVE_SOURCE_ID = "active_source_id"
    private const val KEY_DOWNLOADED_THEMES = "downloaded_themes_json"
    private const val KEY_ACTIVE_THEME_JSON = "active_store_theme_json"
    private const val FINASU_HOST = "folk.mysqil.com"
    private val r18Tags = setOf("r18", "r-18", "18+", "nsfw", "adult", "成人", "成人向", "限制级")
    private val sha256Pattern = Regex("[0-9a-fA-F]{64}")

    private val sukisuMirrorBases = listOf(
        "https://themes.neko.shirkneko.top:8443/",
        "https://themes.zako.shirkneko.top:20005/",
        "https://themes.shirkneko.top:41112/",
        "https://themes.oddnexus.top/",
    )

    val finasuSource = ThemeStoreSource(
        id = "builtin_finasu",
        name = "FinaSU",
        url = "https://folk.mysqil.com/api/themes",
        isBuiltIn = true,
        dialect = ThemeStoreDialect.FINASU,
        displayHost = "folk.mysqil.com",
    )

    val sukisuSource = ThemeStoreSource(
        id = "builtin_sukisu",
        name = "SukiSU Nova",
        url = "${sukisuMirrorBases.first()}catalog.json",
        isBuiltIn = true,
        dialect = ThemeStoreDialect.SUKISU,
        fallbackUrls = sukisuMirrorBases.drop(1).map { "${it}catalog.json" },
        displayHost = "themes.oddnexus.top",
    )

    val azukiOfficialSource = ThemeStoreSource(
        id = "builtin_azuki_official",
        name = "AzukiReader 社区目录",
        url = "https://api.github.com/repos/aws2286172237-cpu/AzukiReader-Next/contents/themes.json",
        isBuiltIn = true,
        dialect = ThemeStoreDialect.AZUKI,
        fallbackUrls = listOf(
            "https://raw.githubusercontent.com/aws2286172237-cpu/AzukiReader-Next/main/themes.json",
        ),
        displayHost = "GitHub · AzukiReader-Next",
    )

    val builtInSources: List<ThemeStoreSource> = listOf(
        finasuSource,
        sukisuSource,
        azukiOfficialSource,
    )

    val defaultSource: ThemeStoreSource = sukisuSource

    private val prefs by lazy {
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _sources = MutableStateFlow(loadSources())
    val sources: StateFlow<List<ThemeStoreSource>> = _sources.asStateFlow()

    private val _activeSourceId = MutableStateFlow(
        prefs.getString(KEY_ACTIVE_SOURCE_ID, defaultSource.id)
            ?.takeIf { id -> _sources.value.any { it.id == id } }
            ?: defaultSource.id
    )
    val activeSourceId: StateFlow<String> = _activeSourceId.asStateFlow()

    private val _downloaded = MutableStateFlow(loadDownloaded())
    val downloaded: StateFlow<List<DownloadedThemeRecord>> = _downloaded.asStateFlow()

    private val _activeTheme = MutableStateFlow(loadActiveTheme())
    val activeTheme: StateFlow<ActiveStoreThemeState> = _activeTheme.asStateFlow()

    fun setActiveStoreTheme(
        id: String,
        name: String,
        author: String,
        previewUrl: String,
        videoWallpaperPath: String?,
    ) {
        val next = ActiveStoreThemeState(
            id = id,
            name = name,
            author = author,
            previewUrl = previewUrl,
            videoWallpaperPath = videoWallpaperPath,
            dynamicWallpaperEnabled = _activeTheme.value.dynamicWallpaperEnabled,
        )
        _activeTheme.value = next
        persistActiveTheme(next)
    }

    fun setDynamicWallpaperEnabled(enabled: Boolean) {
        val next = _activeTheme.value.copy(dynamicWallpaperEnabled = enabled)
        _activeTheme.value = next
        persistActiveTheme(next)
    }

    fun clearActiveStoreTheme() {
        val next = ActiveStoreThemeState(dynamicWallpaperEnabled = _activeTheme.value.dynamicWallpaperEnabled)
        _activeTheme.value = next
        persistActiveTheme(next)
    }

    fun activeSource(): ThemeStoreSource {
        val id = _activeSourceId.value
        return _sources.value.firstOrNull { it.id == id } ?: defaultSource
    }

    fun selectSource(id: String) {
        if (_sources.value.none { it.id == id }) return
        _activeSourceId.value = id
        prefs.edit().putString(KEY_ACTIVE_SOURCE_ID, id).apply()
    }

    fun addCustomSource(name: String, rawUrl: String): Result<ThemeStoreSource> = runCatching {
        val url = rawUrl.trim()
        require(url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)) {
            "请填写有效的 HTTPS/HTTP 目录地址"
        }
        val cleanName = name.trim().ifBlank {
            runCatching { URI(url).host }.getOrNull()?.takeIf { it.isNotBlank() } ?: "自定义来源"
        }
        val created = ThemeStoreSource(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            url = url,
            isBuiltIn = false,
            dialect = ThemeStoreDialect.AUTO,
        )
        val next = _sources.value + created
        persistCustomSources(next.filterNot { it.isBuiltIn })
        _sources.value = next
        selectSource(created.id)
        created
    }

    fun deleteCustomSource(id: String) {
        val next = _sources.value.filterNot { !it.isBuiltIn && it.id == id }
        persistCustomSources(next.filterNot { it.isBuiltIn })
        _sources.value = next
        if (_activeSourceId.value == id) {
            selectSource(defaultSource.id)
        }
    }

    suspend fun fetchCatalog(source: ThemeStoreSource): Result<List<ThemeStoreCatalogItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                var lastError: Throwable? = null
                for (catalogUrl in source.allCatalogUrls) {
                    try {
                        val useSukisuAuth = source.dialect == ThemeStoreDialect.SUKISU ||
                            (source.dialect == ThemeStoreDialect.AUTO && catalogUrl.contains("catalog.json", ignoreCase = true))
                        val body = fetchTextWithOptionalSukisuAuth(catalogUrl, useSukisuAuth)
                        if (body.isBlank()) return@runCatching emptyList()
                        val mirrors = if (source.id == sukisuSource.id) sukisuMirrorBases else emptyList()
                        return@runCatching parseCatalog(
                            raw = body,
                            dialect = source.dialect,
                            sourceId = source.id,
                            catalogUrl = catalogUrl,
                            mirrorBases = mirrors,
                        )
                    } catch (e: Throwable) {
                        lastError = e
                    }
                }
                throw (lastError ?: IllegalStateException("加载主题目录失败"))
            }
        }

    private fun fetchTextWithOptionalSukisuAuth(url: String, trySukisuAuth: Boolean): String {
        fun execute(token: String?): Pair<Int, String> {
            val isGithubContentsApi = url.contains("api.github.com/repos/", ignoreCase = true) &&
                url.contains("/contents/", ignoreCase = true)
            val builder = Request.Builder()
                .url(url)
                .header("Accept", if (isGithubContentsApi) "application/vnd.github.raw+json" else "application/json")
                .header("Cache-Control", "no-cache")
                .header("User-Agent", "AzukiReader-ThemeStore/1.0")
            if (!token.isNullOrBlank()) {
                builder.header(SukisuDeviceAccess.TOKEN_HEADER, token)
            }
            okHttpClient.newCall(builder.build()).execute().use { response ->
                val text = response.body.string().trim()
                return response.code to text
            }
        }

        val initialToken = if (trySukisuAuth) SukisuDeviceAccess.ensureToken(url) else null
        val (code, body) = execute(initialToken)
        if (code in 200..299) return body

        if (code == 401 || code == 403) {
            val refreshed = SukisuDeviceAccess.ensureToken(url, forceRefresh = true)
            if (!refreshed.isNullOrBlank()) {
                val (retryCode, retryBody) = execute(refreshed)
                if (retryCode in 200..299) return retryBody
                error("HTTP $retryCode")
            }
        }
        error("HTTP $code")
    }

    suspend fun downloadTheme(
        item: ThemeStoreCatalogItem,
        sourceName: String,
        onProgress: (Float) -> Unit = {},
    ): Result<DownloadedThemeRecord> = withContext(Dispatchers.IO) {
        runCatching {
            val urls = item.allDownloadUrls
            require(urls.isNotEmpty()) { "该主题未提供下载地址" }
            val dir = File(appCtx.filesDir, "theme_store_packages").apply { mkdirs() }
            val safeId = item.id.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { UUID.randomUUID().toString().take(8) }
            val ext = inferPackageExtension(item)
            val target = File(dir, "$safeId.$ext")
            val temp = File(dir, "$safeId.$ext.tmp")

            var lastError: Throwable? = null
            var downloadedOk = false
            for (url in urls) {
                try {
                    downloadSingleUrl(
                        url = url,
                        requiresSukisuToken = item.requiresSukisuToken,
                        expectedSha256 = item.sha256,
                        temp = temp,
                        onProgress = onProgress,
                    )
                    if (target.exists()) target.delete()
                    check(temp.renameTo(target)) { "保存主题包失败" }
                    downloadedOk = true
                    break
                } catch (e: Throwable) {
                    temp.delete()
                    lastError = e
                }
            }
            if (!downloadedOk) {
                throw (lastError ?: IllegalStateException("下载主题包失败"))
            }

            val record = DownloadedThemeRecord(
                id = item.id,
                name = item.name,
                author = item.author,
                version = item.version,
                description = item.description,
                previewUrl = item.previewUrl,
                packagePath = target.absolutePath,
                downloadedAt = System.currentTimeMillis(),
                sourceName = sourceName,
            )
            val next = _downloaded.value.filterNot { it.id == record.id } + record
            persistDownloaded(next)
            _downloaded.value = next
            record
        }
    }

    private fun downloadSingleUrl(
        url: String,
        requiresSukisuToken: Boolean,
        expectedSha256: String,
        temp: File,
        onProgress: (Float) -> Unit,
    ) {
        fun attempt(token: String?): Int {
            val builder = Request.Builder()
                .url(url)
                .header("User-Agent", "AzukiReader-ThemeStore/1.0")
            if (!token.isNullOrBlank()) {
                builder.header(SukisuDeviceAccess.TOKEN_HEADER, token)
            }
            okHttpClient.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) return response.code
                val body = response.body
                val total = body.contentLength()
                val digest = if (expectedSha256.isNotBlank()) MessageDigest.getInstance("SHA-256") else null
                temp.outputStream().use { out ->
                    body.byteStream().use { input ->
                        val buf = ByteArray(16 * 1024)
                        var readTotal = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            digest?.update(buf, 0, n)
                            readTotal += n
                            if (total > 0L) {
                                onProgress((readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                if (digest != null) {
                    val actual = digest.digest().joinToString("") { "%02x".format(it) }
                    require(actual.equals(expectedSha256.trim(), ignoreCase = true)) {
                        "主题包校验失败（SHA-256 不匹配）"
                    }
                }
                return response.code
            }
        }

        val token = if (requiresSukisuToken) SukisuDeviceAccess.ensureToken(url) else null
        val code = attempt(token)
        if (code in 200..299) return
        if (code == 401 || code == 403) {
            val refreshed = SukisuDeviceAccess.ensureToken(url, forceRefresh = true)
            if (!refreshed.isNullOrBlank()) {
                val retryCode = attempt(refreshed)
                if (retryCode in 200..299) return
                error("HTTP $retryCode")
            }
        }
        error("HTTP $code")
    }

    private fun inferPackageExtension(item: ThemeStoreCatalogItem): String {
        val lower = item.downloadUrl.lowercase()
        return when {
            lower.endsWith(".sukisu") || item.requiresSukisuToken -> "sukisu"
            lower.endsWith(".fpt") -> "fpt"
            else -> "zip"
        }
    }

    internal suspend fun applyDownloadedTheme(
        record: DownloadedThemeRecord,
        packageManager: ThemePackageManager,
    ): Result<ThemeApplySummary> {
        val file = File(record.packagePath)
        if (!file.isFile) {
            return Result.failure(IllegalStateException("主题包文件不存在，请重新下载"))
        }
        return ExternalThemePackageAdapter.applyPackageFile(
            context = appCtx,
            file = file,
            themeId = record.id,
            displayName = record.name,
            author = record.author,
            previewUrl = record.previewUrl,
            packageManager = packageManager,
        )
    }

    internal suspend fun importLocalThemeFile(
        context: Context,
        uri: Uri,
        packageManager: ThemePackageManager,
    ): Result<ThemeApplySummary> {
        val displayName = resolveDisplayName(context, uri)
            ?.substringBeforeLast('.')
            ?.takeIf { it.isNotBlank() }
            ?: "本地导入主题"
        return ExternalThemePackageAdapter.applyPackageUri(
            context = context,
            uri = uri,
            displayName = displayName,
            packageManager = packageManager,
        )
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
            ?: uri.lastPathSegment
    }.getOrNull()

    fun deleteDownloaded(id: String) {
        val target = _downloaded.value.firstOrNull { it.id == id }
        target?.packagePath?.let { runCatching { File(it).delete() } }
        val next = _downloaded.value.filterNot { it.id == id }
        persistDownloaded(next)
        _downloaded.value = next
    }

    // ---- Catalog Parsing (FinaSU / SukiSU Nova / AzukiReader) ----

    private fun parseCatalog(
        raw: String,
        dialect: ThemeStoreDialect,
        sourceId: String,
        catalogUrl: String,
        mirrorBases: List<String>,
    ): List<ThemeStoreCatalogItem> {
        val text = raw.removePrefix("\uFEFF").trim()
        val base = catalogUrl.toHttpUrlOrNull() ?: error("目录地址无效")
        val resolvedDialect = when (dialect) {
            ThemeStoreDialect.AUTO -> detectDialect(text)
            else -> dialect
        }
        return when (resolvedDialect) {
            ThemeStoreDialect.FINASU -> parseFinasuCatalog(text, sourceId, base)
            ThemeStoreDialect.SUKISU -> parseSukisuCatalog(text, sourceId, base, mirrorBases)
            ThemeStoreDialect.AZUKI, ThemeStoreDialect.AUTO -> parseAzukiCatalog(text)
        }
    }

    private fun detectDialect(text: String): ThemeStoreDialect {
        if (text.startsWith("[")) return ThemeStoreDialect.FINASU
        if (text.startsWith("{")) {
            val obj = JSONObject(text)
            if (obj.has("schema") && obj.optJSONArray("themes") != null) {
                return ThemeStoreDialect.SUKISU
            }
        }
        return ThemeStoreDialect.AZUKI
    }

    private fun parseFinasuCatalog(raw: String, sourceId: String, base: HttpUrl): List<ThemeStoreCatalogItem> {
        val array = if (raw.startsWith("[")) {
            JSONArray(raw)
        } else {
            JSONObject(raw).optJSONArray("themes") ?: JSONArray()
        }
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                if (isRestricted(obj)) continue
                val id = obj.optString("id").ifBlank { "${sourceId}_$i" }
                val name = obj.optString("name").trim().ifBlank { continue }
                fun resolveUrl(value: String?): String? {
                    val trimmed = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
                    val resolved = base.resolve(trimmed) ?: return null
                    val normalized = rewriteFinasuHttp(resolved)
                    return normalized.toString()
                }
                val primary = resolveUrl(obj.optString("download_url").ifBlank { obj.optString("downloadUrl") })
                val mirrors = buildList {
                    val arr = obj.optJSONArray("download_mirrors") ?: obj.optJSONArray("downloadMirrors")
                    if (arr != null) {
                        for (j in 0 until arr.length()) {
                            resolveUrl(arr.optString(j))?.let(::add)
                        }
                    }
                }
                val allUrls = (listOfNotNull(primary) + mirrors).distinct()
                if (allUrls.isEmpty()) continue
                val sha = obj.optString("download_sha256").trim()
                    .takeIf { it.matches(sha256Pattern) }?.lowercase().orEmpty()
                val preview = resolveUrl(obj.optString("preview_url").ifBlank { obj.optString("previewUrl") }).orEmpty()
                val tags = buildList {
                    val type = obj.optString("type").trim()
                    if (type.isNotBlank()) add(type)
                    val src = obj.optString("source").trim()
                    if (src.isNotBlank()) add(src)
                }
                add(
                    ThemeStoreCatalogItem(
                        id = "${sourceId}_$id",
                        name = name,
                        author = obj.optString("author").trim().ifBlank { "FinaSU 作者" },
                        description = obj.optString("description").trim(),
                        version = obj.optString("version").trim().ifBlank { "1.0" },
                        previewUrl = preview,
                        downloadUrl = allUrls.first(),
                        downloadMirrors = allUrls.drop(1),
                        sha256 = sha,
                        tags = tags,
                        category = "adaptive",
                        requiresSukisuToken = false,
                        isAdaptive = false,
                        isDynamic = false,
                    )
                )
            }
        }
    }

    private fun parseSukisuCatalog(
        raw: String,
        sourceId: String,
        base: HttpUrl,
        mirrorBases: List<String>,
    ): List<ThemeStoreCatalogItem> {
        val root = JSONObject(raw)
        if (root.optBoolean("maintenance", false)) {
            val msg = root.optString("message").ifBlank { "SukiSU 主题商店正在维护" }
            error(msg)
        }
        val array = root.optJSONArray("themes") ?: JSONArray()
        val mirrors = mirrorBases.mapNotNull { it.toHttpUrlOrNull() }
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                if (isRestricted(obj)) continue
                val formatVersion = obj.optInt("formatVersion", 1)
                if (formatVersion !in 1..6) continue
                val id = obj.optString("id").trim().ifBlank { continue }
                val name = obj.optString("name").trim().ifBlank { continue }
                val path = obj.optString("path").trim().ifBlank { continue }
                val primary = resolveSameOrigin(base, path) ?: continue
                val sha = obj.optString("sha256").trim()
                    .takeIf { it.matches(sha256Pattern) }?.lowercase().orEmpty()
                val alternates = if (mirrors.any { sameOrigin(it, base) }) {
                    mirrors.filterNot { sameOrigin(it, base) }.mapNotNull { m -> resolveSameOrigin(m, path) }
                } else {
                    emptyList()
                }
                val preview = obj.optString("previewPath").trim()
                    .takeIf { it.isNotEmpty() }
                    ?.let { resolveSameOrigin(base, it) }
                    .orEmpty()
                val tags = buildList {
                    val tArr = obj.optJSONArray("tags")
                    if (tArr != null) {
                        for (j in 0 until tArr.length()) {
                            tArr.optString(j).trim().takeIf { it.isNotEmpty() }?.let(::add)
                        }
                    }
                }
                val adaptive = obj.optBoolean("adaptive", false)
                val dynamic = obj.optBoolean("dynamic", false)
                val category = when {
                    dynamic -> "dynamic"
                    adaptive -> "adaptive"
                    else -> "general"
                }
                add(
                    ThemeStoreCatalogItem(
                        id = "${sourceId}_$id",
                        name = name,
                        author = obj.optString("author").trim().ifBlank { "SukiSU 作者" },
                        description = obj.optString("description").trim(),
                        version = obj.optString("version").trim().ifBlank { "1.0" },
                        previewUrl = preview,
                        downloadUrl = primary,
                        downloadMirrors = alternates,
                        sha256 = sha,
                        tags = tags,
                        category = category,
                        requiresSukisuToken = true,
                        isAdaptive = adaptive,
                        isDynamic = dynamic,
                    )
                )
            }
        }
    }

    private fun parseAzukiCatalog(raw: String): List<ThemeStoreCatalogItem> {
        val array = when {
            raw.startsWith("[") -> JSONArray(raw)
            raw.startsWith("{") -> {
                val obj = JSONObject(raw)
                obj.optJSONArray("themes")
                    ?: obj.optJSONArray("items")
                    ?: obj.optJSONArray("data")
                    ?: JSONArray()
            }
            else -> JSONArray()
        }
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                if (isRestricted(obj)) continue
                val id = obj.optString("id").ifBlank { "theme_$i" }
                val name = obj.optString("name").ifBlank { obj.optString("title", "未命名主题") }
                val downloadUrl = obj.optString("downloadUrl")
                    .ifBlank { obj.optString("download_url") }
                    .ifBlank { obj.optString("url") }
                val mirrors = buildList {
                    val mArr = obj.optJSONArray("downloadMirrors") ?: obj.optJSONArray("download_mirrors")
                    if (mArr != null) {
                        for (j in 0 until mArr.length()) {
                            mArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }
                if (downloadUrl.isBlank() && mirrors.isEmpty()) continue
                val tags = buildList {
                    val tArr = obj.optJSONArray("tags")
                    if (tArr != null) {
                        for (j in 0 until tArr.length()) {
                            tArr.optString(j).takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                }
                val category = obj.optString("category")
                    .ifBlank { obj.optString("mode") }
                    .ifBlank {
                        when {
                            tags.any { it.contains("墨水", true) || it.contains("eink", true) } -> "eink"
                            tags.any { it.contains("动态", true) || it.contains("dynamic", true) } -> "dynamic"
                            else -> "adaptive"
                        }
                    }
                val isDynamic = category.equals("dynamic", ignoreCase = true) ||
                    tags.any { it.contains("动态", true) || it.contains("dynamic", true) }
                val isAdaptive = category.equals("adaptive", ignoreCase = true)
                add(
                    ThemeStoreCatalogItem(
                        id = id,
                        name = name,
                        author = obj.optString("author", "社区作者"),
                        description = obj.optString("description"),
                        version = obj.optString("version", "1.0"),
                        previewUrl = obj.optString("previewUrl").ifBlank { obj.optString("preview_url") },
                        downloadUrl = downloadUrl,
                        downloadMirrors = mirrors,
                        sha256 = obj.optString("sha256").ifBlank { obj.optString("download_sha256") },
                        tags = tags,
                        category = category,
                        requiresSukisuToken = false,
                        isAdaptive = isAdaptive,
                        isDynamic = isDynamic,
                    )
                )
            }
        }
    }

    private fun isRestricted(obj: JSONObject): Boolean {
        if (obj.optBoolean("r18", false)) return true
        val tArr = obj.optJSONArray("tags") ?: return false
        for (i in 0 until tArr.length()) {
            val tag = tArr.optString(i).trim().lowercase()
            if (tag in r18Tags) return true
        }
        return false
    }

    private fun rewriteFinasuHttp(url: HttpUrl): HttpUrl {
        if (url.scheme != "http") return url
        val host = url.host.lowercase()
        if (host != FINASU_HOST && !host.endsWith(".$FINASU_HOST")) return url
        return url.newBuilder().scheme("https").port(if (url.port == 80) 443 else url.port).build()
    }

    private fun resolveSameOrigin(base: HttpUrl, path: String): String? {
        val resolved = base.resolve(path) ?: return null
        if (!resolved.isHttps || !sameOrigin(resolved, base)) return null
        return resolved.toString()
    }

    private fun sameOrigin(a: HttpUrl, b: HttpUrl): Boolean =
        a.scheme == b.scheme && a.host.equals(b.host, ignoreCase = true) && a.port == b.port

    private fun loadSources(): List<ThemeStoreSource> {
        val raw = prefs.getString(KEY_CUSTOM_SOURCES, null).orEmpty()
        val customs = if (raw.isBlank()) {
            emptyList()
        } else {
            runCatching {
                val arr = JSONArray(raw)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val url = o.optString("url")
                        if (url.isBlank()) continue
                        add(
                            ThemeStoreSource(
                                id = o.optString("id").ifBlank { "custom_$i" },
                                name = o.optString("name", "自定义来源"),
                                url = url,
                                isBuiltIn = false,
                                dialect = ThemeStoreDialect.AUTO,
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
        return builtInSources + customs
    }

    private fun persistCustomSources(list: List<ThemeStoreSource>) {
        val arr = JSONArray()
        list.forEach { src ->
            arr.put(
                JSONObject().apply {
                    put("id", src.id)
                    put("name", src.name)
                    put("url", src.url)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_SOURCES, arr.toString()).apply()
    }

    private fun loadDownloaded(): List<DownloadedThemeRecord> {
        val raw = prefs.getString(KEY_DOWNLOADED_THEMES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val path = o.optString("packagePath")
                    if (path.isBlank() || !File(path).isFile) continue
                    add(
                        DownloadedThemeRecord(
                            id = o.optString("id"),
                            name = o.optString("name", "已下载主题"),
                            author = o.optString("author"),
                            version = o.optString("version", "1.0"),
                            description = o.optString("description"),
                            previewUrl = o.optString("previewUrl"),
                            packagePath = path,
                            downloadedAt = o.optLong("downloadedAt"),
                            sourceName = o.optString("sourceName"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistDownloaded(list: List<DownloadedThemeRecord>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("author", item.author)
                    put("version", item.version)
                    put("description", item.description)
                    put("previewUrl", item.previewUrl)
                    put("packagePath", item.packagePath)
                    put("downloadedAt", item.downloadedAt)
                    put("sourceName", item.sourceName)
                }
            )
        }
        prefs.edit().putString(KEY_DOWNLOADED_THEMES, arr.toString()).apply()
    }

    private fun loadActiveTheme(): ActiveStoreThemeState {
        val raw = prefs.getString(KEY_ACTIVE_THEME_JSON, null).orEmpty()
        if (raw.isBlank()) return ActiveStoreThemeState()
        return runCatching {
            val o = JSONObject(raw)
            val videoPath = o.optString("videoWallpaperPath").takeIf { it.isNotBlank() && File(it).isFile }
            ActiveStoreThemeState(
                id = o.optString("id"),
                name = o.optString("name"),
                author = o.optString("author"),
                previewUrl = o.optString("previewUrl"),
                videoWallpaperPath = videoPath,
                dynamicWallpaperEnabled = o.optBoolean("dynamicWallpaperEnabled", true),
            )
        }.getOrDefault(ActiveStoreThemeState())
    }

    private fun persistActiveTheme(state: ActiveStoreThemeState) {
        val json = JSONObject().apply {
            put("id", state.id)
            put("name", state.name)
            put("author", state.author)
            put("previewUrl", state.previewUrl)
            put("videoWallpaperPath", state.videoWallpaperPath.orEmpty())
            put("dynamicWallpaperEnabled", state.dynamicWallpaperEnabled)
        }.toString()
        prefs.edit().putString(KEY_ACTIVE_THEME_JSON, json).apply()
    }
}
