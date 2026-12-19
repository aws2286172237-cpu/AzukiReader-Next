package io.legado.app.ui.book.read

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.legado.app.R
import io.legado.app.ui.theme.EinkDesign
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.ProvideAppDensity
import io.legado.app.ui.widget.components.text.AppText
import kotlin.math.roundToInt

private sealed interface GridMenuEntry {
    data class Action(val item: ActionMenuItem) : GridMenuEntry
    data object Manage : GridMenuEntry
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun TextActionSelectionMenu(
    menuState: TextMenuState?,
    expandTextMenu: Boolean,
    showSelectMenuIcon: Boolean,
    onDismiss: () -> Unit,
    onItemClick: (ActionMenuItem) -> Unit,
    onOpenQuickMarking: () -> Boolean,
    onOpenManage: () -> Unit
) {
    var retainedMenuState by remember { mutableStateOf(menuState) }
    SideEffect {
        if (menuState != null) retainedMenuState = menuState
    }
    val visibilityState = remember { MutableTransitionState(false) }
    visibilityState.targetState = menuState != null
    val displayedMenuState = menuState ?: retainedMenuState ?: return
    if (!visibilityState.currentState && !visibilityState.targetState) return

    val localDensity = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val availableWidth = with(localDensity) { containerSize.width.toDp() } - 32.dp
    val cardWidth = availableWidth.coerceAtMost(324.dp).coerceAtLeast(240.dp)
    val menuShadowPadding = 12.dp

    val draftItems = displayedMenuState.items
    val entries = remember(draftItems) {
        val visible = draftItems.filter { it.showState == 0 } +
            draftItems.filter { it.showState == 1 }
        visible.map { GridMenuEntry.Action(it) } + GridMenuEntry.Manage
    }
    val pages = remember(entries) {
        entries.chunked(8).ifEmpty { listOf(emptyList()) }
    }

    val handleEntryClick: (GridMenuEntry) -> Unit = { entry ->
        when (entry) {
            is GridMenuEntry.Action -> {
                val item = entry.item
                if (item.id == R.id.menu_mark) {
                    onOpenQuickMarking()
                } else {
                    onItemClick(item)
                }
            }
            GridMenuEntry.Manage -> {
                onDismiss()
                onOpenManage()
            }
        }
    }

    val density = localDensity.density
    val shadowPaddingPx = with(localDensity) { menuShadowPadding.roundToPx() }
    val positionProvider = remember(displayedMenuState, density, shadowPaddingPx) {
        TextMenuPositionProvider(
            density = density,
            startX = displayedMenuState.startX,
            startTopY = displayedMenuState.startTopY,
            startBottomY = displayedMenuState.startBottomY,
            endX = displayedMenuState.endX,
            endBottomY = displayedMenuState.endBottomY,
            shadowPadding = shadowPaddingPx,
        )
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        )
    ) {
        ProvideAppDensity {
            AnimatedVisibility(
                visibleState = visibilityState,
                enter = SelectionMenuMotion.enter(),
                exit = SelectionMenuMotion.exit(),
            ) {
                Box(modifier = Modifier.padding(menuShadowPadding)) {
                    ReaderSelectionMenuSurface(
                        modifier = Modifier.width(cardWidth),
                        elevation = 10.dp,
                        cornerRadius = 16.dp,
                    ) {
                        val pagerState = rememberPagerState(pageCount = { pages.size })
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxWidth(),
                            ) { pageIndex ->
                                val pageEntries = pages[pageIndex]
                                val rows = pageEntries.chunked(4)
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    for (rowIdx in 0 until 2) {
                                        val rowItems = rows.getOrNull(rowIdx).orEmpty()
                                        if (rowItems.isEmpty() && pages.size == 1 && rowIdx > 0) {
                                            continue
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            rowItems.forEach { entry ->
                                                SelectionGridPill(
                                                    entry = entry,
                                                    onClick = { handleEntryClick(entry) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                            repeat(4 - rowItems.size) {
                                                Spacer(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(38.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (pages.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    repeat(pages.size) { idx ->
                                        val active = idx == pagerState.currentPage
                                        Box(
                                            modifier = Modifier
                                                .padding(horizontal = 3.dp)
                                                .size(if (active) 6.dp else 5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    LegadoTheme.colorScheme.onSurface.copy(
                                                        alpha = if (active) 0.9f else 0.25f,
                                                    )
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionGridPill(
    entry: GridMenuEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = when (entry) {
        is GridMenuEntry.Action -> entry.item.title
        GridMenuEntry.Manage -> stringResource(R.string.edit_menu_items)
    }
    val highlight = entry is GridMenuEntry.Action && entry.item.id == R.id.menu_share_str
    val isEInk = LegadoTheme.isEInk
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val pillShape = RoundedCornerShape(if (isEInk) 4.dp else 10.dp)
    val bgColor = when {
        isEInk && highlight -> EinkDesign.ink(isDark)
        isEInk -> EinkDesign.paperAlt(isDark)
        highlight -> LegadoTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        else -> LegadoTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
    }
    val borderColor = when {
        isEInk && highlight -> EinkDesign.ink(isDark)
        isEInk && flatUi -> Color.Transparent
        isEInk -> EinkDesign.hairline(isDark)
        highlight -> LegadoTheme.colorScheme.primary.copy(alpha = 0.45f)
        else -> LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val textColor = when {
        isEInk && highlight -> EinkDesign.paper(isDark)
        isEInk -> EinkDesign.ink(isDark)
        highlight -> LegadoTheme.colorScheme.onPrimaryContainer
        else -> LegadoTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(pillShape)
            .background(bgColor)
            .border(width = 0.7.dp, color = borderColor, shape = pillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppText(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * 选区浮层的落位规则：**默认贴着选区下沿展开**，并把整个选区与末端选择柄留在浮层之外。
 * 只有选区贴近窗口底部、下方放不下卡片时才上翻，此时末行压在选区上沿；上下都放不下时
 * 仍贴选区下沿，由末尾的 clamp 兜底。
 *
 * 笔记卡片可固定 [preferBelow]，避免输入增长或 IME 动画触发上下翻转；[availableBounds]
 * 用宿主窗口坐标提供扣除系统栏和输入法后的区域，与卡片的测量约束共用。
 */
internal class TextMenuPositionProvider(
    private val density: Float,
    private val startX: Int,
    private val startTopY: Int,
    private val startBottomY: Int,
    private val endX: Int,
    private val endBottomY: Int,
    private val shadowPadding: Int,
    private val preferBelow: Boolean? = null,
    private val availableBounds: (() -> IntRect)? = null,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val x: Int
        val y: Int

        val marginHorizontal = (16 * density).toInt()
        val marginVertical = (12 * density).toInt()
        val textMargin = (4 * density).toInt()
        val cursorHandleClearance = (14 * density).toInt()
        val bounds = availableBounds?.invoke() ?: IntRect(IntOffset.Zero, windowSize)
        val right = minOf(bounds.right, windowSize.width)

        val cardHeight = popupContentSize.height - shadowPadding * 2
        val isSpaceEnoughBelowSelection = windowSize.height - endBottomY >
                cardHeight + textMargin + cursorHandleClearance + marginVertical
        val isSpaceEnoughAtTop = startTopY > cardHeight + textMargin + marginVertical

        if (preferBelow == true || (preferBelow == null && isSpaceEnoughBelowSelection)) {
            x = startX - shadowPadding
            y = endBottomY + cursorHandleClearance + textMargin - shadowPadding
        } else if (preferBelow == false || isSpaceEnoughAtTop) {
            x = startX - shadowPadding
            y = startTopY - popupContentSize.height + shadowPadding - textMargin
        } else {
            x = endX - shadowPadding
            y = endBottomY + cursorHandleClearance + textMargin - shadowPadding
        }

        val minX = bounds.left + marginHorizontal - shadowPadding
        val finalX = x.coerceIn(
            minX,
            (right - popupContentSize.width - marginHorizontal + shadowPadding)
                .coerceAtLeast(minX),
        )
        val finalY = constrainPositionY(y, windowSize, popupContentSize)

        return IntOffset(finalX, finalY)
    }

    private fun constrainPositionY(y: Int, windowSize: IntSize, popupContentSize: IntSize): Int {
        val bounds = availableBounds?.invoke() ?: IntRect(IntOffset.Zero, windowSize)
        val margin = (12 * density).toInt()
        val minY = bounds.top + margin - shadowPadding
        val maxY = (minOf(
            bounds.bottom,
            windowSize.height
        ) - popupContentSize.height - margin + shadowPadding)
            .coerceAtLeast(minY)
        return y.coerceIn(minY, maxY)
    }
}
