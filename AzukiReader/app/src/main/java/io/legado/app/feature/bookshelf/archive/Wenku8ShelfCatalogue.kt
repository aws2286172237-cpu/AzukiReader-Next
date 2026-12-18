package io.legado.app.feature.bookshelf.archive

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R
import io.legado.app.core.designsystem.wenku8.effects.LocalArchiveReveal
import io.legado.app.core.designsystem.wenku8.effects.wenku8Press
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.appPressScale

@Composable
fun Wenku8ShelfDiscoveryHeader(
    showShelf: Boolean,
    sortLabel: String,
    onSort: () -> Unit,
    onToggleShelf: (() -> Unit)? = null,
    showHeading: Boolean = true,
    shelf: @Composable () -> Unit,
) {
    Column {
        if (showShelf) {
            shelf()
            if (showHeading) {
                // 3D 书架与下方书目区之间留足 32dp 呼吸空隙 + 极柔和过渡线，绝不黏连
                Spacer(Modifier.height(20.dp))
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                )
                Spacer(Modifier.height(12.dp))
            }
        }
        if (showHeading) {
            Wenku8ShelfCatalogueHeading(
                showShelf = showShelf,
                sortLabel = sortLabel,
                onSort = onSort,
                onToggleShelf = onToggleShelf,
            )
        }
    }
}

@Composable
fun Wenku8ShelfCatalogueHeading(
    showShelf: Boolean = true,
    sortLabel: String,
    onSort: () -> Unit,
    onToggleShelf: (() -> Unit)? = null,
    bookCountBadge: Int? = null,
    modifier: Modifier = Modifier,
    trailingActions: (@Composable RowScope.() -> Unit)? = null,
) {
    if (io.legado.app.ui.theme.SignalDesign.enabled) {
        val label = stringResource(R.string.wenku8_catalogue) + (bookCountBadge?.let { " ($it)" } ?: "")
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(if (onToggleShelf != null) Modifier.clickable(role = Role.Button, onClick = onToggleShelf) else Modifier),
            ) {
                io.legado.app.ui.theme.P3rSectionHeader(title = label)
            }
            if (trailingActions != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    content = trailingActions,
                )
            } else {
                Row(
                    modifier = Modifier
                        .clip(io.legado.app.ui.theme.P3rTagShape)
                        .background(io.legado.app.ui.theme.SignalDesign.p3rNavy)
                        .border(1.2.dp, io.legado.app.ui.theme.SignalDesign.p3rCyan, io.legado.app.ui.theme.P3rTagShape)
                        .clickable(role = Role.Button, onClick = onSort)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = sortLabel,
                        fontSize = 11.5.sp,
                        color = io.legado.app.ui.theme.SignalDesign.p3rCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Default.Sort,
                        contentDescription = stringResource(R.string.wenku8_catalogue_sort),
                        modifier = Modifier.size(14.dp),
                        tint = io.legado.app.ui.theme.SignalDesign.p3rCyan,
                    )
                }
            }
        }
        return
    }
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
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.wenku8_catalogue),
                color = LegadoTheme.colorScheme.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.W700,
            )
            if (bookCountBadge != null) {
                Text(
                    text = "($bookCountBadge)",
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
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

/** 现代极简书目列表行：实时响应封面宽度、紧凑间距、分隔线、书名行数、阴影、未读角标及简介配置。 */
@Composable
fun Wenku8ShelfCatalogueRow(
    title: String,
    author: String,
    @Suppress("UNUSED_PARAMETER") code: String = "",
    progress: String?,
    latestChapter: String? = null,
    intro: String? = null,
    introMaxLines: Int = 2,
    unreadCount: Int = 0,
    coverWidthDp: Dp = 52.dp,
    coverShadow: Boolean = false,
    compact: Boolean = false,
    showDivider: Boolean = true,
    titleMaxLines: Int = 1,
    order: Int = 0,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    cover: @Composable (Modifier) -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val flatUi = LocalFlatUiEnabled.current
    val isSignal = io.legado.app.ui.theme.SignalDesign.enabled
    val safeCoverWidth = coverWidthDp.coerceIn(40.dp, 88.dp)
    val safeCoverHeight = safeCoverWidth * 1.38f
    val coverShape = remember(isSignal) {
        if (isSignal) io.legado.app.ui.theme.SignalDesign.shapes.small else RoundedCornerShape(8.dp)
    }

    Column(
        modifier
            .fillMaxWidth()
            .then(
                if (isSignal) Modifier
                    .padding(vertical = 4.dp)
                    .clip(io.legado.app.ui.theme.P3rRowShape)
                    .background(Color(0xEB072372))
                    .border(1.4.dp, io.legado.app.ui.theme.SignalDesign.p3rCyan.copy(alpha = 0.65f), io.legado.app.ui.theme.P3rRowShape)
                    .padding(horizontal = 10.dp)
                else Modifier
            )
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
                .padding(vertical = if (compact) 7.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            cover(
                Modifier
                    .size(safeCoverWidth, safeCoverHeight)
                    .then(
                        if (coverShadow && !flatUi) {
                            Modifier.shadow(
                                elevation = 4.dp,
                                shape = coverShape,
                                clip = false,
                                ambientColor = Color.Black.copy(alpha = 0.18f),
                                spotColor = Color.Black.copy(alpha = 0.24f),
                            )
                        } else Modifier
                    )
                    .clip(coverShape)
            )
            Spacer(Modifier.width(if (compact) 11.dp else 14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = LegadoTheme.colorScheme.onSurface,
                    fontSize = if (compact) 14.sp else 15.sp,
                    lineHeight = if (compact) 18.sp else 20.sp,
                    fontWeight = FontWeight.W600,
                    maxLines = titleMaxLines.coerceIn(1, 5),
                    overflow = TextOverflow.Ellipsis,
                )
                if (author.isNotBlank()) {
                    Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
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
                    Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
                    Text(
                        text = progress,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!latestChapter.isNullOrBlank() && latestChapter != progress) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "最新：$latestChapter",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = LegadoTheme.colorScheme.primary.copy(alpha = 0.84f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!intro.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = intro.trim(),
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = if (introMaxLines <= 0) Int.MAX_VALUE else introMaxLines.coerceIn(1, 10),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(LegadoTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (unreadCount > 999) "999+" else unreadCount.toString(),
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LegadoTheme.colorScheme.primary,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Default.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(16.dp),
                tint = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
        }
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
