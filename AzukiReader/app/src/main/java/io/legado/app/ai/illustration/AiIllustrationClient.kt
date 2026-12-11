package io.legado.app.ai.illustration

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * AI 插图双后端生图客户端（全程在 [Dispatchers.IO] 执行）。
 *
 * 1. 默认免 Key 免费模式：Pollinations.ai (`flux` 模型，`768x1024`，`nologo=true`)；
 * 2. 自定义 OpenAI 兼容 `/v1/images/generations` 接口（同时兼容 `b64_json` 与 `url` 响应）。
 */
object AiIllustrationClient {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    /**
     * 结合画风、按书角色外貌锁定设定与当前页截取上下文构造插图 Prompt。
     */
    fun buildPrompt(request: AiIllustrationRequest): String {
        val cleanSnippet = request.pageText
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(360)
        val parts = buildList {
            add(request.config.style.promptDirective)
            if (request.characterLock.isNotBlank()) {
                add("Consistent character appearance: ${request.characterLock.trim().take(240)}")
            }
            val sceneHint = buildString {
                if (request.bookName.isNotBlank()) append("Novel: ${request.bookName}. ")
                if (request.chapterTitle.isNotBlank()) append("Chapter: ${request.chapterTitle}. ")
                if (cleanSnippet.isNotBlank()) append("Scene: $cleanSnippet")
            }.trim()
            if (sceneHint.isNotBlank()) {
                add(sceneHint)
            }
            add("Vertical portrait book illustration, 3:4 aspect ratio, no letters or subtitles")
        }
        return parts.joinToString(". ")
    }

    suspend fun generateImageBytes(request: AiIllustrationRequest): ByteArray = withContext(Dispatchers.IO) {
        val prompt = buildPrompt(request)
        when (request.config.backend) {
            AiIllustrationBackend.POLLINATIONS -> fetchFromPollinations(prompt, request.key.hashCode())
            AiIllustrationBackend.OPENAI_COMPAT -> fetchFromOpenAiCompat(prompt, request.config)
        }
    }

    private fun fetchFromPollinations(prompt: String, seed: Int): ByteArray {
        val encodedPrompt = URLEncoder.encode(prompt, "UTF-8").replace("+", "%20")
        val positiveSeed = (seed and 0x7FFFFFFF).coerceAtLeast(1)
        val url = "https://image.pollinations.ai/prompt/$encodedPrompt" +
            "?width=768&height=1024&model=flux&nologo=true&seed=$positiveSeed"
        val httpReq = Request.Builder()
            .url(url)
            .header("Accept", "image/*")
            .header("User-Agent", "AzukiReader/1.0")
            .get()
            .build()
        httpClient.newCall(httpReq).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Pollinations 生图失败 (HTTP ${response.code})")
            }
            val body = response.body ?: throw IOException("生图响应体为空")
            val contentType = response.header("Content-Type").orEmpty()
            val bytes = body.bytes()
            if (bytes.size < 1024 || (contentType.isNotEmpty() && !contentType.startsWith("image/", ignoreCase = true))) {
                throw IOException("Pollinations 返回的不是有效图片")
            }
            return bytes
        }
    }

    private fun fetchFromOpenAiCompat(prompt: String, config: AiIllustrationConfig): ByteArray {
        val apiKey = config.openAiApiKey.trim()
        if (apiKey.isEmpty()) {
            throw IllegalStateException("请先在 AI 插图设置中填写 API Key")
        }
        val endpoint = resolveOpenAiGenerationsEndpoint(config.openAiBaseUrl)
        val model = config.openAiModel.trim().ifBlank { "gpt-image-1" }
        val payload = JSONObject().apply {
            put("model", model)
            put("prompt", prompt)
            put("n", 1)
            put("size", "768x1024")
        }
        val httpReq = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        httpClient.newCall(httpReq).execute().use { response ->
            val rawText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(rawText).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                throw IOException(
                    if (errMsg.isNotBlank()) "接口报错 (${response.code}): $errMsg"
                    else "自定义生图接口失败 (HTTP ${response.code})"
                )
            }
            val root = JSONObject(rawText)
            val dataArray = root.optJSONArray("data")
            val first = dataArray?.optJSONObject(0)
                ?: throw IOException("接口响应缺少 data[0] 字段")
            val b64 = first.optString("b64_json", "")
            if (b64.isNotBlank()) {
                return Base64.decode(b64, Base64.DEFAULT)
            }
            val imageUrl = first.optString("url", "")
            if (imageUrl.isNotBlank()) {
                return downloadUrlBytes(imageUrl)
            }
            throw IOException("接口未返回 b64_json 或 url")
        }
    }

    private fun downloadUrlBytes(url: String): ByteArray {
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("下载生成图片失败 (HTTP ${resp.code})")
            }
            return resp.body?.bytes()?.takeIf { it.size >= 512 }
                ?: throw IOException("下载的图片内容为空")
        }
    }

    internal fun resolveOpenAiGenerationsEndpoint(rawBaseUrl: String): String {
        val trimmed = rawBaseUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return "https://api.openai.com/v1/images/generations"
        return when {
            trimmed.endsWith("/images/generations", ignoreCase = true) -> trimmed
            trimmed.endsWith("/v1", ignoreCase = true) -> "$trimmed/images/generations"
            else -> "$trimmed/v1/images/generations"
        }
    }
}
