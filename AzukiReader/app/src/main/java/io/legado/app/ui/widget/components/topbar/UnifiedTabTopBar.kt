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
import androidx.compose.runtime.CompositionLocalProvider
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
import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.LocalHazeState
import io.legado.app.ui.theme.isGlobalGlassBlurActive
import io.legado.app.ui.theme.rememberGlobalGlassHazeStyle
import io.legado.app.ui.theme.resolveFlatBarSurfaceColor
import io.legado.app.ui.theme.resolveGlobalGlassSurfaceColor
import io.legado.app.ui.theme.responsiveHazeEffect
import io.legado.app.ui.widget.components.SearchBar
import io.legado.app.ui.widget.components.text.AppText

/**
 * 一级页面（首页 / 书签 / 发现书源 / 订阅 / 我的）像素级对齐的统一顶栏：
 * - 第一行（固定 58dp）：左对齐舒展大标题（30sp Bold）+ 同行底对齐小字副标题（如「全部」）+ 同一水平线的右侧功能按钮；
 * - 第二行（可选，固定同位置）：通栏搜索框，切 Tab 时位置纹丝不动；
 * - 两套严格上下呼应规则：
 *   1. 非扁平化模式（无自定义壁纸）：顶栏底色与页面主背景 100% 一致无缝融合，右侧功能图标统一套精致纯白圆形外圈按钮（轻阴影），与悬浮白色底栏呼应；
 *   2. 扁平化模式（无自定义壁纸）：干净纯白通栏顶栏（与底部纯白贴底底栏颜色、质感完全一致，上下呼应、无硬分割线），图标无圆框；
 *   3. 自定义壁纸开启时：顶栏透明透出全屏壁纸，上滑叠加柔和磨砂，彻底消除顶部死白条。
 */
@Composable
fun UnifiedTabTopBar(
    title: String,
    subtitle: String? = null,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    searchPlaceholder: String = "",
    showSearchBar: Boolean = true,
    isScrolled: Boolean = false,
    hazeState: HazeState? = LocalHazeState.current,
    modifier: Modifier = Modifier,
    onSearchSubmit: (String) -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val isDark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val themeSettings = LocalAppUiConfiguration.current.theme
    val hasImageBg = themeSettings.hasBackgroundImage(isDark)
    val globalGlassActive = isGlobalGlassBlurActive()
    val pageBgColor = LegadoTheme.colorScheme.background
    val flatBarColor = resolveFlatBarSurfaceColor()

    val globalHazeStyle = if (globalGlassActive) rememberGlobalGlassHazeStyle() else null
    val barModifier = when {
        hasImageBg && isScrolled && !flatUi && globalGlassActive && hazeState != null && globalHazeStyle != null -> Modifier
            .hazeBlur(input = HazeInput.Sources(hazeState), style = globalHazeStyle)
            .background(resolveGlobalGlassSurfaceColor(alpha = 0.30f))
        hasImageBg && isScrolled && !flatUi && hazeState != null -> Modifier
            .responsiveHazeEffect(state = hazeState)
            .background(pageBgColor.copy(alpha = 0.45f))
        hasImageBg && isScrolled -> Modifier.background(pageBgColor.copy(alpha = 0.52f))
        hasImageBg -> Modifier.background(Color.Transparent)
        flatUi -> Modifier.background(flatBarColor)
        isScrolled && globalGlassActive && hazeState != null && globalHazeStyle != null -> Modifier
            .hazeBlur(input = HazeInput.Sources(hazeState), style = globalHazeStyle)
            .background(resolveGlobalGlassSurfaceColor(alpha = 0.35f))
        isScrolled && hazeState != null -> Modifier
            .responsiveHazeEffect(state = hazeState)
            .background(pageBgColor.copy(alpha = 0.78f))
        isScrolled -> Modifier.background(pageBgColor.copy(alpha = 0.92f))
        else -> Modifier.background(pageBgColor)
    }

    val searchBarBgColor = when {
        hasImageBg -> (if (isDark) Color(0xFF1C1C1E) else Color.White).copy(alpha = if (flatUi) 0.54f else 0.72f)
        flatUi -> LegadoTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.10f else 0.055f)
        isDark -> LegadoTheme.colorScheme.surfaceContainerHigh
        else -> Color.White
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(barModifier)
                .statusBarsPadding()
        ) {
            // 第一行：舒展大气左对齐主标题 + 同行底对齐副标题 + 严格同一水平线的右侧功能按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(start = 20.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AppText(
                        text = title,
                        style = LegadoTheme.typography.headlineMedium.copy(
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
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
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = LegadoTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
                CompositionLocalProvider(LocalUnifiedTopBarCircleButtons provides !flatUi) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        content = actions,
                    )
                }
            }

            // 第二行：像素固定同位置的通栏搜索框（首页/我的按需隐藏）
            if (showSearchBar) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp),
                ) {
                    SearchBar(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onSearch = onSearchSubmit,
                        placeholder = searchPlaceholder,
                        backgroundColor = searchBarBgColor,
                        autoFocus = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(4.dp))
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
