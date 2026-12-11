package io.legado.app.ai.illustration

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.widget.components.button.PrimaryButton
import io.legado.app.ui.widget.components.button.SecondaryButton
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/**
 * 提供给阅读菜单与阅读设置页的无侵入式 AI 插图入口动作。
 */
data class AiIllustrationReaderActions(
    val onGenerateCurrentPage: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenViewer: () -> Unit,
    val isGenerating: Boolean,
    val hasCurrentImage: Boolean,
)

val LocalAiIllustrationActions = staticCompositionLocalOf<AiIllustrationReaderActions?> { null }

/**
 * 阅读页右下角轻量 AI 插图浮标：
 * - 生图中显示迷你转圈 +「绘图中」；
 * - 生图完成/当前页已有缓存时显示轻量「插图」胶囊，点击弹出查看器，不阻塞翻页。
 */
@Composable
fun AiIllustrationCornerBadge(
    state: AiIllustrationUiState,
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showBadge = visible && (state.isGenerating || state.currentImageFile != null)
    val flatUi = LocalFlatUiEnabled.current
    AnimatedVisibility(
        visible = showBadge,
        enter = fadeIn() + scaleIn(initialScale = 0.88f),
        exit = fadeOut() + scaleOut(targetScale = 0.88f),
        modifier = modifier,
    ) {
        val bgColor = if (LegadoTheme.isDark) {
            Color(0xFF242426).copy(alpha = if (flatUi) 1f else 0.90f)
        } else {
            Color.White.copy(alpha = if (flatUi) 1f else 0.92f)
        }
        val fgColor = LegadoTheme.colorScheme.onSurface
        Surface(
            shape = CircleShape,
            color = bgColor,
            contentColor = fgColor,
            tonalElevation = 0.dp,
            shadowElevation = if (flatUi) 0.dp else 4.dp,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (state.isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = LegadoTheme.colorScheme.primary,
                    )
                    Text(
                        text = "绘图中",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = fgColor,
                    )
                } else {
                    Box {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "查看 AI 插图",
                            modifier = Modifier.size(16.dp),
                            tint = LegadoTheme.colorScheme.primary,
                        )
                        if (state.hasNewReadyBadge) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(LegadoTheme.colorScheme.error)
                            )
                        }
                    }
                    Text(
                        text = "插图",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = fgColor,
                    )
                }
            }
        }
    }
}

/**
 * AI 插图全屏查看器：支持高清预览、保存相册、重新生成、跳转设置。
 */
