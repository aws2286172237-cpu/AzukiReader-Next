package io.legado.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.text.AppText

object EinkDesign {
    val paperLight = Color(0xFFFFFFFF)
    val paperContainerLight = Color(0xFFF4F4F2)
    val inkLight = Color(0xFF111111)

    val paperDark = Color(0xFF000000)
    val paperContainerDark = Color(0xFF161616)
    val inkDark = Color(0xFFF2F2F2)
}

@Composable
fun EinkStylePreview(modifier: Modifier = Modifier) {
    val dark = LegadoTheme.isDark
    val bg = if (dark) EinkDesign.paperDark else EinkDesign.paperLight
    val container = if (dark) EinkDesign.paperContainerDark else EinkDesign.paperContainerLight
    val ink = if (dark) EinkDesign.inkDark else EinkDesign.inkLight

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = container,
        border = BorderStroke(1.2.dp, ink),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(bg)
                    .border(1.2.dp, ink, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = Icons.Outlined.AutoStories,
                    contentDescription = "墨水瓶风格",
                    tint = ink,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppText(
                    text = "墨水瓶风格已启用",
                    style = LegadoTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                )
                AppText(
                    text = "高对比纯黑墨线 + 纸白纯底 · 零模糊护眼省电",
                    style = LegadoTheme.typography.bodySmall,
                    color = ink.copy(alpha = 0.78f),
                )
            }
        }
    }
}
