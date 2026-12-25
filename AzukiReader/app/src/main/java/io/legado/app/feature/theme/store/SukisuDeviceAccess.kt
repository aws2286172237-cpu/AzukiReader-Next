/*
 * SukiSU Nova 匿名只读设备凭证协议。
 *
 * 协议与刷新逻辑改编自 SukiSU-Nova/SukiSU-Nova（GPL-3.0）及 Maple_Code（GPL-3.0）。
 * 仅用于获取主题目录、预览图与公开主题包的只读访问令牌，不含任何账号凭据。
 */
package io.legado.app.feature.theme.store

import android.content.Context
import io.legado.app.help.http.okHttpClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import splitties.init.appCtx
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

internal object SukisuDeviceAccess {
    const val TOKEN_HEADER = "X-Sukisu-Theme-Token"
    private const val PREFS_NAME = "azuki_sukisu_device_access"
    private const val HEADER_REQUESTED_WITH = "X-Requested-With"
    private const val VALUE_REQUESTED_WITH = "SukiSUThemeAdmin"
    private const val CLIENT_NAME = "AzukiReader Android"
    private const val SKEW_MILLIS = 60_000L

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val prefs by lazy {
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val memoryCache = ConcurrentHashMap<String, TokenState>()
    private val lock = Any()

    private data class TokenState(
        val accessToken: String,
        val refreshToken: String,
        val expiresAt: Long,
        val refreshAfter: Long,
        val refreshExpiresAt: Long,
    )

    fun originBaseUrl(url: String): String? = runCatching {
        val uri = URI(url)
        val scheme = uri.scheme?.lowercase() ?: return@runCatching null
        val host = uri.host?.lowercase() ?: return@runCatching null
        val port = if (uri.port != -1) ":${uri.port}" else ""
        "$scheme://$host$port/"
    }.getOrNull()

    /** 供 Coil 预览图请求同步读取已缓存的只读令牌（不触发网络）。 */
    fun cachedTokenForUrl(url: String): String? {
        val base = originBaseUrl(url) ?: return null
        val state = memoryCache[base] ?: loadPersisted(base)?.also { memoryCache[base] = it } ?: return null
        val now = System.currentTimeMillis()
        return state.accessToken.takeIf { it.isNotBlank() && now < state.expiresAt - SKEW_MILLIS }
    }

    /** 获取或刷新指定 SukiSU 镜像源的匿名只读访问令牌。必须在 IO 线程调用。 */
    fun ensureToken(urlOrBase: String, forceRefresh: Boolean = false): String? {
        val base = originBaseUrl(urlOrBase) ?: return null
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val cached = memoryCache[base] ?: loadPersisted(base)?.also { memoryCache[base] = it }
            if (!forceRefresh && cached != null && cached.accessToken.isNotBlank()) {
                val validUntil = minOf(cached.expiresAt, if (cached.refreshAfter > 0L) cached.refreshAfter else cached.expiresAt)
                if (now < validUntil - SKEW_MILLIS) {
                    return cached.accessToken
                }
                if (cached.refreshToken.isNotBlank() && now < cached.refreshExpiresAt - SKEW_MILLIS) {
                    val refreshed = requestToken(
                        endpoint = "${base}client/refresh",
                        payload = JSONObject().put("refreshToken", cached.refreshToken),
                    )
                    if (refreshed != null) {
                        saveState(base, refreshed)
                        return refreshed.accessToken
                    }
                }
                // 如果刷新失败但旧 token 尚未过期，仍可先继续使用
                if (now < cached.expiresAt - SKEW_MILLIS) {
                    return cached.accessToken
                }
            }

            val fresh = requestToken(
                endpoint = "${base}client/access",
                payload = JSONObject().put("name", CLIENT_NAME),
            )
            if (fresh != null) {
                saveState(base, fresh)
                return fresh.accessToken
            }
            return null
        }
    }

    fun clearToken(urlOrBase: String) {
        val base = originBaseUrl(urlOrBase) ?: return
        synchronized(lock) {
            memoryCache.remove(base)
            prefs.edit().remove(base).apply()
        }
    }

    private fun requestToken(endpoint: String, payload: JSONObject): TokenState? = runCatching {
        val request = Request.Builder()
            .url(endpoint)
            .header(HEADER_REQUESTED_WITH, VALUE_REQUESTED_WITH)
            .header("Cache-Control", "no-store")
            .header("Accept", "application/json")
            .header("User-Agent", "AzukiReader-ThemeStore/1.0")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val body = response.body.string().trim()
            if (body.isEmpty()) return@use null
            val obj = JSONObject(body)
            val accessToken = obj.optString("accessToken").ifBlank { obj.optString("access_token") }
            if (accessToken.isBlank()) return@use null
            val refreshToken = obj.optString("refreshToken").ifBlank { obj.optString("refresh_token") }
            val now = System.currentTimeMillis()
            val expiresAt = parseTimestamp(obj, "expiresAt", "expires_at")
                ?: (now + 3600_000L)
            val refreshAfter = parseTimestamp(obj, "refreshAfter", "refresh_after")
                ?: (expiresAt - 600_000L)
            val refreshExpiresAt = parseTimestamp(obj, "refreshExpiresAt", "refresh_expires_at")
                ?: (now + 7L * 24 * 3600_000L)
            TokenState(
                accessToken = accessToken,
                refreshToken = refreshToken,
                expiresAt = expiresAt,
                refreshAfter = refreshAfter,
                refreshExpiresAt = refreshExpiresAt,
            )
        }
    }.getOrNull()

    private fun parseTimestamp(obj: JSONObject, vararg keys: String): Long? {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val raw = obj.opt(key)
            when (raw) {
                is Number -> {
                    val v = raw.toLong()
                    if (v > 0L) return if (v < 10_000_000_000L) v * 1000L else v
                }
                is String -> {
                    raw.toLongOrNull()?.let { v ->
                        if (v > 0L) return if (v < 10_000_000_000L) v * 1000L else v
                    }
                    runCatching { java.time.Instant.parse(raw).toEpochMilli() }.getOrNull()?.let { return it }
                }
            }
        }
        return null
    }

    private fun loadPersisted(base: String): TokenState? {
        val raw = prefs.getString(base, null)?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            TokenState(
                accessToken = obj.optString("accessToken"),
                refreshToken = obj.optString("refreshToken"),
                expiresAt = obj.optLong("expiresAt"),
                refreshAfter = obj.optLong("refreshAfter"),
                refreshExpiresAt = obj.optLong("refreshExpiresAt"),
            )
        }.getOrNull()
    }

    private fun saveState(base: String, state: TokenState) {
        memoryCache[base] = state
        val json = JSONObject()
            .put("accessToken", state.accessToken)
            .put("refreshToken", state.refreshToken)
            .put("expiresAt", state.expiresAt)
            .put("refreshAfter", state.refreshAfter)
            .put("refreshExpiresAt", state.refreshExpiresAt)
            .toString()
        prefs.edit().putString(base, json).apply()
    }
}
