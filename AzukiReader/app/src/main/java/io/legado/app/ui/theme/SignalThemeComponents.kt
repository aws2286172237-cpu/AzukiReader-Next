package io.legado.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.text.AppText

@Composable
internal fun SignalBackgroundDecoration() {
    val dark = LegadoTheme.isDark
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxWidth()
                .height(168.dp),
        ) {
            val w = size.width
            val h = size.height
            // P3R 顶部右侧海蓝斜切光束与水波细线
            val beam = Path().apply {
                moveTo(w * 0.62f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.72f)
                lineTo(w * 0.48f, h * 0.72f)
                close()
            }
            drawPath(
                path = beam,
                color = (if (dark) SignalDesign.p3rCyan else SignalDesign.p3rCobalt)
                    .copy(alpha = if (dark) 0.12f else 0.06f),
            )
            val step = 18.dp.toPx()
            val stroke = 0.8.dp.toPx()
            val count = (w / step).toInt() + 1
            repeat(count) { index ->
                val x = index * step
                drawLine(
                    color = SignalDesign.p3rCyan.copy(alpha = if (dark) 0.16f else 0.14f),
                    start = Offset(x, 0f),
                    end = Offset(x + 28.dp.toPx() * 0.55f, 28.dp.toPx()),
                    strokeWidth = stroke,
                )
            }
        }
    }
}

@Composable
internal fun SignalTopBarAccent() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(SignalDesign.p3rNavy, SignalDesign.p3rCobalt, SignalDesign.p3rCyan),
                ),
            ),
    )
}

@Composable
internal fun SignalStylePreview(modifier: Modifier = Modifier) {
    val dark = LegadoTheme.isDark
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = if (dark) SignalDesign.p3rNavy else Color.White,
        border = BorderStroke(
            1.5.dp,
            if (dark) SignalDesign.p3rCyan.copy(alpha = 0.85f) else SignalDesign.p3rCobalt.copy(alpha = 0.82f),
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            SignalDesign.p3rNavy,
                            SignalDesign.p3rCobalt,
                            SignalDesign.p3rAzure,
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(900f, 320f),
                    ),
                ),
        ) {
            // P3R 水波折射与斜切白光
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val shard = Path().apply {
                    moveTo(w * 0.66f, 0f)
                    lineTo(w * 0.84f, 0f)
                    lineTo(w * 0.72f, h)
                    lineTo(w * 0.54f, h)
                    close()
                }
                drawPath(shard, Color.White.copy(alpha = 0.14f))
                drawCircle(
                    color = SignalDesign.p3rCyan.copy(alpha = 0.22f),
                    radius = h * 0.72f,
                    center = Offset(w * 0.86f, h * 0.5f),
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawLine(
                    color = SignalDesign.p3rCyan.copy(alpha = 0.55f),
                    start = Offset(0f, h - 2.dp.toPx()),
                    end = Offset(w, h - 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = "DARK HOUR  //  BLUE SIGNAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalDesign.p3rCyan,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    AppText(
                        text = "RELOAD SIGNAL",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontStyle = FontStyle.Italic,
                            letterSpacing = (-0.5).sp,
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                    )
                    AppText(
                        text = "P3R OCEAN BLUE  ·  UNIFIED UI",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalDesign.p3rIce,
                    )
                }
                Box(
                    modifier = Modifier
                        .background(Color.White, SignalDesign.cover)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    AppText(
                        text = "P3R",
                        style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
                        color = SignalDesign.p3rCobalt,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SignalChip("RELOAD", SignalDesign.p3rCobalt, Color.White)
            SignalChip("SEES", SignalDesign.p3rCyan, SignalDesign.p3rNavy)
            AppText(
                text = "全站深海蓝统一 · 正文保留舒适阅读",
                style = MaterialTheme.typography.labelSmall,
                color = LegadoTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SignalChip(label: String, background: Color, foreground: Color) {
    Box(
        modifier = Modifier
            .background(background, SignalDesign.cover)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        AppText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
            fontWeight = FontWeight.Black,
            maxLines = 1,
        )
    }
}

@Composable
internal fun SignalChatNameplate(isUser: Boolean, assistantLabel: String = "") {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(if (isUser) SignalDesign.p3rCobalt else SignalDesign.p3rCyan, CircleShape),
        )
        val faction = if (isUser) "SEES  /  READER" else "RELOAD  /  NAVIGATOR"
        AppText(
            text = if (!isUser && assistantLabel.isNotBlank()) "$faction  ·  $assistantLabel" else faction,
            style = MaterialTheme.typography.labelSmall,
            color = if (isUser) SignalDesign.p3rCobalt else LegadoTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        AppText(
            text = if (isUser) "OUTGOING" else "LIVE",
            style = MaterialTheme.typography.labelSmall,
            color = LegadoTheme.colorScheme.outline,
        )
    }
}
