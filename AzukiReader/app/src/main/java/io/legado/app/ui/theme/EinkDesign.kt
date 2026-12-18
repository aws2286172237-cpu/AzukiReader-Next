package io.legado.app.ui.theme

import android.graphics.ColorMatrixColorFilter
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R
import io.legado.app.ui.widget.components.SearchBar
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.TopBarActionButton

internal val LocalEinkSettingsGroup = staticCompositionLocalOf { false }

/**
 * 墨水屏（Carta-1300 / Boox / 海信 A9 / Kindle 风格）全套纯黑白高对比设计系统：
 * - 纯白纸底 + 纯黑墨线（夜间模式反相：纯黑底 + 纯白线），零半透明、零模糊、零投影、零花哨弹簧动画；
 * - GPU 单通道饱和度剥离滤镜（API 31+）+ 封面黑白滤镜，消灭全应用一切彩色角标/图标/封面杂色；
 * - 独立顶栏、Docked 底栏、机械拨动开关、线框设置分组与“正在阅读”快速续读卡。
 */
object EinkDesign {
    val paperLight = Color(0xFFFFFFFF)
    val paperAltLight = Color(0xFFF3F3F0)
    val paperContainerLight = Color(0xFFF7F7F4)
    val inkLight = Color(0xFF000000)
    val inkSecondaryLight = Color(0xFF2B2B2B)
    val borderLight = Color(0xFF141414)
    val hairlineLight = Color(0xFFC8C8C4)

    val paperDark = Color(0xFF000000)
    val paperAltDark = Color(0xFF141414)
    val paperContainerDark = Color(0xFF121212)
    val inkDark = Color(0xFFFFFFFF)
    val inkSecondaryDark = Color(0xFFD0D0D0)
    val borderDark = Color(0xFFE4E4E4)
    val hairlineDark = Color(0xFF3E3E3E)

    fun paper(dark: Boolean): Color = if (dark) paperDark else paperLight
    fun paperAlt(dark: Boolean): Color = if (dark) paperAltDark else paperAltLight
    fun ink(dark: Boolean): Color = if (dark) inkDark else inkLight
    fun inkSecondary(dark: Boolean): Color = if (dark) inkSecondaryDark else inkSecondaryLight
    fun border(dark: Boolean): Color = if (dark) borderDark else borderLight
    fun hairline(dark: Boolean): Color = if (dark) hairlineDark else hairlineLight

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(2.dp),
        small = RoundedCornerShape(3.dp),
        medium = RoundedCornerShape(4.dp),
        large = RoundedCornerShape(6.dp),
        extraLarge = RoundedCornerShape(8.dp),
    )

    fun typography(base: Typography): Typography = base.copy(
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Black),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(fontWeight = FontWeight.Medium),
        bodyMedium = base.bodyMedium.copy(fontWeight = FontWeight.Normal),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    )

    /** 封面与局部图片强制 Carta-1300 纯黑白滤镜 */
    val einkCoverColorFilter: ColorFilter by lazy {
        val sat = ColorMatrix().apply { setToSaturation(0f) }
        val c = 1.10f
        val offset = (-0.5f * c + 0.5f) * 255f
        val contrast = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, offset,
                0f, c, 0f, 0f, offset,
                0f, 0f, c, 0f, offset,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        sat.timesAssign(contrast)
        ColorFilter.colorMatrix(sat)
    }

    /** 整页 GPU 单次黑白滤镜（API 31+）：确保第三方书源标签、彩图与图标一律高对比纯黑白 */
    val einkScreenRenderEffect: RenderEffect? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val matrix = android.graphics.ColorMatrix().apply { setSaturation(0f) }
            val c = 1.06f
            val t = (-0.5f * c + 0.5f) * 255f
            matrix.postConcat(
                android.graphics.ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, t,
                        0f, c, 0f, 0f, t,
                        0f, 0f, c, 0f, t,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
            android.graphics.RenderEffect.createColorFilterEffect(
                ColorMatrixColorFilter(matrix)
            ).asComposeRenderEffect()
        } else {
            null
        }
    }
}

