package io.legado.app.ui.theme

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ── 内部形状常量 ──────────────────────────────────────────────────────────────
/** 卡片票角：右上+左下不对称切 */
private val ticket = CutCornerShape(topEnd = 10.dp, bottomStart = 5.dp)
/** 贴纸/标签形：左上+右下等切，微斜 */
private val tape   = CutCornerShape(topStart = 5.dp, bottomEnd = 5.dp)

// ─────────────────────────────────────────────────────────────────────────────
// SignalShell — MaterialTheme 包装，注入 Signal 色板/字重/形状
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun SignalShell(dark: Boolean, content: @Composable () -> Unit) {
    val base = MaterialTheme.typography
    MaterialTheme(
        colorScheme = SignalDesign.getColorScheme(dark),
        typography  = remember(base) { SignalDesign.typography(base) },
        shapes      = SignalDesign.shapes,
        content     = content
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// SignalPanel — 核心卡片容器
//
// 对齐参考图：
//   • 硬阴影：黑色 7dp 偏移（图中卡片投影色为 ink 而非红色）
//   • 选中态：lime 底 + ink 文字（书架选中项/Tab 激活）
//   • 描边：2.5dp 粗黑框，漫画感
//   • 右下角三角网点纹理（textured=true 时）
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun SignalPanel(
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    textured: Boolean = false,
    motion: Boolean = true,
    role: Role = Role.Button,
    onLongClick: (() -> Unit)? = null,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors     = MaterialTheme.colorScheme
    val active     = selected == true
    val foreground = if (active) Color.White else colors.onSurface
    val fill       = if (active) SignalDesign.p3rCobalt else colors.surfaceContainerLow
    val shape      = if (selected == null) SignalDesign.cover else ticket
    val interaction = remember { MutableInteractionSource() }
    val pressed     by interaction.collectIsPressedAsState()
    val response = animateFloatAsState(
        targetValue = when {
            !motion  -> 0f
            pressed  -> -1f
            active   -> .5f
            else     -> 0f
        },
        animationSpec = spring(dampingRatio = .65f, stiffness = 680f),
        label = "SignalPress"
    )
    val input = when {
        onClick == null     -> Modifier
        onLongClick != null -> Modifier.combinedClickable(
            interactionSource = interaction, indication = null,
            role = role, onLongClick = onLongClick, onClick = onClick
        )
        selected == null    -> Modifier.clickable(interaction, null, role = role, onClick = onClick)
        else                -> Modifier.selectable(selected, interaction, null, role = role, onClick = onClick)
    }
    Box(
        modifier
            .padding(end = 7.dp, bottom = 7.dp)
            .then(if (onClick != null) Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp) else Modifier)
            .graphicsLayer {
                val v = response.value
                scaleX       = 1f + .04f * v
                scaleY       = scaleX
                rotationZ    = -2f * v
                translationY = -3.dp.toPx() * v
            }
            .drawWithCache {
                val outline = shape.createOutline(size, layoutDirection, this)
                val shift   = 7.dp.toPx()
                onDrawBehind { translate(shift, shift) { drawOutline(outline, SignalDesign.ink) } }
            }
            .clip(shape)
            .background(fill)
            .then(if (textured) Modifier.drawWithCache {
                val step   = 6.dp.toPx()
                val radius = 1.2.dp.toPx()
                val dots   = foreground.copy(alpha = .09f)
                onDrawBehind {
                    repeat(10) { row ->
                        repeat(10 - row) { col ->
                            drawCircle(dots, radius, Offset(size.width - step * (col + 1), step * (row + 1)))
                        }
                    }
                }
            } else Modifier)
            .border(2.5.dp, SignalDesign.ink, shape)
            .then(input)
            .then(if (compact) Modifier.padding(3.dp) else Modifier.padding(horizontal = 14.dp, vertical = 10.dp)),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides foreground) { content() }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SignalAction — 文字按钮 / 导航 Tab（内联版，不走 SignalPanel）
//
// 对齐参考图底栏：
//   • 选中：scarlet 红底 + 白字
//   • 未选中：paper/surfaceContainerLow 底 + ink 文字
//   • 两种状态均有 7dp 黑色硬阴影
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun SignalAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    motion: Boolean = true
) {
    val active     = selected == true
    val colors     = MaterialTheme.colorScheme
    val fill       = if (active) SignalDesign.p3rCobalt else colors.surfaceContainerLow
    val foreground = if (active) Color.White else colors.onSurface
    val shape      = ticket
    val interaction = remember { MutableInteractionSource() }
    val pressed     by interaction.collectIsPressedAsState()
    val response = animateFloatAsState(
        targetValue = if (pressed) -0.8f else if (active) 0.4f else 0f,
        animationSpec = spring(dampingRatio = .65f, stiffness = 700f),
        label = "SignalActionPress"
    )
    Box(
        modifier
            .padding(end = 7.dp, bottom = 7.dp)
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                val v = response.value
                scaleX       = 1f + .03f * v
                scaleY       = scaleX
                translationY = -2.dp.toPx() * v
            }
            .drawWithCache {
                val outline = shape.createOutline(size, layoutDirection, this)
                val shift   = 7.dp.toPx()
                onDrawBehind { translate(shift, shift) { drawOutline(outline, SignalDesign.ink) } }
            }
            .clip(shape)
            .background(fill)
            .border(2.5.dp, SignalDesign.ink, shape)
            .selectable(active, interaction, null, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides foreground) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SignalSticker — 贴纸标签（书架卡片、"READING NOW" 等）
//
// 对齐参考图：旋转 -3°，lime 底黑字黑框，tape 形状
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun SignalSticker(label: String, modifier: Modifier = Modifier) {
    Text(
        label,
        modifier
            .rotate(-3f)
            .background(SignalDesign.p3rCobalt, tape)
            .border(2.dp, SignalDesign.p3rCyan, tape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        color         = Color.White,
        fontWeight    = FontWeight.Black,
        fontSize      = 12.sp,
        fontStyle     = FontStyle.Italic,
        letterSpacing = 0.5.sp
    )
}

@Composable
internal fun SignalBadge(label: String, modifier: Modifier = Modifier) {
    Text(
        label,
        modifier
            .background(SignalDesign.p3rCobalt, SignalDesign.badge)
            .border(1.8.dp, SignalDesign.p3rCyan, SignalDesign.badge)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        color         = Color.White,
        fontWeight    = FontWeight.Black,
        fontStyle     = FontStyle.Italic,
        fontSize      = 11.sp,
        letterSpacing = 0.3.sp
    )
}

@Composable
internal fun SignalProgress(fraction: Float, modifier: Modifier = Modifier) {
    val value = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f
    Box(
        modifier
            .progressSemantics(value)
            .fillMaxWidth()
            .height(12.dp)
            .clip(tape)
            .background(Color.White)
            .border(2.dp, SignalDesign.p3rNavy, tape)
            .padding(2.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth(value)
                .height(8.dp)
                .background(SignalDesign.p3rCobalt, tape)
        )
    }
}

@Composable
internal fun SignalValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val isOn = value.equals("ON", ignoreCase = true) || value.equals("开", ignoreCase = true)
    Row(
        modifier
            .padding(end = 7.dp, bottom = 7.dp)
            .drawWithCache {
                val outline = ticket.createOutline(size, layoutDirection, this)
                val shift   = 6.dp.toPx()
                onDrawBehind { translate(shift, shift) { drawOutline(outline, SignalDesign.p3rCobalt.copy(alpha = 0.85f)) } }
            }
            .clip(ticket)
            .background(Color.White)
            .border(2.2.dp, SignalDesign.p3rNavy, ticket)
            .then(if (onClick != null) Modifier.clickable(interaction, null, onClick = onClick) else Modifier)
            .padding(start = 14.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment    = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            modifier   = Modifier.weight(1f),
            style      = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.ExtraBold,
            color      = SignalDesign.p3rNavy
        )
        Box(
            Modifier
                .background(if (isOn) SignalDesign.p3rCobalt else SignalDesign.p3rNavy, SignalDesign.badge)
                .border(1.8.dp, SignalDesign.p3rCyan, SignalDesign.badge)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                value,
                fontWeight    = FontWeight.Black,
                fontStyle     = FontStyle.Italic,
                fontSize      = 12.sp,
                color         = if (isOn) Color.White else SignalDesign.p3rCyan,
                letterSpacing = 0.6.sp
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SignalNavBar — Signal 专用底部导航栏容器
//
// 对齐参考图：整体黑底（ink），顶部细红线分割，包含 navigationBarsPadding
// 内部 item 由调用方提供（Icon + 文字 + 选中状态）
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun SignalNavBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Column(modifier) {
        // 顶部 2dp 红色分割线（P5R UI 特征）
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(SignalDesign.p3rCyan)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .background(SignalDesign.p3rNavy)
                .navigationBarsPadding()
                .height(64.dp),
            verticalAlignment    = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            content = content
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SignalNavItem — Signal 底栏单个 Tab 项
//
// 对齐参考图：
//   • 选中：红底 scarlet + 白色图标 + 白色标签，斜切形状
//   • 未选中：透明底 + 灰白图标/标签
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun RowScope.SignalNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed     by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue  = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = .6f, stiffness = 600f),
        label        = "SignalNavItemPress"
    )
    val iconColor = if (selected) Color.White else Color.White.copy(alpha = 0.62f)
    val labelColor = if (selected) Color.White else Color.White.copy(alpha = 0.62f)

    Box(
        modifier
            .weight(1f)
            .fillMaxHeight()
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .padding(horizontal = 6.dp, vertical = 6.dp)
            // 选中时：红底切角卡片；未选中：透明
            .then(if (selected) Modifier
                .drawWithCache {
                    val outline = ticket.createOutline(size, layoutDirection, this)
                    val shift   = 4.dp.toPx()
                    onDrawBehind { translate(shift, shift) { drawOutline(outline, SignalDesign.ink.copy(alpha = 0.6f)) } }
                }
                .clip(ticket)
                .background(SignalDesign.p3rCobalt)
                .border(2.dp, SignalDesign.p3rCyan, ticket)
            else Modifier)
            .clickable(interaction, null, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            CompositionLocalProvider(LocalContentColor provides iconColor) { icon() }
            Text(label, color = labelColor, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Black else FontWeight.Normal, letterSpacing = 0.sp)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SignalBackdrop — 白底页面背景装饰层（不拦截点击）
//
// 对齐参考图「设置」「我的」页面背景：
//   • 整体白底
//   • 左上角红/黑斜切三角色块（drawWithCache 缓存）
//   • 顶部斜向蓝青细线条纹（cyan 半调）
//   • 右下角小网点飞溅（cyan 低透）
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun SignalBackdrop(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    P3rOceanStageBackdrop(
        modifier = modifier,
        watermark = "DISCOVER",
    ) {
        content()
    }
}

@Composable
internal fun SignalSlantedRow(
    label: String,
    modifier: Modifier = Modifier,
    description: String = "",
    selected: Boolean = false,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val fill       = if (selected) SignalDesign.p3rCobalt else Color.White
    val textColor  = if (selected) Color.White else SignalDesign.p3rNavy
    val descColor  = if (selected) SignalDesign.p3rIce.copy(alpha = 0.92f) else SignalDesign.p3rNavy.copy(alpha = 0.62f)
    val borderCol  = if (selected) SignalDesign.p3rCyan else SignalDesign.p3rNavy
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .padding(end = 5.dp, bottom = 5.dp)
            .drawWithCache {
                val shape   = ticket
                val outline = shape.createOutline(size, layoutDirection, this)
                val shift   = 5.dp.toPx()
                onDrawBehind {
                    translate(shift, shift) {
                        drawOutline(outline, if (selected) SignalDesign.p3rNavy else SignalDesign.p3rCobalt.copy(alpha = 0.88f))
                    }
                }
            }
            .clip(ticket)
            .background(fill)
            .border(2.2.dp, borderCol, ticket)
            .clickable(interaction, null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            CompositionLocalProvider(LocalContentColor provides if (selected) SignalDesign.p3rCyan else SignalDesign.p3rCobalt) { icon() }
        }
        Column(Modifier.weight(1f)) {
            Text(label, color = textColor, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, letterSpacing = 0.2.sp)
            if (description.isNotBlank()) {
                Text(description, color = descColor, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp, maxLines = 1)
            }
        }
        Text("▶", color = if (selected) SignalDesign.p3rCyan else SignalDesign.p3rCobalt, fontSize = 12.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
internal fun SignalExploreCard(
    index: Int,
    title: String,
    author: String,
    intro: String,
    kinds: List<String>,
    isWaterfall: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    cover: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val badgeLabel  = "%02d".format(index + 1)
    val isTop3 = index < 3
    val cardBg = if (pressed) Color.White else Color(0xEB072372)
    val titleColor = if (pressed) SignalDesign.p3rNavy else Color.White
    val subColor = if (pressed) SignalDesign.p3rCobalt else SignalDesign.p3rIce.copy(alpha = 0.82f)
    Box(
        modifier
            .fillMaxWidth()
            .padding(end = 5.dp, bottom = 5.dp)
            .drawWithCache {
                val outline = ticket.createOutline(size, layoutDirection, this)
                val shift   = 5.dp.toPx()
                onDrawBehind {
                    translate(shift, shift) {
                        drawOutline(outline, if (pressed) SignalDesign.scarlet else Color(0xBB020A24))
                    }
                }
            }
            .clip(ticket)
            .background(cardBg)
            .border(if (pressed) 2.dp else 1.5.dp, if (pressed) SignalDesign.scarlet else SignalDesign.p3rCyan.copy(alpha = 0.72f), ticket)
            .combinedClickable(interaction, null, enabled = enabled, onLongClick = onLongClick, onClick = onClick)
    ) {
        if (isWaterfall) {
            Column {
                Box(Modifier.fillMaxWidth()) {
                    cover()
                    Text(
                        badgeLabel,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .background(if (isTop3) Color.White else SignalDesign.p3rNavy, SignalDesign.badge)
                            .border(1.6.dp, if (isTop3) SignalDesign.scarlet else SignalDesign.p3rCyan, SignalDesign.badge)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        color = if (isTop3) SignalDesign.scarlet else SignalDesign.p3rCyan,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = 13.sp, letterSpacing = 0.2.sp,
                    )
                }
                Box(Modifier.fillMaxWidth().height(2.5.dp).background(if (isTop3) SignalDesign.scarlet else SignalDesign.p3rCyan))
                Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = titleColor, maxLines = 2)
                    if (intro.isNotBlank()) Text(intro, fontSize = 12.sp, color = subColor, maxLines = 2)
                    if (kinds.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            kinds.take(2).forEachIndexed { idx, kind ->
                                val isAccent = idx == 0
                                Text(
                                    "▶ $kind",
                                    Modifier
                                        .background(if (isAccent) Color.White else SignalDesign.p3rNavy, tape)
                                        .border(1.2.dp, if (isAccent) SignalDesign.scarlet else SignalDesign.p3rCyan, tape)
                                        .padding(horizontal = 7.dp, vertical = 2.5.dp),
                                    color = if (isAccent) SignalDesign.p3rNavy else SignalDesign.p3rCyan,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.5.sp, letterSpacing = 0.sp,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box {
                    cover()
                    Text(
                        badgeLabel,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .background(if (isTop3) Color.White else SignalDesign.p3rNavy, SignalDesign.badge)
                            .border(1.4.dp, if (isTop3) SignalDesign.scarlet else SignalDesign.p3rCyan, SignalDesign.badge)
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        color = if (isTop3) SignalDesign.scarlet else SignalDesign.p3rCyan,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        fontSize = 10.sp, letterSpacing = 0.sp,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("%02d //".format(index + 1), color = if (pressed) SignalDesign.scarlet else SignalDesign.p3rCyan, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, fontSize = 11.sp, letterSpacing = 0.5.sp)
                    Text(title, fontWeight = FontWeight.Black, fontSize = 15.sp, color = titleColor, maxLines = 2, letterSpacing = (-0.2).sp)
                    if (author.isNotBlank()) Text(author, fontSize = 12.sp, color = subColor, maxLines = 1)
                    if (kinds.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            kinds.take(3).forEachIndexed { idx, kind ->
                                val isAccent = idx == 0
                                Text(
                                    "▶ $kind",
                                    Modifier
                                        .background(if (isAccent) Color.White else SignalDesign.p3rNavy, tape)
                                        .border(1.2.dp, if (isAccent) SignalDesign.scarlet else SignalDesign.p3rCyan, tape)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    color = if (isAccent) SignalDesign.p3rNavy else SignalDesign.p3rCyan,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.5.sp, letterSpacing = 0.sp,
                                )
                            }
                        }
                    }
                    if (intro.isNotBlank()) Text(intro, fontSize = 12.sp, color = subColor, maxLines = 2)
                }
                Text("▶", color = if (pressed) SignalDesign.scarlet else SignalDesign.p3rCyan, fontSize = 14.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.align(Alignment.CenterVertically))
            }
        }
    }
}

@Composable
internal fun SignalBigCoverFrame(
    readingLabel: String = "READING NOW ⚡",
    continueLabel: String = "继续阅读 ▶",
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier,
    cover: @Composable BoxScope.() -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 14.dp)
                .drawWithCache {
                    val shape3 = ticket
                    val outline3 = shape3.createOutline(size, layoutDirection, this)
                    val cyanShift = 7.dp.toPx()
                    val navyShift = 12.dp.toPx()
                    onDrawBehind {
                        translate(navyShift, navyShift) { drawOutline(outline3, SignalDesign.p3rNavy) }
                        translate(cyanShift, cyanShift) { drawOutline(outline3, SignalDesign.p3rCyan) }
                    }
                }
                .clip(ticket)
                .border(3.dp, SignalDesign.p3rNavy, ticket)
        ) {
            cover()
            SignalSticker(readingLabel, Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 8.dp))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(end = 7.dp, bottom = 7.dp)
                .drawWithCache {
                    val outline = ticket.createOutline(size, layoutDirection, this)
                    val shift   = 7.dp.toPx()
                    onDrawBehind { translate(shift, shift) { drawOutline(outline, SignalDesign.p3rNavy) } }
                }
                .clip(ticket)
                .background(SignalDesign.p3rCobalt)
                .border(2.5.dp, SignalDesign.p3rCyan, ticket)
                .clickable(onClick = onContinueClick)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                continueLabel,
                color = Color.White, fontWeight = FontWeight.Black,
                fontSize = 17.sp, letterSpacing = 0.5.sp,
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SignalFloatingDock — P3R 深海钴蓝 × 电光青切角悬浮底栏（对齐视频 2）
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun SignalFloatingDock(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val dockShape = CutCornerShape(topStart = 12.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 6.dp)
    Box(
        modifier = modifier
            .padding(end = 5.dp, bottom = 5.dp)
            .drawWithCache {
                val outline = dockShape.createOutline(size, layoutDirection, this)
                val shift = 5.dp.toPx()
                val cyanShift = 2.5.dp.toPx()
                onDrawBehind {
                    translate(shift, shift) { drawOutline(outline, SignalDesign.p3rNavy.copy(alpha = 0.90f)) }
                    translate(cyanShift, cyanShift) { drawOutline(outline, SignalDesign.p3rCyan) }
                }
            }
            .clip(dockShape)
            .background(SignalDesign.p3rNavy)
            .border(2.dp, SignalDesign.p3rCyan.copy(alpha = 0.90f), dockShape)
            .height(60.dp)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            content = content,
        )
    }
}

@Composable
internal fun RowScope.SignalFloatingDockItem(
    selected: Boolean,
    label: String,
    showLabel: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else if (selected) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 680f),
        label = "SignalDockItem",
    )
    val itemShape = CutCornerShape(topEnd = 10.dp, bottomStart = 8.dp)
    val fg = if (selected) SignalDesign.p3rNavy else SignalDesign.p3rIce.copy(alpha = 0.80f)

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = if (selected) -3.0f else 0f
            }
            .padding(horizontal = 3.dp)
            .then(
                if (selected) Modifier
                    .drawWithCache {
                        val outline = itemShape.createOutline(size, layoutDirection, this)
                        val shift = 3.dp.toPx()
                        onDrawBehind {
                            translate(shift, shift) { drawOutline(outline, SignalDesign.scarlet) }
                        }
                    }
                    .clip(itemShape)
                    .background(Color.White)
                    .border(1.6.dp, SignalDesign.p3rNavy, itemShape)
                else Modifier
            )
            .clickable(interaction, null, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides fg) { icon() }
            if (showLabel) {
                Text(
                    text = label,
                    color = fg,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                    fontStyle = if (selected) FontStyle.Italic else FontStyle.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}
