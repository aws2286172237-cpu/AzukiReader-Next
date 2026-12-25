package io.legado.app.help.coil

import android.util.Base64
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.network.httpHeaders
import coil3.request.Options
import io.legado.app.data.appDb
import io.legado.app.help.glide.progress.ProgressUrlTag
import io.legado.app.utils.ImageUtils
import io.legado.app.utils.isWifiConnect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Buffer
import splitties.init.appCtx
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class CoverFetcher(
    private val url: String,
    private val options: Options,
    private val callFactory: Call.Factory,
    private val loadOnlyWifi: Boolean,
) : Fetcher {

    companion object {
        /** Tag applied to cover requests so [cacheControlInterceptor] can identify them. */
        val COVER_REQUEST_TAG = Unit

        private const val FAIL_CACHE_TTL_MS = 15 * 1000L // 15 seconds transient cooldown

        /** URL -> failure timestamp. Prevents infinite retries for permanently broken URLs. */
        private val failCache = ConcurrentHashMap<String, Long>()

        fun isFailed(url: String): Boolean {
            val ts = failCache[url] ?: return false
            if (System.currentTimeMillis() - ts > FAIL_CACHE_TTL_MS) {
                failCache.remove(url)
                return false
            }
            return true
        }

        fun markFailed(url: String) {
            failCache[url] = System.currentTimeMillis()
        }

        fun clearFailure(url: String) {
            failCache.remove(url)
        }

        fun clearFailCache() {
            failCache.clear()
        }

        private const val DEFAULT_ACCEPT = "image/avif,image/webp,image/apng,image/*,*/*;q=0.8"

        private fun sanitizeUrlForOkHttp(raw: String): String {
            val clean = raw.replace("\r", "").replace("\n", "").trim()
            if (clean.toHttpUrlOrNull() != null) return clean
            val encodedSpaces = clean.replace(" ", "%20")
            if (encodedSpaces.toHttpUrlOrNull() != null) return encodedSpaces
            val hashIndex = encodedSpaces.indexOf('#')
            if (hashIndex > 0) {
                val withoutFragment = encodedSpaces.substring(0, hashIndex)
                if (withoutFragment.toHttpUrlOrNull() != null) return withoutFragment
            }
            return encodedSpaces
        }

        /**
         * 从书源 key（可能带有 `#中文备注`）或封面 URL 提取合法 ASCII `scheme://host[:port]/`，
         * 避免直接把含中文的 sourceKey 塞进 OkHttp Referer 触发 IllegalArgumentException。
         */
        private fun sanitizeAsciiOrigin(rawUrl: String?): String? {
            val clean = rawUrl?.replace("\r", "")?.replace("\n", "")?.trim().orEmpty()
            if (clean.isEmpty()) return null
            val withoutFragment = clean.substringBefore('#')
            val httpUrl = withoutFragment.toHttpUrlOrNull() ?: return null
            val defaultPort = HttpUrl.defaultPort(httpUrl.scheme)
            val portSuffix = if (httpUrl.port != defaultPort) ":${httpUrl.port}" else ""
            return "${httpUrl.scheme}://${httpUrl.host}$portSuffix/"
        }

        private fun buildSafeHeaders(headers: Map<String, String>?): Headers {
            val builder = Headers.Builder()
            headers?.forEach { (rawKey, rawVal) ->
                val key = rawKey.trim()
                if (key.isEmpty() || key.any { it <= ' ' || it.code >= 0x7f || it == ':' }) {
                    return@forEach
                }
                val value = rawVal.replace("\r", "").replace("\n", "").trim()
                runCatching {
                    builder.addUnsafeNonAscii(key, value)
                }.onFailure {
                    val asciiSafe = value.filter { it == '\t' || (it >= ' ' && it.code <= 0x7e) }
                    runCatching { builder.add(key, asciiSafe) }
                }
            }
            return builder.build()
        }

        private fun asciiMatch(bytes: ByteArray, offset: Int, token: String): Boolean {
            if (offset < 0 || offset + token.length > bytes.size) return false
            for (i in token.indices) {
                if (bytes[offset + i] != token[i].code.toByte()) return false
            }
            return true
        }

        private fun hasImageMagic(bytes: ByteArray): Boolean {
            val jpeg = bytes.size >= 3 &&
                bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
            val png = bytes.size >= 4 &&
                bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
                bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
            val gif = bytes.size >= 4 && asciiMatch(bytes, 0, "GIF8")
            val webp = bytes.size >= 12 && asciiMatch(bytes, 0, "RIFF") && asciiMatch(bytes, 8, "WEBP")
            val bmp = bytes.size >= 2 && asciiMatch(bytes, 0, "BM")
            val isobmff = bytes.size >= 8 && asciiMatch(bytes, 4, "ftyp")
            val ico = bytes.size >= 4 &&
                bytes[0] == 0.toByte() && bytes[1] == 0.toByte() &&
                bytes[2] == 1.toByte() && bytes[3] == 0.toByte()
            return jpeg || png || gif || webp || bmp || isobmff || ico
        }

        private fun isLikelyNonImagePayload(
            contentType: String?,
            bytes: ByteArray,
            skipDecode: Boolean,
        ): Boolean {
            if (bytes.isEmpty()) return true
            if (!skipDecode) return false
            if (hasImageMagic(bytes)) return false
            val headLen = minOf(bytes.size, 256)
            val head = String(bytes, 0, headLen, Charsets.US_ASCII).trimStart()
            val ct = contentType?.lowercase().orEmpty()
            if (ct.contains("svg") || head.startsWith("<svg", ignoreCase = true) ||
                (head.startsWith("<?xml", ignoreCase = true) && head.contains("<svg", ignoreCase = true))
            ) {
                return false
            }
            if (ct.startsWith("text/html") || ct.startsWith("application/json") || ct.startsWith("text/plain")) {
                return true
            }
            return head.startsWith("<!doctype", ignoreCase = true) || head.startsWith("<html", ignoreCase = true)
        }
    }

    override suspend fun fetch(): FetchResult {
        val source = options.extras[CoverExtras.Source]
        val isManga = options.extras[CoverExtras.Manga] == true
        val mangaBook = options.extras[CoverExtras.MangaBookUrl]
            ?.let { bookUrl -> withContext(Dispatchers.IO) { appDb.bookDao.getBook(bookUrl) } }

        if (url.startsWith("data:", true)) {
            val base64Data = url.substringAfter("base64,", "")
            if (base64Data.isEmpty()) {
                throw IOException("Invalid data URI")
            }
            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
            return SourceFetchResult(
                source = ImageSource(
                    source = Buffer().write(bytes),
                    fileSystem = options.fileSystem
                ),
                mimeType = null,
                dataSource = DataSource.MEMORY
            )
        }

        // ===== 本地优先：持久化封面文件缓存 =====
        // 键为【原始封面地址】（由 CoverInterceptor 携带），书架与详情页共享；
        // 链接带动态 token 的书源重启后也能命中。
        val originalUrl = options.extras[CoverExtras.OriginalUrl] ?: url
        // 仅“书”维度请求（书架/详情页等带 bookUrl）写入持久缓存；
        // 发现页/搜索页/首页模块的临时封面不传 bookUrl，不落盘，
        // 缓存体积只与书架藏书量成正比。
        val bookUrl = options.extras[CoverExtras.BookUrl]

        val extraHeaders = options.extras[CoverExtras.Headers]
        val coilHttpHeaders = options.httpHeaders.asMap()
            .mapValues { (_, values) -> values.joinToString(", ") }
        val requestHeaders = when {
            coilHttpHeaders.isEmpty() -> extraHeaders
            extraHeaders.isNullOrEmpty() -> coilHttpHeaders
            else -> LinkedHashMap(coilHttpHeaders).apply { putAll(extraHeaders) }
        }
        // 进度回报键：用书源规则改写前的原始地址，与阅读页持有的 imageUrl 一致
        val progressUrl = options.extras[CoverExtras.OriginalUrl] ?: url
        // 无需书源二次解密时可以把响应流直接交给解码器边下边解，
        // 省掉“整张图先落一份 ByteArray”这一步（高画质大图时这就是转圈等很久的主因）
        val canStream = isManga && ImageUtils.skipDecode(source, !isManga)
        var streamedSource: ImageSource? = null

        // ===== 第二级：OkHttp HTTP 缓存（FORCE_CACHE 只读缓存，miss 返回 504，不碰网络）=====
        // 注意：WiFi 限制与失败冷却不能挡在本地缓存读取之前，
        // 否则某个 URL 一次失败后 5 分钟内连本地已有缓存都会被强制置灰。
        val sanitizedUrl = sanitizeUrlForOkHttp(url)
        val safeBaseHeaders = buildSafeHeaders(requestHeaders)
        var rawBytes: ByteArray? = null
        var fromCache = false
        try {
            withContext(Dispatchers.IO) {
                val cacheRequest = Request.Builder()
                    .url(sanitizedUrl)
                    .tag(io.legado.app.data.entities.BaseSource::class.java, source)
                    .tag(ProgressUrlTag::class.java, ProgressUrlTag(progressUrl))
                    .headers(safeBaseHeaders)
                    .cacheControl(CacheControl.FORCE_CACHE)
                    .build()
                val cacheResponse = callFactory.newCall(cacheRequest).execute()
                if (cacheResponse.isSuccessful) {
                    fromCache = true
                    cacheResponse.body.use { rawBytes = it.bytes() }
                } else {
                    cacheResponse.close()
                    // 缓存 miss，下面再走网络
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // HTTP 缓存读取异常（如缓存损坏），降级走网络
        }

        // ===== 第三级：本地全部 miss，才允许请求网络 =====
        if (rawBytes == null) {
            if (loadOnlyWifi && !appCtx.isWifiConnect) {
                throw IOException("WiFi not available, loadOnlyWifi enabled")
            }

            if (isFailed(url)) {
                throw IOException("URL previously failed, skipping: $url")
            }

            val skipDecode = ImageUtils.skipDecode(source, !isManga)
            rawBytes = try {
                withContext(Dispatchers.IO) {
                    fun buildHeadersMap(
                        baseHeaders: Map<String, String>?,
                        refererOverride: String?,
                        stripReferer: Boolean,
                    ): Map<String, String> {
                        val map = LinkedHashMap<String, String>()
                        baseHeaders?.forEach { (k, v) -> map[k] = v }
                        if (map.keys.none { it.equals("Accept", ignoreCase = true) }) {
                            map["Accept"] = DEFAULT_ACCEPT
                        }
                        val existingRefererKey = map.keys.firstOrNull { it.equals("Referer", ignoreCase = true) }
                        if (stripReferer) {
                            if (existingRefererKey != null) map.remove(existingRefererKey)
                        } else if (refererOverride != null) {
                            if (existingRefererKey != null) map.remove(existingRefererKey)
                            map["Referer"] = refererOverride
                        }
                        return map
                    }

                    fun executeAttempt(targetUrl: String, headers: Map<String, String>): okhttp3.Response {
                        val req = Request.Builder()
                            .url(targetUrl)
                            .tag(io.legado.app.data.entities.BaseSource::class.java, source)
                            .tag(ProgressUrlTag::class.java, ProgressUrlTag(progressUrl))
                            .headers(buildSafeHeaders(headers))
                            .tag(COVER_REQUEST_TAG)
                            .cacheControl(
                                CacheControl.Builder()
                                    .maxAge(30, TimeUnit.DAYS)
                                    .build()
                            )
                            .build()
                        return callFactory.newCall(req).execute()
                    }

                    val initialReferer = requestHeaders?.entries
                        ?.firstOrNull { it.key.equals("Referer", ignoreCase = true) }
                        ?.value
                    val sourceOriginReferer = sanitizeAsciiOrigin(source?.getKey())
                    val targetOriginReferer = sanitizeAsciiOrigin(sanitizedUrl)

                    val attempts = ArrayList<Pair<String, Map<String, String>>>(3)
                    val seenAttempts = HashSet<Pair<String, String?>>()
                    fun addAttempt(attemptUrl: String, headersMap: Map<String, String>) {
                        val ref = headersMap.entries
                            .firstOrNull { it.key.equals("Referer", ignoreCase = true) }
                            ?.value
                        if (seenAttempts.add(attemptUrl to ref) && attempts.size < 3) {
                            attempts.add(attemptUrl to headersMap)
                        }
                    }

                    // Attempt 0: 遵循书源原始请求头（不盲目注入跨域 Referer）
                    addAttempt(sanitizedUrl, buildHeadersMap(requestHeaders, refererOverride = null, stripReferer = false))

                    // Attempt 1: 翻转 Referer（原带 Referer 则剥离，否则补合法 ASCII origin）
                    if (initialReferer != null) {
                        addAttempt(sanitizedUrl, buildHeadersMap(requestHeaders, refererOverride = null, stripReferer = true))
                    } else {
                        val fallbackReferer = sourceOriginReferer ?: targetOriginReferer
                        if (fallbackReferer != null) {
                            addAttempt(sanitizedUrl, buildHeadersMap(requestHeaders, refererOverride = fallbackReferer, stripReferer = false))
                        }
                    }

                    // Attempt 2: 目标图片同源 Referer 或 http/https 协议切换（无 Referer）
                    if (attempts.size < 3 && targetOriginReferer != null && targetOriginReferer != sourceOriginReferer) {
                        addAttempt(sanitizedUrl, buildHeadersMap(requestHeaders, refererOverride = targetOriginReferer, stripReferer = false))
                    }
                    if (attempts.size < 3) {
                        val flippedSchemeUrl = when {
                            sanitizedUrl.startsWith("http://", ignoreCase = true) ->
                                "https://" + sanitizedUrl.substring(7)
                            sanitizedUrl.startsWith("https://", ignoreCase = true) ->
                                "http://" + sanitizedUrl.substring(8)
                            else -> null
                        }
                        if (flippedSchemeUrl != null) {
                            addAttempt(flippedSchemeUrl, buildHeadersMap(requestHeaders, refererOverride = null, stripReferer = true))
                        }
                    }

                    var lastError: Exception = IOException("Cover fetch failed: $sanitizedUrl")
                    var fetched: ByteArray? = null
                    for ((attemptUrl, attemptHeaders) in attempts) {
                        try {
                            val response = executeAttempt(attemptUrl, attemptHeaders)
                            val body = response.body
                            val contentType = response.header("Content-Type")
                            if (!response.isSuccessful) {
                                val code = response.code
                                body.close()
                                if (code == 429) {
                                    lastError = InterruptedIOException("HTTP 429 rate limited")
                                    break
                                }
                                lastError = IOException("HTTP $code")
                                continue
                            }
                            if (canStream) {
                                if (contentType?.lowercase()?.startsWith("text/html") == true) {
                                    body.close()
                                    lastError = IOException("Non-image response ($contentType)")
                                    continue
                                }
                                streamedSource = ImageSource(
                                    source = body.source(),
                                    fileSystem = options.fileSystem,
                                )
                                fetched = null
                                break
                            } else {
                                val bytes = body.use { it.bytes() }
                                if (isLikelyNonImagePayload(contentType, bytes, skipDecode)) {
                                    lastError = IOException("Non-image response ($contentType)")
                                    continue
                                }
                                fetched = bytes
                                break
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: IOException) {
                            lastError = e
                        } catch (e: IllegalArgumentException) {
                            lastError = e
                        }
                    }
                    if (streamedSource == null && fetched == null) {
                        throw lastError
                    }
                    fetched
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e !is SocketTimeoutException && e !is InterruptedIOException) {
                    markFailed(url)
                }
                // 网络彻底失败（断网/源挂）时回退到本书别名缓存：
                // 只要这本书曾经成功加载过封面，弱网/断网下仍显示上次缓存的封面，而不是灰图。
                if (!isManga && bookUrl != null) {
                    val stale = withContext(Dispatchers.IO) {
                        CoverFileCache.readByBookUrl(bookUrl)?.let { f ->
                            try {
                                if (f.length() in 1..20L * 1024 * 1024) f.readBytes() else null
                            } catch (ex: Exception) {
                                null
                            }
                        }
                    }
                    if (stale != null) {
                        return SourceFetchResult(
                            source = ImageSource(
                                source = Buffer().write(stale),
                                fileSystem = options.fileSystem
                            ),
                            mimeType = null,
                            dataSource = DataSource.DISK
                        )
                    }
                }
                throw e
            }
        }

        // 流式分支：字节直接由解码器消费，这里只负责收尾，不再落 ByteArray。
        streamedSource?.let { stream ->
            clearFailure(url)
            return SourceFetchResult(
                source = stream,
                mimeType = null,
                dataSource = DataSource.NETWORK,
            )
        }

        // 到这里必定已拿到字节（本地缓存/OkHttp 缓存/网络三选一，否则已抛出）。
        // rawBytes 在 lambda 内赋值，Kotlin 无法智能转换为非空，这里显式收敛。
        val fetchedBytes = rawBytes ?: throw IOException("封面数据为空: $url")

        // Decrypt if needed (applies to both cached and network bytes)
        val decodedBytes = if (ImageUtils.skipDecode(source, !isManga)) {
            fetchedBytes
        } else {
            withContext(Dispatchers.IO) {
                if (isManga) {
                    ImageUtils.decode(url, fetchedBytes, false, source, mangaBook)
                } else {
                    ImageUtils.decode(url, fetchedBytes, true, source)
                }
            } ?: throw IOException("图片解密失败")
        }

        clearFailure(url)
        // 网络/OkHttp 缓存/解密完成后，按原始 URL 精确键 + bookUrl 别名键双写持久缓存：
        // 下次冷启动由 CoverInterceptor 快速路径直接命中；书源刷新换了带 token 的新链接时，
        // 书架靠别名键也能秒出旧图。仅书维度请求（bookUrl 非空）写入。
        if (!isManga && bookUrl != null) {
            withContext(Dispatchers.IO) { CoverFileCache.write(originalUrl, decodedBytes, bookUrl) }
        }
        return SourceFetchResult(
            source = ImageSource(
                source = Buffer().write(decodedBytes),
                fileSystem = options.fileSystem
            ),
            mimeType = null,
            dataSource = if (fromCache) DataSource.DISK else DataSource.NETWORK
        )
    }

    class Factory(
        private val okHttpClient: OkHttpClient,
        private val okHttpClientManga: OkHttpClient,
    ) : Fetcher.Factory<coil3.Uri> {
        override fun create(data: coil3.Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            val scheme = data.scheme
            if (scheme != "http" && scheme != "https" && scheme != "data") return null

            val isManga = options.extras[CoverExtras.Manga] == true
            val loadOnlyWifi = options.extras[CoverExtras.LoadOnlyWifi] == true
            val client = if (isManga) okHttpClientManga else okHttpClient

            return CoverFetcher(data.toString(), options, client, loadOnlyWifi)
        }
    }
}
