package io.legado.app.ui.widget.components.tabRow

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.backdrop.CouiBackdrop
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.widget.components.coui.LocalAppCouiTopBarHost
import io.legado.app.ui.widget.components.text.AppText

/**
 * ColorOS 16 风格分段胶囊标签栏：
 * - 浅色模式：浅灰胶囊槽 `#ECEEF0`（[CircleShape], `padding = 3.dp`）+ 选中项纯白凸起胶囊 `#FFFFFF` + 粗黑字；
 * - 深色模式：深灰胶囊槽 + 选中项深灰凸起胶囊 + 粗白字。
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
internal fun AppCouiTabRow(
    titles: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
    scrollable: Boolean,
) {
    if (titles.isEmpty()) return
    val selectedIndex = selectedTabIndex.coerceIn(titles.indices)
    val isDark = LegadoTheme.isDark
    val slotColor = if (isDark) {
        LegadoTheme.colorScheme.surfaceContainer
    } else {
        Color(0xFFECEEF0)
    }

    // 外层留上下呼吸间距，内层浅灰胶囊槽紧凑包裹所有分段标签
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (scrollable) {
            val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
            LaunchedEffect(selectedIndex, titles.size) {
                val layout = listState.layoutInfo
                val selectedVisible = layout.visibleItemsInfo.any { item ->
                    item.index == selectedIndex && item.offset >= layout.viewportStartOffset &&
                        item.offset + item.size <= layout.viewportEndOffset
                }
                if (!selectedVisible) listState.animateScrollToItem(selectedIndex)
            }
            Box(
                modifier = Modifier
                    .wrapContentWidth(Alignment.Start)
                    .clip(CircleShape)
                    .background(slotColor, CircleShape)
                    .padding(3.dp)
            ) {
                LazyRow(
                    modifier = Modifier.selectableGroup(),
                    state = listState,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(titles.size) { index ->
                        AppCouiSegmentedTab(
                            title = titles[index],
                            selected = selectedIndex == index,
                            onClick = { onTabSelected(index) },
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(slotColor, CircleShape)
                    .padding(3.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                titles.forEachIndexed { index, title ->
                    AppCouiSegmentedTab(
                        title = title,
                        selected = selectedIndex == index,
                        onClick = { onTabSelected(index) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun currentCouiTabBackdrop(): CouiBackdrop? {
    val view = LocalView.current
    return LocalAppCouiTopBarHost.current
        ?.takeIf { it.view === view && LegadoTheme.colorScheme.background.alpha == 1f }
        ?.backdrop
}

@Composable
private fun AppCouiSegmentedTab(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val pillColor by animateColorAsState(
        targetValue = when {
            !selected -> Color.Transparent
            isDark -> Color(0xFF323236)
            else -> Color.White
        },
        label = "CouiSegmentedTabPill",
    )
    val textColor by animateColorAsState(
        targetValue = when {
            selected && isDark -> Color.White
            selected -> Color(0xFF111111)
            isDark -> Color.White.copy(alpha = 0.60f)
            else -> Color(0xFF666668)
        },
        label = "CouiSegmentedTabText",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val selectedShadowModifier = if (selected && !flatUi) {
        val shadowColor = Color.Black.copy(alpha = if (isDark) 0.24f else 0.08f)
        Modifier.shadow(
            elevation = 2.dp,
            shape = CircleShape,
            clip = false,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
    } else if (selected && flatUi) {
        Modifier.border(
            width = 0.5.dp,
            color = LegadoTheme.colorScheme.outline,
            shape = CircleShape,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .widthIn(min = 52.dp, max = 224.dp)
            .height(30.dp)
            .then(selectedShadowModifier)
            .clip(CircleShape)
            .background(pillColor, CircleShape)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppText(
            text = title,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
