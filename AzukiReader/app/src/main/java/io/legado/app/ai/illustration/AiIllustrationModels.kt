package io.legado.app.ai.illustration

import java.io.File

/**
 * AI 插图生成后端类型。
 */
enum class AiIllustrationBackend(val id: String, val displayName: String) {
    /** 默认免 Key 免费模式：Pollinations.ai */
    POLLINATIONS("pollinations", "免费模式 (Pollinations.ai)"),

    /** 自定义 OpenAI 兼容 /v1/images/generations 接口 */
    OPENAI_COMPAT("openai_compat", "自定义 OpenAI 兼容接口");

    companion object {
        fun fromId(id: String?): AiIllustrationBackend =
            entries.firstOrNull { it.id == id } ?: POLLINATIONS
    }
}

/**
 * 内置 5 种插图画风及其生图提示词模板。
 */
enum class AiIllustrationStyle(
    val id: String,
    val displayName: String,
    val promptDirective: String,
) {
    LIGHT_NOVEL(
        id = "light_novel",
        displayName = "日系轻小说插画",
        promptDirective = "Japanese light novel illustration, delicate anime aesthetics, expressive lighting, clean linework, rich atmospheric background, high detail, masterpiece, no text, no watermark",
    ),
    ANIME_IMPASTO(
        id = "anime_impasto",
        displayName = "动漫厚涂",
        promptDirective = "anime impasto digital painting, painterly brushstrokes, cinematic volumetric lighting, vivid color harmony, semi-realistic anime illustration, highly detailed, no text, no watermark",
    ),
    MANGA_HALFTONE(
        id = "manga_halftone",
        displayName = "黑白网点漫画",
        promptDirective = "Japanese black and white manga page illustration, crisp ink lineart, screentone halftone shading, dramatic panel composition, expressive contrast, no speech bubbles, no text",
    ),
    CHINESE_INK(
        id = "chinese_ink",
        displayName = "水墨古风",
        promptDirective = "traditional Chinese ink wash painting illustration, xianxia gufeng aesthetic, flowing brush ink, mist and ethereal mountain atmosphere, subtle mineral pigments, poetic composition, no text, no calligraphy",
    ),
    FANTASY_REALISTIC(
        id = "fantasy_realistic",
        displayName = "奇幻写实",
        promptDirective = "epic fantasy concept art, semi-realistic cinematic digital painting, dramatic lighting, intricate textures and environment depth, atmospheric composition, ultra detailed, no text, no watermark",
    );

    companion object {
        fun fromId(id: String?): AiIllustrationStyle =
            entries.firstOrNull { it.id == id } ?: LIGHT_NOVEL
    }
}

/**
 * AI 插图全局配置（不含按书存储的角色外貌设定）。
 */
data class AiIllustrationConfig(
    val enabled: Boolean = false,
    /** 自动触发页数间隔：0 表示仅手动，支持 0 / 5 / 10 / 15 / 20，默认每阅读 10 页自动生成。 */
    val autoIntervalPages: Int = 10,
    val backend: AiIllustrationBackend = AiIllustrationBackend.POLLINATIONS,
    val style: AiIllustrationStyle = AiIllustrationStyle.LIGHT_NOVEL,
    val openAiBaseUrl: String = "https://api.openai.com",
    val openAiApiKey: String = "",
    val openAiModel: String = "gpt-image-1",
)

/**
 * 缓存与页面定位键：按 bookUrl + chapterIndex + pageIndex 唯一标识。
 */
data class AiIllustrationPageKey(
    val bookUrl: String,
    val chapterIndex: Int,
    val pageIndex: Int,
)

/**
 * 单次插图生成请求上下文。
 */
data class AiIllustrationRequest(
    val key: AiIllustrationPageKey,
    val bookName: String,
    val chapterTitle: String,
    val pageText: String,
    val characterLock: String,
    val config: AiIllustrationConfig,
)

/**
 * 缓存统计信息。
 */
data class AiIllustrationCacheStats(
    val fileCount: Int = 0,
    val totalBytes: Long = 0L,
)

/**
 * 阅读页 AI 插图运行时 UI 状态。
 */
data class AiIllustrationUiState(
    val currentKey: AiIllustrationPageKey? = null,
    val currentImageFile: File? = null,
    val imageRevision: Long = 0L,
    val isGenerating: Boolean = false,
    val generatingKey: AiIllustrationPageKey? = null,
    val hasNewReadyBadge: Boolean = false,
    val lastError: String? = null,
    val bookCharacterLock: String = "",
    val cacheStats: AiIllustrationCacheStats = AiIllustrationCacheStats(),
)
