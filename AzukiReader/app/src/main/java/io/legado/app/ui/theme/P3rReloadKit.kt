package io.legado.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Persona 3 Reload (视频 2 & 视频 3) 1:1 沉浸式原生 UI 组件库。
 * 所有 Signal 引擎页面共享同一套深海钴蓝水波舞台、斜切构图、反白弹射选中与电光青发光细节。
 */
internal val P3rRowShape = CutCornerShape(topEnd = 14.dp, bottomStart = 8.dp)
internal val P3rPlateShape = CutCornerShape(topEnd = 9.dp, bottomStart = 6.dp)
internal val P3rTagShape = CutCornerShape(topEnd = 6.dp, bottomStart = 4.dp)

/**
 * 全屏深海钴蓝水波焦散舞台（1:1 对齐视频 3 ITEM / COMMU / EQUIP / SYSTEM 背景）。
 */
@Composable
internal fun P3rOceanStageBackdrop(
    modifier: Modifier = Modifier,
    watermark: String = "RELOAD",
    splitLightShard: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier = modifier
            .drawWithCache {
                val w = size.width
                val h = size.height

                // 深海钴蓝渐变（对齐视频 3 00:08–00:38）
                val oceanGrad = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF0094FF),
                        0.16f to Color(0xFF0057EA),
                        0.54f to Color(0xFF002BB8),
                        1.00f to Color(0xFF030E36),
                    )
                )

                // 顶部水波焦散辉光
                val causticGlow = Brush.radialGradient(
                    colors = listOf(
                        Color(0x9980F4FF),
                        Color(0x4000D0FF),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.78f, h * 0.06f),
                    radius = w * 0.92f,
                )

                // 左侧斜切冰白光束（EQUIP / COMMU 风格斜切分屏）
                val leftShard = Path().apply {
                    moveTo(0f, h * 0.04f)
                    lineTo(w * (if (splitLightShard) 0.42f else 0.22f), 0f)
                    lineTo(w * (if (splitLightShard) 0.14f else 0.08f), h * 0.46f)
                    lineTo(0f, h * 0.56f)
                    close()
                }
                val cyanEdge = Path().apply {
                    moveTo(w * (if (splitLightShard) 0.41f else 0.21f), 0f)
                    lineTo(w * (if (splitLightShard) 0.45f else 0.25f), 0f)
                    lineTo(w * (if (splitLightShard) 0.17f else 0.11f), h * 0.46f)
                    lineTo(w * (if (splitLightShard) 0.13f else 0.07f), h * 0.46f)
                    close()
                }

                // 底部深海夜蓝斜切锚带
                val lowerAbyss = Path().apply {
                    moveTo(0f, h * 0.76f)
                    lineTo(w, h * 0.64f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                // 水波折射曲线
                val rippleA = Path().apply {
                    moveTo(w * 0.18f, h * 0.08f)
                    cubicTo(w * 0.46f, h * 0.04f, w * 0.72f, h * 0.12f, w * 1.05f, h * 0.06f)
                }
                val rippleB = Path().apply {
                    moveTo(w * 0.28f, h * 0.14f)
                    cubicTo(w * 0.56f, h * 0.10f, w * 0.80f, h * 0.18f, w * 1.05f, h * 0.12f)
                }

                onDrawBehind {
                    drawRect(oceanGrad)
                    drawRect(causticGlow)
                    // P3R 月相几何双环
                    drawCircle(
                        color = SignalDesign.p3rCyan.copy(alpha = 0.09f),
                        radius = w * 0.48f,
                        center = Offset(w * 0.80f, h * 0.44f),
                        style = Stroke(width = 2.5f),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.05f),
                        radius = w * 0.36f,
                        center = Offset(w * 0.80f, h * 0.44f),
                        style = Stroke(width = 1.5f),
                    )
                    drawPath(rippleA, SignalDesign.p3rIce.copy(alpha = 0.30f), style = Stroke(width = 5f))
                    drawPath(rippleB, SignalDesign.p3rCyan.copy(alpha = 0.20f), style = Stroke(width = 3f))
                    drawPath(lowerAbyss, Color(0x66020A24))
                    drawPath(
                        leftShard,
                        Color.White.copy(alpha = if (splitLightShard) 0.18f else 0.11f),
                    )
                    drawPath(cyanEdge, SignalDesign.p3rCyan.copy(alpha = 0.36f))
                }
            },
    ) {
        // 巨大斜切背景英文水印（对齐视频 3 ITEM / COMMU / EQUIP）
        if (watermark.isNotBlank()) {
            Text(
                text = watermark,
                color = Color.White.copy(alpha = 0.065f),
                fontSize = 96.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                letterSpacing = (-3).sp,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .offset(x = (-10).dp, y = 24.dp)
                    .graphicsLayer { rotationZ = -6.5f },
            )
        }
        content()
    }
}

