package io.legado.app.ui.widget.components.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import io.legado.app.core.designsystem.wenku8.effects.wenku8Press
import io.legado.app.core.designsystem.wenku8.effects.archiveReveal
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.SignalDesign
import io.legado.app.ui.theme.appPressScale
import io.legado.app.ui.widget.components.AppContainerBackgroundType
import io.legado.app.ui.widget.components.appContainerBackground
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import ui.feice.mochi.shape.MochiRoundedRectangle

@Composable
private fun BaseCardContent(
    modifier: Modifier = Modifier,
    shape: Shape,
    useItemBackground: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!useItemBackground) {
        Column(modifier = modifier, content = content)
        return
    }

    Box(modifier = modifier) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .appContainerBackground(type = AppContainerBackgroundType.Item)
        )
        Column(content = content)
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
private fun BaseCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    cornerRadius: Dp = MiuixCardDefaults.CornerRadius,
    containerColor: Color? = null,
    contentColor: Color? = null,
    elevation: Dp = 0.dp,
    border: BorderStroke? = null,
    /**
     * 只在全局"覆盖卡片边框"打开时改写边框**颜色**（粗细默认仍跟全局，可用 [forcedBorderWidthExtra] 加粗）；
     * null（默认）= 完全按原逻辑，全局覆盖分支用配置色。
     * 用于"颜色必须赢"的标识（如阅读主题里"正在使用"的主色框，不能被全局色吃掉）。
     */
    forcedBorderColor: Color? = null,
    /**
     * 只在全局"覆盖卡片边框"打开时，在全局粗细之上再加粗这么多（全局 1dp + 1dp ⇒ 2dp）。
     * 用于"连粗细也要和全局框区分开"的标识。默认 0.dp = 不加粗。
     */
    forcedBorderWidthExtra: Dp = 0.dp,
    alpha: Float = 1f,
    useItemBackground: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val isCoui = LegadoTheme.composeEngine == ComposeEngine.Coui
    val isSignal = LegadoTheme.isSignal
    val isEInk = LegadoTheme.isEInk
    val defaultCardColor = if (isCoui) {
        LegadoTheme.colorScheme.cardContainer
    } else {
        LegadoTheme.colorScheme.surfaceContainer
    }
    val resolvedContainerColor = (containerColor ?: defaultCardColor)
        .let { it.copy(alpha = it.alpha * alpha) }
    val themeSettings = LocalAppUiConfiguration.current.theme
    val isTransparent = containerColor == Color.Transparent
    val resolvedCornerRadius = when {
        isEInk -> 4.dp
        LegadoTheme.isWenku8 -> 4.dp
        isSignal -> 12.dp
        themeSettings.overrideBaseCardCornerRadius -> themeSettings.baseCardCornerRadius.dp
        isCoui && cornerRadius == MiuixCardDefaults.CornerRadius -> 22.dp
        else -> cornerRadius
    }
    val resolvedBorder = if (isEInk && !isTransparent) {
        border ?: BorderStroke(1.1.dp, io.legado.app.ui.theme.EinkDesign.border(LegadoTheme.isDark))
    } else if (isSignal && !isTransparent) {
        border ?: BorderStroke(
            1.4.dp,
            SignalDesign.p3rCyan.copy(alpha = 0.68f),
        )
    } else if (LegadoTheme.isWenku8 && !isTransparent) {
        border ?: BorderStroke(.5.dp, LegadoTheme.colorScheme.outlineVariant)
    } else if (themeSettings.overrideBaseCardBorder) {
        val configuredColor = if (LegadoTheme.isDark) {
            themeSettings.baseCardBorderColorNight
        } else {
            themeSettings.baseCardBorderColor
        }
        BorderStroke(
            themeSettings.baseCardBorderWidth.dp + forcedBorderWidthExtra,
            // 调用方点名要的颜色优先（"正在使用"的主色框不能被全局色吃掉）
            forcedBorderColor
                ?: configuredColor.takeIf { it != 0 }?.let(::Color)
                ?: LegadoTheme.colorScheme.outlineVariant
        )
    } else {
        border
    }
    val resolvedShape = if (isSignal) {
        SignalDesign.cover
    } else if (LegadoTheme.composeEngine == ComposeEngine.Mochi) {
        MochiRoundedRectangle(resolvedCornerRadius)
    } else {
        RoundedCornerShape(resolvedCornerRadius)
    }
    val interactions = remember { MutableInteractionSource() }
    val clickableModifier = if (onClick != null || onLongClick != null) {
        modifier
            .then(if (!isEInk) Modifier.wenku8Press(interactions) else Modifier)
            .appPressScale(interactions, enabled = !LegadoTheme.isWenku8 && !isEInk)
            .clip(resolvedShape)
            .combinedClickable(
                interactionSource = interactions,
                indication = if (LegadoTheme.isWenku8 || isEInk) null else androidx.compose.foundation.LocalIndication.current,
                onClick = { onClick?.invoke() },
                onLongClick = onLongClick
            )
    } else {
        modifier
    }
    // 真正无框融入式扁平化：彻底去条条框框、去阴影、去贴在背景上的圆角白卡片，
    // 常规卡片容器色直接透明融入页面纯色背景，仅保留明确功能强调色（如主色选中态/错误提示）。
    // 非扁平化且开启自定义背景图时，中性卡片使用轻度半透明白/深灰底（alpha = 0.82f），与壁纸自然融合。
    val flatUi = LocalFlatUiEnabled.current
    val hasImageBg = themeSettings.hasBackgroundImage(LegadoTheme.isDark) || io.legado.app.ui.theme.LocalAppBackgroundRendered.current
    val finalBorder = if (flatUi) null else resolvedBorder
    val isNeutralCardColor = containerColor == null ||
        containerColor == LegadoTheme.colorScheme.cardContainer ||
        containerColor == LegadoTheme.colorScheme.surface ||
        containerColor == LegadoTheme.colorScheme.surfaceContainer ||
        containerColor == LegadoTheme.colorScheme.surfaceContainerLow ||
        containerColor == LegadoTheme.colorScheme.surfaceContainerLowest ||
        containerColor == LegadoTheme.colorScheme.surfaceContainerHigh
    val cardOpacityFactor = if (themeSettings.cardBlurEnabled) {
        themeSettings.glassCardBackgroundOpacity.coerceIn(30, 100) / 100f
    } else 1f
    val finalContainerColor = when {
        isTransparent -> Color.Transparent
        isEInk && isNeutralCardColor -> io.legado.app.ui.theme.EinkDesign.paper(LegadoTheme.isDark)
        flatUi && isNeutralCardColor -> Color.Transparent
        !flatUi && hasImageBg && isNeutralCardColor -> {
            val baseSurface = LegadoTheme.colorScheme.surfaceContainer
            val themeAlpha = (themeSettings.containerOpacity.coerceIn(15, 100) / 100f)
            baseSurface.copy(alpha = (themeAlpha * alpha * cardOpacityFactor).coerceIn(0.15f, 1f))
        }
        themeSettings.cardBlurEnabled && !flatUi && isNeutralCardColor ->
            resolvedContainerColor.copy(alpha = (resolvedContainerColor.alpha * cardOpacityFactor).coerceIn(0.30f, 1f))
        flatUi -> resolvedContainerColor
        else -> resolvedContainerColor
    }
    val finalShape = if (isEInk) RoundedCornerShape(4.dp) else if (flatUi && !isSignal) RoundedCornerShape(8.dp) else resolvedShape
    Surface(
        modifier = clickableModifier,
        shape = finalShape,
        color = finalContainerColor,
        contentColor = contentColor ?: LegadoTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = if (flatUi || isEInk) 0.dp else elevation,
        border = finalBorder
    ) {
        BaseCardContent(
            shape = finalShape,
            useItemBackground = useItemBackground && !flatUi,
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    cornerRadius: Dp = MiuixCardDefaults.CornerRadius,
    containerColor: Color? = null,
    contentColor: Color? = null,
    elevation: Dp = 0.dp,
    border: BorderStroke? = null,
    /** 见 [BaseCard.forcedBorderColor]：只在全局覆盖边框时改写颜色，宽度不占空间、也不影响布局 */
    forcedBorderColor: Color? = null,
    /** 见 [BaseCard.forcedBorderWidthExtra]：全局覆盖边框时在全局粗细之上再加粗 */
    forcedBorderWidthExtra: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    BaseCard(
        modifier = modifier,
        onClick = onClick,
        onLongClick = onLongClick,
        cornerRadius = cornerRadius,
        containerColor = containerColor,
        contentColor = contentColor,
        elevation = elevation,
        border = border,
        forcedBorderColor = forcedBorderColor,
        forcedBorderWidthExtra = forcedBorderWidthExtra,
        alpha = LocalAppUiConfiguration.current.theme.containerOpacity / 100f,
        useItemBackground = true,
        content = content
    )
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun NormalCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    cornerRadius: Dp = MiuixCardDefaults.CornerRadius,
    containerColor: Color? = null,
    contentColor: Color? = null,
    elevation: Dp = 0.dp,
    border: BorderStroke? = null,
    /** 见 [BaseCard.forcedBorderColor]：只在全局覆盖边框时改写颜色，宽度不占空间、也不影响布局 */
    forcedBorderColor: Color? = null,
    /** 见 [BaseCard.forcedBorderWidthExtra]：全局覆盖边框时在全局粗细之上再加粗 */
    forcedBorderWidthExtra: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    BaseCard(
        modifier = modifier,
        onClick = onClick,
        onLongClick = onLongClick,
        cornerRadius = cornerRadius,
        containerColor = containerColor,
        contentColor = contentColor,
        elevation = elevation,
        border = border,
        forcedBorderColor = forcedBorderColor,
        forcedBorderWidthExtra = forcedBorderWidthExtra,
        alpha = 1f,
        useItemBackground = false,
        content = content
    )
}
