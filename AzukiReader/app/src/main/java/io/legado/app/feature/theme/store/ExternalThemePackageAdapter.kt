/*
 * 外部主题包（FinaSU `.fpt` / SukiSU Nova `.sukisu`）解析与 AzukiReader 适配层。
 *
 * - FinaSU `.fpt` 容器（16 字节 IV + AES/CBC/PKCS5Padding，公开格式常量 SHA-256("FolkPatchThemeSecretKey2025")）
 *   参考 LyraVoid/FinaSU（GPL-3.0）及 Maple_Code（GPL-3.0）。
 * - SukiSU `.sukisu` 容器（`SKTH` + 12 字节 IV + 流式 AES/GCM，公开格式常量）与格式 1–6 字段语义
 *   参考 SukiSU-Nova/SukiSU-Nova（GPL-3.0）及 Maple_Code（GPL-3.0）。
 * 两处常量均为公开文件格式定义，非任何服务的私密凭据。
 */
package io.legado.app.feature.theme.store

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import io.legado.app.domain.model.settings.ThemeExportData
import io.legado.app.help.config.ThemePackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.PushbackInputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipInputStream
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.roundToInt

internal enum class ExternalPackageFormat {
    AZUKI_ZIP,
    FINASU_FPT,
    SUKISU_SKTH,
}

internal data class ThemeApplySummary(
    val appliedWallpaper: Boolean,
    val appliedColor: Boolean,
    val appliedFont: Boolean,
    val hasUnsupportedVideoOnly: Boolean,
)

internal object ExternalThemePackageAdapter {
    private const val SUKISU_MAGIC = "SKTH"
    private const val CONFIG_ENTRY = "theme.json"
    private const val MAX_ENTRIES = 256
    private const val MAX_CONFIG_BYTES = 1024L * 1024
    private const val MAX_ENTRY_BYTES = 128L * 1024 * 1024
    private const val MAX_TOTAL_BYTES = 256L * 1024 * 1024

    private val imageExtensions = listOf("jpg", "png", "webp", "jpeg", "gif")
    private val fontExtensions = listOf("ttf", "otf")

    private val finasuNamedColors: Map<String, Int> = mapOf(
        "indigo" to 0xFF4355B9.toInt(),
        "blue" to 0xFF0061A4.toInt(),
        "light_blue" to 0xFF006493.toInt(),
        "cyan" to 0xFF006876.toInt(),
        "teal" to 0xFF006A60.toInt(),
        "green" to 0xFF006E1A.toInt(),
        "light_green" to 0xFF006C48.toInt(),
        "lime" to 0xFF5B6300.toInt(),
        "yellow" to 0xFF695F00.toInt(),
        "amber" to 0xFF785900.toInt(),
        "orange" to 0xFF8B5000.toInt(),
        "deep_orange" to 0xFFB02F00.toInt(),
        "red" to 0xFFBB1614.toInt(),
        "pink" to 0xFFBC004B.toInt(),
        "purple" to 0xFF9A25AE.toInt(),
        "deep_purple" to 0xFF6F43C0.toInt(),
        "brown" to 0xFF9A4522.toInt(),
        "blue_grey" to 0xFF00668A.toInt(),
        "sakura" to 0xFF9B404F.toInt(),
        "ink_wash" to 0xFF424242.toInt(),
    )

    private val finasuKey: SecretKeySpec
        get() = SecretKeySpec(
            MessageDigest.getInstance("SHA-256")
                .digest("FolkPatchThemeSecretKey2025".toByteArray(Charsets.UTF_8)),
            "AES",
        )

    private val sukisuKey: SecretKeySpec
        get() = SecretKeySpec(
            byteArrayOf(
                0x41, 0xdc.toByte(), 0x17, 0x4e, 0x50, 0x96.toByte(), 0xb4.toByte(), 0xee.toByte(),
                0x93.toByte(), 0x31, 0x1c, 0xc8.toByte(), 0x92.toByte(), 0xb1.toByte(), 0x32, 0xe2.toByte(),
                0x19, 0x61, 0x01, 0x2b, 0x14, 0xcf.toByte(), 0x21, 0x79,
                0x54, 0x0f, 0x20, 0x3c, 0xa7.toByte(), 0x2a, 0xb9.toByte(), 0xc1.toByte(),
            ),
            "AES",
        )

    fun sniffFormat(header: ByteArray): ExternalPackageFormat {
        if (header.size >= 4) {
            val magic = String(header, 0, 4, Charsets.ISO_8859_1)
            if (magic == SUKISU_MAGIC) return ExternalPackageFormat.SUKISU_SKTH
            if (header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()) {
                return ExternalPackageFormat.AZUKI_ZIP
            }
        }
        return ExternalPackageFormat.FINASU_FPT
    }

