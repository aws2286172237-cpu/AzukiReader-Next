package io.legado.app.ui.book.read.sheet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.legado.app.R
import io.legado.app.ui.theme.AppMotion
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.ProvideAppContentColor
import io.legado.app.ui.widget.components.button.series.SmallTonalButton
import io.legado.app.ui.widget.components.modalBottomSheet.LocalReaderSheetBackdropColor
import io.legado.app.ui.widget.components.text.AppText

/**
 * 阅读页子面板统一容器（对齐「阅读界面」图 4 风格）：
 * - 取消灰暗全屏虚化遮罩、取消顶部圆角卡片与拖拽横杠，正上方阅读正文保持明亮清晰可见；
 * - 全宽方正贴底布局 + 顶部柔和垂直渐变融进当前阅读纸张底色；
 * - 顶部统一「← 圆形返回按钮 + 标题 + 右侧操作」排布，支持点击上方空白区或返回键丝滑收起。
 */
@Composable
fun ReaderUnifiedOverlaySheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    maxHeightFraction: Float = 0.72f,
    contentPaddingEnabled: Boolean = true,
    showBackHeader: Boolean = true,
    endAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (show) {
        BackHandler(enabled = true) {
            onDismissRequest()
        }
    }

    val flatUi = LocalFlatUiEnabled.current
    val baseColor = LocalReaderSheetBackdropColor.current ?: LegadoTheme.colorScheme.surface
    val contentColor = LegadoTheme.colorScheme.onSurface
    val density = LocalDensity.current
    val windowHeightPx = LocalWindowInfo.current.containerSize.height
    val maxSheetHeight: Dp = with(density) {
        (windowHeightPx.toDp() * maxHeightFraction.coerceIn(0.45f, 0.88f)).coerceAtLeast(320.dp)
    }
    val fadeBrush = remember(baseColor, flatUi) {
        if (flatUi) {
            Brush.verticalGradient(
                0.0f to baseColor.copy(alpha = 0f),
                0.06f to baseColor.copy(alpha = 0.94f),
                1.0f to baseColor.copy(alpha = 1f),
            )
        } else {
            Brush.verticalGradient(
                0.0f to baseColor.copy(alpha = 0f),
                0.09f to baseColor.copy(alpha = 0.62f),
                0.22f to baseColor.copy(alpha = 0.92f),
                1.0f to baseColor.copy(alpha = 0.98f),
            )
        }
    }
    val horizontalInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Horizontal)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(30f),
    ) {
        if (show) {
            // 透明点击关闭层：不遮暗、不模糊正文，点击面板上方正文区直接收起
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest,
                    ),
            )
        }

        AnimatedVisibility(
            visible = show,
            enter = AppMotion.readerBottomEnter(),
            exit = AppMotion.readerBottomExit(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            ProvideAppContentColor(contentColor) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheetHeight)
                        .background(fadeBrush)
                        // 拦截面板内部点击，避免透传给上方关闭层
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .windowInsetsPadding(horizontalInsets)
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(top = 24.dp, bottom = 12.dp)
                        .then(modifier),
                ) {
                    if (showBackHeader || !title.isNullOrBlank() || endAction != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (showBackHeader) {
                                    SmallTonalButton(
                                        onClick = onDismissRequest,
                                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.back),
                                    )
                                }
                                if (!title.isNullOrBlank()) {
                                    if (showBackHeader) Spacer(modifier = Modifier.width(12.dp))
                                    AppText(
                                        text = title,
                                        style = LegadoTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (endAction != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                endAction()
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .then(
                                if (contentPaddingEnabled) Modifier.padding(horizontal = 16.dp)
                                else Modifier
                            ),
                        content = content,
                    )
                }
            }
        }
    }
}
