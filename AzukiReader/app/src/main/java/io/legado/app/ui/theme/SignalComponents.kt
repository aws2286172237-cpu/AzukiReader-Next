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
    val foreground = if (active) SignalDesign.ink else colors.onSurface
    val fill       = if (active) SignalDesign.lime else colors.surfaceContainerLow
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
    val fill       = if (active) SignalDesign.scarlet else colors.surfaceContainerLow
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
            .background(SignalDesign.lime, tape)
            .border(2.dp, SignalDesign.ink, tape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        color         = SignalDesign.ink,
        fontWeight    = FontWeight.Black,
        fontSize      = 12.sp,
        letterSpacing = 0.5.sp
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// SignalBadge — 序号/数字角标（发现页 01/02/03/04，书架排名）
//
// lime 底黑字，CutCornerShape(6dp) 四角等切，黑描边
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun SignalBadge(label: String, modifier: Modifier = Modifier) {
    Text(
        label,
        modifier
            .background(SignalDesign.lime, SignalDesign.badge)
            .border(2.dp, SignalDesign.ink, SignalDesign.badge)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        color         = SignalDesign.ink,
        fontWeight    = FontWeight.Black,
        fontSize      = 11.sp,
        letterSpacing = 0.3.sp
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// SignalProgress — 细进度条
//
// 对齐参考图「设置页」进度条：
//   • 黑框（2dp） + 白底轨道 + lime 填充
//   • tape 形状（左上+右下等切），高度 12dp
// ─────────────────────────────────────────────────────────────────────────────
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
            .border(2.dp, SignalDesign.ink, tape)
            .padding(2.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth(value)
                .height(8.dp)
                .background(SignalDesign.lime, tape)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SignalValueRow — 设置页「标签 + 黄绿值块」行
//
// 对齐参考图「设置」页：
//   • 整行黑框白底（ticket 形状）
//   • 右侧黄绿值块（badge 形状）显示数值或开关文字
//   • 左侧为设置项名称
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun SignalValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .padding(end = 7.dp, bottom = 7.dp)
            .drawWithCache {
                val outline = ticket.createOutline(size, layoutDirection, this)
                val shift   = 7.dp.toPx()
                onDrawBehind { translate(shift, shift) { drawOutline(outline, SignalDesign.ink) } }
            }
            .clip(ticket)
            .background(Color.White)
            .border(2.5.dp, SignalDesign.ink, ticket)
            .then(if (onClick != null) Modifier.clickable(interaction, null, onClick = onClick) else Modifier)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment    = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            modifier   = Modifier.weight(1f),
            style      = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color      = SignalDesign.ink
        )
        // 右侧黄绿值块
        Box(
            Modifier
                .background(SignalDesign.lime, SignalDesign.badge)
                .border(2.dp, SignalDesign.ink, SignalDesign.badge)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                value,
                fontWeight    = FontWeight.Black,
                fontSize      = 13.sp,
                color         = SignalDesign.ink,
                letterSpacing = 0.3.sp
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
                .background(SignalDesign.scarlet)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .background(SignalDesign.ink)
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
    val iconColor = if (selected) Color.White else Color.White.copy(alpha = 0.5f)
    val labelColor = if (selected) SignalDesign.lime else Color.White.copy(alpha = 0.5f)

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
                .background(SignalDesign.scarlet)
                .border(2.dp, SignalDesign.ink, ticket)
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
