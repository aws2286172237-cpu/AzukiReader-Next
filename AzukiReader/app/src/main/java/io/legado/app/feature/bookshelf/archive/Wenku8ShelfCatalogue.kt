package io.legado.app.feature.bookshelf.archive

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R
import io.legado.app.core.designsystem.wenku8.effects.LocalArchiveReveal
import io.legado.app.core.designsystem.wenku8.effects.wenku8Press
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.appPressScale

@Composable
fun Wenku8ShelfDiscoveryHeader(
    showShelf: Boolean,
    sortLabel: String,
    onSort: () -> Unit,
    onToggleShelf: (() -> Unit)? = null,
    shelf: @Composable () -> Unit,
) {
    Column {
        if (showShelf) {
            shelf()
            // 3D 书架与下方书目区之间留足 32dp 呼吸空隙 + 极柔和过渡线，绝不黏连
            Spacer(Modifier.height(20.dp))
            HorizontalDivider(
                thickness = 0.5.dp,
                color = LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
            )
            Spacer(Modifier.height(12.dp))
        }
        Wenku8ShelfCatalogueHeading(
            showShelf = showShelf,
            sortLabel = sortLabel,
            onSort = onSort,
            onToggleShelf = onToggleShelf,
        )
    }
}

@Composable
fun Wenku8ShelfCatalogueHeading(
    showShelf: Boolean = true,
    sortLabel: String,
    onSort: () -> Unit,
    onToggleShelf: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailingActions: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .then(
                    if (onToggleShelf != null) {
                        Modifier.clickable(role = Role.Button, onClick = onToggleShelf)
                    } else Modifier
                )
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = stringResource(R.string.wenku8_catalogue),
                color = LegadoTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.W700,
            )
            if (onToggleShelf != null) {
                Icon(
                    imageVector = if (showShelf) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (showShelf) "收起书架" else "展开书架",
                    modifier = Modifier.size(18.dp),
                    tint = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (trailingActions != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                content = trailingActions,
            )
        } else {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onSort)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = sortLabel,
                    fontSize = 12.sp,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Default.Sort,
                    contentDescription = stringResource(R.string.wenku8_catalogue_sort),
                    modifier = Modifier.size(15.dp),
                    tint = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 现代极简书目列表行：去掉冗余编号噪声，精致圆角封面与柔和层次留白。 */
@Composable
fun Wenku8ShelfCatalogueRow(
    title: String,
    author: String,
    @Suppress("UNUSED_PARAMETER") code: String = "",
    progress: String?,
    order: Int = 0,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    cover: @Composable (Modifier) -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .archiveShelfReveal(
                LocalArchiveReveal.current,
                ((order + 2).coerceIn(0, 8) * .045f),
                ((order + 2).coerceIn(0, 8) * .045f + .45f),
            )
            .wenku8Press(interactions)
            .appPressScale(interactions, enabled = !LegadoTheme.isWenku8)
            .combinedClickable(
                interactionSource = interactions,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            cover(Modifier.size(52.dp, 72.dp).clip(RoundedCornerShape(8.dp)))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = LegadoTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.W600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (author.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = author,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!progress.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = progress,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Default.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(16.dp),
                tint = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )
    }
}

internal val ArchiveShelfEase = CubicBezierEasing(.215f, .61f, .355f, 1f)

/** RevealFromTop: the same finite clock clips text vertically with an (-8,-6) displacement. */
internal fun Modifier.archiveShelfReveal(clock: State<Float>?, start: Float, end: Float = 1f): Modifier {
    if (clock == null) return this
    return drawWithContent {
        val progress = ArchiveShelfEase.transform(((clock.value - start) / (end - start)).coerceIn(0f, 1f))
        if (progress >= 1f) drawContent()
        else if (progress > 0f) translate(-8.dp.toPx() * (1 - progress), -6.dp.toPx() * (1 - progress)) {
            clipRect(bottom = size.height * progress) { this@drawWithContent.drawContent() }
        }
    }
}
