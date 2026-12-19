package io.legado.app.ui.book.read.sheet

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.data.repository.ReadPreferences
import io.legado.app.ui.book.read.ConfigUpdate
import io.legado.app.ui.book.read.ReadBookButtonConfigItem
import io.legado.app.ui.book.read.ReadBookIntent
import io.legado.app.ui.book.read.ReadBookStyleConfig
import io.legado.app.ui.theme.EinkDesign
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.widget.components.pager.pagerHeight
import io.legado.app.ui.widget.components.pager.rememberPagerAnimatedHeight
import io.legado.app.ui.widget.components.pager.rememberPagerFlingPassThroughConnection
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.launch

@Composable
fun ReadStyleContent(
    onOpenTypographyConfig: () -> Unit,
    onOpenInformationConfig: () -> Unit,
    onOpenPaddingConfig: () -> Unit,
    onOpenMoreConfig: () -> Unit,
    onOpenBgTextConfig: (Int) -> Unit,
    onOpenFontSelect: () -> Unit,
    onToggleDayNight: () -> Unit,
    onPageChanged: (Int) -> Unit = {},
    readMenuCustomIcons: Map<String, String> = emptyMap(),
    bottomBarButtons: List<ReadBookButtonConfigItem> = emptyList(),
    preferences: ReadPreferences,
    eyeProtectionEnabled: Boolean,
    modifier: Modifier = Modifier,
    onIntent: (ReadBookIntent) -> Unit,
    styleConfig: ReadBookStyleConfig = ReadBookStyleConfig(),
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 2 })
    var currentPage by remember { mutableIntStateOf(0) }
    val childPagerNestedScrollConnection = rememberPagerFlingPassThroughConnection(
        state = pagerState,
        orientation = Orientation.Horizontal,
    )

    val pageHeights = remember { mutableStateMapOf<Int, Int>() }
    val animatedHeight by rememberPagerAnimatedHeight(pagerState, pageHeights)

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            currentPage = page
            onPageChanged(page)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth(),
    ) {
        HorizontalPager(
            state = pagerState,
            verticalAlignment = Alignment.Top,
            pageNestedScrollConnection = childPagerNestedScrollConnection,
            modifier = Modifier
                .weight(1f, fill = false)
                .clipToBounds()
                .pagerHeight(animatedHeight),
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        pageHeights[page] = size.height
                    }
            ) {
                when (page) {
                    0 -> GlobalThemePage(
                        onToggleDayNight = onToggleDayNight,
                        eyeProtectionEnabled = eyeProtectionEnabled,
                        onOpenBgTextConfig = onOpenBgTextConfig,
                        onOpenTypographyConfig = onOpenTypographyConfig,
                        onOpenPaddingConfig = onOpenPaddingConfig,
                        onShareLayoutChange = { shareLayout ->
                            onIntent(ReadBookIntent.UpdateConfig(ConfigUpdate.ShareLayout(shareLayout)))
                        },
                        onStyleSelect = { index ->
                            onIntent(ReadBookIntent.UpdateConfig(ConfigUpdate.StyleSelect(index)))
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                        onIntent = onIntent,
                        styleConfig = styleConfig,
                        preferences = preferences,
                    )

                    1 -> SystemMenuPage(
                        preferences = preferences,
                        styleConfig = styleConfig,
                        customIcons = readMenuCustomIcons,
                        bottomBarButtons = bottomBarButtons,
                        onIntent = onIntent,
                    )
                }
            }
        }

        val tabTitles = listOf(
            stringResource(R.string.read_config_global_theme),
            stringResource(R.string.read_config_menu_system),
            stringResource(R.string.information),
            stringResource(R.string.more_setting),
        )
        val isEInk = LegadoTheme.isEInk
        val isDark = LegadoTheme.isDark
        val flatUi = LocalFlatUiEnabled.current
        val pillShape = if (isEInk) RoundedCornerShape(4.dp) else CircleShape
        // 与上方眼睛/太阳 SmallTonalButton 同色系；墨水屏模式用纯黑白高对比线框按钮。
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabTitles.forEachIndexed { index, title ->
                val selected = index == currentPage
                val pillBg by animateColorAsState(
                    targetValue = when {
                        isEInk && selected -> EinkDesign.ink(isDark)
                        isEInk -> EinkDesign.paperAlt(isDark)
                        selected -> LegadoTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                        else -> LegadoTheme.colorScheme.surfaceContainerHigh
                    },
                    label = "ReadStyleTabBg",
                )
                val pillContent by animateColorAsState(
                    targetValue = when {
                        isEInk && selected -> EinkDesign.paper(isDark)
                        isEInk -> EinkDesign.ink(isDark)
                        selected -> LegadoTheme.colorScheme.onSurface
                        else -> LegadoTheme.colorScheme.onSurfaceVariant
                    },
                    label = "ReadStyleTabContent",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(pillShape)
                        .background(pillBg, pillShape)
                        .then(
                            if (isEInk && (!flatUi || selected)) {
                                Modifier.border(
                                    width = if (selected) 1.2.dp else 1.dp,
                                    color = if (selected) EinkDesign.ink(isDark) else EinkDesign.hairline(isDark),
                                    shape = pillShape,
                                )
                            } else Modifier
                        )
                        .clickable(role = Role.Tab) {
                            when (index) {
                                0, 1 -> {
                                    scope.launch {
                                        pagerState.animateScrollToPage(
                                            page = index,
                                            animationSpec = tween(
                                                durationMillis = 300,
                                                easing = FastOutSlowInEasing,
                                            )
                                        )
                                    }
                                }
                                2 -> onOpenInformationConfig()
                                3 -> onOpenMoreConfig()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = title,
                        style = LegadoTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = pillContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
