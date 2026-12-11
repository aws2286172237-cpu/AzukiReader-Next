package io.legado.app.ai.illustration

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 阅读页 AI 插图控制器：
 * - 跟踪翻页计数并按设定间隔（默认每阅读 10 页）异步触发插图生成；
 * - 支持手动触发与强制重新生成；
 * - 管理当前页缓存检索、相册保存与缓存清理，全程不阻塞翻页与主线程。
 */
class AiIllustrationController(
    context: Context,
    private val scope: CoroutineScope,
    private val store: AiIllustrationStore = AiIllustrationStore.getInstance(context),
) {
    private val appContext = context.applicationContext

    val config: StateFlow<AiIllustrationConfig> = store.config

    private val _uiState = MutableStateFlow(
        AiIllustrationUiState(cacheStats = store.cacheStats())
    )
    val uiState: StateFlow<AiIllustrationUiState> = _uiState.asStateFlow()

    private var activeBookName: String = ""
    private var activeChapterTitle: String = ""
    private var activePageText: String = ""
    private var activeBookUrl: String = ""
    private var pagesReadSinceLastTrigger: Int = 0
    private var lastVisitedKey: AiIllustrationPageKey? = null
    private var generationJob: Job? = null

    fun onPageChanged(
        bookUrl: String,
        bookName: String,
        chapterIndex: Int,
        pageIndex: Int,
        chapterTitle: String,
        pageText: String,
    ) {
        if (bookUrl.isBlank()) return
        val key = AiIllustrationPageKey(bookUrl, chapterIndex, pageIndex)
        val bookChanged = activeBookUrl != bookUrl
        activeBookUrl = bookUrl
        activeBookName = bookName
        activeChapterTitle = chapterTitle
        activePageText = pageText

        if (bookChanged) {
            pagesReadSinceLastTrigger = 0
            lastVisitedKey = null
        }

        val cached = store.findCachedFile(key)
        val charLock = if (bookChanged || _uiState.value.bookCharacterLock.isEmpty()) {
            store.getCharacterLock(bookUrl)
        } else {
            _uiState.value.bookCharacterLock
        }

        val isNewPage = lastVisitedKey != key
        lastVisitedKey = key

        _uiState.update { prev ->
            prev.copy(
                currentKey = key,
                currentImageFile = cached,
                hasNewReadyBadge = if (prev.currentKey != key) false else prev.hasNewReadyBadge,
                bookCharacterLock = charLock,
                lastError = if (prev.currentKey != key) null else prev.lastError,
            )
        }

        if (!isNewPage) return

        val cfg = store.config.value
        if (!cfg.enabled || cfg.autoIntervalPages <= 0) return
        if (pageText.trim().length < 24) return

        pagesReadSinceLastTrigger++
        if (pagesReadSinceLastTrigger >= cfg.autoIntervalPages) {
            pagesReadSinceLastTrigger = 0
            if (cached == null) {
                triggerGeneration(key = key, forceRegenerate = false)
            }
        }
    }

    fun generateForCurrentPage(forceRegenerate: Boolean = false) {
        val key = _uiState.value.currentKey ?: return
        triggerGeneration(key = key, forceRegenerate = forceRegenerate)
    }

    private fun triggerGeneration(key: AiIllustrationPageKey, forceRegenerate: Boolean) {
        if (!forceRegenerate) {
            val existing = store.findCachedFile(key)
            if (existing != null) {
                _uiState.update {
                    it.copy(
                        currentImageFile = existing,
                        hasNewReadyBadge = false,
                        lastError = null,
                    )
                }
                return
            }
        }
        val textSnapshot = activePageText
        if (textSnapshot.isBlank()) {
            _uiState.update { it.copy(lastError = "当前页正文为空，无法生成插图") }
            return
        }
        val request = AiIllustrationRequest(
            key = key,
            bookName = activeBookName,
            chapterTitle = activeChapterTitle,
            pageText = textSnapshot,
            characterLock = store.getCharacterLock(key.bookUrl),
            config = store.config.value,
        )
        generationJob?.cancel()
        generationJob = scope.launch {
            _uiState.update {
                it.copy(
                    isGenerating = true,
                    generatingKey = key,
                    lastError = null,
                )
            }
            try {
                val bytes = AiIllustrationClient.generateImageBytes(request)
                val savedFile = withContext(Dispatchers.IO) {
                    store.saveImageBytes(key, bytes)
                }
                val stats = withContext(Dispatchers.IO) { store.cacheStats() }
                _uiState.update { state ->
                    val matchesCurrent = state.currentKey == key
                    state.copy(
                        isGenerating = false,
                        generatingKey = null,
                        currentImageFile = if (matchesCurrent) savedFile else state.currentImageFile,
                        imageRevision = state.imageRevision + 1L,
                        hasNewReadyBadge = matchesCurrent,
                        lastError = null,
                        cacheStats = stats,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        generatingKey = null,
                        lastError = e.message ?: "生成插图失败",
                    )
                }
            }
        }
    }

    fun markBadgeViewed() {
        _uiState.update { it.copy(hasNewReadyBadge = false) }
    }

    fun updateConfig(transform: (AiIllustrationConfig) -> AiIllustrationConfig) {
        store.updateConfig(transform)
    }

    fun saveCharacterLock(description: String) {
        val url = activeBookUrl.ifBlank { _uiState.value.currentKey?.bookUrl.orEmpty() }
        if (url.isBlank()) return
        store.setCharacterLock(url, description)
        _uiState.update { it.copy(bookCharacterLock = description.trim()) }
    }

    fun clearCache() {
        scope.launch {
            withContext(Dispatchers.IO) { store.clearCache() }
            val stats = withContext(Dispatchers.IO) { store.cacheStats() }
            _uiState.update {
                it.copy(
                    currentImageFile = null,
                    hasNewReadyBadge = false,
                    cacheStats = stats,
                )
            }
        }
    }

    fun refreshCacheStats() {
        scope.launch {
            val stats = withContext(Dispatchers.IO) { store.cacheStats() }
            _uiState.update { it.copy(cacheStats = stats) }
        }
    }

    /** 保存插图到系统相册 (`Pictures/AzukiReader`)，兼容 Android 8~16+ 无需申请存储权限。 */
    suspend fun saveCurrentImageToGallery(file: File): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = "AzukiReader_AI_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/AzukiReader",
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = appContext.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("无法创建相册文件")
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            } ?: error("写入相册失败")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            }
            displayName
        }
    }

    fun cancel() {
        generationJob?.cancel()
    }
}