/** 一级页面专用墨水屏顶栏（方正纸底 + 粗体标题 + 边框角标 + 实心黑分割线） */
@Composable
fun EinkTabTopBar(
    title: String,
    subtitle: String? = null,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    searchPlaceholder: String = "",
    showSearchBar: Boolean = true,
    searchLeadingInActions: Boolean = false,
    onSearchSubmit: (String) -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val dark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val paper = EinkDesign.paper(dark)
    val ink = EinkDesign.ink(dark)
    val border = EinkDesign.border(dark)
    val hairline = EinkDesign.hairline(dark)
    var searchExpanded by rememberSaveable(title) { mutableStateOf(false) }
    val showInlineSearch = showSearchBar && (searchExpanded || searchQuery.isNotEmpty())

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(paper)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(20.dp)
                        .background(ink)
                )
                AppText(
                    text = title,
                    style = LegadoTheme.typography.headlineSmall.copy(
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (flatUi) Modifier.background(EinkDesign.paperAlt(dark), RoundedCornerShape(3.dp))
                                else Modifier.border(1.dp, border, RoundedCornerShape(3.dp))
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        AppText(
                            text = subtitle,
                            style = LegadoTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val searchBtn: @Composable () -> Unit = {
                    TopBarActionButton(
                        onClick = {
                            if (showInlineSearch) {
                                searchExpanded = false
                                if (searchQuery.isNotEmpty()) onSearchQueryChange("")
                            } else {
                                searchExpanded = true
                            }
                        },
                        imageVector = if (showInlineSearch) AppIcons.Close else AppIcons.Search,
                        contentDescription = stringResource(if (showInlineSearch) R.string.close else R.string.search),
                    )
                }
                if (showSearchBar && searchLeadingInActions) searchBtn()
                actions()
                if (showSearchBar && !searchLeadingInActions) searchBtn()
            }
        }
        if (showInlineSearch) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 10.dp)
                    .then(
                        if (flatUi) Modifier
                        else Modifier.border(1.2.dp, border, RoundedCornerShape(4.dp))
                    ),
            ) {
                SearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onSearch = onSearchSubmit,
                    placeholder = searchPlaceholder,
                    backgroundColor = EinkDesign.paperAlt(dark),
                    autoFocus = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        HorizontalDivider(
            thickness = if (flatUi) 0.5.dp else 1.25.dp,
            color = if (flatUi) hairline else border,
        )
    }
}

/** 二级/子页面专用墨水屏顶栏 */
@Composable
fun EinkSubTopBar(
    title: String,
    subtitle: String? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val dark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val paper = EinkDesign.paper(dark)
    val ink = EinkDesign.ink(dark)
    val inkSec = EinkDesign.inkSecondary(dark)
    val border = EinkDesign.border(dark)
    val hairline = EinkDesign.hairline(dark)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(paper)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigationIcon()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            ) {
                AppText(
                    text = title,
                    style = LegadoTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    AppText(
                        text = subtitle,
                        style = LegadoTheme.typography.labelSmall,
                        color = inkSec,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = actions,
            )
        }
        bottomContent?.invoke(this)
        HorizontalDivider(
            thickness = if (flatUi) 0.5.dp else 1.25.dp,
            color = if (flatUi) hairline else border,
        )
    }
}