/**
 * P3R 顶栏（1:1 对齐视频 3 00:09 ITEM / 00:26 COMMU：绯红 < > 箭头 + 倾斜纯白大标题条 + 发光青色底线）。
 */
@Composable
internal fun P3rTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable (ColumnScope.() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xDD0049D4),
                        Color(0xAA0036AE),
                        Color.Transparent,
                    )
                )
            )
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            navigationIcon()

            // 倾斜纯白主标题铭牌（带绯红箭头与黑红硬投影）
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "◀",
                    color = SignalDesign.scarlet,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                )
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .graphicsLayer { rotationZ = -2.2f }
                        .drawWithCache {
                            val outline = P3rPlateShape.createOutline(size, layoutDirection, this)
                            val shift = 3.5.dp.toPx()
                            onDrawBehind {
                                translate(shift, shift) { drawOutline(outline, SignalDesign.p3rNavy) }
                                translate(shift * 0.5f, shift * 0.5f) { drawOutline(outline, SignalDesign.scarlet) }
                            }
                        }
                        .clip(P3rPlateShape)
                        .background(Color.White)
                        .border(1.8.dp, SignalDesign.p3rNavy, P3rPlateShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Column {
                        Text(
                            text = title,
                            color = SignalDesign.p3rNavy,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                color = SignalDesign.p3rCobalt,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Text(
                    text = "▶",
                    color = SignalDesign.scarlet,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = actions,
            )
        }

        bottomContent?.invoke(this)

        // 底部电光青斜光分割线
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(SignalDesign.p3rCyan, SignalDesign.p3rAzure, Color.Transparent),
                    )
                ),
        )
    }
}

/**
 * P3R 分组标题条（1:1 对齐视频 3 00:09 分类铭牌：绯红箭头 + 纯白斜切块 + 发光青色尾线）。
 */
@Composable
internal fun P3rSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "◀",
            color = SignalDesign.scarlet,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
        )
        Box(
            modifier = Modifier
                .graphicsLayer { rotationZ = -2f }
                .drawWithCache {
                    val outline = P3rTagShape.createOutline(size, layoutDirection, this)
                    onDrawBehind {
                        translate(2.5.dp.toPx(), 2.5.dp.toPx()) {
                            drawOutline(outline, SignalDesign.p3rNavy)
                        }
                    }
                }
                .clip(P3rTagShape)
                .background(Color.White)
                .padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
            Text(
                text = title,
                color = SignalDesign.p3rNavy,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                letterSpacing = 0.5.sp,
                maxLines = 1,
            )
        }
        Text(
            text = "▶",
            color = SignalDesign.scarlet,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.8.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(SignalDesign.p3rCyan.copy(alpha = 0.85f), Color.Transparent),
                    )
                ),
        )
    }
}

/**
 * P3R 斜切列表/设置行（1:1 对齐视频 3 00:09 ITEM 列表：深海蓝平行四边形条 + 电光青边框 + 按下瞬间整条炸白+绯红阴影）。
 */
