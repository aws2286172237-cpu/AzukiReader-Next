package io.legado.app.ui.main.bookshelf

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.P3rTagShape
import io.legado.app.ui.theme.SignalDesign
import io.legado.app.ui.widget.components.card.GlassCard
import io.legado.app.ui.widget.components.card.NormalCard
import io.legado.app.ui.widget.components.image.cover.CoilBookCover
import io.legado.app.ui.widget.components.text.AppText

/** P3R 沉浸深蓝「选择下一段故事」舞台条（位于 3D 书架下方，1:1 对齐视频 3 EQUIP/COMMU 风格）。 */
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
        containerColor = Color(0xEB072372),
        border = BorderStroke(1.8.dp, SignalDesign.p3rCyan.copy(alpha = 0.82f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = "RELOAD  //  STORY SELECT",
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = SignalDesign.p3rCyan,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .graphicsLayer { rotationZ = -1.8f }
                            .clip(P3rTagShape)
                            .background(Color.White)
                            .padding(horizontal = 9.dp, vertical = 2.dp),
                    ) {
                        AppText(
                            text = "选择下一段故事",
                            style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
                            color = SignalDesign.p3rNavy,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .graphicsLayer { rotationZ = -2f }
                        .clip(SignalDesign.cover)
                        .background(SignalDesign.scarlet)
                        .border(1.4.dp, Color.White, SignalDesign.cover)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    AppText(
                        text = "QUICK READ ▶",
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                books.take(4).forEachIndexed { index, item ->
                    val locked = isLocked(item)
                    val isFirst = index == 0
                    NormalCard(
                        modifier = Modifier.width(94.dp),
                        onClick = { onBookClick(item) },
                        onLongClick = { onBookLongClick(item) },
                        containerColor = if (isFirst) Color.White else Color(0xFF041547),
                        border = BorderStroke(
                            if (isFirst) 2.dp else 1.4.dp,
                            if (isFirst) SignalDesign.scarlet else SignalDesign.p3rCyan.copy(alpha = 0.78f),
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
                                            .width(76.dp)
                                            .height(106.dp)
                                            .clip(SignalDesign.cover)
                                            .background(SignalDesign.p3rNavy),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AppText(
                                            text = "SEALED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SignalDesign.p3rCyan,
                                        )
                                    }
                                } else {
                                    CoilBookCover(
                                        name = item.book.name,
                                        author = item.book.author,
                                        path = item.book.getDisplayCover(),
                                        radius = 3.dp,
                                        modifier = Modifier.width(76.dp),
                                        sourceOrigin = item.book.origin,
                                        bookUrl = item.book.bookUrl,
                                        preferCache = true,
                                        showLoadingPlaceholder = false,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .clip(SignalDesign.cover)
                                        .background(if (isFirst) SignalDesign.scarlet else SignalDesign.p3rNavy)
                                        .border(1.2.dp, if (isFirst) Color.White else SignalDesign.p3rCyan, SignalDesign.cover)
                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                ) {
                                    AppText(
                                        text = "0${index + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                        color = if (isFirst) Color.White else SignalDesign.p3rCyan,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            AppText(
                                text = if (locked) "CLASSIFIED" else item.book.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isFirst) SignalDesign.p3rNavy else Color.White,
                                fontWeight = FontWeight.Bold,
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
