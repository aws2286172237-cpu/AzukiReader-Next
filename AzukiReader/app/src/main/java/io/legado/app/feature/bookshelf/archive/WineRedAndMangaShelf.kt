package io.legado.app.feature.bookshelf.archive

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.feature.bookshelf.ring.RingBook
import kotlinx.coroutines.launch

/**
 * 两种新增书架展示风格（数据复用 [RingBook]，封面由调用方渲染）：
 * - [WineRedBigCoverShelf]「酒红大封面」：深酒红渐变 + 单本大封面居中，左右滑换书，
 *   书名 + 继续阅读胶囊按钮 + 全部藏书横滑行（仿 iOS 阅读 App 书架）。
 * - [MangaCarouselShelf]「漫画轮播」：顶部全宽大图轮播（书名/简介/圆点指示器）
 *   + 下方「热门」横滑封面行（仿 MangaDex 首页）。
 * 点封面/继续阅读打开阅读，长按进详情；空书架显示占位。
 */

@Composable
private fun ShelfEmptyPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF5B2333), Color(0xFF2A1218))
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text("书架还是空的", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(
                "添加书籍后会显示在这里",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    if (count <= 1) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count.coerceAtMost(12)) { i ->
            val active = i == current.coerceAtMost(11)
            Box(
                Modifier
                    .size(if (active) 7.dp else 5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (active) 0.95f else 0.4f))
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WineRedBigCoverShelf(
    books: List<RingBook>,
    totalCount: Int,
    onBookClick: (RingBook) -> Unit,
    onBookLongClick: ((RingBook) -> Unit)? = null,
    cover: @Composable (RingBook, Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (books.isEmpty()) {
        ShelfEmptyPlaceholder(modifier)
        return
    }
    val pagerState = rememberPagerState(pageCount = { books.size })
    val scope = rememberCoroutineScope()
    val current = books[pagerState.currentPage.coerceIn(0, books.lastIndex)]

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF6E2A3C), Color(0xFF451A26), Color(0xFF1E0D12))
                )
            )
            .padding(top = 22.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 72.dp),
            pageSpacing = 20.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val book = books[page]
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .shadow(18.dp, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .combinedClickable(
                        onClick = { onBookClick(book) },
                        onLongClick = { onBookLongClick?.invoke(book) },
                    )
            ) {
                cover(book, Modifier.fillMaxSize())
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = current.title,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
        val meta = listOf(current.author, current.chapterLabel)
            .filter { it.isNotBlank() }.joinToString(" · ")
        if (meta.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = meta,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                    .clickable { onBookClick(current) }
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("继续阅读", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .clickable { onBookLongClick?.invoke(current) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.MoreHoriz, contentDescription = "详情", tint = Color.White)
            }
        }

        Spacer(Modifier.height(14.dp))
        PageDots(books.size, pagerState.currentPage)
        Spacer(Modifier.height(6.dp))
        Text(
            "${pagerState.currentPage + 1} / ${books.size}",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 12.sp,
        )

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("全部藏书", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(8.dp))
            Text(
                "$totalCount",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(books, key = { _, b -> b.id }) { index, book ->
                val selected = index == pagerState.currentPage
                Box(
                    Modifier
                        .width(52.dp)
                        .aspectRatio(0.72f)
                        .clip(RoundedCornerShape(5.dp))
                        .then(
                            if (selected) Modifier.border(
                                1.5.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(5.dp)
                            ) else Modifier
                        )
                        .combinedClickable(
                            onClick = {
                                if (selected) onBookClick(book)
                                else scope.launch { pagerState.animateScrollToPage(index) }
                            },
                            onLongClick = { onBookLongClick?.invoke(book) },
                        )
                ) {
                    cover(book, Modifier.fillMaxSize())
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MangaCarouselShelf(
    books: List<RingBook>,
    onBookClick: (RingBook) -> Unit,
    onBookLongClick: ((RingBook) -> Unit)? = null,
    /** 全宽大图封面（Crop 铺满），与小封面渲染可不同。 */
    heroCover: @Composable (RingBook, Modifier) -> Unit,
    cover: @Composable (RingBook, Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (books.isEmpty()) {
        ShelfEmptyPlaceholder(modifier)
        return
    }
    val pagerState = rememberPagerState(pageCount = { books.size })
    val scope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp),
            ) { page ->
                val book = books[page]
                Box(
                    Modifier
                        .fillMaxSize()
                        .combinedClickable(
                            onClick = { onBookClick(book) },
                            onLongClick = { onBookLongClick?.invoke(book) },
                        )
                ) {
                    heroCover(book, Modifier.fillMaxSize())
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.25f),
                                    0.45f to Color.Transparent,
                                    1f to Color.Black.copy(alpha = 0.88f),
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 34.dp),
                    ) {
                        Text(
                            text = book.title,
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = listOf(book.author, book.chapterLabel)
                            .filter { it.isNotBlank() }.joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = meta,
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (book.intro.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = book.intro.trim(),
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            PageDots(
                books.size,
                pagerState.currentPage,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "热门",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(books, key = { _, b -> b.id }) { index, book ->
                Column(Modifier.width(96.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.72f)
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = {
                                    if (index == pagerState.currentPage) onBookClick(book)
                                    else scope.launch { pagerState.animateScrollToPage(index) }
                                },
                                onLongClick = { onBookLongClick?.invoke(book) },
                            )
                    ) {
                        cover(book, Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = book.title,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 15.sp,
                    )
                }
            }
        }
    }
}