@Composable
internal fun P3rSettingRow(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    option: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shiftX by animateDpAsState(
        targetValue = if (pressed) 6.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "P3rSettingRowShift",
    )
    val bgColor by animateColorAsState(
        targetValue = if (pressed) Color.White else Color(0xE8072372),
        label = "P3rSettingRowBg",
    )
    val titleColor = if (pressed) SignalDesign.p3rNavy else Color.White
    val descColor = if (pressed) SignalDesign.p3rCobalt else SignalDesign.p3rIce.copy(alpha = 0.84f)
    val borderColor = if (pressed) SignalDesign.scarlet else SignalDesign.p3rCyan.copy(alpha = 0.62f)
    val hasAction = onClick != null || onLongClick != null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 4.dp, bottom = 4.dp)
            .offset(x = shiftX)
            .alpha(if (enabled) 1f else 0.48f)
            .graphicsLayer { rotationZ = -1.1f }
            .drawWithCache {
                val outline = P3rRowShape.createOutline(size, layoutDirection, this)
                val shift = 4.dp.toPx()
                onDrawBehind {
                    translate(shift, shift) {
                        drawOutline(outline, if (pressed) SignalDesign.scarlet else Color(0xBB020A24))
                    }
                }
            }
            .clip(P3rRowShape)
            .background(bgColor)
            .border(if (pressed) 2.dp else 1.2.dp, borderColor, P3rRowShape)
            .then(
                if (hasAction) {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        onClick = { onClick?.invoke() },
                        onLongClick = onLongClick,
                    )
                } else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leading != null) {
                CompositionLocalProvider(
                    LocalContentColor provides if (pressed) SignalDesign.scarlet else SignalDesign.p3rCyan
                ) {
                    leading()
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    color = titleColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!description.isNullOrBlank()) {
                    Text(
                        text = description,
                        color = descColor,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!option.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(P3rTagShape)
                            .background(if (pressed) SignalDesign.p3rNavy else SignalDesign.p3rCobalt)
                            .border(1.dp, SignalDesign.p3rCyan, P3rTagShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = option,
                            color = if (pressed) SignalDesign.p3rCyan else Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (trailing != null) {
                CompositionLocalProvider(
                    LocalContentColor provides if (pressed) SignalDesign.scarlet else SignalDesign.p3rCyan
                ) {
                    trailing()
                }
            }
        }
    }
}

/**
 * P3R 斜切硬核开关（替代圆角安卓 Switch：ON 为电光青发光条+纯白斜块，OFF 为深海夜蓝+青框）。
 */
@Composable
internal fun P3rAngularSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val trackShape = CutCornerShape(topEnd = 8.dp, bottomStart = 6.dp)
    val thumbShape = CutCornerShape(topEnd = 5.dp, bottomStart = 4.dp)
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "P3rSwitchThumb",
    )
    val trackBg by animateColorAsState(
        targetValue = if (checked) SignalDesign.p3rCyan else Color(0xFF04133D),
        label = "P3rSwitchBg",
    )

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .width(52.dp)
            .height(26.dp)
            .graphicsLayer { rotationZ = -4f }
            .clip(trackShape)
            .background(trackBg)
            .border(
                width = 1.6.dp,
                color = if (checked) Color.White else SignalDesign.p3rCyan.copy(alpha = 0.72f),
                shape = trackShape,
            )
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = if (checked) "ON" else "OFF",
            color = if (checked) SignalDesign.p3rNavy else SignalDesign.p3rCyan.copy(alpha = 0.7f),
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            fontStyle = FontStyle.Italic,
            modifier = Modifier
                .align(if (checked) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 5.dp),
        )
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(width = 22.dp, height = 18.dp)
                .clip(thumbShape)
                .background(if (checked) Color.White else SignalDesign.p3rCobalt)
                .border(
                    1.2.dp,
                    if (checked) SignalDesign.scarlet else SignalDesign.p3rCyan,
                    thumbShape,
                ),
        )
    }
}

