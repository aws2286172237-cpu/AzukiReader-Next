package io.legado.app.ai.illustration

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.security.MessageDigest

/**
 * AI 插图独立配置、按书角色外貌锁定与本地磁盘缓存仓库。
 *
 * 缓存按 `bookUrl + chapterIndex + pageIndex` 哈希落盘在应用 `cacheDir/ai_illustrations/` 下。
 */
class AiIllustrationStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val cacheDir: File = File(appContext.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<AiIllustrationConfig> = _config.asStateFlow()

    private fun loadConfig(): AiIllustrationConfig = AiIllustrationConfig(
        enabled = prefs.getBoolean(KEY_ENABLED, false),
        autoIntervalPages = prefs.getInt(KEY_AUTO_INTERVAL, 10).takeIf { it in ALLOWED_INTERVALS } ?: 10,
        backend = AiIllustrationBackend.fromId(prefs.getString(KEY_BACKEND, null)),
        style = AiIllustrationStyle.fromId(prefs.getString(KEY_STYLE, null)),
        openAiBaseUrl = prefs.getString(KEY_OPENAI_BASE_URL, "https://api.openai.com").orEmpty()
            .ifBlank { "https://api.openai.com" },
        openAiApiKey = prefs.getString(KEY_OPENAI_API_KEY, "").orEmpty(),
        openAiModel = prefs.getString(KEY_OPENAI_MODEL, "gpt-image-1").orEmpty()
            .ifBlank { "gpt-image-1" },
    )

    fun updateConfig(transform: (AiIllustrationConfig) -> AiIllustrationConfig) {
        val updated = transform(_config.value)
        prefs.edit()
            .putBoolean(KEY_ENABLED, updated.enabled)
            .putInt(KEY_AUTO_INTERVAL, updated.autoIntervalPages)
            .putString(KEY_BACKEND, updated.backend.id)
            .putString(KEY_STYLE, updated.style.id)
            .putString(KEY_OPENAI_BASE_URL, updated.openAiBaseUrl.trim())
            .putString(KEY_OPENAI_API_KEY, updated.openAiApiKey.trim())
            .putString(KEY_OPENAI_MODEL, updated.openAiModel.trim())
            .apply()
        _config.value = updated
    }

    /** 读取指定书籍的角色外貌锁定设定。 */
    fun getCharacterLock(bookUrl: String): String {
        if (bookUrl.isBlank()) return ""
        return prefs.getString(characterLockKey(bookUrl), "").orEmpty()
    }

    /** 保存指定书籍的角色外貌锁定设定。 */
    fun setCharacterLock(bookUrl: String, description: String) {
        if (bookUrl.isBlank()) return
        val trimmed = description.trim()
        prefs.edit().apply {
            if (trimmed.isEmpty()) remove(characterLockKey(bookUrl))
            else putString(characterLockKey(bookUrl), trimmed)
        }.apply()
    }

    /** 获取指定页对应的本地缓存文件（存在且非空才返回）。 */
    fun findCachedFile(key: AiIllustrationPageKey): File? {
        val file = cacheFileFor(key)
        return file.takeIf { it.isFile && it.length() > 0L }
    }

    /** 原子写入缓存图片，避免半截文件。 */
    fun saveImageBytes(key: AiIllustrationPageKey, bytes: ByteArray): File {
        if (!cacheDir.exists()) cacheDir.mkdirs()
        val target = cacheFileFor(key)
        val tmp = File(cacheDir, "${target.name}.tmp")
        tmp.writeBytes(bytes)
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            target.writeBytes(bytes)
            tmp.delete()
        }
        return target
    }

    fun cacheStats(): AiIllustrationCacheStats {
        val files = cacheDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: emptyList()
        return AiIllustrationCacheStats(
            fileCount = files.size,
            totalBytes = files.sumOf { it.length() },
        )
    }

    fun clearCache() {
        cacheDir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    private fun cacheFileFor(key: AiIllustrationPageKey): File {
        val bookHash = sha256Short(key.bookUrl)
        return File(cacheDir, "${bookHash}_c${key.chapterIndex}_p${key.pageIndex}.png")
    }

    private fun characterLockKey(bookUrl: String): String = "char_lock_${sha256Short(bookUrl)}"

    private fun sha256Short(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    companion object {
        val ALLOWED_INTERVALS = listOf(0, 5, 10, 15, 20)

        private const val PREFS_NAME = "ai_illustration_prefs"
        private const val CACHE_DIR_NAME = "ai_illustrations"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_AUTO_INTERVAL = "auto_interval_pages"
        private const val KEY_BACKEND = "backend"
        private const val KEY_STYLE = "style"
        private const val KEY_OPENAI_BASE_URL = "openai_base_url"
        private const val KEY_OPENAI_API_KEY = "openai_api_key"
        private const val KEY_OPENAI_MODEL = "openai_model"

        @Volatile
        private var instance: AiIllustrationStore? = null

        fun getInstance(context: Context): AiIllustrationStore =
            instance ?: synchronized(this) {
                instance ?: AiIllustrationStore(context).also { instance = it }
            }
    }
}
