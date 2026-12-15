package io.legado.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.text.AppText

@Composable
internal fun SignalBackgroundDecoration() {
    val dark = LegadoTheme.isDark
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.p5_redline_accent),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .width(146.dp)
                .height(158.dp)
                .alpha(if (dark) 0.13f else 0.075f),
        )
        Canvas(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(28.dp),
        ) {
            val step = 18.dp.toPx()
            val stroke = 0.7.dp.toPx()
            val count = (size.width / step).toInt() + 1
            repeat(count) { index ->
                val x = index * step
                drawLine(
                    color = SignalDesign.Cyan.copy(alpha = if (dark) 0.16f else 0.10f),
                    start = androidx.compose.ui.geometry.Offset(x, 0f),
                    end = androidx.compose.ui.geometry.Offset(x + size.height * 0.55f, size.height),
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
            .height(2.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(SignalDesign.Scarlet, SignalDesign.Cyan, SignalDesign.Lime),
                ),
            ),
    )
}

@Composable
internal fun SignalStylePreview(modifier: Modifier = Modifier) {
    val dark = LegadoTheme.isDark
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (dark) SignalDesign.Cyan.copy(alpha = 0.8f) else SignalDesign.Scarlet.copy(alpha = 0.72f),
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.zzz_hall_keyvisual),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(if (dark) 0.34f else 0.23f),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (dark) 0.30f else 0.38f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = "NEW ERIDU  /  INTER-KNOT 01",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalDesign.Lime,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(5.dp))
                    AppText(
                        text = "PHANTOM SIGNAL",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                    )
                    AppText(
                        text = "P5 × ZZZ  ·  STORY SELECT",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
                Image(
                    painter = painterResource(R.drawable.p5r_official_logo),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.width(66.dp).height(52.dp).alpha(0.92f),
                )
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SignalChip("PHANTOM", SignalDesign.Scarlet, Color.White)
            SignalChip("ROPELINE", SignalDesign.Lime, SignalDesign.Ink)
            AppText(
                text = "阅读正文保留舒适纸色与原字号",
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
            .background(background, SignalDesign.CardShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        AppText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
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
                .background(if (isUser) SignalDesign.Scarlet else SignalDesign.Cyan, CircleShape),
        )
        val faction = if (isUser) "P5  /  PLAYER" else "ZZZ  /  INTER-KNOT"
        AppText(
            text = if (!isUser && assistantLabel.isNotBlank()) "$faction  ·  $assistantLabel" else faction,
            style = MaterialTheme.typography.labelSmall,
            color = if (isUser) SignalDesign.Scarlet else LegadoTheme.colorScheme.secondary,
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
