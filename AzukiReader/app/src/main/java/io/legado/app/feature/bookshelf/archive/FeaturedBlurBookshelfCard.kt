package io.legado.app.feature.bookshelf.archive

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.feature.bookshelf.ring.RingBook

/**
 * 「封面模糊大卡」书架样式。
 *
 * 版式（自上而下）：
 *  1. 通栏大封面；
 *  2. 封面正下方一条信息带：书名 + 2 行简介，
 *     信息带**底下**垫的是同一张封面的软件模糊副本（[Modifier.blur]），
 *     再叠一层渐变压暗保证文字可读；
 *  3. 六点菜单浮在**封面右上角**，不占信息带。
 *
 * 两条硬约束（来自实测反馈，改动前先读）：
 *  - 模糊层只存在于信息带的边界内，且必须 `clip`，否则会糊到封面上；
 *  - 封面与简介文字都不进模糊层：模糊的是「背景副本」，文字画在它上面。
 */
@Composable
fun FeaturedBlurBookshelfCard(
    books: List<RingBook>,
    onBookClick: (RingBook) -> Unit,
    onBookLongClick: ((RingBook) -> Unit)? = null,
    /** 渲染封面。会被调用两次：一次正常显示，一次用于模糊背景。 */
    cover: @Composable (RingBook, Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (books.isEmpty()) return

    var focus by rememberSaveable(books.size) { mutableIntStateOf(0) }
    val safeFocus = focus.coerceIn(0, books.lastIndex)
    val current = books[safeFocus]
    val onClick by rememberUpdatedState(onBookClick)
    val onLongClick by rememberUpdatedState(onBookLongClick)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(books.size) {
                var acc = 0f
                detectHorizontalDragGestures(
                    onDragStart = { acc = 0f },
                    onHorizontalDrag = { _, delta -> acc += delta },
                    onDragEnd = {
                        // 拖过 60px 换一本，双向都支持，到头不回绕（书架不是轮播）。
                        if (acc < -60f) focus = (safeFocus + 1).coerceAtMost(books.lastIndex)
                        else if (acc > 60f) focus = (safeFocus - 1).coerceAtLeast(0)
                        acc = 0f
                    },
                    onDragCancel = { acc = 0f },
                )
            },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(206.dp)
                // 点封面直接进书（参考图没有「继续阅读」按钮）
                .clickable { onClick(current) },
        ) {
            cover(current, Modifier.fillMaxSize())

            // 六点菜单：封面右上角，浮在封面上，不进入下方信息带
            SixDotMenu(
                onClick = { onLongClick?.invoke(current) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            )
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(118.dp),
        ) {
            // 模糊背景副本：放大一点避免 blur 让边缘露出底色
            cover(
                current,
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.35f
                        scaleY = 1.35f
                    }
                    .blur(32.dp),
            )
            // 压暗，保证 2 行简介在浅色封面上也能读
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = .38f),
                                Color.Black.copy(alpha = .66f),
                            )
                        )
                    )
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = current.title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = current.intro.ifBlank { current.author },
                    color = Color.White.copy(alpha = .82f),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    // 与参考图一致：固定 2 行截断
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        // 进度 / 章节：极简一行，不抢大卡的视觉
        Text(
            text = buildString {
                val pct = (current.progress.coerceIn(0f, 1f) * 100).toInt()
                append("已读 ").append(pct).append('%')
                if (current.chapterLabel.isNotBlank()) {
                    append(" · ").append(current.chapterLabel)
                }
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp),
        )
    }
}

/** 2×3 的六点图标。参考图里是六个点，不是 Material 的三点 MoreVert。 */
@Composable
private fun SixDotMenu(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = Color.White.copy(alpha = .92f)
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = .28f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp)) {
            val r = size.minDimension * .075f
            val gapX = size.width * .30f
            val gapY = size.height * .32f
            val cx = size.width / 2f
            val cy = size.height / 2f
            // 2 行 × 3 列 = 6 点
            listOf(-gapY / 2f, gapY / 2f).forEach { dy ->
                listOf(-gapX, 0f, gapX).forEach { dx ->
                    drawCircle(color = tint, radius = r, center = Offset(cx + dx, cy + dy))
                }
            }
        }
    }
}
