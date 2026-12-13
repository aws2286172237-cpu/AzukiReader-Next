package io.legado.app.feature.bookshelf.ring

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import io.legado.app.feature.bookshelf.carousel3d.BookshelfCarousel3D
import io.legado.app.feature.bookshelf.carousel3d.CarouselBookItem
import io.legado.app.feature.bookshelf.carousel3d.CarouselMode

/** 书卡环的数据载体。与业务实体解耦，接入时做一次 map 即可。 */
data class RingBook(
    val id: String,
    val title: String,
    val author: String,
    /** 封面地址，可为空（空时画占位渐变）。 */
    val coverUrl: String? = null,
    /** 阅读进度 0f..1f。 */
    val progress: Float = 0f,
    /** 章节标签，例如「共 128 章」「第一卷 序章」。 */
    val chapterLabel: String = "",
    /** 书籍简介，供「封面模糊大卡」样式显示 2 行摘要。 */
    val intro: String = "",
)

/**
 * 模式 A：3D 倾斜轨道环形轮播（仿 OPEN FOLIO）。
 *
 * 完整委托给 [BookshelfCarousel3D]（[CarouselMode.ORBIT_RING]），具备：
 * - 真实 3D 轨道方程 `(R*sin θ, R*cos θ)` + 空间倾角 `tiltX = 15° / tiltZ = -10°` + 透视投影；
 * - 严格五层动态 Painter's Algorithm Z 轴穿插（后景卡 → 3D 投影后半轨道 → 居中超大书名 → 3D 投影前半轨道 → 前景卡）；
 * - 100% 纯净圆角封面与景深投影（零丑陋黑条/进度条遮挡封面）；
 * - `VelocityTracker` 惯性减速 + 弹簧磁吸居中 + 底部统一中间书籍信息条。
 */
@Composable
fun MagazineBookRingShelf(
    books: List<RingBook>,
    modifier: Modifier = Modifier,
    onBookClick: (RingBook) -> Unit,
    cover: @Composable (RingBook, Modifier) -> Unit = { book, coverModifier ->
        DefaultCoverPlaceholder(book, coverModifier)
    },
    autoPlay: Boolean = true,
    infiniteLoop: Boolean = true,
    subtitleProvider: ((RingBook) -> String)? = null,
    onBookLongClick: ((RingBook) -> Unit)? = null,
) {
    if (books.isEmpty()) return

    val bookById = remember(books) { books.associateBy { it.id } }
    val carouselItems = remember(books, subtitleProvider) {
        books.map { ringBook ->
            val sub = subtitleProvider?.invoke(ringBook) ?: buildString {
                val a = ringBook.author.trim()
                val c = ringBook.chapterLabel.trim()
                if (a.isNotEmpty() && c.isNotEmpty()) append("$a · $c")
                else if (a.isNotEmpty()) append(a)
                else append(c)
            }
            CarouselBookItem(
                id = ringBook.id,
                title = ringBook.title,
                author = ringBook.author,
                coverUrl = ringBook.coverUrl,
                progress = ringBook.progress,
                currentChapter = ringBook.chapterLabel,
                totalChapterNum = 0,
                subtitle = sub,
            )
        }
    }

    BookshelfCarousel3D(
        books = carouselItems,
        mode = CarouselMode.ORBIT_RING,
        infiniteLoop = infiniteLoop,
        autoPlayOrbit = autoPlay,
        onOpenBook = { item -> bookById[item.id]?.let(onBookClick) },
        onLongClickBook = onBookLongClick?.let { cb ->
            { item -> bookById[item.id]?.let(cb) }
        },
        modifier = modifier,
        cover = { item, coverModifier ->
            val ringBook = bookById[item.id]
            if (ringBook != null) {
                cover(ringBook, coverModifier)
            }
        },
    )
}

/** 零依赖占位封面：接阅读器时用 CoilBookCover 替换。 */
@Composable
private fun DefaultCoverPlaceholder(book: RingBook, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val seed = (book.title.hashCode().toLong() and 0xFFFF).toFloat() / 0xFFFF
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(
                    colors.primary.copy(alpha = 0.18f + seed * 0.18f),
                    colors.tertiary.copy(alpha = 0.12f + (1f - seed) * 0.2f),
                ),
            )
        ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = book.title.take(1),
            color = colors.onSurfaceVariant.copy(alpha = 0.5f),
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

private val PreviewBooks = listOf(
    RingBook("1", "雪中悍刀行", "烽火戏诸侯", null, 0.64f, "共 1024 章"),
    RingBook("2", "诡秘之主", "爱潜水的乌贼", null, 0.31f, "共 1394 章"),
    RingBook("3", "克莱恩", "乌贼", null, 0.88f, "已读完"),
    RingBook("4", "长夜余火", "爱潜水的乌贼", null, 0.12f, "共 788 章"),
    RingBook("5", "赤心巡天", "情何以甚", null, 0.55f, "共 2100 章"),
    RingBook("6", "牧神记", "宅猪", null, 0.07f, "共 1633 章"),
    RingBook("7", "大道朝天", "猫腻", null, 0.42f, "共 900 章"),
)

@Preview(showBackground = true, widthDp = 400, heightDp = 500)
@Composable
private fun MagazineBookRingShelfPreview() {
    MaterialTheme {
        MagazineBookRingShelf(
            books = PreviewBooks,
            onBookClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
