package io.legado.app.ui.widget.components.topbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.LocalHazeState
import io.legado.app.ui.theme.isGlobalGlassBlurActive
import io.legado.app.ui.theme.rememberGlobalGlassHazeStyle
import io.legado.app.ui.theme.resolveGlobalGlassSurfaceColor
import io.legado.app.ui.theme.responsiveHazeEffect
import io.legado.app.ui.widget.components.SearchBar
import io.legado.app.ui.widget.components.text.AppText

/**
 * 一级页面（书签 / 发现书源 / 订阅）像素级对齐的统一顶栏：
 * - 第一行（固定 52dp）：左对齐大标题 + 同行右侧小字副标题（如「全部」）+ 水平基线对齐的右侧功能按钮；
 * - 第二行（固定同位置）：通栏搜索框，切 Tab 时位置纹丝不动；
 * - 列表上滑时叠加柔和毛玻璃模糊 + 底部渐隐过渡（扁平化模式下采用干净纯色底无实时模糊）。
 */
@Composable
fun UnifiedTabTopBar(
    title: String,
    subtitle: String? = null,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchPlaceholder: String,
    isScrolled: Boolean = false,
    hazeState: HazeState? = LocalHazeState.current,
    modifier: Modifier = Modifier,
    onSearchSubmit: (String) -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val flatUi = LocalFlatUiEnabled.current
    val globalGlassActive = isGlobalGlassBlurActive()
    val bgColor = LegadoTheme.colorScheme.background
    val containerColor = when {
        flatUi -> bgColor
        isScrolled && globalGlassActive -> resolveGlobalGlassSurfaceColor(alpha = 0.78f)
        isScrolled -> bgColor.copy(alpha = 0.78f)
        else -> bgColor
    }
    val globalHazeStyle = if (globalGlassActive) rememberGlobalGlassHazeStyle() else null
    val glassModifier = when {
        flatUi -> Modifier.background(bgColor)
        isScrolled && globalGlassActive && hazeState != null && globalHazeStyle != null -> Modifier
            .hazeBlur(input = HazeInput.Sources(hazeState), style = globalHazeStyle)
            .background(containerColor.copy(alpha = 0.35f))
        isScrolled && hazeState != null -> Modifier
            .responsiveHazeEffect(state = hazeState)
            .background(containerColor)
        else -> Modifier.background(containerColor)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(glassModifier)
                .statusBarsPadding()
        ) {
            // 第一行：左对齐大标题 + 右侧同行小字（全部）+ 同一水平基线的右侧功能按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(start = 20.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AppText(
                        text = title,
                        style = LegadoTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = LegadoTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        AppText(
                            text = subtitle,
                            style = LegadoTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    content = actions,
                )
            }

            // 第二行：像素固定同位置的通栏搜索框
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp),
            ) {
                SearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onSearch = onSearchSubmit,
                    placeholder = searchPlaceholder,
                    autoFocus = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // 列表上滑时底部叠加一层柔和渐隐过渡阴影，列表自然从顶部穿入模糊层下
        if (!flatUi && isScrolled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.045f),
                                Color.Transparent,
                            )
                        )
                    )
            )
        }
    }
}
