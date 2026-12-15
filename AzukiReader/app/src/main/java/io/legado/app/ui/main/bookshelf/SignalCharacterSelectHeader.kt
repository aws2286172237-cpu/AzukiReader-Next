package io.legado.app.ui.main.bookshelf

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.SignalDesign
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.image.cover.CoilBookCover
import io.legado.app.ui.widget.components.text.AppText

/** A compact story-select strip; each slot opens the same reader/detail callback as the shelf item. */
@Composable
internal fun SignalCharacterSelectHeader(
    books: List<BookUiItem>,
    isLocked: (BookUiItem) -> Boolean,
    onBookClick: (BookUiItem) -> Unit,
    onBookLongClick: (BookUiItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = LegadoTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (LegadoTheme.isDark) SignalDesign.Cyan.copy(alpha = 0.72f)
            else SignalDesign.Scarlet.copy(alpha = 0.62f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = "NEW ERIDU  /  STORY SELECT",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalDesign.Cyan,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(3.dp))
                    AppText(
                        text = "选择下一段故事",
                        style = MaterialTheme.typography.titleMedium,
                        color = LegadoTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Black,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(SignalDesign.CardShape)
                        .background(SignalDesign.Scarlet)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    AppText(
                        text = "PHANTOM / INTER-KNOT",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                books.take(3).forEachIndexed { index, item ->
                    val locked = isLocked(item)
                    NormalCard(
                        modifier = Modifier.width(92.dp),
                        onClick = { onBookClick(item) },
                        onLongClick = { onBookLongClick(item) },
                        containerColor = LegadoTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (index == 0) SignalDesign.Scarlet.copy(alpha = 0.82f)
                            else SignalDesign.Cyan.copy(alpha = 0.62f),
                        ),
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (locked) {
                                    Box(
                                        modifier = Modifier
                                            .width(74.dp)
                                            .height(104.dp)
                                            .clip(SignalDesign.CardShape)
                                            .background(LegadoTheme.colorScheme.surfaceContainerHighest),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AppText(
                                            text = "SEALED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LegadoTheme.colorScheme.outline,
                                        )
                                    }
                                } else {
                                    CoilBookCover(
                                        name = item.book.name,
                                        author = item.book.author,
                                        path = item.book.getDisplayCover(),
                                        radius = 3.dp,
                                        modifier = Modifier.width(74.dp),
                                        sourceOrigin = item.book.origin,
                                        bookUrl = item.book.bookUrl,
                                        preferCache = true,
                                        showLoadingPlaceholder = false,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .clip(SignalDesign.CardShape)
                                        .background(if (index == 0) SignalDesign.Scarlet else SignalDesign.Lime)
                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                ) {
                                    AppText(
                                        text = "0${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (index == 0) Color.White else SignalDesign.Ink,
                                    )
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            AppText(
                                text = if (locked) "CLASSIFIED" else item.book.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = LegadoTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