    suspend fun applyPackageFile(
        context: Context,
        file: File,
        themeId: String,
        displayName: String,
        author: String = "",
        previewUrl: String = "",
        packageManager: ThemePackageManager,
    ): Result<ThemeApplySummary> = withContext(Dispatchers.IO) {
        runCatching {
            require(file.isFile) { "主题包文件不存在" }
            val format = file.inputStream().use { input ->
                val header = readFully(input, 4) ?: error("主题包文件为空或损坏")
                sniffFormat(header)
            }
            if (format == ExternalPackageFormat.AZUKI_ZIP) {
                packageManager.importPackage(
                    uri = Uri.fromFile(file),
                    saveToSavedThemes = false,
                    overwriteExisting = true,
                    preferredName = displayName,
                ).getOrThrow()
                val extractedVideo = extractOptionalVideoFromAzukiZip(context, Uri.fromFile(file), themeId)
                ThemeStoreRepository.setActiveStoreTheme(
                    id = themeId,
                    name = displayName,
                    author = author,
                    previewUrl = previewUrl,
                    videoWallpaperPath = extractedVideo,
                )
                return@runCatching ThemeApplySummary(
                    appliedWallpaper = true,
                    appliedColor = true,
                    appliedFont = true,
                    hasUnsupportedVideoOnly = false,
                )
            }
            file.inputStream().use { input ->
                applyEncryptedStream(
                    context = context,
                    input = input,
                    themeId = themeId,
                    displayName = displayName,
                    author = author,
                    previewUrl = previewUrl,
                    packageManager = packageManager,
                    saveToSavedThemes = false,
                )
            }
        }
    }

    suspend fun applyPackageUri(
        context: Context,
        uri: Uri,
        displayName: String,
        packageManager: ThemePackageManager,
    ): Result<ThemeApplySummary> = withContext(Dispatchers.IO) {
        runCatching {
            val format = context.contentResolver.openInputStream(uri)?.use { input ->
                val header = readFully(input, 4) ?: error("主题包文件为空或损坏")
                sniffFormat(header)
            } ?: error("无法读取所选文件")

            if (format == ExternalPackageFormat.AZUKI_ZIP) {
                packageManager.importPackage(
                    uri = uri,
                    saveToSavedThemes = true,
                    overwriteExisting = true,
                    preferredName = displayName,
                ).getOrThrow()
                val localId = "local_${UUID.randomUUID().toString().take(8)}"
                val extractedVideo = extractOptionalVideoFromAzukiZip(context, uri, localId)
                ThemeStoreRepository.setActiveStoreTheme(
                    id = localId,
                    name = displayName,
                    author = "本地导入",
                    previewUrl = "",
                    videoWallpaperPath = extractedVideo,
                )
                return@runCatching ThemeApplySummary(
                    appliedWallpaper = true,
                    appliedColor = true,
                    appliedFont = true,
                    hasUnsupportedVideoOnly = false,
                )
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                applyEncryptedStream(
                    context = context,
                    input = input,
                    themeId = "local_${UUID.randomUUID().toString().take(8)}",
                    displayName = displayName,
                    author = "本地导入",
                    previewUrl = "",
                    packageManager = packageManager,
                    saveToSavedThemes = true,
                )
            } ?: error("无法读取所选文件")
        }
    }

