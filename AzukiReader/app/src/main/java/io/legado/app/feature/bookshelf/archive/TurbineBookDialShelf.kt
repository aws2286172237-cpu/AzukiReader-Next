package io.legado.app.feature.bookshelf.archive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.legado.app.feature.bookshelf.carousel3d.BookshelfCarousel3D
import io.legado.app.feature.bookshelf.carousel3d.CarouselBookItem
import io.legado.app.feature.bookshelf.carousel3d.CarouselMode

/**
 * 模式 C：3D 曲面圆柱画廊（仿 Experiments Hub）。
 *
 * 完整委托给 [BookshelfCarousel3D]（[CarouselMode.CYLINDER_GALLERY]），具备：
 * - 真实大半径圆柱曲面排布（`rotationY = d * 24°`、`scale = 1 - 0.12 * |d|`、微弱弧线纵向位移）；
 * - 极简等宽序号（`01`/`02`）与纯净圆角封面同步 3D 变换，两侧柔和降饱和与淡出；
 * - Painter's Algorithm 动态按 `z` 值排序 + `VelocityTracker` 惯性减速 + 弹簧磁吸居中；
 * - 底部统一图 1 标准中间书籍信息条（`< 01 / 07 >`）。
 */
@Composable
fun TurbineBookDialShelf(
    count: Int,
    title: (Int) -> String,
    subtitle: (Int) -> String,
    infiniteLoop: Boolean,
    onOpen: (Int) -> Unit,
    onLongOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
    cover: @Composable (Int, Modifier) -> Unit,
) {
    if (count <= 0) return

    val items = List(count) { idx ->
        CarouselBookItem(
            id = idx.toString(),
            title = title(idx),
            author = "",
            coverUrl = null,
            progress = 0f,
            currentChapter = "",
            totalChapterNum = 0,
            subtitle = subtitle(idx),
        )
    }

    BookshelfCarousel3D(
        books = items,
        mode = CarouselMode.CYLINDER_GALLERY,
        infiniteLoop = infiniteLoop,
        onOpenBook = { item ->
            item.id.toIntOrNull()?.takeIf { it in 0 until count }?.let(onOpen)
        },
        onLongClickBook = { item ->
            item.id.toIntOrNull()?.takeIf { it in 0 until count }?.let(onLongOpen)
        },
        modifier = modifier,
        cover = { item, coverModifier ->
            val idx = item.id.toIntOrNull()
            if (idx != null && idx in 0 until count) {
                cover(idx, coverModifier)
            }
        },
    )
}
