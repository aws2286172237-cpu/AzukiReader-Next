package io.legado.app.ui.book.explore

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed as staggeredItemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Source
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.legado.app.data.entities.SearchBook
import io.legado.app.domain.model.BookShelfState
import io.legado.app.ui.main.bookCoverSharedElementKey
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.widget.components.image.cover.BookCoverImage
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.utils.HtmlFormatter
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * 5 种发现排版视图切换条（用于书源/更多弹窗与独立发现页布局弹窗）。
 */
@Composable
fun ExploreLayoutPickerStrip(
    selectedStyle: ExploreLayoutStyle,
    onSelectStyle: (ExploreLayoutStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val flatUi = LocalFlatUiEnabled.current
    Column(modifier = modifier.fillMaxWidth()) {
        AppText(
            text = "发现排版视图",
            style = LegadoTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExploreLayoutStyle.entries.forEach { style ->
                val selected = style == selectedStyle
                val bgColor = when {
                    selected -> LegadoTheme.colorScheme.primary.copy(alpha = if (flatUi) 0.14f else 0.16f)
                    flatUi -> LegadoTheme.colorScheme.onSurface.copy(alpha = 0.045f)
                    else -> LegadoTheme.colorScheme.onSheetContent
                }
                val contentColor = if (selected) {
                    LegadoTheme.colorScheme.primary
                } else {
                    LegadoTheme.colorScheme.onSurface
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectStyle(style) },
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = style.icon(),
                            contentDescription = style.title,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        AppText(
                            text = style.shortTitle,
                            style = LegadoTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun ExploreLayoutStyle.icon(): ImageVector = when (this) {
    ExploreLayoutStyle.BENTO_WALL -> Icons.Rounded.Dashboard
    ExploreLayoutStyle.FOCUS_CAROUSEL -> Icons.Rounded.ViewCarousel
    ExploreLayoutStyle.WATERFALL -> Icons.Rounded.GridView
    ExploreLayoutStyle.CAPSULE_LIST -> Icons.AutoMirrored.Rounded.ViewList
    ExploreLayoutStyle.POSTER_GRID -> Icons.Rounded.Apps
}

private fun parseBookKinds(book: SearchBook, maxCount: Int = 3): List<String> {
    val raw = book.kind?.trim().orEmpty()
    if (raw.isEmpty()) return emptyList()
    return raw.split(',', '，', '/', '|', '、', ' ')
        .asSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && it.length <= 12 }
        .distinct()
        .take(maxCount)
        .toList()
}

private fun formatCleanIntro(book: SearchBook): String {
    val raw = book.intro?.trim().orEmpty()
    if (raw.isEmpty()) return ""
    return runCatching {
        HtmlFormatter.format(raw)
            .replace(Regex("[\\r\\n]+"), " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
    }.getOrDefault(raw)
}

private fun shelfStatusLabel(shelfState: BookShelfState): String? = when (shelfState) {
    BookShelfState.IN_SHELF -> "已在书架"
    BookShelfState.SAME_NAME_AUTHOR -> "同名在架"
    BookShelfState.NOT_IN_SHELF -> null
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ExploreCoverBox(
    book: SearchBook,
    shelfState: BookShelfState,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    shadowElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedCoverKey: String? = null,
) {
    val flatUi = LocalFlatUiEnabled.current
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveShadow = if (flatUi) 0.dp else shadowElevation
    Box(
        modifier = modifier
            .then(
                if (effectiveShadow > 0.dp) Modifier.shadow(effectiveShadow, shape, clip = false)
                else Modifier
            )
            .clip(shape)
            .background(LegadoTheme.colorScheme.surfaceContainerLow)
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = onClick ?: {},
                        onLongClick = onLongClick,
                    )
                } else Modifier
            ),
    ) {
        BookCoverImage(
            name = book.name,
            author = book.author,
            path = book.coverUrl,
            modifier = Modifier.fillMaxSize(),
            sourceOrigin = book.origin,
            bookUrl = book.bookUrl,
            contentScale = ContentScale.Crop,
            sharedCoverKey = sharedCoverKey,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            showLoadingPlaceholder = sharedCoverKey == null,
        )
        val badgeIcon = when (shelfState) {
            BookShelfState.IN_SHELF -> Icons.Rounded.Check
            BookShelfState.SAME_NAME_AUTHOR -> Icons.Rounded.Shuffle
            BookShelfState.NOT_IN_SHELF -> null
        }
        if (badgeIcon != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(LegadoTheme.colorScheme.primary.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

// ============================================================================
// 视图 1：拼接封面墙（Bento / 马赛克无缝拼接）
// 单一 LazyColumn 渲染固定高度马赛克行，绝不嵌套无限高度 Grid。
// ============================================================================

private sealed interface BentoBlock {
    val key: String

    /** 2x2 左大块 + 右侧上下两个 1x1 */
    data class LeftHero(
        val blockIndex: Int,
        val hero: Pair<Int, ExploreBookItemUi>,
        val topRight: Pair<Int, ExploreBookItemUi>?,
        val bottomRight: Pair<Int, ExploreBookItemUi>?,
    ) : BentoBlock {
        override val key: String = "bento_lh_${blockIndex}_${hero.first}_${hero.second.book.bookUrl}"
    }

    /** 1x2 左竖长块 + 右侧上 2x1 宽块 & 下并排两个 1x1 */
    data class TallAndWide(
        val blockIndex: Int,
        val leftTall: Pair<Int, ExploreBookItemUi>,
        val topWide: Pair<Int, ExploreBookItemUi>?,
        val bottomLeft: Pair<Int, ExploreBookItemUi>?,
        val bottomRight: Pair<Int, ExploreBookItemUi>?,
    ) : BentoBlock {
        override val key: String = "bento_tw_${blockIndex}_${leftTall.first}_${leftTall.second.book.bookUrl}"
    }

    /** 左侧上下两个 1x1 + 右 2x2 大块 */
    data class RightHero(
        val blockIndex: Int,
        val topLeft: Pair<Int, ExploreBookItemUi>,
        val bottomLeft: Pair<Int, ExploreBookItemUi>?,
        val hero: Pair<Int, ExploreBookItemUi>?,
    ) : BentoBlock {
        override val key: String = "bento_rh_${blockIndex}_${topLeft.first}_${topLeft.second.book.bookUrl}"
    }

    /** 末尾补齐行（1~3 本） */
    data class TailRow(
        val blockIndex: Int,
        val items: List<Pair<Int, ExploreBookItemUi>>,
    ) : BentoBlock {
        override val key: String =
            "bento_tr_${blockIndex}_${items.firstOrNull()?.first ?: 0}_${items.firstOrNull()?.second?.book?.bookUrl.orEmpty()}"
    }
}

private fun buildBentoBlocks(books: List<ExploreBookItemUi>): List<BentoBlock> {
    if (books.isEmpty()) return emptyList()
    val result = mutableListOf<BentoBlock>()
    var i = 0
    var pattern = 0
    var blockIndex = 0
    while (i < books.size) {
        val remain = books.size - i
        when {
            pattern % 3 == 0 && remain >= 3 -> {
                result += BentoBlock.LeftHero(
                    blockIndex = blockIndex++,
                    hero = i to books[i],
                    topRight = (i + 1) to books[i + 1],
                    bottomRight = (i + 2) to books[i + 2],
                )
                i += 3
                pattern++
            }
            pattern % 3 == 1 && remain >= 4 -> {
                result += BentoBlock.TallAndWide(
                    blockIndex = blockIndex++,
                    leftTall = i to books[i],
                    topWide = (i + 1) to books[i + 1],
                    bottomLeft = (i + 2) to books[i + 2],
                    bottomRight = (i + 3) to books[i + 3],
                )
                i += 4
                pattern++
            }
            pattern % 3 == 2 && remain >= 3 -> {
                result += BentoBlock.RightHero(
                    blockIndex = blockIndex++,
                    topLeft = i to books[i],
                    bottomLeft = (i + 1) to books[i + 1],
                    hero = (i + 2) to books[i + 2],
                )
                i += 3
                pattern++
            }
            else -> {
                val slice = (i until books.size).map { idx -> idx to books[idx] }
                if (slice.isNotEmpty()) {
                    result += BentoBlock.TailRow(blockIndex = blockIndex++, items = slice)
                }
                i = books.size
            }
        }
    }
    return result
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ExploreBentoWallView(
    books: List<ExploreBookItemUi>,
    topPadding: Dp,
    bottomPadding: Dp,
    canLoadMore: Boolean,
    showLoadMoreFooter: Boolean,
    isInteractive: Boolean,
    onLoadMore: () -> Unit,
    onBookClick: (SearchBook, String?) -> Unit,
    onBookLongClick: (SearchBook, String?) -> Unit,
    loadMoreFooter: @Composable () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val blocks = remember(books) { buildBentoBlocks(books) }
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 2
        }
    }
    LaunchedEffect(shouldLoadMore, canLoadMore, books.size) {
        if (shouldLoadMore && canLoadMore) onLoadMore()
    }

    val gap = 2.dp
    val tileRadius = 4.dp

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val safeWidth = maxWidth.coerceAtLeast(180.dp)
        val unitHeight = ((safeWidth - 4.dp - gap * 2) / 3f).coerceIn(92.dp, 168.dp)
        val doubleHeight = unitHeight * 2 + gap

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = topPadding + 4.dp,
                bottom = bottomPadding,
                start = 2.dp,
                end = 2.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            itemsIndexed(
                items = blocks,
                key = { index, block -> "${index}_${block.key}" },
            ) { _, block ->
                when (block) {
                    is BentoBlock.LeftHero -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(doubleHeight),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            BentoTile(
                                entry = block.hero,
                                radius = tileRadius,
                                isInteractive = isInteractive,
                                onBookClick = onBookClick,
                                onBookLongClick = onBookLongClick,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                modifier = Modifier
                                    .weight(2f)
                                    .fillMaxHeight(),
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(gap),
                            ) {
                                block.topRight?.let { entry ->
                                    BentoTile(
                                        entry = entry,
                                        radius = tileRadius,
                                        isInteractive = isInteractive,
                                        onBookClick = onBookClick,
                                        onBookLongClick = onBookLongClick,
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                    )
                                }
                                block.bottomRight?.let { entry ->
                                    BentoTile(
                                        entry = entry,
                                        radius = tileRadius,
                                        isInteractive = isInteractive,
                                        onBookClick = onBookClick,
                                        onBookLongClick = onBookLongClick,
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    is BentoBlock.TallAndWide -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(doubleHeight),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            BentoTile(
                                entry = block.leftTall,
                                radius = tileRadius,
                                isInteractive = isInteractive,
                                onBookClick = onBookClick,
                                onBookLongClick = onBookLongClick,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                            Column(
                                modifier = Modifier
                                    .weight(2f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(gap),
                            ) {
                                block.topWide?.let { entry ->
                                    BentoTile(
                                        entry = entry,
                                        radius = tileRadius,
                                        isInteractive = isInteractive,
                                        onBookClick = onBookClick,
                                        onBookLongClick = onBookLongClick,
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(gap),
                                ) {
                                    block.bottomLeft?.let { entry ->
                                        BentoTile(
                                            entry = entry,
                                            radius = tileRadius,
                                            isInteractive = isInteractive,
                                            onBookClick = onBookClick,
                                            onBookLongClick = onBookLongClick,
                                            sharedTransitionScope = sharedTransitionScope,
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                        )
                                    }
                                    block.bottomRight?.let { entry ->
                                        BentoTile(
                                            entry = entry,
                                            radius = tileRadius,
                                            isInteractive = isInteractive,
                                            onBookClick = onBookClick,
                                            onBookLongClick = onBookLongClick,
                                            sharedTransitionScope = sharedTransitionScope,
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is BentoBlock.RightHero -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(doubleHeight),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(gap),
                            ) {
                                BentoTile(
                                    entry = block.topLeft,
                                    radius = tileRadius,
                                    isInteractive = isInteractive,
                                    onBookClick = onBookClick,
                                    onBookLongClick = onBookLongClick,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                )
                                block.bottomLeft?.let { entry ->
                                    BentoTile(
                                        entry = entry,
                                        radius = tileRadius,
                                        isInteractive = isInteractive,
                                        onBookClick = onBookClick,
                                        onBookLongClick = onBookLongClick,
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                    )
                                }
                            }
                            block.hero?.let { entry ->
                                BentoTile(
                                    entry = entry,
                                    radius = tileRadius,
                                    isInteractive = isInteractive,
                                    onBookClick = onBookClick,
                                    onBookLongClick = onBookLongClick,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    modifier = Modifier
                                        .weight(2f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    }

                    is BentoBlock.TailRow -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(unitHeight * 1.25f),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            block.items.forEach { entry ->
                                BentoTile(
                                    entry = entry,
                                    radius = tileRadius,
                                    isInteractive = isInteractive,
                                    onBookClick = onBookClick,
                                    onBookLongClick = onBookLongClick,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    }
                }
            }

            if (showLoadMoreFooter) {
                item(key = "bento_footer") {
                    loadMoreFooter()
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun BentoTile(
    entry: Pair<Int, ExploreBookItemUi>,
    radius: Dp,
    isInteractive: Boolean,
    onBookClick: (SearchBook, String?) -> Unit,
    onBookLongClick: (SearchBook, String?) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    modifier: Modifier = Modifier,
) {
    val (index, item) = entry
    val sharedKey = bookCoverSharedElementKey(item.book.bookUrl, "explore:bento:$index")
    ExploreCoverBox(
        book = item.book,
        shelfState = item.shelfState,
        cornerRadius = radius,
        modifier = modifier,
        onClick = if (isInteractive) ({ onBookClick(item.book, sharedKey) }) else null,
        onLongClick = if (isInteractive) ({ onBookLongClick(item.book, sharedKey) }) else null,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        sharedCoverKey = sharedKey,
    )
}

// ============================================================================
// 视图 2：焦点放大 5 本叠层轮播（空安全与边界完全加固）
// ============================================================================

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreFocusCarouselView(
    books: List<ExploreBookItemUi>,
    categoryTitle: String,
    sourceName: String?,
    topPadding: Dp,
    bottomPadding: Dp,
    canLoadMore: Boolean,
    showLoadMoreFooter: Boolean,
    isInteractive: Boolean,
    onLoadMore: () -> Unit,
    onBookClick: (SearchBook, String?) -> Unit,
    onBookLongClick: (SearchBook, String?) -> Unit,
    loadMoreFooter: @Composable () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val flatUi = LocalFlatUiEnabled.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val listState = rememberLazyListState()

    if (books.isEmpty()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPadding + 16.dp, bottom = bottomPadding),
        ) {
            if (showLoadMoreFooter) {
                item(key = "carousel_empty_footer") { loadMoreFooter() }
            }
        }
        return
    }

    val safeCount = books.size
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { safeCount })
    val maxValidIndex = (safeCount - 1).coerceAtLeast(0)
    val focusedIndex = pagerState.currentPage.coerceIn(0, maxValidIndex)
    val focusedItem = books.getOrNull(focusedIndex) ?: return

    LaunchedEffect(safeCount) {
        if (pagerState.currentPage > maxValidIndex) {
            pagerState.scrollToPage(maxValidIndex)
        }
    }

    // 往右滑到临近末尾时自动加载下一页
    LaunchedEffect(focusedIndex, safeCount, canLoadMore) {
        if (canLoadMore && focusedIndex >= (safeCount - 3).coerceAtLeast(0)) {
            onLoadMore()
        }
    }

    val headerLabel = remember(categoryTitle, sourceName) {
        val cat = categoryTitle.trim()
        val src = sourceName?.trim().orEmpty()
        when {
            cat.isNotEmpty() && src.isNotEmpty() -> "$cat · $src"
            cat.isNotEmpty() -> cat
            src.isNotEmpty() -> src
            else -> "精选书单"
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topPadding + 14.dp,
            bottom = bottomPadding,
        ),
    ) {
        // 1. 顶部榜单头
        item(key = "carousel_ranking_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AppText(
                    text = headerLabel,
                    style = LegadoTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = LegadoTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(LegadoTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    AppText(
                        text = "${focusedIndex + 1} / $safeCount",
                        style = LegadoTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = LegadoTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        // 2. 中间 5 本同屏放大居中叠层轮播
        item(key = "carousel_stage") {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(272.dp),
                contentAlignment = Alignment.Center,
            ) {
                val safeMaxWidth = maxWidth.coerceAtLeast(220.dp)
                val maxCardWidth = (safeMaxWidth - 32.dp).coerceIn(120.dp, 184.dp)
                val centerWidth = (safeMaxWidth * 0.44f).coerceIn(120.dp, maxCardWidth)
                val centerHeight = (centerWidth * 1.44f).coerceAtMost(260.dp)
                val sidePad = ((safeMaxWidth - centerWidth) / 2f).coerceAtLeast(8.dp)
                val centerWidthPx = with(density) { centerWidth.toPx() }.coerceAtLeast(1f)

                HorizontalPager(
                    state = pagerState,
                    pageSize = PageSize.Fixed(centerWidth),
                    contentPadding = PaddingValues(horizontal = sidePad),
                    beyondViewportPageCount = 2,
                    key = { page ->
                        books.getOrNull(page)?.let { "fc_${page}_${it.book.bookUrl}" } ?: "fc_empty_$page"
                    },
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val item = books.getOrNull(page) ?: return@HorizontalPager
                    val sharedKey = bookCoverSharedElementKey(item.book.bookUrl, "explore:carousel:$page")
                    val rel = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                    val absRel = abs(rel)
                    val dir = sign(rel)

                    val scale = when {
                        absRel <= 1f -> 1f - 0.18f * absRel
                        absRel <= 2f -> 0.82f - 0.16f * (absRel - 1f)
                        else -> (0.66f - 0.10f * (absRel - 2f)).coerceAtLeast(0.52f)
                    }
                    val pullFactor = when {
                        absRel <= 1f -> 0.44f * absRel
                        absRel <= 2f -> 0.44f + 0.68f * (absRel - 1f)
                        else -> 1.12f + 0.72f * (absRel - 2f)
                    }
                    val alpha = when {
                        absRel <= 1f -> 1f - 0.08f * absRel
                        absRel <= 2f -> 0.92f - 0.22f * (absRel - 1f)
                        absRel <= 2.6f -> (0.70f * (1f - (absRel - 2f) / 0.6f)).coerceAtLeast(0f)
                        else -> 0f
                    }
                    val zOrder = (10f - absRel * 3.5f).coerceAtLeast(0f)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(zOrder),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExploreCoverBox(
                            book = item.book,
                            shelfState = item.shelfState,
                            cornerRadius = 14.dp,
                            shadowElevation = if (absRel < 0.5f) 14.dp else 4.dp,
                            modifier = Modifier
                                .width(centerWidth)
                                .height(centerHeight)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = -dir * centerWidthPx * pullFactor
                                    this.alpha = alpha
                                },
                            onClick = if (isInteractive) {
                                {
                                    if (page == pagerState.currentPage) {
                                        onBookClick(item.book, sharedKey)
                                    } else {
                                        scope.launch { pagerState.animateScrollToPage(page) }
                                    }
                                }
                            } else null,
                            onLongClick = if (isInteractive) {
                                { onBookLongClick(item.book, sharedKey) }
                            } else null,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            sharedCoverKey = if (page == pagerState.currentPage) sharedKey else null,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        // 3. 下方「书名 + 标签 + 简介」精致分层排版
        item(key = "carousel_detail_panel") {
            val sharedKey = bookCoverSharedElementKey(
                focusedItem.book.bookUrl,
                "explore:carousel:$focusedIndex",
            )
            AnimatedContent(
                targetState = focusedIndex to focusedItem,
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "FocusCarouselDetail",
            ) { (idx, current) ->
                val book = current.book
                val kinds = remember(book.kind) { parseBookKinds(book, maxCount = 3) }
                val intro = remember(book.intro) { formatCleanIntro(book) }
                val rankText = remember(idx) {
                    val number = idx + 1
                    if (number < 10) "0$number" else number.toString()
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = isInteractive) {
                            onBookClick(book, sharedKey)
                        }
                        .padding(vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppText(
                            text = rankText,
                            style = LegadoTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = LegadoTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 10.dp),
                        )
                        AppText(
                            text = book.name,
                            style = LegadoTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = LegadoTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (book.author.isNotBlank()) {
                            AppText(
                                text = book.author,
                                style = LegadoTheme.typography.bodySmall,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .padding(end = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        kinds.forEach { tag ->
                            ExploreMetaPill(text = tag)
                        }
                        book.wordCount?.takeIf { it.isNotBlank() }?.let { wc ->
                            ExploreMetaPill(text = wc)
                        }
                        shelfStatusLabel(current.shelfState)?.let { status ->
                            ExploreMetaPill(text = status, accent = true)
                        }
                    }

                    if (intro.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    LegadoTheme.colorScheme.onSurface.copy(
                                        alpha = if (flatUi) 0.03f else 0.045f,
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            AppText(
                                text = intro,
                                style = LegadoTheme.typography.bodyMedium.copy(
                                    lineHeight = 21.sp,
                                ),
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (showLoadMoreFooter) {
            item(key = "carousel_footer") {
                Spacer(modifier = Modifier.height(12.dp))
                loadMoreFooter()
            }
        }
    }
}

// ============================================================================
// 视图 3：番茄错落双列瀑布流
// ============================================================================

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ExploreWaterfallView(
    books: List<ExploreBookItemUi>,
    topPadding: Dp,
    bottomPadding: Dp,
    canLoadMore: Boolean,
    showLoadMoreFooter: Boolean,
    isInteractive: Boolean,
    onLoadMore: () -> Unit,
    onBookClick: (SearchBook, String?) -> Unit,
    onBookLongClick: (SearchBook, String?) -> Unit,
    loadMoreFooter: @Composable () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val flatUi = LocalFlatUiEnabled.current
    val gridState = rememberLazyStaggeredGridState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val total = gridState.layoutInfo.totalItemsCount
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore, canLoadMore, books.size) {
        if (shouldLoadMore && canLoadMore) onLoadMore()
    }

    LazyVerticalStaggeredGrid(
        state = gridState,
        columns = StaggeredGridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topPadding + 10.dp,
            bottom = bottomPadding,
            start = 12.dp,
            end = 12.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalItemSpacing = 12.dp,
    ) {
        staggeredItemsIndexed(
            items = books,
            key = { index, item -> "wf_${index}_${item.book.bookUrl}" },
        ) { index, item ->
            val book = item.book
            val sharedKey = bookCoverSharedElementKey(book.bookUrl, "explore:waterfall:$index")
            val kinds = remember(book.kind) { parseBookKinds(book, maxCount = 2) }
            val intro = remember(book.intro) { formatCleanIntro(book) }
            val aspectRatio = remember(index) {
                when (index % 4) {
                    0 -> 0.67f
                    1 -> 0.80f
                    2 -> 0.74f
                    else -> 0.69f
                }
            }
            val cardShape = RoundedCornerShape(14.dp)
            val cardBg = if (flatUi) {
                Color.Transparent
            } else {
                LegadoTheme.colorScheme.surfaceContainerLowest
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(cardBg)
                    .combinedClickable(
                        enabled = isInteractive,
                        onClick = { onBookClick(book, sharedKey) },
                        onLongClick = { onBookLongClick(book, sharedKey) },
                    ),
            ) {
                ExploreCoverBox(
                    book = book,
                    shelfState = item.shelfState,
                    cornerRadius = 14.dp,
                    shadowElevation = if (flatUi) 0.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspectRatio),
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    sharedCoverKey = sharedKey,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (flatUi) 2.dp else 10.dp,
                            vertical = 9.dp,
                        ),
                ) {
                    AppText(
                        text = book.name,
                        style = LegadoTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = LegadoTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (intro.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        AppText(
                            text = intro,
                            style = LegadoTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else if (book.author.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        AppText(
                            text = book.author,
                            style = LegadoTheme.typography.bodySmall,
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val hasTags = kinds.isNotEmpty() || !book.wordCount.isNullOrBlank()
                    if (hasTags) {
                        Spacer(modifier = Modifier.height(7.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            kinds.forEach { tag ->
                                ExploreMetaPill(text = tag, compact = true)
                            }
                            book.wordCount?.takeIf { it.isNotBlank() }?.let { wc ->
                                ExploreMetaPill(text = wc, compact = true)
                            }
                        }
                    }
                }
            }
        }

        if (showLoadMoreFooter) {
            item(span = StaggeredGridItemSpan.FullLine, key = "wf_footer") {
                loadMoreFooter()
            }
        }
    }
}

// ============================================================================
// 视图 4：胶囊元数据列表
// ============================================================================

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ExploreCapsuleListView(
    books: List<ExploreBookItemUi>,
    topPadding: Dp,
    bottomPadding: Dp,
    canLoadMore: Boolean,
    showLoadMoreFooter: Boolean,
    isInteractive: Boolean,
    onLoadMore: () -> Unit,
    onBookClick: (SearchBook, String?) -> Unit,
    onBookLongClick: (SearchBook, String?) -> Unit,
    loadMoreFooter: @Composable () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val flatUi = LocalFlatUiEnabled.current
    val listState = rememberLazyListState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore, canLoadMore, books.size) {
        if (shouldLoadMore && canLoadMore) onLoadMore()
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topPadding + 6.dp,
            bottom = bottomPadding,
        ),
    ) {
        itemsIndexed(
            items = books,
            key = { index, item -> "cap_${index}_${item.book.bookUrl}" },
        ) { index, item ->
            val book = item.book
            val sharedKey = bookCoverSharedElementKey(book.bookUrl, "explore:capsule:$index")
            val kinds = remember(book.kind) { parseBookKinds(book, maxCount = 2) }
            val intro = remember(book.intro) { formatCleanIntro(book) }
            val shelfLabel = shelfStatusLabel(item.shelfState)

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (flatUi) 16.dp else 14.dp,
                            vertical = if (flatUi) 11.dp else 6.dp,
                        )
                        .then(
                            if (flatUi) {
                                Modifier
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(LegadoTheme.colorScheme.surfaceContainerLowest)
                                    .padding(12.dp)
                            }
                        )
                        .combinedClickable(
                            enabled = isInteractive,
                            onClick = { onBookClick(book, sharedKey) },
                            onLongClick = { onBookLongClick(book, sharedKey) },
                        ),
                    verticalAlignment = Alignment.Top,
                ) {
                    ExploreCoverBox(
                        book = book,
                        shelfState = item.shelfState,
                        cornerRadius = 10.dp,
                        shadowElevation = if (flatUi) 0.dp else 3.dp,
                        modifier = Modifier
                            .width(72.dp)
                            .height(100.dp),
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        sharedCoverKey = sharedKey,
                    )
                    Spacer(modifier = Modifier.width(13.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(
                            text = book.name,
                            style = LegadoTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = LegadoTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (book.author.isNotBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            AppText(
                                text = book.author,
                                style = LegadoTheme.typography.bodySmall,
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(7.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            kinds.forEach { tag ->
                                ExploreMetaPill(
                                    text = tag,
                                    icon = Icons.AutoMirrored.Rounded.Label,
                                    compact = true,
                                )
                            }
                            book.wordCount?.takeIf { it.isNotBlank() }?.let { wc ->
                                ExploreMetaPill(
                                    text = wc,
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    compact = true,
                                )
                            }
                            if (shelfLabel != null) {
                                ExploreMetaPill(
                                    text = shelfLabel,
                                    icon = Icons.Rounded.AutoStories,
                                    compact = true,
                                    accent = true,
                                )
                            } else if (book.originName.isNotBlank()) {
                                ExploreMetaPill(
                                    text = book.originName,
                                    icon = Icons.Rounded.Source,
                                    compact = true,
                                )
                            }
                        }
                        if (intro.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            AppText(
                                text = intro,
                                style = LegadoTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                color = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (flatUi && index < books.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 101.dp, end = 16.dp),
                        thickness = 0.5.dp,
                        color = LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                    )
                }
            }
        }

        if (showLoadMoreFooter) {
            item(key = "capsule_footer") {
                loadMoreFooter()
            }
        }
    }
}

// ============================================================================
// 视图 5：极简三列纯净海报墙
// ============================================================================

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)
@Composable
fun ExplorePosterGridView(
    books: List<ExploreBookItemUi>,
    topPadding: Dp,
    bottomPadding: Dp,
    canLoadMore: Boolean,
    showLoadMoreFooter: Boolean,
    isInteractive: Boolean,
    onLoadMore: () -> Unit,
    onBookClick: (SearchBook, String?) -> Unit,
    onBookLongClick: (SearchBook, String?) -> Unit,
    loadMoreFooter: @Composable () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val flatUi = LocalFlatUiEnabled.current
    val gridState = rememberLazyGridState()
    val shouldLoadMore by remember {
        derivedStateOf {
            val total = gridState.layoutInfo.totalItemsCount
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 4
        }
    }
    LaunchedEffect(shouldLoadMore, canLoadMore, books.size) {
        if (shouldLoadMore && canLoadMore) onLoadMore()
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topPadding + 10.dp,
            bottom = bottomPadding,
            start = 12.dp,
            end = 12.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        gridItemsIndexed(
            items = books,
            key = { index, item -> "poster_${index}_${item.book.bookUrl}" },
        ) { index, item ->
            val book = item.book
            val sharedKey = bookCoverSharedElementKey(book.bookUrl, "explore:poster:$index")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        enabled = isInteractive,
                        onClick = { onBookClick(book, sharedKey) },
                        onLongClick = { onBookLongClick(book, sharedKey) },
                    ),
            ) {
                ExploreCoverBox(
                    book = book,
                    shelfState = item.shelfState,
                    cornerRadius = 10.dp,
                    shadowElevation = if (flatUi) 0.dp else 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f),
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    sharedCoverKey = sharedKey,
                )
                Spacer(modifier = Modifier.height(6.dp))
                AppText(
                    text = book.name,
                    style = LegadoTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = LegadoTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (showLoadMoreFooter) {
            item(span = { GridItemSpan(3) }, key = "poster_footer") {
                loadMoreFooter()
            }
        }
    }
}

@Composable
private fun ExploreMetaPill(
    text: String,
    icon: ImageVector? = null,
    compact: Boolean = false,
    accent: Boolean = false,
) {
    val bgColor = if (accent) {
        LegadoTheme.colorScheme.primary.copy(alpha = 0.12f)
    } else {
        LegadoTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    }
    val textColor = if (accent) {
        LegadoTheme.colorScheme.primary
    } else {
        LegadoTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 2.5.dp else 3.5.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor.copy(alpha = 0.85f),
                modifier = Modifier.size(11.dp),
            )
        }
        AppText(
            text = text,
            style = LegadoTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