    private fun extractOptionalVideoFromAzukiZip(context: Context, uri: Uri, themeId: String): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(BufferedInputStream(raw, 64 * 1024)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && (entry.name == ThemeStoreUploader.ZIP_VIDEO_ENTRY || entry.name == "video_wallpaper.mp4")) {
                        val safeId = themeId.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "azuki_zip" }
                        val dir = File(context.filesDir, "theme_store_applied/$safeId").apply { mkdirs() }
                        val dst = File(dir, "bg_video.mp4")
                        FileOutputStream(dst).use { out -> copyBounded(zis, out, MAX_ENTRY_BYTES) }
                        return@runCatching dst.absolutePath
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        null
    }.getOrNull()

    private suspend fun applyEncryptedStream(
        context: Context,
        input: InputStream,
        themeId: String,
        displayName: String,
        author: String,
        previewUrl: String,
        packageManager: ThemePackageManager,
        saveToSavedThemes: Boolean = false,
    ): ThemeApplySummary {
        val tempDir = File(context.cacheDir, "ext_theme_extract/${UUID.randomUUID()}").apply { mkdirs() }
        try {
            val extracted = extractEncrypted(input, tempDir)
            val json = JSONObject(extracted.config)
            val safeId = themeId.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { UUID.randomUUID().toString().take(8) }
            val persistDir = File(context.filesDir, "theme_store_applied/$safeId").apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }

            fun persistAsset(entryName: String?, targetBase: String): String? {
                if (entryName.isNullOrBlank()) return null
                val src = extracted.files[entryName] ?: return null
                val ext = src.extension.ifBlank {
                    detectImageOrFontExt(src)
                }
                val dst = File(persistDir, "$targetBase.$ext")
                src.copyTo(dst, overwrite = true)
                return dst.absolutePath
            }

            fun extractVideoFrameAsset(entryName: String?, targetBase: String): String? {
                if (entryName.isNullOrBlank()) return null
                val src = extracted.files[entryName] ?: return null
                return runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(src.absolutePath)
                        val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: retriever.getFrameAtTime(-1L)
                            ?: return@runCatching null
                        val dst = File(persistDir, "$targetBase.jpg")
                        FileOutputStream(dst).use { out ->
                            frame.compress(Bitmap.CompressFormat.JPEG, 92, out)
                        }
                        frame.recycle()
                        dst.absolutePath
                    } finally {
                        runCatching { retriever.release() }
                    }
                }.getOrNull()
            }

            fun persistVideoAsset(entryName: String?, targetBase: String): String? {
                if (entryName.isNullOrBlank()) return null
                val src = extracted.files[entryName] ?: return null
                val ext = src.extension.ifBlank { "mp4" }
                val dst = File(persistDir, "$targetBase.$ext")
                src.copyTo(dst, overwrite = true)
                return dst.absolutePath
            }

            val mapped = when (extracted.format) {
                ExternalPackageFormat.FINASU_FPT -> mapFinasu(json, extracted.files.keys, ::persistAsset, ::extractVideoFrameAsset, ::persistVideoAsset)
                ExternalPackageFormat.SUKISU_SKTH -> mapSukisu(json, extracted.files.keys, ::persistAsset, ::extractVideoFrameAsset, ::persistVideoAsset)
                ExternalPackageFormat.AZUKI_ZIP -> error("Unexpected format")
            }

            packageManager.applyAdaptedTheme(
                name = displayName,
                saveToSavedThemes = saveToSavedThemes,
            ) { current ->
                applyMappedToExportData(current, mapped)
            }.getOrThrow()

            ThemeStoreRepository.setActiveStoreTheme(
                id = themeId,
                name = displayName,
                author = author,
                previewUrl = previewUrl,
                videoWallpaperPath = mapped.videoWallpaperPath,
            )

            return ThemeApplySummary(
                appliedWallpaper = mapped.bgLightPath != null || mapped.bgDarkPath != null || mapped.videoWallpaperPath != null,
                appliedColor = mapped.keyColor != null || mapped.useDynamicColor,
                appliedFont = mapped.fontPath != null,
                hasUnsupportedVideoOnly = false,
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private data class MappedExternalTheme(
        val themeMode: String? = null, // "0" system, "1" light, "2" dark
        val isPureBlack: Boolean? = null,
        val useDynamicColor: Boolean = false,
        val keyColor: Int? = null,
        val keyColorDark: Int? = null,
        val paletteStyle: String? = null,
        val materialVersion: String? = null,
        val bgLightPath: String? = null,
        val bgDarkPath: String? = null,
        val videoWallpaperPath: String? = null,
        val blurLight: Int? = null,
        val blurDark: Int? = null,
        val containerOpacity: Int? = null,
        val fontPath: String? = null,
        val hasVideoWallpaper: Boolean = false,
    )

    private fun applyMappedToExportData(
        current: ThemeExportData,
        mapped: MappedExternalTheme,
    ): ThemeExportData {
        var next = current
        // 仅退出墨水屏特化主题；保留用户当前所选风格（Miuix / Material / COUI / Mochi / 档案）
        if (next.appTheme == "4" || next.composeEngine == "eink") {
            next = next.copy(composeEngine = "material", appTheme = "0")
        }
        mapped.themeMode?.let { next = next.copy(themeMode = it) }
        mapped.isPureBlack?.let { next = next.copy(isPureBlack = it) }
        mapped.paletteStyle?.let { next = next.copy(paletteStyle = it, customMode = it) }
        mapped.materialVersion?.let { next = next.copy(materialVersion = it) }

        // 应用主题时不自动开启「自定义主题色」或强切自定义色，保持当前配色开关关闭
        next = next.copy(
            useMiuixMonet = false,
            appTheme = if (next.appTheme == "12") "0" else next.appTheme,
        )

        val hasBg = mapped.bgLightPath != null || mapped.bgDarkPath != null || mapped.videoWallpaperPath != null
        if (hasBg) {
            val lightBg = mapped.bgLightPath ?: mapped.bgDarkPath
            val darkBg = mapped.bgDarkPath ?: mapped.bgLightPath
            val opacity = (mapped.containerOpacity ?: 70).coerceIn(25, 100)
            next = next.copy(
                bgImageLight = lightBg,
                bgImageDark = darkBg,
                bgImageBlurring = mapped.blurLight ?: 0,
                bgImageNBlurring = mapped.blurDark ?: mapped.blurLight ?: 0,
                containerOpacity = opacity,
                appColumnBackgroundOpacity = opacity,
                glassCardBackgroundOpacity = opacity,
                topBarOpacity = opacity.coerceIn(30, 88),
                bottomBarOpacity = opacity.coerceIn(30, 88),
                flatUiEnabled = false,
            )
        } else if (mapped.containerOpacity != null) {
            val opacity = mapped.containerOpacity.coerceIn(25, 100)
            next = next.copy(
                containerOpacity = opacity,
                appColumnBackgroundOpacity = opacity,
                glassCardBackgroundOpacity = opacity,
            )
        }

        if (mapped.fontPath != null) {
            next = next.copy(appFontPath = mapped.fontPath)
        }
        return next
    }

    private fun mapFinasu(
        json: JSONObject,
        files: Set<String>,
        persistAsset: (String?, String) -> String?,
        extractVideoFrame: (String?, String) -> String?,
        persistVideoAsset: (String?, String) -> String?,
    ): MappedExternalTheme {
        val followSystem = json.optBooleanOrNull("nightModeFollowSys") ?: true
        val nightMode = json.optBooleanOrNull("nightModeEnabled") ?: true
        val systemColor = json.optBooleanOrNull("useSystemDynamicColor") ?: true
        val customColor = json.optString("customColor").trim().lowercase().ifBlank { "indigo" }
        val colorStyle = json.optString("colorStyle").ifBlank { "TONAL_SPOT" }
        val colorStandard = json.optString("colorStandard").ifBlank { "MD3_2021" }

        val themeMode = when {
            followSystem -> "0"
            nightMode -> "2"
            else -> "1"
        }
        val keyColor = if (systemColor) {
            null
        } else {
            parseColorInt(json, "finasu_keyColor")?.takeIf { it != 0 }
                ?: parseColorInt(json, "folksu_keyColor")?.takeIf { it != 0 }
                ?: finasuNamedColors[customColor]
        }

        fun pick(base: String, exts: List<String>): String? =
            exts.firstNotNullOfOrNull { ext -> "$base.$ext".takeIf { it in files } }
                ?: exts.firstNotNullOfOrNull { ext -> files.firstOrNull { it.equals("$base.$ext", ignoreCase = true) } }

        val bgEnabled = json.optBooleanOrNull("isBackgroundEnabled") ?: true
        val wallpaperEntry = if (bgEnabled) {
            pick("background", imageExtensions)
                ?: pick("background_home", imageExtensions)
                ?: pick("background_settings", imageExtensions)
        } else null
        val videoEntry = if (bgEnabled && json.optBooleanOrNull("isVideoBackgroundEnabled") == true) {
            pick("video_background", listOf("mp4", "webm", "mkv"))
        } else null
        val hasVideo = videoEntry != null

        val bgPath = persistAsset(wallpaperEntry, "bg_shared")
            ?: extractVideoFrame(videoEntry, "bg_video_frame")
        val videoPath = persistVideoAsset(videoEntry, "bg_video")
        val fontEntry = if (json.optBooleanOrNull("isCustomFontEnabled") == true) {
            pick("font", fontExtensions) ?: files.firstOrNull { f -> fontExtensions.any { f.endsWith(".$it", true) } }
        } else null
        val fontPath = persistAsset(fontEntry, "app_font")

        val opacityPct = json.optDoubleOrNull("cardBackgroundAlpha")
            ?.let { if (it <= 1.0) (it * 100.0).roundToInt() else it.roundToInt() }
            ?: json.optDoubleOrNull("backgroundOpacity")
                ?.let { if (it <= 1.0) (it * 100.0).roundToInt() else it.roundToInt() }
        val blur = json.optDoubleOrNull("backgroundBlur")
            ?.roundToInt()?.coerceIn(0, 25)

        return MappedExternalTheme(
            themeMode = themeMode,
            useDynamicColor = systemColor,
            keyColor = keyColor,
            paletteStyle = mapPaletteStyle(colorStyle),
            materialVersion = if (colorStandard.equals("M3E_2025", true)) "material3Expressive" else "material3",
            bgLightPath = bgPath,
            bgDarkPath = bgPath,
            videoWallpaperPath = videoPath,
            blurLight = blur,
            blurDark = blur,
            containerOpacity = opacityPct,
            fontPath = fontPath,
            hasVideoWallpaper = hasVideo,
        )
    }

    private fun mapSukisu(
        json: JSONObject,
        files: Set<String>,
        persistAsset: (String?, String) -> String?,
        extractVideoFrame: (String?, String) -> String?,
        persistVideoAsset: (String?, String) -> String?,
    ): MappedExternalTheme {
        val adaptive = json.optBooleanOrNull("adaptive") == true
        val modeVal = json.optIntOrNull("themeMode") ?: 0
        val themeMode = if (adaptive) {
            "0"
        } else {
            when (modeVal) {
                1, 4 -> "1"
                2, 5, 6 -> "2"
                else -> "0"
            }
        }
        val pureBlack = if (!adaptive) modeVal == 6 else null

        val lightObj = if (adaptive) json.optJSONObject("light") else null
        val darkObj = if (adaptive) json.optJSONObject("dark") else null

        val sharedKeyColor = parseColorInt(json, "keyColor")?.takeIf { it != 0 }
        val lightKeyColor = lightObj?.let { parseColorInt(it, "keyColor")?.takeIf { c -> c != 0 } } ?: sharedKeyColor
        val darkKeyColor = darkObj?.let { parseColorInt(it, "keyColor")?.takeIf { c -> c != 0 } } ?: sharedKeyColor

        val appearance = json.optJSONObject("appearance")
        val colors = appearance?.optJSONObject("colors")
        val tokenAccentShared = parseHexColor(colors?.optJSONObject("shared")?.optString("accent"))
        val tokenAccentLight = parseHexColor(colors?.optJSONObject("light")?.optString("accent")) ?: tokenAccentShared
        val tokenAccentDark = parseHexColor(colors?.optJSONObject("dark")?.optString("accent")) ?: tokenAccentShared

        val finalLightColor = lightKeyColor ?: tokenAccentLight
        val finalDarkColor = darkKeyColor ?: tokenAccentDark

        val bgLightEntry = when {
            adaptive && "background_light" in files -> "background_light"
            "background" in files -> "background"
            else -> files.firstOrNull { it.startsWith("background_light") || it.startsWith("background.") }
        }
        val bgDarkEntry = when {
            adaptive && "background_dark" in files -> "background_dark"
            "background" in files -> "background"
            else -> files.firstOrNull { it.startsWith("background_dark") || it.startsWith("background.") }
        }

        val dynamicObj = json.optJSONObject("dynamic")
        val videoEntry = if (dynamicObj?.optBooleanOrNull("hasWallpaper") == true && "dynamic_wallpaper" in files) {
            "dynamic_wallpaper"
        } else if ("dynamic_wallpaper" in files) {
            "dynamic_wallpaper"
        } else null
        val hasVideo = videoEntry != null

        val videoPath = persistVideoAsset(videoEntry, "bg_video")
        val videoFallbackPath = if (bgLightEntry == null && bgDarkEntry == null) {
            extractVideoFrame(videoEntry, "bg_video_frame")
        } else null
        val bgLightPath = persistAsset(bgLightEntry, "bg_light") ?: videoFallbackPath
        val bgDarkPath = if (bgDarkEntry == bgLightEntry) bgLightPath else (persistAsset(bgDarkEntry, "bg_dark") ?: videoFallbackPath)

        val blurShared = json.optDoubleOrNull("customBackgroundBlurPercent")?.let { (it / 100.0 * 25.0).roundToInt().coerceIn(0, 25) }
        val blurLight = lightObj?.optDoubleOrNull("customBackgroundBlurPercent")?.let { (it / 100.0 * 25.0).roundToInt().coerceIn(0, 25) } ?: blurShared
        val blurDark = darkObj?.optDoubleOrNull("customBackgroundBlurPercent")?.let { (it / 100.0 * 25.0).roundToInt().coerceIn(0, 25) } ?: blurShared

        val opacityPct = lightObj?.optDoubleOrNull("cardBackgroundAlphaPercent")?.roundToInt()
            ?: json.optDoubleOrNull("cardBackgroundAlphaPercent")?.roundToInt()

        val colorStyle = lightObj?.optString("colorStyle")?.takeIf { it.isNotBlank() }
            ?: json.optString("colorStyle").takeIf { it.isNotBlank() }
        val colorSpec = lightObj?.optString("colorSpec")?.takeIf { it.isNotBlank() }
            ?: json.optString("colorSpec").takeIf { it.isNotBlank() }

        val fontEntry = files.firstOrNull { f -> fontExtensions.any { f.endsWith(".$it", true) } }
        val fontPath = persistAsset(fontEntry, "app_font")

        return MappedExternalTheme(
            themeMode = themeMode,
            isPureBlack = pureBlack,
            useDynamicColor = finalLightColor == null,
            keyColor = finalLightColor,
            keyColorDark = finalDarkColor,
            paletteStyle = mapPaletteStyle(colorStyle),
            materialVersion = if (colorSpec == "SPEC_2025") "material3Expressive" else "material3",
            bgLightPath = bgLightPath,
            bgDarkPath = bgDarkPath,
            videoWallpaperPath = videoPath,
            blurLight = blurLight,
            blurDark = blurDark,
            containerOpacity = opacityPct,
            fontPath = fontPath,
            hasVideoWallpaper = hasVideo,
        )
    }

    private fun mapPaletteStyle(raw: String?): String? {
        val norm = raw?.trim()?.replace("-", "")?.replace("_", "")?.replace(" ", "")?.lowercase() ?: return null
        return when (norm) {
            "tonalspot" -> "tonalSpot"
            "neutral" -> "neutral"
            "vibrant" -> "vibrant"
            "expressive" -> "expressive"
            "rainbow" -> "rainbow"
            "fruitsalad" -> "fruitSalad"
            "monochrome" -> "monochrome"
            "fidelity" -> "fidelity"
            "content" -> "content"
            else -> null
        }
    }

    private fun parseColorInt(obj: JSONObject, key: String): Int? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return when (val v = obj.opt(key)) {
            is Number -> v.toInt()
            is String -> parseHexColor(v) ?: v.toLongOrNull()?.toInt()
            else -> null
        }
    }

    private fun parseHexColor(raw: String?): Int? {
        val hex = raw?.trim()?.removePrefix("#") ?: return null
        if (hex.length != 6 && hex.length != 8) return null
        if (!hex.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
        val value = hex.toLong(16)
        return (if (hex.length == 6) value or 0xFF000000L else value).toInt()
    }

    private fun JSONObject.optBooleanOrNull(key: String): Boolean? =
        if (has(key) && !isNull(key)) optBoolean(key) else null

    private fun JSONObject.optIntOrNull(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key) else null

    private fun JSONObject.optDoubleOrNull(key: String): Double? =
        if (has(key) && !isNull(key)) optDouble(key).takeUnless { it.isNaN() } else null

    private fun detectImageOrFontExt(file: File): String {
        val head = ByteArray(12)
        val n = runCatching { file.inputStream().use { it.read(head) } }.getOrDefault(0)
        if (n >= 4) {
            if (head[0] == 0x89.toByte() && head[1] == 0x50.toByte() && head[2] == 0x4E.toByte() && head[3] == 0x47.toByte()) return "png"
            if (head[0] == 0xFF.toByte() && head[1] == 0xD8.toByte()) return "jpg"
            if (head[0] == 0x47.toByte() && head[1] == 0x49.toByte() && head[2] == 0x46.toByte()) return "gif"
            if (n >= 12 && String(head, 0, 4, Charsets.ISO_8859_1) == "RIFF" && String(head, 8, 4, Charsets.ISO_8859_1) == "WEBP") return "webp"
            if (String(head, 0, 4, Charsets.ISO_8859_1) == "OTTO") return "otf"
            if (head[0] == 0x00.toByte() && head[1] == 0x01.toByte() && head[2] == 0x00.toByte() && head[3] == 0x00.toByte()) return "ttf"
        }
        return "png"
    }

    // ---- Streaming Container Decryption (FPT AES-CBC & SKTH AES-GCM) ----

    private data class ExtractedEncrypted(
        val format: ExternalPackageFormat,
        val config: String,
        val files: Map<String, File>,
    )

    private fun extractEncrypted(input: InputStream, dir: File): ExtractedEncrypted {
        val source = PushbackInputStream(input, 4)
        val header = readFully(source, 4) ?: error("主题包文件不完整")
        val format = sniffFormat(header)
        return when (format) {
            ExternalPackageFormat.FINASU_FPT -> {
                source.unread(header)
                val bounded = BoundedInputStream(source, MAX_TOTAL_BYTES)
                val iv = readFully(bounded, 16) ?: error("FPT 主题包头不完整")
                val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
                cipher.init(Cipher.DECRYPT_MODE, finasuKey, IvParameterSpec(iv))
                readFlatZip(format, CipherStreamInput(bounded, cipher), dir)
            }
            ExternalPackageFormat.SUKISU_SKTH -> {
                val bounded = BoundedInputStream(source, MAX_TOTAL_BYTES)
                val iv = readFully(bounded, 12) ?: error("SukiSU 主题包头不完整")
                readFlatZip(format, GcmDecryptingInputStream(bounded, sukisuKey, iv), dir)
            }
            ExternalPackageFormat.AZUKI_ZIP -> error("请使用原生 ZIP 导入路径")
        }
    }

    private fun isSafeEntryName(name: String): Boolean =
        name.isNotBlank() &&
            name.length <= 255 &&
            name != "." &&
            name != ".." &&
            '/' !in name &&
            '\\' !in name &&
            name.none { it.code < 0x20 || it.code == 0x7F }

    private fun readFlatZip(format: ExternalPackageFormat, input: InputStream, dir: File): ExtractedEncrypted {
        val entries = linkedMapOf<String, File>()
        var configBytes: ByteArray? = null
        var total = 0L
        val zip = ZipInputStream(BufferedInputStream(input, 64 * 1024))
        var entry = zip.nextEntry
        while (entry != null) {
            val name = entry.name
            require(!entry.isDirectory && isSafeEntryName(name)) { "主题包包含非法路径：$name" }
            require(entries.size < MAX_ENTRIES) { "主题包条目过多" }
            if (name == CONFIG_ENTRY) {
                val out = ByteArrayOutputStream()
                total += copyBounded(zip, out, minOf(MAX_CONFIG_BYTES, MAX_TOTAL_BYTES - total))
                configBytes = out.toByteArray()
            } else {
                val target = File(dir, name)
                val budget = minOf(MAX_ENTRY_BYTES, MAX_TOTAL_BYTES - total)
                val written = FileOutputStream(target).use { copyBounded(zip, it, budget) }
                total += written
                if (written > 0) entries[name] = target else target.delete()
            }
            zip.closeEntry()
            entry = zip.nextEntry
        }
        val sink = ByteArray(64 * 1024)
        while (input.read(sink) >= 0) {
            // Drain remaining ciphertext so CBC padding / GCM auth tag is verified.
        }
        val text = configBytes ?: error("主题包缺少 theme.json")
        return ExtractedEncrypted(
            format = format,
            config = String(text, Charsets.UTF_8).removePrefix("\uFEFF"),
            files = entries,
        )
    }

    private fun copyBounded(input: InputStream, output: OutputStream, limit: Long): Long {
        val buf = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buf)
            if (read < 0) break
            total += read
            require(total <= limit) { "主题包体积超过上限" }
            output.write(buf, 0, read)
        }
        return total
    }

    private fun readFully(input: InputStream, size: Int): ByteArray? {
        val buffer = ByteArray(size)
        var offset = 0
        while (offset < size) {
            val read = input.read(buffer, offset, size - offset)
            if (read < 0) return null
            offset += read
        }
        return buffer
    }

    private class BoundedInputStream(source: InputStream, private val limit: Long) : FilterInputStream(source) {
        private var consumed = 0L
        override fun read(): Int {
            val v = `in`.read()
            if (v >= 0) account(1)
            return v
        }
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = `in`.read(b, off, len)
            if (n > 0) account(n.toLong())
            return n
        }
        private fun account(count: Long) {
            consumed += count
            require(consumed <= limit) { "主题包体积超过上限" }
        }
    }

    private class CipherStreamInput(
        private val source: InputStream,
        private val cipher: Cipher,
    ) : InputStream() {
        private val encrypted = ByteArray(64 * 1024)
        private var plain = ByteArray(0)
        private var plainLength = 0
        private var position = 0
        private var finished = false

        override fun read(): Int {
            if (fill() <= 0) return -1
            return plain[position++].toInt() and 0xFF
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (length == 0) return 0
            val avail = fill()
            if (avail <= 0) return -1
            val count = minOf(length, avail)
            System.arraycopy(plain, position, buffer, offset, count)
            position += count
            return count
        }

        private fun fill(): Int {
            while (plainLength - position <= 0 && !finished) {
                val read = source.read(encrypted)
                val out = if (read < 0) {
                    finished = true
                    cipher.doFinal()
                } else if (read > 0) {
                    cipher.update(encrypted, 0, read)
                } else null
                if (out != null && out.isNotEmpty()) {
                    plain = out
                    plainLength = out.size
                    position = 0
                }
            }
            return plainLength - position
        }
    }

    private class GcmDecryptingInputStream(
        private val source: InputStream,
        key: SecretKeySpec,
        iv: ByteArray,
    ) : InputStream() {
        private val ctr: Cipher
        private val ghash: GHash
        private val tagMask: ByteArray
        private val tail = ByteArray(TAG_SIZE)
        private var tailLength = 0
        private val encrypted = ByteArray(64 * 1024)
        private val work = ByteArray(64 * 1024 + TAG_SIZE)
        private var plain = ByteArray(0)
        private var plainLength = 0
        private var position = 0
        private var finished = false

        init {
            require(iv.size == 12) { "不支持的 GCM IV 长度" }
            @SuppressLint("GetInstance")
            val ecb = Cipher.getInstance("AES/ECB/NoPadding")
            ecb.init(Cipher.ENCRYPT_MODE, key)
            ghash = GHash(ecb.doFinal(ByteArray(16)))
            tagMask = ecb.doFinal(iv + byteArrayOf(0, 0, 0, 1))
            ctr = Cipher.getInstance("AES/CTR/NoPadding")
            ctr.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(iv + byteArrayOf(0, 0, 0, 2)))
        }

        override fun read(): Int {
            if (fill() <= 0) return -1
            return plain[position++].toInt() and 0xFF
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (length == 0) return 0
            val avail = fill()
            if (avail <= 0) return -1
            val count = minOf(length, avail)
            System.arraycopy(plain, position, buffer, offset, count)
            position += count
            return count
        }

        private fun fill(): Int {
            while (plainLength - position <= 0 && !finished) {
                val read = source.read(encrypted)
                if (read < 0) {
                    finished = true
                    finish()
                    return plainLength - position
                }
                if (read == 0) continue
                System.arraycopy(tail, 0, work, 0, tailLength)
                System.arraycopy(encrypted, 0, work, tailLength, read)
                val combined = tailLength + read
                val confirmed = combined - TAG_SIZE
                if (confirmed <= 0) {
                    System.arraycopy(work, 0, tail, 0, combined)
                    tailLength = combined
                    continue
                }
                ghash.update(work, 0, confirmed)
                val output = ctr.update(work, 0, confirmed)
                System.arraycopy(work, confirmed, tail, 0, TAG_SIZE)
                tailLength = TAG_SIZE
                if (output != null && output.isNotEmpty()) {
                    plain = output
                    plainLength = output.size
                    position = 0
                }
            }
            return plainLength - position
        }

        private fun finish() {
            require(tailLength == TAG_SIZE) { "SukiSU 主题包已截断" }
            val rest = ctr.doFinal()
            val expected = ghash.digest()
            for (i in expected.indices) {
                expected[i] = (expected[i].toInt() xor tagMask[i].toInt()).toByte()
            }
            require(MessageDigest.isEqual(expected, tail)) { "SukiSU 主题包校验失败" }
            if (rest != null && rest.isNotEmpty()) {
                plain = rest
                plainLength = rest.size
                position = 0
            }
        }

        private companion object {
            const val TAG_SIZE = 16
        }
    }

    private class GHash(h: ByteArray) {
        private val tableA = LongArray(16)
        private val tableB = LongArray(16)
        private var a = 0L
        private var b = 0L
        private val block = ByteArray(16)
        private var blockLength = 0
        private var totalBytes = 0L

        init {
            require(h.size == 16)
            val ha = readLong(h, 0)
            val hb = readLong(h, 8)
            tableA[reverse(1)] = ha
            tableB[reverse(1)] = hb
            var i = 2
            while (i < 16) {
                val half = reverse(i / 2)
                val sourceA = tableA[half]
                val sourceB = tableB[half]
                val msbSet = (sourceB and 1L) == 1L
                var doubleA = sourceA ushr 1
                val doubleB = (sourceB ushr 1) or (sourceA shl 63)
                if (msbSet) doubleA = doubleA xor REDUCTION_TOP
                tableA[reverse(i)] = doubleA
                tableB[reverse(i)] = doubleB
                tableA[reverse(i + 1)] = doubleA xor ha
                tableB[reverse(i + 1)] = doubleB xor hb
                i += 2
            }
        }

        fun update(data: ByteArray, offset: Int, length: Int) {
            totalBytes += length
            var index = offset
            var remaining = length
            if (blockLength > 0) {
                val take = minOf(16 - blockLength, remaining)
                System.arraycopy(data, index, block, blockLength, take)
                blockLength += take
                index += take
                remaining -= take
                if (blockLength == 16) {
                    absorb(block, 0)
                    blockLength = 0
                }
            }
            while (remaining >= 16) {
                absorb(data, index)
                index += 16
                remaining -= 16
            }
            if (remaining > 0) {
                System.arraycopy(data, index, block, 0, remaining)
                blockLength = remaining
            }
        }

        fun digest(): ByteArray {
            if (blockLength > 0) {
                java.util.Arrays.fill(block, blockLength, 16, 0)
                absorb(block, 0)
                blockLength = 0
            }
            b = b xor (totalBytes * 8)
            multiply()
            val out = ByteArray(16)
            writeLong(out, 0, a)
            writeLong(out, 8, b)
            return out
        }

        private fun absorb(data: ByteArray, offset: Int) {
            a = a xor readLong(data, offset)
            b = b xor readLong(data, offset + 8)
            multiply()
        }

        private fun multiply() {
            var za = 0L
            var zb = 0L
            for (round in 0 until 2) {
                var word = if (round == 0) b else a
                var bit = 0
                while (bit < 64) {
                    val msw = (zb and 0xF).toInt()
                    zb = (zb ushr 4) or (za shl 60)
                    za = (za ushr 4) xor (REDUCTION[msw].toLong() shl 48)
                    val idx = (word and 0xF).toInt()
                    za = za xor tableA[idx]
                    zb = zb xor tableB[idx]
                    word = word ushr 4
                    bit += 4
                }
            }
            a = za
            b = zb
        }

        private companion object {
            const val REDUCTION_TOP = -0x1f00000000000000L
            val REDUCTION = intArrayOf(
                0x0000, 0x1c20, 0x3840, 0x2460, 0x7080, 0x6ca0, 0x48c0, 0x54e0,
                0xe100, 0xfd20, 0xd940, 0xc560, 0x9180, 0x8da0, 0xa9c0, 0xb5e0,
            )
            fun reverse(value: Int): Int {
                var i = value
                i = ((i shl 2) and 0xc) or ((i shr 2) and 0x3)
                i = ((i shl 1) and 0xa) or ((i shr 1) and 0x5)
                return i
            }
            fun readLong(data: ByteArray, offset: Int): Long {
                var v = 0L
                for (i in 0 until 8) v = (v shl 8) or (data[offset + i].toLong() and 0xFF)
                return v
            }
            fun writeLong(out: ByteArray, offset: Int, value: Long) {
                for (i in 0 until 8) out[offset + i] = (value ushr (56 - 8 * i)).toByte()
            }
        }
    }
}