/**
 * P3R COMMU 列表行（1:1 对齐视频 3 00:25 COMMU LIST：
 * - 首项/选中项：纯白斜切大条 + 绯红/深蓝双阴影 + 绯红角标 + 深蓝底说明条
 * - 其余项：亮钴蓝上条 + 电光青编号 + 深海夜蓝底说明条）
 */
@Composable
internal fun P3rCommuRow(
    index: Int,
    label: String,
    description: String = "",
    selected: Boolean = false,
    badge: String? = null,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val lit = selected || pressed
    val shiftX by animateDpAsState(
        targetValue = if (lit) 8.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f),
        label = "P3rCommuShift",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 1.03f else if (selected) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f),
        label = "P3rCommuScale",
    )

    val rowShape = CutCornerShape(topEnd = 16.dp, bottomStart = 10.dp)
    val indexText = "%02d".format(index + 1)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 6.dp, bottom = 5.dp)
            .offset(x = shiftX)
            .graphicsLayer {
                rotationZ = -2.8f
                scaleX = scale
                scaleY = scale
            }
            .drawWithCache {
                val outline = rowShape.createOutline(size, layoutDirection, this)
                val shift = 5.dp.toPx()
                onDrawBehind {
                    if (lit) {
                        translate(shift + 2.dp.toPx(), shift + 2.dp.toPx()) {
                            drawOutline(outline, SignalDesign.p3rNavy)
                        }
                        translate(shift * 0.65f, shift * 0.65f) {
                            drawOutline(outline, SignalDesign.scarlet)
                        }
                    } else {
                        translate(shift, shift) {
                            drawOutline(outline, Color(0xBB020A24))
                        }
                    }
                }
            }
            .clip(rowShape)
            .background(if (lit) Color.White else SignalDesign.p3rCobalt)
            .border(
                width = if (lit) 2.dp else 1.5.dp,
                color = if (lit) SignalDesign.p3rNavy else SignalDesign.p3rCyan.copy(alpha = 0.78f),
                shape = rowShape,
            )
            .clickable(interaction, null, onClick = onClick),
    ) {
        // 上半部主条（纯白高亮 or 亮钴蓝）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 左侧斜切编号块
            Box(
                modifier = Modifier
                    .clip(P3rTagShape)
                    .background(if (lit) SignalDesign.scarlet else SignalDesign.p3rNavy)
                    .border(1.2.dp, if (lit) SignalDesign.p3rNavy else SignalDesign.p3rCyan, P3rTagShape)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = indexText,
                    color = if (lit) Color.White else SignalDesign.p3rCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                )
            }

            if (icon != null) {
                CompositionLocalProvider(
                    LocalContentColor provides if (lit) SignalDesign.scarlet else SignalDesign.p3rCyan
                ) {
                    icon()
                }
            }

            Text(
                text = label,
                style = TextStyle(
                    color = if (lit) SignalDesign.p3rNavy else Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    shadow = if (!lit) Shadow(Color(0x88020A24), Offset(1.5f, 1.5f), 2f) else null,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            if (!badge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(P3rTagShape)
                        .background(if (lit) SignalDesign.p3rNavy else SignalDesign.p3rCyan)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = badge,
                        color = if (lit) SignalDesign.p3rCyan else SignalDesign.p3rNavy,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                    )
                }
            }

            Text(
                text = "▶",
                color = if (lit) SignalDesign.scarlet else SignalDesign.p3rCyan,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
            )
        }

        // 下半部深海夜蓝说明条（1:1 视频 3 00:25 特别课外活动部 / 同班同学 黑蓝底条）
        if (description.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (lit) SignalDesign.p3rNavy else Color(0xFF04133D))
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                Text(
                    text = description,
                    color = if (lit) SignalDesign.p3rIce else SignalDesign.p3rIce.copy(alpha = 0.85f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
