package io.legado.app.feature.bookshelf.archive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R

/**
 * 统一全部 3D / 特效书架的「中间当前书籍信息条」（严格对齐图 1 排版标准）：
 * - 上方与展示区保持充足呼吸留白；
 * - 左侧：书名（17sp 粗体单行省略）+ 作者·当前章节（12sp 单行省略）；
 * - 右侧：`< 01 / 07 >` 切换指示器（支持点击左右切书，总数与页码按真实书籍数显示）。
 */
@Composable
fun BookshelfShowcaseInfoBar(
    title: String,
    subtitle: String,
    activeIndex: Int,
    totalCount: Int,
    canPrevious: Boolean,
    canNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    topPadding: Dp = 32.dp,
    bottomPadding: Dp = 2.dp,
) {
    val safeTotal = totalCount.coerceAtLeast(1)
    val safeIndex = activeIndex.coerceIn(0, safeTotal - 1)
    val previousDesc = stringResource(R.string.wenku8_previous_book)
    val nextDesc = stringResource(R.string.wenku8_next_book)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp)
            .padding(top = topPadding, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 17.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.W700,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (safeTotal > 1) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Default.KeyboardArrowLeft,
                        contentDescription = previousDesc,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(enabled = canPrevious, onClick = onPrevious),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = if (canPrevious) 0.75f else 0.25f,
                        ),
                    )
                }
                Text(
                    text = "%02d / %02d".format(safeIndex + 1, safeTotal),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
                if (safeTotal > 1) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Default.KeyboardArrowRight,
                        contentDescription = nextDesc,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(enabled = canNext, onClick = onNext),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = if (canNext) 0.75f else 0.25f,
                        ),
                    )
                }
            }
        }
    }
}
