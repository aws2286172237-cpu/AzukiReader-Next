package io.legado.app.ui.book.explore

import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.ui.theme.LocalAppBackgroundRendered

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import io.legado.app.ui.theme.SignalDesign
import io.legado.app.ui.theme.SignalExploreCard
import io.legado.app.ui.theme.appPressScale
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.legado.app.data.entities.SearchBook
import io.legado.app.domain.model.BookShelfState
import io.legado.app.ui.main.bookCoverSharedElementKey
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.ThemeResolver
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
                val isSignal = SignalDesign.enabled
                val itemShape = if (isSignal) SignalDesign.shapes.small else RoundedCornerShape(14.dp)
                val bgColor = when {
                    isSignal && selected -> Color.White
                    isSignal -> Color(0xFF061B5C)
                    selected -> LegadoTheme.colorScheme.primary.copy(alpha = if (flatUi) 0.14f else 0.16f)
                    flatUi -> LegadoTheme.colorScheme.onSurface.copy(alpha = 0.045f)
                    else -> LegadoTheme.colorScheme.onSheetContent
                }
                val contentColor = when {
                    isSignal && selected -> SignalDesign.p3rNavy
                    isSignal -> SignalDesign.p3rCyan
                    selected -> LegadoTheme.colorScheme.primary
                    else -> LegadoTheme.colorScheme.onSurface
                }
                Surface(
                    shape = itemShape,
                    color = bgColor,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .clip(itemShape)
                        .then(
                            if (isSignal) Modifier.border(
                                width = if (selected) 1.8.dp else 1.2.dp,
                                color = if (selected) SignalDesign.scarlet else SignalDesign.p3rCyan.copy(alpha = 0.65f),
                                shape = itemShape,
                            ) else Modifier
                        )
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
    rankBadgeText: String? = null,
    rankBadgeHighlight: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedCoverKey: String? = null,
) {
    val flatUi = LocalFlatUiEnabled.current
    val isSignal = SignalDesign.enabled
    val shape = remember(cornerRadius, isSignal) {
        if (isSignal) androidx.compose.foundation.shape.CutCornerShape(
            topEnd = cornerRadius.coerceAtMost(12.dp),
            bottomStart = (cornerRadius * 0.5f).coerceAtLeast(4.dp),
        ) else RoundedCornerShape(cornerRadius)
    }
    val effectiveShadow = if (flatUi) 0.dp else shadowElevation
    val interactionSource = remember { MutableInteractionSource() }
    val clickableEnabled = onClick != null || onLongClick != null
    Box(
        modifier = modifier
            .appPressScale(interactionSource, enabled = clickableEnabled)
            .then(
                if (effectiveShadow > 0.dp) Modifier.shadow(effectiveShadow, shape, clip = false)
                else Modifier
            )
            .clip(shape)
            .background(
                if (isSignal) SignalDesign.p3rNavy
                else if (!LegadoTheme.isEInk && (LocalAppUiConfiguration.current.theme.hasBackgroundImage(LegadoTheme.isDark) || LocalAppBackgroundRendered.current)) {
                    LegadoTheme.colorScheme.surfaceContainerLow.copy(
                        alpha = (LocalAppUiConfiguration.current.theme.containerOpacity.coerceIn(20, 95) / 100f).coerceIn(0.32f, 0.78f)
                    )
                } else LegadoTheme.colorScheme.surfaceContainerLow
            )
            .then(
                if (isSignal) Modifier.border(
                    width = if (rankBadgeHighlight) 2.dp else 1.5.dp,
                    color = if (rankBadgeHighlight) SignalDesign.p3rCyan else SignalDesign.p3rCobalt.copy(alpha = 0.72f),
                    shape = shape,
                ) else Modifier
            )
            .then(
                if (clickableEnabled) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick ?: {},
                        onLongClick = onLongClick,
                    )
                } else Modifier
            ),
    ) {
        val activeSharedCoverKey =
            if (sharedTransitionScope != null && animatedVisibilityScope != null) sharedCoverKey else null
        BookCoverImage(
            name = book.name,
            author = book.author,
            path = book.coverUrl,
            modifier = Modifier.fillMaxSize(),
            sourceOrigin = book.origin,
            bookUrl = book.bookUrl,
            contentScale = ContentScale.Crop,
            sharedCoverKey = activeSharedCoverKey,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            showLoadingPlaceholder = activeSharedCoverKey == null,
        )
        if (!rankBadgeText.isNullOrBlank()) {
            val badgeBg = when {
                isSignal && rankBadgeHighlight -> Color.White
                isSignal -> SignalDesign.p3rNavy.copy(alpha = 0.90f)
                rankBadgeHighlight -> Color(0xFFE05263)
                else -> Color.Black.copy(alpha = 0.56f)
            }
            val badgeShape = if (isSignal) SignalDesign.badge else RoundedCornerShape(6.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .clip(badgeShape)
                    .background(badgeBg)
                    .then(
                        if (isSignal) Modifier.border(
                            1.4.dp,
                            if (rankBadgeHighlight) SignalDesign.scarlet else SignalDesign.p3rCyan,
                            badgeShape,
                        ) else Modifier
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                AppText(
                    text = rankBadgeText,
                    style = LegadoTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = when {
                        isSignal && rankBadgeHighlight -> SignalDesign.scarlet
                        isSignal -> SignalDesign.p3rCyan
                        else -> Color.White
                    },
                    maxLines = 1,
                )
            }
        }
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
// 视图 1：全宽满屏大+小竖版书封混拼（Bento 竖版瀑布书墙）
// 全部保持纯正竖版书封比例（无正方形、无横扁图），2.5dp 细缝隙满屏铺开。
// ============================================================================

private sealed interface BentoBlock {
    val key: String

    /** 样式 1：左 2/3 大竖版主封面 + 右列上下 2 个 1/3 小竖版封面 */
    data class LeftHero(
        val blockIndex: Int,
        val hero: Pair<Int, ExploreBookItemUi>,
        val topRight: Pair<Int, ExploreBookItemUi>?,
        val bottomRight: Pair<Int, ExploreBookItemUi>?,
    ) : BentoBlock {
        override val key: String = "bento_lh_${blockIndex}_${hero.first}_${hero.second.book.bookUrl}"
    }

    /** 样式 2：两本 1:1 大号竖版封面并排（宽松呼吸间隙） */
    data class TwoUpRow(
        val blockIndex: Int,
        val items: List<Pair<Int, ExploreBookItemUi>>,
    ) : BentoBlock {
        override val key: String =
            "bento_2u_${blockIndex}_${items.firstOrNull()?.first ?: 0}_${items.firstOrNull()?.second?.book?.bookUrl.orEmpty()}"
    }

    /** 样式 3：四本紧凑小号画廊竖版封面并排（极细 2dp 缝隙） */
    data class FourMiniRow(
        val blockIndex: Int,
        val items: List<Pair<Int, ExploreBookItemUi>>,
    ) : BentoBlock {
        override val key: String =
            "bento_4m_${blockIndex}_${items.firstOrNull()?.first ?: 0}_${items.firstOrNull()?.second?.book?.bookUrl.orEmpty()}"
    }

    /** 样式 4：左列上下 2 个 1/3 小竖版封面 + 右 2/3 大竖版主封面 */
    data class RightHero(
        val blockIndex: Int,
        val topLeft: Pair<Int, ExploreBookItemUi>,
        val bottomLeft: Pair<Int, ExploreBookItemUi>?,
        val hero: Pair<Int, ExploreBookItemUi>?,
    ) : BentoBlock {
        override val key: String = "bento_rh_${blockIndex}_${topLeft.first}_${topLeft.second.book.bookUrl}"
    }

    /** 样式 5：三本等宽中号竖版书封并排 */
    data class ThreeUpRow(
        val blockIndex: Int,
        val items: List<Pair<Int, ExploreBookItemUi>>,
    ) : BentoBlock {
        override val key: String =
            "bento_3u_${blockIndex}_${items.firstOrNull()?.first ?: 0}_${items.firstOrNull()?.second?.book?.bookUrl.orEmpty()}"
    }

    /** 样式 6：非对称 58% : 42% 杂志拼版（左中大单封 + 右中号双排小封） */
    data class AsymmetricMosaic(
        val blockIndex: Int,
        val leftFeature: Pair<Int, ExploreBookItemUi>,
        val rightTop: Pair<Int, ExploreBookItemUi>,
        val rightBottomLeft: Pair<Int, ExploreBookItemUi>?,
        val rightBottomRight: Pair<Int, ExploreBookItemUi>?,
    ) : BentoBlock {
        override val key: String =
            "bento_am_${blockIndex}_${leftFeature.first}_${leftFeature.second.book.bookUrl}"
    }

    /** 末尾补齐行（1~2 本竖版书封） */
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
            pattern % 6 == 0 && remain >= 3 -> {
                result += BentoBlock.LeftHero(
                    blockIndex = blockIndex++,
                    hero = i to books[i],
                    topRight = (i + 1) to books[i + 1],
                    bottomRight = (i + 2) to books[i + 2],
                )
                i += 3
                pattern++
            }
            pattern % 6 == 1 && remain >= 2 -> {
                result += BentoBlock.TwoUpRow(
                    blockIndex = blockIndex++,
                    items = listOf(i to books[i], (i + 1) to books[i + 1]),
                )
                i += 2
                pattern++
            }
            pattern % 6 == 2 && remain >= 4 -> {
                result += BentoBlock.FourMiniRow(
                    blockIndex = blockIndex++,
                    items = listOf(
                        i to books[i],
                        (i + 1) to books[i + 1],
                        (i + 2) to books[i + 2],
                        (i + 3) to books[i + 3],
                    ),
                )
                i += 4
                pattern++
            }
            pattern % 6 == 3 && remain >= 3 -> {
                result += BentoBlock.RightHero(
                    blockIndex = blockIndex++,
                    topLeft = i to books[i],
                    bottomLeft = (i + 1) to books[i + 1],
                    hero = (i + 2) to books[i + 2],
                )
                i += 3
                pattern++
            }
            pattern % 6 == 4 && remain >= 3 -> {
                result += BentoBlock.ThreeUpRow(
                    blockIndex = blockIndex++,
                    items = listOf(i to books[i], (i + 1) to books[i + 1], (i + 2) to books[i + 2]),
                )
                i += 3
                pattern++
            }
            pattern % 6 == 5 && remain >= 4 -> {
                result += BentoBlock.AsymmetricMosaic(
                    blockIndex = blockIndex++,
                    leftFeature = i to books[i],
                    rightTop = (i + 1) to books[i + 1],
                    rightBottomLeft = (i + 2) to books[i + 2],
                    rightBottomRight = (i + 3) to books[i + 3],
                )
                i += 4
                pattern++
            }
            remain >= 3 -> {
                result += BentoBlock.ThreeUpRow(
                    blockIndex = blockIndex++,
                    items = listOf(i to books[i], (i + 1) to books[i + 1], (i + 2) to books[i + 2]),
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
    onScrollProgressChanged: (Float) -> Unit = {},
    loadingPreviewUrls: Set<String> = emptySet(),
    onRequestBookPreview: (SearchBook) -> Unit = {},
) {
    val blocks = remember(books) { buildBentoBlocks(books) }
    val listState = rememberLazyListState()
    val bentoMotion = rememberBentoScrollMotionController()
    val scrollRangePx = with(LocalDensity.current) { 56.dp.toPx() }.coerceAtLeast(1f)
    val scrollProgress by remember(scrollRangePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else {
                val raw = (listState.firstVisibleItemScrollOffset / scrollRangePx).coerceIn(0f, 1f)
                (raw * 20f).toInt() / 20f
            }
        }
    }
    LaunchedEffect(scrollProgress) { onScrollProgressChanged(scrollProgress) }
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

    val gap = 3.dp
    val sideMargin = 3.dp
    val tileRadius = 6.dp

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val safeWidth = (maxWidth - sideMargin * 2).coerceAtLeast(180.dp)
        // 多尺度竖版比例体系：大/中/小/迷你 4 档书封与 2dp~6dp 多档呼吸间隙，全竖版绝不裁正方形
        val smallColWidth = (safeWidth - gap * 2) / 3f
        val smallPortraitHeight = (smallColWidth / 0.69f).coerceIn(136.dp, 260.dp)
        val doublePortraitHeight = smallPortraitHeight * 2 + gap
        val twoUpWidth = (safeWidth - 6.dp) / 2f
        val twoUpHeight = (twoUpWidth / 0.70f).coerceIn(196.dp, 310.dp)
        val fourMiniWidth = (safeWidth - 2.dp * 3) / 4f
        val fourMiniHeight = (fourMiniWidth / 0.68f).coerceIn(104.dp, 190.dp)
        val asymmetricHeight = (twoUpHeight * 1.18f).coerceIn(228.dp, 348.dp)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(bentoMotion.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = topPadding + 6.dp,
                bottom = bottomPadding,
                start = sideMargin,
                end = sideMargin,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(
                items = blocks,
                key = { index, block -> "${index}_${block.key}" },
            ) { blockIdx, block ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bentoViewportDepth(
                            listState = listState,
                            blockIndex = blockIdx,
                        ),
                ) {
                when (block) {
                    is BentoBlock.LeftHero -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(doublePortraitHeight),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            BentoTile(
                                entry = block.hero,
                                radius = 8.dp,
                                isInteractive = isInteractive,
                                onBookClick = onBookClick,
                                onBookLongClick = onBookLongClick,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                modifier = Modifier
                                    .weight(2f)
                                    .fillMaxHeight()
                                    .bentoLagStagger(bentoMotion, BentoScrollMotion.LAG_FACTOR_HERO),
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .bentoLagStagger(bentoMotion, BentoScrollMotion.LAG_FACTOR_SMALL),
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

                    is BentoBlock.TwoUpRow -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(twoUpHeight)
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            block.items.forEachIndexed { colIndex, entry ->
                                BentoTile(
                                    entry = entry,
                                    radius = 9.dp,
                                    isInteractive = isInteractive,
                                    onBookClick = onBookClick,
                                    onBookLongClick = onBookLongClick,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .bentoLagStagger(
                                            bentoMotion,
                                            if (colIndex == 0) 0.48f else BentoScrollMotion.LAG_FACTOR_SMALL,
                                        ),
                                )
                            }
                        }
                    }

                    is BentoBlock.FourMiniRow -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(fourMiniHeight),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            block.items.forEachIndexed { colIndex, entry ->
                                val factor = when (colIndex) {
                                    0 -> 0.42f
                                    1 -> 0.74f
                                    2 -> BentoScrollMotion.LAG_FACTOR_SMALL
                                    else -> 0.58f
                                }
                                BentoTile(
                                    entry = entry,
                                    radius = 4.dp,
                                    isInteractive = isInteractive,
                                    onBookClick = onBookClick,
                                    onBookLongClick = onBookLongClick,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .bentoLagStagger(bentoMotion, factor),
                                )
                            }
                        }
                    }

                    is BentoBlock.ThreeUpRow -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(smallPortraitHeight)
                                .padding(vertical = 1.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            block.items.forEachIndexed { colIndex, entry ->
                                val factor = when (colIndex) {
                                    0 -> 0.44f
                                    1 -> BentoScrollMotion.LAG_FACTOR_SMALL
                                    else -> 0.64f
                                }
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
                                        .fillMaxHeight()
                                        .bentoLagStagger(bentoMotion, factor),
                                )
                            }
                        }
                    }

                    is BentoBlock.RightHero -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(doublePortraitHeight),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .bentoLagStagger(bentoMotion, BentoScrollMotion.LAG_FACTOR_SMALL),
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
                                    radius = 8.dp,
                                    isInteractive = isInteractive,
                                    onBookClick = onBookClick,
                                    onBookLongClick = onBookLongClick,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    modifier = Modifier
                                        .weight(2f)
                                        .fillMaxHeight()
                                        .bentoLagStagger(bentoMotion, BentoScrollMotion.LAG_FACTOR_HERO),
                                )
                            }
                        }
                    }

                    is BentoBlock.AsymmetricMosaic -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(asymmetricHeight)
                                .padding(vertical = 1.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            BentoTile(
                                entry = block.leftFeature,
                                radius = 8.dp,
                                isInteractive = isInteractive,
                                onBookClick = onBookClick,
                                onBookLongClick = onBookLongClick,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                modifier = Modifier
                                    .weight(1.38f)
                                    .fillMaxHeight()
                                    .bentoLagStagger(bentoMotion, BentoScrollMotion.LAG_FACTOR_HERO),
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .bentoLagStagger(bentoMotion, BentoScrollMotion.LAG_FACTOR_SMALL),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                BentoTile(
                                    entry = block.rightTop,
                                    radius = tileRadius,
                                    isInteractive = isInteractive,
                                    onBookClick = onBookClick,
                                    onBookLongClick = onBookLongClick,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1.15f),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(0.85f),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    block.rightBottomLeft?.let { entry ->
                                        BentoTile(
                                            entry = entry,
                                            radius = 4.dp,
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
                                    block.rightBottomRight?.let { entry ->
                                        BentoTile(
                                            entry = entry,
                                            radius = 4.dp,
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

                    is BentoBlock.TailRow -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(smallPortraitHeight),
                            horizontalArrangement = Arrangement.spacedBy(gap),
                        ) {
                            block.items.forEachIndexed { colIndex, entry ->
                                val factor = when (colIndex) {
                                    0 -> 0.50f
                                    1 -> 0.92f
                                    else -> 0.66f
                                }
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
                                        .fillMaxHeight()
                                        .bentoLagStagger(bentoMotion, factor),
                                )
                            }
                            repeat((3 - block.items.size).coerceAtLeast(0)) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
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

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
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
    onScrollProgressChanged: (Float) -> Unit = {},
    loadingPreviewUrls: Set<String> = emptySet(),
    onRequestBookPreview: (SearchBook) -> Unit = {},
) {
    val flatUi = LocalFlatUiEnabled.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    val scrollRangePx = with(density) { 56.dp.toPx() }.coerceAtLeast(1f)
    val scrollProgress by remember(scrollRangePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else {
                val raw = (listState.firstVisibleItemScrollOffset / scrollRangePx).coerceIn(0f, 1f)
                (raw * 20f).toInt() / 20f
            }
        }
    }
    LaunchedEffect(scrollProgress) { onScrollProgressChanged(scrollProgress) }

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
    // 默认选中第 3 本（index = 2），打开即为「中间超大主封 + 左右各对称露 2 本」的完整 5 本对称扇形
    val defaultCenterPage = if (safeCount >= 3) 2 else 0
    val pagerState = rememberPagerState(initialPage = defaultCenterPage, pageCount = { safeCount })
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

    val rankAccentColor = if (SignalDesign.enabled) SignalDesign.p3rCobalt else Color(0xFFE05263)
    val isPureWhiteLight = !LegadoTheme.isDark &&
        LocalAppUiConfiguration.current.theme.appTheme == ThemeResolver.APP_THEME_PURE_WHITE
    // 两段式流畅上滑状态机：
    // - detailProgress = 0f（图 2 大画报态）：超大居中封面，上下空隙减半严格对称，底部居中书名；
    // - 第 1 次上滑 -> detailProgress = 1f（图 3 详情预览态）：发现顶栏上移、出现「分类·书源 / TOP N」、
    //   5 本完整对称小扇形 + 完整不截断书名 + 作者标签 + 简介卡片；
    // - 在图 3 态再上滑 -> 丝滑上飞进入书籍详情页（向下滑则返回图 2 大画报态）。
    val detailExpandAnim = remember { Animatable(0f) }
    val swipeUpOffsetPx = remember { Animatable(0f) }
    val swipeExpandRangePx = with(density) { 120.dp.toPx() }.coerceAtLeast(1f)
    val swipeTriggerThresholdPx = with(density) { 64.dp.toPx() }
    val swipeLaunchTargetPx = with(density) { -210.dp.toPx() }
    val expandP = detailExpandAnim.value.coerceIn(0f, 1f)

    // 上滑展开到图 7 详情预览态时，自动通知顶栏上移，并为无简介书源（如轻说百科等）按需补拉详情简介
    LaunchedEffect(expandP) {
        onScrollProgressChanged(expandP)
    }

    val isExpandedForDetail = expandP >= 0.35f
    LaunchedEffect(isExpandedForDetail, focusedItem.book.bookUrl, focusedItem.book.intro) {
        if (isExpandedForDetail && focusedItem.book.intro.isNullOrBlank()) {
            onRequestBookPreview(focusedItem.book)
        }
    }

    LaunchedEffect(focusedIndex) {
        if (swipeUpOffsetPx.value != 0f) {
            swipeUpOffsetPx.snapTo(0f)
        }
    }

    // 整页响应纵向手势，在任意位置上滑都能丝滑完成「图 2 -> 图 3 -> 进详情页」两段式过渡
    val stageDragModifier = Modifier.pointerInput(focusedIndex, focusedItem.book.bookUrl, isInteractive) {
        if (!isInteractive) return@pointerInput
        detectVerticalDragGestures(
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                scope.launch {
                    val curExpand = detailExpandAnim.value
                    if (curExpand < 0.99f && (dragAmount < 0f || curExpand > 0f)) {
                        // 阶段 1：图 2 大画报 <-> 图 3 完整扇形 + 简介
                        val next = (curExpand - dragAmount / swipeExpandRangePx).coerceIn(0f, 1f)
                        detailExpandAnim.snapTo(next)
                    } else if (curExpand >= 0.99f) {
                        if (dragAmount < 0f || swipeUpOffsetPx.value < 0f) {
                            // 阶段 2（在图 3 态继续上滑）：拉升封面准备进入书籍详情页
                            val nextLaunch = (swipeUpOffsetPx.value + dragAmount)
                                .coerceIn(swipeLaunchTargetPx, 0f)
                            swipeUpOffsetPx.snapTo(nextLaunch)
                        } else if (dragAmount > 0f) {
                            // 下拉从图 3 收回图 2 大画报态
                            val next = (curExpand - dragAmount / swipeExpandRangePx).coerceIn(0f, 1f)
                            detailExpandAnim.snapTo(next)
                        }
                    }
                }
            },
            onDragEnd = {
                scope.launch {
                    val curLaunch = swipeUpOffsetPx.value
                    if (-curLaunch >= swipeTriggerThresholdPx) {
                        val sharedKey = bookCoverSharedElementKey(
                            focusedItem.book.bookUrl,
                            "explore:carousel:$focusedIndex",
                        )
                        swipeUpOffsetPx.animateTo(
                            targetValue = swipeLaunchTargetPx,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                        )
                        onBookClick(focusedItem.book, sharedKey)
                        swipeUpOffsetPx.snapTo(0f)
                    } else {
                        if (curLaunch != 0f) {
                            swipeUpOffsetPx.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 440f),
                            )
                        }
                        val targetExpand = if (detailExpandAnim.value >= 0.36f) 1f else 0f
                        detailExpandAnim.animateTo(
                            targetValue = targetExpand,
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
                        )
                    }
                }
            },
            onDragCancel = {
                scope.launch {
                    swipeUpOffsetPx.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 420f))
                    val targetExpand = if (detailExpandAnim.value >= 0.5f) 1f else 0f
                    detailExpandAnim.animateTo(targetExpand, spring(dampingRatio = 0.84f, stiffness = 360f))
                }
            },
        )
    }

    // 随 expandP 上移顶部留白（抵消发现顶栏折叠掉的呼吸间距），并消除扁平模式底栏多余空白
    val effectiveTopPadding = (topPadding - 30.dp * expandP).coerceAtLeast(0.dp)
    val effectiveBottomPadding = (bottomPadding - 8.dp).coerceAtLeast(8.dp)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(stageDragModifier)
            .padding(top = effectiveTopPadding, bottom = effectiveBottomPadding),
    ) {
        val safeMaxWidth = maxWidth.coerceAtLeast(260.dp)
        val actualMaxHeight = maxHeight.coerceAtLeast(110.dp)
        val isCompactHeight = actualMaxHeight < 360.dp
        val safeMaxHeight = actualMaxHeight.coerceAtLeast(360.dp)

        // 图 6 大画报态（expandP = 0f）：竖屏大画报；横屏按真实可用高度等比缩放，保住 1:1.35 竖版封面不裁剪变形
        val heroTitleReserve = if (isCompactHeight) {
            if (actualMaxHeight < 190.dp) 34.dp else 44.dp
        } else {
            52.dp
        }
        val heroH: Dp
        val heroW: Dp
        val compactH: Dp
        val compactFinalW: Dp
        if (isCompactHeight) {
            val heroMaxH = (actualMaxHeight - heroTitleReserve - 10.dp).coerceAtLeast(96.dp)
            heroH = heroMaxH.coerceAtMost(240.dp)
            heroW = (heroH / 1.35f).coerceIn(72.dp, (safeMaxWidth * 0.42f).coerceAtLeast(72.dp))
            compactH = (actualMaxHeight * 0.46f).coerceIn(82.dp, 138.dp)
            compactFinalW = (compactH / 1.40f).coerceIn(58.dp, 100.dp)
        } else {
            val heroMaxH = (safeMaxHeight - heroTitleReserve - 6.dp).coerceAtLeast(330.dp)
            val heroDesiredW = (safeMaxWidth * 0.84f).coerceIn(284.dp, 396.dp)
            heroH = (heroDesiredW * 1.35f).coerceAtMost(heroMaxH).coerceAtLeast(300.dp)
            heroW = (heroH / 1.35f).coerceAtMost(heroDesiredW)

            // 图 7 详情预览态（expandP = 1f）：5 本完整对称阶梯扇形（居中 0.44f 屏宽）+ 上方榜单头 + 下方完整书名与简介
            val compactW = (safeMaxWidth * 0.44f).coerceIn(154.dp, 212.dp)
            compactH = (compactW * 1.40f).coerceAtMost((safeMaxHeight * 0.40f).coerceAtLeast(190.dp))
            compactFinalW = (compactH / 1.40f).coerceAtMost(compactW)
        }

        val centerWidth = lerp(heroW, compactFinalW, expandP)
        val centerHeight = lerp(heroH, compactH, expandP)
        val centerWidthPx = with(density) { centerWidth.toPx() }.coerceAtLeast(1f)
        val sidePad = ((safeMaxWidth - centerWidth) / 2f).coerceAtLeast(0.dp)
        val overlapSpacing = -(centerWidth * (if (isCompactHeight) 0.14f + 0.08f * expandP else 0.44f + 0.12f * expandP))
        val launchFraction = (-swipeUpOffsetPx.value / swipeTriggerThresholdPx).coerceIn(0f, 1.4f)

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = if (expandP < 0.5f) Arrangement.Center else Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. 图 3 态顶部榜单头（随 expandP 顺滑展开，距离分类条与顶栏紧凑一致）
            val headerHeight = 40.dp * expandP
            if (headerHeight > 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(headerHeight)
                        .padding(horizontal = 20.dp)
                        .graphicsLayer {
                            alpha = ((expandP - 0.25f) / 0.75f).coerceIn(0f, 1f) *
                                (1f - launchFraction.coerceAtMost(1f) * 0.5f)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        AppText(
                            text = categoryTitle.ifBlank { "精选榜单" },
                            style = LegadoTheme.typography.headlineSmall.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = LegadoTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!sourceName.isNullOrBlank()) {
                            AppText(
                                text = " · $sourceName",
                                style = LegadoTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = LegadoTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(bottom = 2.dp),
                            )
                        }
                    }
                    val isSignalBadge = SignalDesign.enabled
                    val topBadgeShape = if (isSignalBadge) SignalDesign.badge else CircleShape
                    Box(
                        modifier = Modifier
                            .clip(topBadgeShape)
                            .background(if (isSignalBadge) SignalDesign.p3rNavy else LegadoTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            .then(
                                if (isSignalBadge) Modifier.border(1.2.dp, SignalDesign.p3rCyan, topBadgeShape)
                                else Modifier
                            )
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    ) {
                        AppText(
                            text = "TOP $safeCount",
                            style = LegadoTheme.typography.labelMedium.copy(
                                fontSize = 11.5.sp,
                                fontWeight = if (isSignalBadge) FontWeight.Black else FontWeight.SemiBold,
                            ),
                            color = if (isSignalBadge) SignalDesign.p3rCyan else LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp * expandP))
            }

            // 2. 5 本叠层舞台（图 6 大画报 <-> 图 7 完整 5 本对称扇形平滑变形）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(centerHeight + 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                HorizontalPager(
                    state = pagerState,
                    pageSize = PageSize.Fixed(centerWidth),
                    contentPadding = PaddingValues(horizontal = sidePad),
                    pageSpacing = overlapSpacing,
                    beyondViewportPageCount = 2,
                    key = { page ->
                        books.getOrNull(page)?.let { "fc_${page}_${it.book.bookUrl}" } ?: "fc_empty_$page"
                    },
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val item = books.getOrNull(page) ?: return@HorizontalPager
                    val sharedKey = bookCoverSharedElementKey(item.book.bookUrl, "explore:carousel:$page")
                    val isCenterPage = page == pagerState.currentPage
                    val roughDist = abs(page - pagerState.currentPage)
                    val zOrder = (10f - roughDist * 3.5f).coerceAtLeast(0f)
                    val rankBadge = if (page + 1 < 10) "0${page + 1}" else "${page + 1}"

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(zOrder),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExploreCoverBox(
                            book = item.book,
                            shelfState = item.shelfState,
                            cornerRadius = if (isCompactHeight) lerp(12.dp, 10.dp, expandP) else lerp(20.dp, 15.dp, expandP),
                            shadowElevation = if (isCenterPage) 15.dp else 6.dp,
                            rankBadgeText = rankBadge,
                            rankBadgeHighlight = isCenterPage,
                            modifier = Modifier
                                .width(centerWidth)
                                .height(centerHeight)
                                // 将 pagerState.currentPageOffsetFraction 读取下沉至 graphicsLayer 绘制阶段，
                                // 实现 5 本扇形横滑 120Hz 零重组丝滑体验
                                .graphicsLayer {
                                    val rel = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                                    val absRel = abs(rel)
                                    val dir = sign(rel)
                                    val baseScale = when {
                                        absRel <= 1f -> 1f - (0.17f - 0.02f * expandP) * absRel
                                        absRel <= 2f -> (0.83f + 0.02f * expandP) - 0.14f * (absRel - 1f)
                                        else -> (0.69f - 0.10f * (absRel - 2f)).coerceAtLeast(0.54f)
                                    }
                                    val outerPullX = if (absRel > 1f) {
                                        -dir * centerWidthPx * (0.16f * expandP) * (absRel - 1f).coerceAtMost(1.4f)
                                    } else 0f
                                    val liftScale = if (isCenterPage) 1f + launchFraction.coerceAtMost(1.2f) * 0.08f else 1f
                                    val liftTranslationY = if (isCenterPage) swipeUpOffsetPx.value * 0.85f else 0f
                                    val liftAlpha = if (isCenterPage) {
                                        (1f - ((launchFraction - 0.9f).coerceAtLeast(0f) * 1.4f)).coerceIn(0.15f, 1f)
                                    } else {
                                        1f - (launchFraction.coerceAtMost(1f) * 0.45f)
                                    }
                                    val baseAlpha = when {
                                        absRel <= 1f -> 1f - 0.05f * absRel
                                        absRel <= 2f -> 0.95f - 0.12f * (absRel - 1f)
                                        absRel <= 2.55f -> (0.83f * (1f - (absRel - 2f) / 0.55f)).coerceAtLeast(0f)
                                        else -> 0f
                                    }
                                    val finalScale = baseScale * liftScale
                                    scaleX = finalScale
                                    scaleY = finalScale
                                    translationX = outerPullX
                                    translationY = liftTranslationY
                                    this.alpha = (baseAlpha * liftAlpha).coerceIn(0f, 1f)
                                },
                            onClick = if (isInteractive) {
                                {
                                    if (page == pagerState.currentPage) {
                                        scope.launch {
                                            swipeUpOffsetPx.animateTo(
                                                targetValue = swipeLaunchTargetPx * 0.45f,
                                                animationSpec = tween(130, easing = FastOutSlowInEasing),
                                            )
                                            onBookClick(item.book, sharedKey)
                                            swipeUpOffsetPx.snapTo(0f)
                                        }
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

            Spacer(modifier = Modifier.height(lerp(8.dp, 12.dp, expandP)))

            // 3. 下方信息区：
            // - 图 2 态（expandP = 0f）：极简居中序号书名 + 「上滑查看详情」；
            // - 图 3 态（expandP = 1f）：完整不截断书名 + 作者/字数标签 + 简介卡片 + 「再上滑打开详情」。
            val sharedKey = bookCoverSharedElementKey(
                focusedItem.book.bookUrl,
                "explore:carousel:$focusedIndex",
            )
            AnimatedContent(
                targetState = focusedIndex to focusedItem,
                transitionSpec = {
                    fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                },
                label = "FocusCarouselDetail",
                modifier = Modifier.graphicsLayer {
                    alpha = (1f - launchFraction.coerceAtMost(1f) * 0.7f).coerceIn(0f, 1f)
                },
            ) { (idx, current) ->
                val book = current.book
                val kinds = remember(book.kind) { parseBookKinds(book, maxCount = 3) }
                val intro = remember(book.intro) { formatCleanIntro(book) }
                val rankText = remember(idx) {
                    val number = idx + 1
                    if (number < 10) "0$number" else number.toString()
                }
                val hasWallpaper = !LegadoTheme.isEInk &&
                    (LocalAppUiConfiguration.current.theme.hasBackgroundImage(LegadoTheme.isDark) || LocalAppBackgroundRendered.current)
                val wallpaperAlpha = (LocalAppUiConfiguration.current.theme.containerOpacity.coerceIn(20, 95) / 100f).coerceIn(0.35f, 0.78f)
                val introBg = when {
                    hasWallpaper -> LegadoTheme.colorScheme.surfaceContainer.copy(alpha = wallpaperAlpha)
                    flatUi -> LegadoTheme.colorScheme.onSurface.copy(alpha = 0.03f)
                    isPureWhiteLight -> Color.White
                    else -> LegadoTheme.colorScheme.surfaceContainerLowest
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = isInteractive) {
                            onBookClick(book, sharedKey)
                        }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = if (expandP < 0.5f) Alignment.CenterHorizontally else Alignment.Start,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = if (expandP < 0.5f) Arrangement.Center else Arrangement.Start,
                    ) {
                        AppText(
                            text = rankText,
                            style = LegadoTheme.typography.headlineSmall.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = rankAccentColor,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        AppText(
                            text = book.name,
                            style = LegadoTheme.typography.titleLarge.copy(
                                fontSize = 18.5.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = LegadoTheme.colorScheme.onSurface,
                            // 图 3 展开态完整展示书名不截断
                            maxLines = if (expandP >= 0.5f) 3 else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = expandP >= 0.5f),
                        )
                    }

                    if (expandP < 0.45f) {
                        Spacer(modifier = Modifier.height(3.dp))
                        AppText(
                            text = "${idx + 1} / $safeCount · 上滑查看详情",
                            style = LegadoTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    } else {
                        val detailAlpha = ((expandP - 0.45f) / 0.55f).coerceIn(0f, 1f)
                        val isFetchingIntro = loadingPreviewUrls.contains(book.bookUrl)
                        val hasMeta = book.author.isNotBlank() || kinds.isNotEmpty() || !book.wordCount.isNullOrBlank()
                        val displayIntro = when {
                            intro.isNotEmpty() -> intro
                            isFetchingIntro -> "正在加载作品简介…"
                            !book.latestChapterTitle.isNullOrBlank() -> "最新更新：${book.latestChapterTitle?.trim()}"
                            else -> "暂无简介，继续上滑查看完整详情"
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = detailAlpha },
                        ) {
                            if (hasMeta) {
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    if (book.author.isNotBlank()) {
                                        AppText(
                                            text = book.author,
                                            style = LegadoTheme.typography.bodySmall,
                                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .align(Alignment.CenterVertically)
                                                .padding(end = 2.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    kinds.forEach { tag -> ExploreMetaPill(text = tag, compact = true) }
                                    book.wordCount?.takeIf { it.isNotBlank() }?.let { wc ->
                                        ExploreMetaPill(text = wc, compact = true)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(introBg)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                AppText(
                                    text = displayIntro,
                                    style = LegadoTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp,
                                    ),
                                    color = if (intro.isNotEmpty()) {
                                        LegadoTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                    },
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            AppText(
                                text = "⌃ 再上滑打开书籍详情",
                                style = LegadoTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                color = LegadoTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                    }
                }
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
    onScrollProgressChanged: (Float) -> Unit = {},
    loadingPreviewUrls: Set<String> = emptySet(),
    onRequestBookPreview: (SearchBook) -> Unit = {},
) {
    val flatUi = LocalFlatUiEnabled.current
    val gridState = rememberLazyStaggeredGridState()
    val inertiaTilt = rememberScrollInertiaTiltController()
    val scrollRangePx = with(LocalDensity.current) { 56.dp.toPx() }.coerceAtLeast(1f)
    val scrollProgress by remember(scrollRangePx) {
        derivedStateOf {
            if (gridState.firstVisibleItemIndex > 0) 1f
            else {
                val raw = (gridState.firstVisibleItemScrollOffset / scrollRangePx).coerceIn(0f, 1f)
                (raw * 20f).toInt() / 20f
            }
        }
    }
    LaunchedEffect(scrollProgress) { onScrollProgressChanged(scrollProgress) }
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
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(inertiaTilt.nestedScrollConnection),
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
            val isPureWhiteLight = !LegadoTheme.isDark &&
                LocalAppUiConfiguration.current.theme.appTheme == ThemeResolver.APP_THEME_PURE_WHITE
            // 参考图 10 番茄双列瀑布流：左右两列统一饱满大气竖版大封面（0.68f，绝不压小任一列），
            // 仅通过右列首张 32dp 起始错位与标题/简介自然行数差形成优雅的左右错落瀑布流。
            val aspectRatio = 0.68f
            val rightStartStaggerTop = if (index == 1) 32.dp else 0.dp
            val cardShape = RoundedCornerShape(14.dp)
            val hasWallpaper = !LegadoTheme.isEInk &&
                (LocalAppUiConfiguration.current.theme.hasBackgroundImage(LegadoTheme.isDark) || LocalAppBackgroundRendered.current)
            val wallpaperAlpha = (LocalAppUiConfiguration.current.theme.containerOpacity.coerceIn(20, 95) / 100f).coerceIn(0.35f, 0.78f)
            val cardBg = when {
                hasWallpaper -> LegadoTheme.colorScheme.surfaceContainer.copy(alpha = wallpaperAlpha)
                flatUi -> Color.Transparent
                isPureWhiteLight -> Color.White
                else -> LegadoTheme.colorScheme.surfaceContainerLowest
            }

            if (SignalDesign.enabled) {
                SignalExploreCard(
                    index = index,
                    title = book.name,
                    author = book.author,
                    intro = intro,
                    kinds = kinds,
                    isWaterfall = true,
                    enabled = isInteractive,
                    onClick = { onBookClick(book, sharedKey) },
                    onLongClick = { onBookLongClick(book, sharedKey) },
                    modifier = Modifier.padding(top = rightStartStaggerTop),
                    cover = {
                        ExploreCoverBox(
                            book = book,
                            shelfState = item.shelfState,
                            cornerRadius = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth().aspectRatio(aspectRatio),
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            sharedCoverKey = sharedKey,
                        )
                    },
                )
                return@staggeredItemsIndexed
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .applyScrollInertiaTilt(
                        controller = inertiaTilt,
                        columnBias = if (index % 2 == 0) -0.8f else 0.8f,
                    )
                    .padding(top = rightStartStaggerTop)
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
    onScrollProgressChanged: (Float) -> Unit = {},
    loadingPreviewUrls: Set<String> = emptySet(),
    onRequestBookPreview: (SearchBook) -> Unit = {},
) {
    val flatUi = LocalFlatUiEnabled.current
    val listState = rememberLazyListState()
    val scrollRangePx = with(LocalDensity.current) { 56.dp.toPx() }.coerceAtLeast(1f)
    val scrollProgress by remember(scrollRangePx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else {
                val raw = (listState.firstVisibleItemScrollOffset / scrollRangePx).coerceIn(0f, 1f)
                (raw * 20f).toInt() / 20f
            }
        }
    }
    LaunchedEffect(scrollProgress) { onScrollProgressChanged(scrollProgress) }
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

            if (SignalDesign.enabled) {
                SignalExploreCard(
                    index = index,
                    title = book.name,
                    author = book.author,
                    intro = intro,
                    kinds = kinds,
                    isWaterfall = false,
                    enabled = isInteractive,
                    onClick = { onBookClick(book, sharedKey) },
                    onLongClick = { onBookLongClick(book, sharedKey) },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    cover = {
                        ExploreCoverBox(
                            book = book,
                            shelfState = item.shelfState,
                            cornerRadius = 4.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier.width(72.dp).height(100.dp),
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            sharedCoverKey = sharedKey,
                        )
                    },
                )
                return@itemsIndexed
            }
            val hasWallpaper = !LegadoTheme.isEInk &&
                (LocalAppUiConfiguration.current.theme.hasBackgroundImage(LegadoTheme.isDark) || LocalAppBackgroundRendered.current)
            val capsuleCardAlpha = (LocalAppUiConfiguration.current.theme.containerOpacity.coerceIn(20, 95) / 100f).coerceIn(0.35f, 0.78f)
            val capsuleCardBg = if (hasWallpaper) {
                LegadoTheme.colorScheme.surfaceContainer.copy(alpha = capsuleCardAlpha)
            } else {
                LegadoTheme.colorScheme.surfaceContainerLowest
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (flatUi && !hasWallpaper) 16.dp else 14.dp,
                            vertical = if (flatUi && !hasWallpaper) 11.dp else 6.dp,
                        )
                        .then(
                            if (flatUi && !hasWallpaper) {
                                Modifier
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(capsuleCardBg)
                                    .then(
                                        if (hasWallpaper) {
                                            Modifier.border(
                                                0.6.dp,
                                                Color.White.copy(alpha = if (LegadoTheme.isDark) 0.16f else 0.34f),
                                                RoundedCornerShape(16.dp),
                                            )
                                        } else Modifier
                                    )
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
    onScrollProgressChanged: (Float) -> Unit = {},
    loadingPreviewUrls: Set<String> = emptySet(),
    onRequestBookPreview: (SearchBook) -> Unit = {},
) {
    val flatUi = LocalFlatUiEnabled.current
    val gridState = rememberLazyGridState()
    val scrollRangePx = with(LocalDensity.current) { 56.dp.toPx() }.coerceAtLeast(1f)
    val scrollProgress by remember(scrollRangePx) {
        derivedStateOf {
            if (gridState.firstVisibleItemIndex > 0) 1f
            else {
                val raw = (gridState.firstVisibleItemScrollOffset / scrollRangePx).coerceIn(0f, 1f)
                (raw * 20f).toInt() / 20f
            }
        }
    }
    LaunchedEffect(scrollProgress) { onScrollProgressChanged(scrollProgress) }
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
            top = topPadding + 6.dp,
            bottom = bottomPadding,
            start = 8.dp,
            end = 8.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        gridItemsIndexed(
            items = books,
            key = { index, item -> "poster_${index}_${item.book.bookUrl}" },
        ) { index, item ->
            val book = item.book
            val isSignal = SignalDesign.enabled
            val sharedKey = bookCoverSharedElementKey(book.bookUrl, "explore:poster:$index")
            val posterShape = if (isSignal) SignalDesign.shapes.small else RoundedCornerShape(10.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isSignal) Modifier
                            .clip(posterShape)
                            .background(Color(0xEB072372))
                            .border(1.4.dp, SignalDesign.p3rCyan.copy(alpha = 0.72f), posterShape)
                            .padding(4.dp)
                        else Modifier
                    )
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
                    shadowElevation = if (flatUi || isSignal) 0.dp else 4.dp,
                    rankBadgeText = if (isSignal) "%02d".format(index + 1) else null,
                    rankBadgeHighlight = isSignal && index < 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f),
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    sharedCoverKey = sharedKey,
                )
                Spacer(modifier = Modifier.height(5.dp))
                AppText(
                    text = book.name,
                    style = LegadoTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    fontWeight = if (isSignal) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSignal) Color.White else LegadoTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (isSignal) Modifier.padding(horizontal = 2.dp, vertical = 1.dp) else Modifier,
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
    val isSignal = SignalDesign.enabled
    val pillShape = if (isSignal) SignalDesign.badge else CircleShape
    val bgColor = when {
        isSignal && accent -> Color.White
        isSignal -> SignalDesign.p3rNavy
        accent -> LegadoTheme.colorScheme.primary.copy(alpha = 0.12f)
        else -> LegadoTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    }
    val textColor = when {
        isSignal && accent -> SignalDesign.p3rNavy
        isSignal -> SignalDesign.p3rCyan
        accent -> LegadoTheme.colorScheme.primary
        else -> LegadoTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .clip(pillShape)
            .background(bgColor)
            .then(
                if (isSignal) Modifier.border(
                    1.2.dp,
                    if (accent) SignalDesign.scarlet else SignalDesign.p3rCyan.copy(alpha = 0.72f),
                    pillShape,
                ) else Modifier
            )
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
