package io.legado.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.feature.theme.store.ThemeStoreRepository
import io.legado.app.feature.theme.store.ThemeVideoWallpaper
import org.koin.compose.koinInject
import java.io.File

/**
 * 标记根级 [AppBackground] 是否已绘制自定义全屏背景图 + 雾化蒙版，
 * 避免内层页面在不需要独立模糊采样时重复绘制壁纸。
 */
internal val LocalAppBackgroundRendered = compositionLocalOf { false }

@Composable
fun AppBackground(
    darkTheme: Boolean,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val themeSettings = LocalAppUiConfiguration.current.theme
    val activeStoreTheme by ThemeStoreRepository.activeTheme.collectAsStateWithLifecycle()
    val effectiveEnabled = enabled && !LegadoTheme.isEInk
    val hasImageBg = effectiveEnabled && themeSettings.hasBackgroundImage(darkTheme)
    val bgImagePath = if (darkTheme) {
        themeSettings.backgroundImageDark
    } else {
        themeSettings.backgroundImageLight
    }
    val blur = if (darkTheme) {
        themeSettings.backgroundImageDarkBlurring
    } else {
        themeSettings.backgroundImageBlurring
    }
    val videoPath = activeStoreTheme.videoWallpaperPath
        ?.takeIf { effectiveEnabled && activeStoreTheme.dynamicWallpaperEnabled && File(it).isFile }
    val rendered = (hasImageBg && !bgImagePath.isNullOrBlank()) || videoPath != null

    Box(modifier = Modifier.fillMaxSize()) {
        if (rendered) {
            if (!bgImagePath.isNullOrBlank()) {
                AsyncImage(
                    model = bgImagePath,
                    contentDescription = null,
                    imageLoader = koinInject(),
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (blur > 0) Modifier.blur(blur.dp) else Modifier),
                    contentScale = ContentScale.Crop
                )
            }
            if (videoPath != null) {
                ThemeVideoWallpaper(
                    file = File(videoPath),
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (blur > 0) Modifier.blur(blur.dp) else Modifier),
                )
            }
            // 自适应柔和雾化遮罩：兼顾全屏壁纸氛围与文字高可读性
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(resolveWallpaperScrimColor(darkTheme))
            )
        }

        if (themeSettings.appTheme == ThemeResolver.COMPOSE_ENGINE_SIGNAL) {
            SignalBackgroundDecoration()
        }

        CompositionLocalProvider(LocalAppBackgroundRendered provides rendered) {
            content()
        }
    }
}
