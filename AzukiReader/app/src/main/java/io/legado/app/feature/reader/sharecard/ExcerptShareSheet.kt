package io.legado.app.feature.reader.sharecard

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.legado.app.ui.theme.EinkDesign
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.widget.components.AppTextField
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.button.series.MediumTonalButton
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExcerptShareSheet(
    payload: ExcerptSharePayload?,
    onDismiss: () -> Unit,
    onPlainShare: (ExcerptSharePayload) -> Unit,
) {
    if (payload == null) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customTemplates by ExcerptShareTemplateStore.customTemplates.collectAsStateWithLifecycle()
    val templates = remember(customTemplates) {
        ExcerptShareTemplateStore.builtInTemplates + customTemplates
    }

    var selectedTemplateId by remember {
        mutableStateOf(ExcerptShareTemplateStore.getLastTemplateId())
    }
    var selectedPalette by remember {
        mutableStateOf(ExcerptShareTemplateStore.getLastPalette())
    }
    var selectedFont by remember {
        mutableStateOf(ExcerptShareTemplateStore.getLastFont())
    }
    val selectedTemplate = remember(templates, selectedTemplateId) {
        templates.firstOrNull { it.id == selectedTemplateId } ?: templates.first()
    }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showManageDialog by remember { mutableStateOf(false) }
    var showAddTemplateDialog by remember { mutableStateOf(false) }
    var showDuplicatePicker by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<ExcerptShareTemplate?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val importHtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                ExcerptShareTemplateStore.importHtmlFromUri(context, uri)
            }
            result.onSuccess { tpl ->
                selectedTemplateId = tpl.id
                showAddTemplateDialog = false
                showManageDialog = false
                Toast.makeText(context, "已导入 HTML 模板：${tpl.name}", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(context, "导入失败：${err.localizedMessage ?: "请确认是有效 HTML 文件"}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                ExcerptShareTemplateStore.importZipFromUri(context, uri)
            }
            result.onSuccess { tpl ->
                selectedTemplateId = tpl.id
                showAddTemplateDialog = false
                showManageDialog = false
                Toast.makeText(context, "已导入 ZIP 模板：${tpl.name}", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(context, "导入失败：${err.localizedMessage ?: "请确认 ZIP 内含 HTML 文件"}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(payload, selectedTemplate, selectedPalette, selectedFont) {
        ExcerptShareTemplateStore.savePreferences(selectedTemplate.id, selectedPalette, selectedFont)
        previewBitmap = if (selectedTemplate.isHtml) {
            renderExcerptHtmlBitmap(context, payload, selectedTemplate, selectedPalette)
                ?: withContext(Dispatchers.Default) {
                    renderExcerptCardBitmap(payload, selectedTemplate, selectedPalette, selectedFont)
                }
        } else {
            withContext(Dispatchers.Default) {
                renderExcerptCardBitmap(payload, selectedTemplate, selectedPalette, selectedFont)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f)),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Upper preview stage (tap outside card to dismiss)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .statusBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        )
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 14.dp,
                            color = Color.Transparent,
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = selectedTemplate.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.clip(RoundedCornerShape(18.dp)),
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(Color.Black.copy(alpha = 0.36f), CircleShape)
                            .size(34.dp),
                    ) {
                        AppIcon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "关闭",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Bottom configuration panel
                val isEInk = LegadoTheme.isEInk
                val isDark = LegadoTheme.isDark
                val flatUi = LocalFlatUiEnabled.current
                Surface(
                    shape = RoundedCornerShape(
                        topStart = if (isEInk) 8.dp else 24.dp,
                        topEnd = if (isEInk) 8.dp else 24.dp,
                    ),
                    color = if (isEInk) EinkDesign.paper(isDark) else LegadoTheme.colorScheme.surfaceContainer,
                    tonalElevation = if (isEInk) 0.dp else 6.dp,
                    shadowElevation = 0.dp,
                    border = if (isEInk) BorderStroke(
                        if (flatUi) 0.75.dp else 1.25.dp,
                        if (flatUi) EinkDesign.hairline(isDark) else EinkDesign.border(isDark),
                    ) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Header row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AppText(
                                    text = "更换模板",
                                    style = LegadoTheme.typography.titleMediumEmphasized,
                                    color = LegadoTheme.colorScheme.onSurface,
                                )
                                AppText(
                                    text = selectedTemplate.name,
                                    style = LegadoTheme.typography.labelMedium,
                                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CompactActionChip(
                                    label = "管理",
                                    onClick = { showManageDialog = true },
                                )
                                CompactActionChip(
                                    label = "纯文本",
                                    onClick = {
                                        onDismiss()
                                        onPlainShare(payload)
                                    },
                                )
                            }
                        }

                        // Template selector section
                        OptionSection(title = "模板") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                            ) {
                                items(templates, key = { it.id }) { tpl ->
                                    SelectableOptionChip(
                                        label = tpl.name,
                                        selected = tpl.id == selectedTemplate.id,
                                        onClick = { selectedTemplateId = tpl.id },
                                    )
                                }
                            }
                        }

                        // Palette selector section
                        OptionSection(title = "配色") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                            ) {
                                items(ExcerptCardPalette.entries, key = { it.id }) { palette ->
                                    SelectableOptionChip(
                                        label = palette.label,
                                        selected = palette == selectedPalette,
                                        swatchColor = Color(palette.cardBg),
                                        accentDotColor = Color(palette.accentColor),
                                        onClick = { selectedPalette = palette },
                                    )
                                }
                            }
                        }

                        // Font selector section
                        OptionSection(title = "字体") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                            ) {
                                items(ExcerptCardFont.entries, key = { it.id }) { font ->
                                    SelectableOptionChip(
                                        label = font.label,
                                        selected = font == selectedFont,
                                        onClick = { selectedFont = font },
                                    )
                                }
                            }
                        }

                        // Bottom Save / Share action buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MediumTonalButton(
                                onClick = {
                                    val bmp = previewBitmap ?: return@MediumTonalButton
                                    if (isSaving) return@MediumTonalButton
                                    isSaving = true
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            saveExcerptBitmapToGallery(context, bmp)
                                        }
                                        isSaving = false
                                        result.onSuccess {
                                            Toast.makeText(context, "已保存到相册/Pictures/AzukiReader", Toast.LENGTH_SHORT).show()
                                        }.onFailure { err ->
                                            Toast.makeText(context, "保存失败：${err.localizedMessage ?: "未知错误"}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                enabled = previewBitmap != null && !isSaving,
                                icon = Icons.Rounded.Download,
                                text = if (isSaving) "保存中..." else "保存图片",
                                modifier = Modifier.weight(1f),
                            )
                            MediumTonalButton(
                                onClick = {
                                    val bmp = previewBitmap ?: return@MediumTonalButton
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            shareExcerptBitmap(context, bmp, payload.quote)
                                        }
                                        result.onFailure { err ->
                                            Toast.makeText(context, "分享失败：${err.localizedMessage ?: "未知错误"}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                enabled = previewBitmap != null,
                                selected = true,
                                icon = Icons.Rounded.Share,
                                text = "分享图片",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showManageDialog) {
        TemplateManagerDialog(
            templates = templates,
            selectedTemplate = selectedTemplate,
            onDismiss = { showManageDialog = false },
            onSelect = { tpl ->
                selectedTemplateId = tpl.id
                showManageDialog = false
            },
            onCreateNew = { showAddTemplateDialog = true },
            onEditCustom = { tpl -> editingTemplate = tpl },
            onDeleteCustom = { tpl ->
                ExcerptShareTemplateStore.deleteCustomTemplate(tpl.id)
                if (selectedTemplateId == tpl.id) {
                    selectedTemplateId = ExcerptShareTemplateStore.builtInTemplates.first().id
                }
            },
        )
    }

    if (showAddTemplateDialog) {
        AddTemplateActionDialog(
            onDismiss = { showAddTemplateDialog = false },
            onDuplicateBuiltIn = {
                showAddTemplateDialog = false
                showDuplicatePicker = true
            },
            onImportHtml = {
                showAddTemplateDialog = false
                importHtmlLauncher.launch(arrayOf("text/html", "application/xhtml+xml", "*/*"))
            },
            onImportZip = {
                showAddTemplateDialog = false
                importZipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
            },
            onCreateTextTemplate = {
                showAddTemplateDialog = false
                editingTemplate = ExcerptShareTemplate(
                    id = "",
                    name = "我的笔记模板",
                    layout = if (selectedTemplate.isHtml) ExcerptTemplateLayout.WEREAD_STYLE else selectedTemplate.layout,
                    headerText = "MY READING LOG",
                    badgeText = "{chapter}",
                    footerPattern = "—— {author} 《{book}》",
                    isBuiltIn = false,
                )
            },
        )
    }

    if (showDuplicatePicker) {
        DuplicateBuiltInDialog(
            builtInTemplates = ExcerptShareTemplateStore.builtInTemplates,
            onDismiss = { showDuplicatePicker = false },
            onPick = { source ->
                showDuplicatePicker = false
                val copied = ExcerptShareTemplateStore.duplicateBuiltIn(source)
                selectedTemplateId = copied.id
                editingTemplate = copied
            },
        )
    }

    editingTemplate?.let { initial ->
        TemplateEditorDialog(
            initial = initial,
            onDismiss = { editingTemplate = null },
            onSave = { saved ->
                val stored = ExcerptShareTemplateStore.upsertCustomTemplate(saved)
                selectedTemplateId = stored.id
                editingTemplate = null
            },
        )
    }
}

@Composable
private fun OptionSection(
    title: String,
    content: @Composable () -> Unit,
) {
    val isEInk = LegadoTheme.isEInk
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    Surface(
        shape = RoundedCornerShape(if (isEInk) 4.dp else 14.dp),
        color = if (isEInk) EinkDesign.paperAlt(isDark) else LegadoTheme.colorScheme.surfaceContainerHigh,
        border = if (isEInk && !flatUi) BorderStroke(1.dp, EinkDesign.hairline(isDark)) else null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppText(
                text = title,
                style = LegadoTheme.typography.labelMedium,
                color = if (isEInk) EinkDesign.inkSecondary(isDark) else LegadoTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
    }
}

@Composable
private fun CompactActionChip(
    label: String,
    onClick: () -> Unit,
) {
    val isEInk = LegadoTheme.isEInk
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val shape = RoundedCornerShape(if (isEInk) 4.dp else 10.dp)
    Surface(
        shape = shape,
        color = when {
            isEInk && flatUi -> EinkDesign.paperAlt(isDark)
            isEInk -> EinkDesign.paper(isDark)
            else -> LegadoTheme.colorScheme.surfaceContainerHighest
        },
        border = if (isEInk && !flatUi) BorderStroke(1.dp, EinkDesign.border(isDark)) else null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        AppText(
            text = label,
            style = LegadoTheme.typography.labelMedium,
            color = if (isEInk) EinkDesign.ink(isDark) else LegadoTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun SelectableOptionChip(
    label: String,
    selected: Boolean,
    swatchColor: Color? = null,
    accentDotColor: Color? = null,
    onClick: () -> Unit,
) {
    val isEInk = LegadoTheme.isEInk
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val shape = RoundedCornerShape(if (isEInk) 4.dp else 10.dp)
    val bgColor = when {
        isEInk && selected -> EinkDesign.ink(isDark)
        isEInk -> EinkDesign.paper(isDark)
        selected -> LegadoTheme.colorScheme.primaryContainer
        else -> LegadoTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
    }
    val textColor = when {
        isEInk && selected -> EinkDesign.paper(isDark)
        isEInk -> EinkDesign.ink(isDark)
        selected -> LegadoTheme.colorScheme.onPrimaryContainer
        else -> LegadoTheme.colorScheme.onSurface
    }
    val border = if (isEInk && (!flatUi || selected)) {
        BorderStroke(1.dp, if (selected) EinkDesign.ink(isDark) else EinkDesign.hairline(isDark))
    } else null
    Surface(
        shape = shape,
        color = bgColor,
        border = border,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (swatchColor != null) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(1.5.dp, accentDotColor ?: textColor.copy(alpha = 0.4f), CircleShape),
                )
            }
            AppText(
                text = label,
                style = LegadoTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TemplateManagerDialog(
    templates: List<ExcerptShareTemplate>,
    selectedTemplate: ExcerptShareTemplate,
    onDismiss: () -> Unit,
    onSelect: (ExcerptShareTemplate) -> Unit,
    onCreateNew: () -> Unit,
    onEditCustom: (ExcerptShareTemplate) -> Unit,
    onDeleteCustom: (ExcerptShareTemplate) -> Unit,
) {
    AppAlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = "管理摘录模板",
        confirmText = "添加模板",
        onConfirm = onCreateNew,
        dismissText = "关闭",
        onDismiss = onDismiss,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                templates.forEach { tpl ->
                    val isSelected = tpl.id == selectedTemplate.id
                    val isEInk = LegadoTheme.isEInk
                    val isDark = LegadoTheme.isDark
                    val flatUi = LocalFlatUiEnabled.current
                    val rowShape = RoundedCornerShape(if (isEInk) 4.dp else 12.dp)
                    val rowBg = when {
                        isEInk && isSelected -> EinkDesign.ink(isDark)
                        isEInk -> EinkDesign.paperAlt(isDark)
                        isSelected -> LegadoTheme.colorScheme.primaryContainer
                        else -> LegadoTheme.colorScheme.surfaceContainerHigh
                    }
                    val rowTextColor = when {
                        isEInk && isSelected -> EinkDesign.paper(isDark)
                        isEInk -> EinkDesign.ink(isDark)
                        else -> LegadoTheme.colorScheme.onSurface
                    }
                    val rowSubColor = when {
                        isEInk && isSelected -> EinkDesign.paper(isDark).copy(alpha = 0.82f)
                        isEInk -> EinkDesign.inkSecondary(isDark)
                        else -> LegadoTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = rowShape,
                        color = rowBg,
                        border = if (isEInk && (!flatUi || isSelected)) {
                            BorderStroke(1.dp, if (isSelected) EinkDesign.ink(isDark) else EinkDesign.hairline(isDark))
                        } else null,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .clickable { onSelect(tpl) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AppText(
                                    text = tpl.name,
                                    style = LegadoTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = rowTextColor,
                                )
                                AppText(
                                    text = buildString {
                                        append(tpl.layout.label)
                                        append(" · ")
                                        append(
                                            when {
                                                tpl.isBuiltIn -> "内置"
                                                tpl.assetDir != null -> "ZIP 导入"
                                                tpl.isHtml -> "HTML 导入"
                                                else -> "自定义"
                                            }
                                        )
                                    },
                                    style = LegadoTheme.typography.labelSmall,
                                    color = rowSubColor,
                                )
                            }
                            if (!tpl.isBuiltIn) {
                                IconButton(onClick = { onEditCustom(tpl) }, modifier = Modifier.size(32.dp)) {
                                    AppIcon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "编辑",
                                        tint = rowTextColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { onDeleteCustom(tpl) }, modifier = Modifier.size(32.dp)) {
                                    AppIcon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "删除",
                                        tint = if (isEInk) rowTextColor else LegadoTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun AddTemplateActionDialog(
    onDismiss: () -> Unit,
    onDuplicateBuiltIn: () -> Unit,
    onImportHtml: () -> Unit,
    onImportZip: () -> Unit,
    onCreateTextTemplate: () -> Unit,
) {
    val isEInk = LegadoTheme.isEInk
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val itemShape = RoundedCornerShape(if (isEInk) 4.dp else 12.dp)
    val itemBg = if (isEInk) EinkDesign.paperAlt(isDark) else LegadoTheme.colorScheme.secondaryContainer
    val itemText = if (isEInk) EinkDesign.ink(isDark) else LegadoTheme.colorScheme.onSecondaryContainer

    val actions = listOf(
        "复制内置模板新建" to onDuplicateBuiltIn,
        "导入 HTML" to onImportHtml,
        "导入 ZIP" to onImportZip,
        "新建文字变量模板" to onCreateTextTemplate,
    )

    AppAlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = "添加模板",
        dismissText = "取消",
        onDismiss = onDismiss,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                actions.forEach { (label, onClick) ->
                    Surface(
                        shape = itemShape,
                        color = itemBg,
                        border = if (isEInk && !flatUi) BorderStroke(1.dp, EinkDesign.border(isDark)) else null,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(itemShape)
                            .clickable(onClick = onClick),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                        ) {
                            AppText(
                                text = label,
                                style = LegadoTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = itemText,
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun DuplicateBuiltInDialog(
    builtInTemplates: List<ExcerptShareTemplate>,
    onDismiss: () -> Unit,
    onPick: (ExcerptShareTemplate) -> Unit,
) {
    val isEInk = LegadoTheme.isEInk
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val itemShape = RoundedCornerShape(if (isEInk) 4.dp else 12.dp)
    val itemBg = if (isEInk) EinkDesign.paperAlt(isDark) else LegadoTheme.colorScheme.surfaceContainerHigh
    val itemText = if (isEInk) EinkDesign.ink(isDark) else LegadoTheme.colorScheme.onSurface

    AppAlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = "选择要复制的内置模板",
        dismissText = "取消",
        onDismiss = onDismiss,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                builtInTemplates.forEach { tpl ->
                    Surface(
                        shape = itemShape,
                        color = itemBg,
                        border = if (isEInk && !flatUi) BorderStroke(1.dp, EinkDesign.hairline(isDark)) else null,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(itemShape)
                            .clickable { onPick(tpl) },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            AppText(
                                text = tpl.name,
                                style = LegadoTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = itemText,
                            )
                            AppText(
                                text = tpl.layout.label,
                                style = LegadoTheme.typography.labelSmall,
                                color = if (isEInk) EinkDesign.inkSecondary(isDark) else LegadoTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun TemplateEditorDialog(
    initial: ExcerptShareTemplate,
    onDismiss: () -> Unit,
    onSave: (ExcerptShareTemplate) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial.name) }
    var layout by remember(initial) { mutableStateOf(initial.layout) }
    var headerText by remember(initial) { mutableStateOf(initial.headerText) }
    var badgeText by remember(initial) { mutableStateOf(initial.badgeText) }
    var footerPattern by remember(initial) { mutableStateOf(initial.footerPattern) }
    var htmlCode by remember(initial) { mutableStateOf(initial.htmlContent.orEmpty()) }
    val isHtmlTemplate = initial.isHtml

    AppAlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = when {
            isHtmlTemplate -> "编辑 HTML 模板"
            initial.id.isBlank() -> "新建笔记模板"
            else -> "编辑笔记模板"
        },
        confirmText = "保存模板",
        confirmEnabled = name.isNotBlank() && (!isHtmlTemplate || htmlCode.isNotBlank()),
        onConfirm = {
            onSave(
                initial.copy(
                    name = name,
                    layout = if (isHtmlTemplate) ExcerptTemplateLayout.HTML_CUSTOM else layout,
                    headerText = headerText,
                    badgeText = badgeText,
                    footerPattern = footerPattern,
                    htmlContent = if (isHtmlTemplate) htmlCode else null,
                    isBuiltIn = false,
                )
            )
        },
        dismissText = "取消",
        onDismiss = onDismiss,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "模板名称",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isHtmlTemplate) {
                    AppTextField(
                        value = htmlCode,
                        onValueChange = { htmlCode = it },
                        label = "HTML 模板源码",
                        singleLine = false,
                        minLines = 6,
                        maxLines = 12,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppText(
                        text = "支持变量：{{content}} / {{quote}} 摘录、{{note}} 笔记、{{book}} 书名、{{author}} 作者、{{chapter}} 章节、{{progress}} 进度、{{date}} 日期",
                        style = LegadoTheme.typography.labelSmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    AppText(
                        text = "卡片版式",
                        style = LegadoTheme.typography.labelMedium,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                    val builtInLayouts = remember {
                        ExcerptTemplateLayout.entries.filterNot { it == ExcerptTemplateLayout.HTML_CUSTOM }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(builtInLayouts, key = { it.id }) { item ->
                            SelectableOptionChip(
                                label = item.label,
                                selected = item == layout,
                                onClick = { layout = item },
                            )
                        }
                    }
                    AppTextField(
                        value = headerText,
                        onValueChange = { headerText = it },
                        label = "顶部标牌文案",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppTextField(
                        value = badgeText,
                        onValueChange = { badgeText = it },
                        label = "副标题 / 成就徽章",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppTextField(
                        value = footerPattern,
                        onValueChange = { footerPattern = it },
                        label = "底部署名模板",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppText(
                        text = "可用变量：{book} 书名、{author} 作者、{chapter} 章节、{progress} 进度、{date} 日期",
                        style = LegadoTheme.typography.labelSmall,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}