/** 电纸书物理分页风格 Docked 底栏（零悬浮胶囊、零玻璃模糊、顶部粗黑分隔线 + 顶部选中黑条） */
@Composable
fun EinkNavigationBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val dark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(EinkDesign.paper(dark)),
    ) {
        HorizontalDivider(
            thickness = if (flatUi) 0.5.dp else 1.25.dp,
            color = if (flatUi) EinkDesign.hairline(dark) else EinkDesign.border(dark),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(58.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
fun RowScope.EinkNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    labelString: String,
    showLabel: Boolean,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = LegadoTheme.isDark
    val ink = EinkDesign.ink(dark)
    val contentAlpha = if (selected) 1f else 0.56f

    Box(
        modifier = modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.54f)
                    .height(2.5.dp)
                    .background(ink)
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(contentAlpha)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides ink) {
                icon()
            }
            if (showLabel) {
                AppText(
                    text = labelString,
                    color = ink,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 高对比机械拨动开关（关：白底黑框黑块；开：黑底白块，无灰阶拖影） */
@Composable
fun EinkSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dark = LegadoTheme.isDark
    val ink = EinkDesign.ink(dark)
    val paper = EinkDesign.paper(dark)
    val shape = RoundedCornerShape(4.dp)

    Box(
        modifier = modifier
            .width(44.dp)
            .height(24.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(shape)
            .background(if (checked) ink else paper)
            .border(1.5.dp, ink, shape)
            .semantics {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                .size(15.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (checked) paper else ink)
        )
    }
}

/** 印刷式分段线框设置组（黑方块标记标题 + 1.2dp 纯黑线框盒子） */
@Composable
fun EinkSplicedGroup(
    title: String = "",
    modifier: Modifier = Modifier,
    items: @Composable ColumnScope.() -> Unit,
) {
    val dark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val ink = EinkDesign.ink(dark)
    val border = EinkDesign.border(dark)
    val paper = EinkDesign.paper(dark)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(if (flatUi) 2.dp else 6.dp),
    ) {
        if (title.isNotBlank()) {
            Row(
                modifier = Modifier.padding(horizontal = if (flatUi) 16.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!flatUi) {
                    Box(
                        modifier = Modifier
                            .size(width = 4.dp, height = 12.dp)
                            .background(ink)
                    )
                }
                AppText(
                    text = title,
                    style = LegadoTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = if (flatUi) FontWeight.Bold else FontWeight.Black,
                    ),
                    color = if (flatUi) EinkDesign.inkSecondary(dark) else ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = if (flatUi) RoundedCornerShape(0.dp) else RoundedCornerShape(4.dp),
            color = paper,
            contentColor = ink,
            border = if (flatUi) null else BorderStroke(1.2.dp, border),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            CompositionLocalProvider(LocalEinkSettingsGroup provides true) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    content = items,
                )
            }
        }
    }
}

/** 墨水屏书架顶部“正在阅读”快速续读卡（代替 3D 动效书架，100% 电纸书阅读手机布局） */
@Composable
fun EinkBookshelfQuickResumeCard(
    bookName: String,
    author: String,
    chapterTitle: String,
    progressText: String,
    progressRatio: Float,
    cover: @Composable (Modifier) -> Unit,
    onResume: () -> Unit,
    onBookInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val paper = EinkDesign.paper(dark)
    val ink = EinkDesign.ink(dark)
    val inkSec = EinkDesign.inkSecondary(dark)
    val border = EinkDesign.border(dark)
    val hairline = EinkDesign.hairline(dark)
    val clampedProgress = progressRatio.coerceIn(0f, 1f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onResume,
            ),
        shape = RoundedCornerShape(if (flatUi) 2.dp else 4.dp),
        color = if (flatUi) EinkDesign.paperAlt(dark) else paper,
        contentColor = ink,
        border = if (flatUi) null else BorderStroke(1.25.dp, border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EinkDesign.paperAlt(dark))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(6.dp).background(ink))
                    AppText(
                        text = "正在阅读",
                        style = LegadoTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        color = ink,
                    )
                }
                if (progressText.isNotBlank()) {
                    AppText(
                        text = progressText,
                        style = LegadoTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = inkSec,
                    )
                }
            }
            HorizontalDivider(
                thickness = if (flatUi) 0.5.dp else 1.dp,
                color = if (flatUi) hairline else border,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 58.dp, height = 80.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .border(1.dp, border, RoundedCornerShape(2.dp)),
                ) {
                    cover(Modifier.fillMaxWidth().fillMaxHeight())
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    AppText(
                        text = bookName,
                        style = LegadoTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (author.isNotBlank()) {
                        AppText(
                            text = author,
                            style = LegadoTheme.typography.bodySmall,
                            color = inkSec,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (chapterTitle.isNotBlank()) {
                        AppText(
                            text = chapterTitle,
                            style = LegadoTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .border(0.8.dp, border, RoundedCornerShape(1.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(clampedProgress)
                                .fillMaxHeight()
                                .background(ink)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(ink)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onResume,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            AppIcon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                tint = paper,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            AppText(
                                text = "继续阅读",
                                style = LegadoTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = paper,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .border(1.dp, border, RoundedCornerShape(3.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onBookInfo,
                                )
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppText(
                                text = "详情",
                                style = LegadoTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ink,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EinkStylePreview(modifier: Modifier = Modifier) {
    val dark = LegadoTheme.isDark
    val flatUi = LocalFlatUiEnabled.current
    val bg = EinkDesign.paper(dark)
    val container = EinkDesign.paperAlt(dark)
    val ink = EinkDesign.ink(dark)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (flatUi) 0.dp else 4.dp),
        color = container,
        border = if (flatUi) null else BorderStroke(1.25.dp, ink),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(bg)
                    .then(
                        if (flatUi) Modifier
                        else Modifier.border(1.25.dp, ink, RoundedCornerShape(4.dp))
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    imageVector = Icons.Outlined.AutoStories,
                    contentDescription = "墨水屏黑白电纸书风格",
                    tint = ink,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppText(
                    text = if (flatUi) "墨水屏 · 扁平黑白模式已启用" else "墨水屏 · 黑白电纸书模式已启用",
                    style = LegadoTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = ink,
                )
                AppText(
                    text = if (flatUi) "无外框极简纸墨排版 · 无模糊无彩噪 · 零动画护眼省电"
                    else "全站纯黑白纸墨排版 · 无模糊无彩噪 · 印刷线框高对比 · 零动画护眼省电",
                    style = LegadoTheme.typography.bodySmall,
                    color = EinkDesign.inkSecondary(dark),
                )
            }
        }
    }
}