@Composable
fun AiIllustrationViewerDialog(
    show: Boolean,
    imageFile: File?,
    imageRevision: Long,
    isGenerating: Boolean,
    chapterTitle: String,
    pageIndex: Int,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onRegenerate: () -> Unit,
    onSaveToGallery: (File) -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (!show) return
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 18.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(18.dp))
                    .background(LegadoTheme.colorScheme.surface)
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI 阅读插图",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.W700,
                            color = LegadoTheme.colorScheme.onSurface,
                        )
                        if (chapterTitle.isNotBlank()) {
                            Text(
                                text = "$chapterTitle · 第 ${pageIndex + 1} 页",
                                fontSize = 12.sp,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "AI 插图设置",
                            tint = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            tint = LegadoTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LegadoTheme.colorScheme.surfaceContainerLow),
                    contentAlignment = Alignment.Center,
                ) {
                    if (imageFile != null && imageFile.exists()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(imageFile)
                                .memoryCacheKey("${imageFile.absolutePath}_$imageRevision")
                                .diskCacheKey("${imageFile.absolutePath}_$imageRevision")
                                .crossfade(true)
                                .build(),
                            contentDescription = "AI 插图",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (!isGenerating) {
                        Text(
                            text = errorMessage ?: "当前页尚未生成插图",
                            fontSize = 13.sp,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    if (isGenerating) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Color.White)
                                Spacer(Modifier.height(10.dp))
                                Text("正在绘制当前场景...", color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }
                }
                if (!errorMessage.isNullOrBlank() && imageFile != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        fontSize = 12.sp,
                        color = LegadoTheme.colorScheme.error,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SecondaryButton(
                        text = "重新生成",
                        onClick = onRegenerate,
                        enabled = !isGenerating,
                        modifier = Modifier.weight(1f),
                    )
                    PrimaryButton(
                        text = "保存相册",
                        onClick = { imageFile?.let(onSaveToGallery) },
                        enabled = !isGenerating && imageFile != null && imageFile.exists(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * AI 插图设置弹窗：
 * 总开关、自动触发页数间隔、5 种画风、双后端配置、本书角色外貌锁定设定、缓存统计与清理。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiIllustrationSettingsSheet(
    show: Boolean,
    config: AiIllustrationConfig,
    uiState: AiIllustrationUiState,
    bookName: String,
    onDismissRequest: () -> Unit,
    onUpdateConfig: ((AiIllustrationConfig) -> AiIllustrationConfig) -> Unit,
    onSaveCharacterLock: (String) -> Unit,
    onGenerateNow: () -> Unit,
    onClearCache: () -> Unit,
) {
    val context = LocalContext.current
    var characterLockText by remember(show, uiState.bookCharacterLock) {
        mutableStateOf(uiState.bookCharacterLock)
    }
    var baseUrlText by remember(show, config.openAiBaseUrl) { mutableStateOf(config.openAiBaseUrl) }
    var apiKeyText by remember(show, config.openAiApiKey) { mutableStateOf(config.openAiApiKey) }
    var modelText by remember(show, config.openAiModel) { mutableStateOf(config.openAiModel) }

    AppModalBottomSheet(
        show = show,
        onDismissRequest = {
            onSaveCharacterLock(characterLockText)
            if (config.backend == AiIllustrationBackend.OPENAI_COMPAT) {
                onUpdateConfig {
                    it.copy(
                        openAiBaseUrl = baseUrlText.trim().ifBlank { "https://api.openai.com" },
                        openAiApiKey = apiKeyText.trim(),
                        openAiModel = modelText.trim().ifBlank { "gpt-image-1" },
                    )
                }
            }
            onDismissRequest()
        },
        title = "AI 自动插图",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. 总开关
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "启用 AI 自动插图",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.W600,
                        color = LegadoTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "翻页到达设定间隔时在后台自动绘制当前场景",
                        fontSize = 12.sp,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = { enabled -> onUpdateConfig { it.copy(enabled = enabled) } },
                )
            }

            // 2. 自动触发间隔
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "自动触发间隔",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.W600,
                    color = LegadoTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AiIllustrationStore.ALLOWED_INTERVALS.forEach { pages ->
                        val label = if (pages == 0) "仅手动" else "每 $pages 页"
                        FilterChip(
                            selected = config.autoIntervalPages == pages,
                            onClick = { onUpdateConfig { it.copy(autoIntervalPages = pages) } },
                            label = { Text(label, fontSize = 12.sp) },
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // 3. 画风选择
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "插图画风",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.W600,
                    color = LegadoTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AiIllustrationStyle.entries.forEach { style ->
                        FilterChip(
                            selected = config.style == style,
                            onClick = { onUpdateConfig { it.copy(style = style) } },
                            label = { Text(style.displayName, fontSize = 12.sp) },
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // 4. 生图后端选择
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "生图接口",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.W600,
                    color = LegadoTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AiIllustrationBackend.entries.forEach { backend ->
                        FilterChip(
                            selected = config.backend == backend,
                            onClick = { onUpdateConfig { it.copy(backend = backend) } },
                            label = { Text(backend.displayName, fontSize = 12.sp) },
                        )
                    }
                }
                if (config.backend == AiIllustrationBackend.POLLINATIONS) {
                    Text(
                        text = "默认免 API Key 免费生成（Pollinations.ai Flux 模型，768×1024）",
                        fontSize = 12.sp,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    OutlinedTextField(
                        value = baseUrlText,
                        onValueChange = { baseUrlText = it },
                        label = { Text("Base URL（自动拼接 /v1/images/generations）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = apiKeyText,
                        onValueChange = { apiKeyText = it },
                        label = { Text("API Key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = modelText,
                        onValueChange = { modelText = it },
                        label = { Text("模型名称（如 gpt-image-1 / dall-e-3 / flux）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // 5. 按书存储的角色外貌锁定设定
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "本书角色外貌锁定" + if (bookName.isNotBlank()) "（$bookName）" else "",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.W600,
                    color = LegadoTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = characterLockText,
                    onValueChange = { characterLockText = it },
                    placeholder = { Text("例：主角银发蓝瞳、黑色风衣；女主黑长直、白色连衣裙") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // 6. 缓存信息与操作按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "本地缓存：${uiState.cacheStats.fileCount} 张 · ${formatBytes(uiState.cacheStats.totalBytes)}",
                    fontSize = 12.sp,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = {
                        onClearCache()
                        context.toastOnUi("已清理 AI 插图缓存")
                    },
                ) {
                    Icon(Icons.Default.DeleteOutline, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("清理缓存", fontSize = 12.sp)
                }
            }

            PrimaryButton(
                text = if (uiState.isGenerating) "正在生成插图..." else "为当前页生成插图",
                enabled = !uiState.isGenerating,
                onClick = {
                    onSaveCharacterLock(characterLockText)
                    if (config.backend == AiIllustrationBackend.OPENAI_COMPAT) {
                        onUpdateConfig {
                            it.copy(
                                openAiBaseUrl = baseUrlText.trim().ifBlank { "https://api.openai.com" },
                                openAiApiKey = apiKeyText.trim(),
                                openAiModel = modelText.trim().ifBlank { "gpt-image-1" },
                            )
                        }
                    }
                    onDismissRequest()
                    onGenerateNow()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
}
