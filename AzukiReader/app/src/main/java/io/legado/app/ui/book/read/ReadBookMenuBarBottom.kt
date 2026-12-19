package io.legado.app.ui.book.read

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.Backdrop
import io.legado.app.R
import io.legado.app.ui.theme.EinkDesign
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppVerticalSlider
import io.legado.app.ui.widget.components.text.AppText
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
internal fun MenuBottomBar(
    state: ReadBookUiState,
    eyeProtectionEnabled: Boolean,
    colors: ReadMenuColors,
    onIntent: (ReadBookIntent) -> Unit,
    context: Context,
    bottomPadding: Dp = 0.dp,
    buttonGlassEnabled: Boolean = false,
    backdrop: Backdrop? = null,
    labelColor: Color = LegadoTheme.colorScheme.onSurface,
    progressBarBehavior: String,
    onBrightnessPreview: (Int) -> Unit,
    seekState: StateFlow<ReadSeekUiState>,
) {
    // 只在本作用域收集定位流：翻页/拖动进度条不会再把整屏拖起来重组（见 ReadSeekUiState）。
    val seek by seekState.collectAsStateWithLifecycle()
    val seekMax = seek.seekMax.coerceAtLeast(0)
    val sliderMax = seekMax.toFloat().coerceAtLeast(1f)
    var sliderValue by remember {
        mutableFloatStateOf(
            seek.seekProgress.coerceIn(0, seekMax).toFloat()
        )
    }
    var sliderDragging by remember { mutableStateOf(false) }
    var previewPageIndex by remember { mutableIntStateOf(seek.seekProgress.coerceIn(0, seekMax)) }
    val toolButtonsBottomPadding = if (buttonGlassEnabled) 6.dp else 0.dp
    val contentBottomPadding = if (bottomPadding > toolButtonsBottomPadding) {
        bottomPadding - toolButtonsBottomPadding
    } else {
        0.dp
    }
    val progressCurrent = sliderValue.roundToInt().coerceIn(0, seekMax) + 1
    val progressTotal = seekMax + 1
    val progressValueDescription = stringResource(
        if (progressBarBehavior == "page") {
            R.string.a11y_read_progress_page
        } else {
            R.string.a11y_read_progress_chapter
        },
        progressCurrent,
        progressTotal,
    )

    fun commitSliderValue(value: Float) {
        val target = value.roundToInt().coerceIn(0, seekMax)
        sliderDragging = false
        sliderValue = target.toFloat()
        previewPageIndex = target
        if (progressBarBehavior == "page") {
            onIntent(ReadBookIntent.SkipToPage(target))
        } else {
            onIntent(ReadBookIntent.SeekToChapter(target))
        }
    }

    fun updateSliderValue(value: Float) {
        val coercedValue = value.coerceIn(0f, sliderMax)
        sliderDragging = true
        sliderValue = coercedValue
        if (progressBarBehavior == "page") {
            val target = coercedValue.roundToInt().coerceIn(0, seekMax)
            if (target != previewPageIndex) {
                previewPageIndex = target
                onIntent(ReadBookIntent.SkipToPage(target))
            }
        }
    }

    LaunchedEffect(seek.seekProgress, seekMax, progressBarBehavior) {
        val progress = seek.seekProgress.coerceIn(0, seekMax)
        previewPageIndex = progress
        if (progressBarBehavior == "page" || !sliderDragging) {
            sliderValue = progress.toFloat()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
            )
            .padding(top = 8.dp, bottom = contentBottomPadding),
    ) {
        val isDarkTheme = LegadoTheme.isDark
        val brightnessMode = state.menuConfig.showBrightnessView
        val isVerticalBrightness = brightnessMode == "2"
        var brightnessExpanded by remember(brightnessMode) {
            mutableStateOf(brightnessMode == "1")
        }
        val showBrightnessBar = !isVerticalBrightness && brightnessExpanded
        val toggleDayNight = { onIntent(ReadBookIntent.ToggleDayNight) }
        AnimatedVisibility(visible = showBrightnessBar) {
            Column {
                BrightnessBar(
                    brightness = state.menuConfig.readBrightness,
                    onBrightnessChange = { value ->
                        onIntent(ReadBookIntent.SetBrightness(value))
                    },
                    brightnessAuto = state.menuConfig.brightnessAuto,
                    onToggleAuto = {
                        onIntent(ReadBookIntent.ToggleBrightnessAuto(!state.menuConfig.brightnessAuto))
                    },
                    onDisableAuto = {
                        onIntent(ReadBookIntent.ToggleBrightnessAuto(false))
                    },
                    onTogglePosition = {},
                    isDarkTheme = isDarkTheme,
                    vertical = false,
                    colors = colors,
                    menuConfig = state.menuConfig,
                    backdrop = backdrop,
                    buttonGlassEnabled = buttonGlassEnabled,
                    glassThumbEnabled = buttonGlassEnabled,
                    onBrightnessPreview = onBrightnessPreview,
                )
                Spacer(Modifier.height(4.dp))
            }
        }

        // Seek bar row: prev + slider + next + day/night quick toggle (+ expand brightness bar toggle)
        AnimatedVisibility(visible = state.menuConfig.readSliderMode != "1") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .padding(horizontal = if (isVerticalBrightness) 16.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isVerticalBrightness) 6.dp else 4.dp)
            ) {
                BottomBarGlassIconButton(
                    onClick = { onIntent(ReadBookIntent.PrevChapter) },
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    colors = colors,
                    backdrop = backdrop,
                    menuConfig = state.menuConfig,
                    glassEnabled = buttonGlassEnabled,
                    contentDescription = stringResource(R.string.previous_chapter),
                )

                ReadMenuSlider(
                    value = sliderValue.coerceIn(0f, sliderMax),
                    onValueChange = ::updateSliderValue,
                    onValueChangeFinished = {
                        commitSliderValue(sliderValue)
                    },
                    onValueCommit = ::commitSliderValue,
                    valueRange = 0f..sliderMax,
                    steps = (seekMax - 1).coerceAtLeast(0),
                    enabled = seekMax > 0,
                    backdrop = backdrop,
                    glassThumbEnabled = buttonGlassEnabled,
                    accessibilityLabel = stringResource(R.string.progress),
                    accessibilityValue = progressValueDescription,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )

                BottomBarGlassIconButton(
                    onClick = { onIntent(ReadBookIntent.NextChapter) },
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    colors = colors,
                    backdrop = backdrop,
                    menuConfig = state.menuConfig,
                    glassEnabled = buttonGlassEnabled,
                    contentDescription = stringResource(R.string.next_chapter),
                )

                val dividerColor = if (LegadoTheme.isEInk) {
                    EinkDesign.hairline(isDarkTheme)
                } else {
                    LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                }
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .width(1.dp)
                        .height(22.dp)
                        .background(dividerColor)
                )
                ReaderDayNightQuickButton(
                    isDarkTheme = isDarkTheme,
                    onClick = toggleDayNight,
                    colors = colors,
                    backdrop = backdrop,
                    menuConfig = state.menuConfig,
                    glassEnabled = buttonGlassEnabled,
                )
                if (!isVerticalBrightness) {
                    ReaderBrightnessExpandButton(
                        expanded = brightnessExpanded,
                        isDarkTheme = isDarkTheme,
                        onClick = { brightnessExpanded = !brightnessExpanded },
                        colors = colors,
                        backdrop = backdrop,
                        menuConfig = state.menuConfig,
                        glassEnabled = buttonGlassEnabled,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Tool buttons
        // 使用 rememberUpdatedState 保证点击回调始终最新，避免旧闭包失效
        val latestOnIntent by rememberUpdatedState(onIntent)
        val toolButtons = remember(
            context,
            state.menuConfig.bottomBarButtons,
            state.menuConfig.readMenuCustomIcons,
            state.isLocalBook,
            state.isLocalTxt,
            state.bookSource,
            state.isReadAloudRunning,
            state.isAutoPage,
            state.translationMode,
            state.useReplaceRule,
            state.useMultiSpeaker,
            state.multiRoleCast,
            eyeProtectionEnabled,
        ) {
            loadToolButtons(
                context = context,
                state = state,
                eyeProtectionEnabled = eyeProtectionEnabled,
                onIntent = { latestOnIntent(it) },
            )
        }
        val itemsPerRow = state.menuConfig.readMenuIconItemsPerRow
        val rowCount = state.menuConfig.readMenuIconRowCount
        val pageSize = (itemsPerRow * rowCount).coerceAtLeast(1)
        val pageCount = ceil(toolButtons.size / pageSize.toFloat()).roundToInt().coerceAtLeast(1)

        val renderPageButtons: @Composable (List<ToolButtonDef>) -> Unit = { pageButtons ->
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .padding(bottom = toolButtonsBottomPadding),
            ) {
                pageButtons.chunked(itemsPerRow).forEach { rowButtons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        rowButtons.forEach { button ->
                            // 按 id 记槽位：按钮列表随书/配置变化时，长按展开态不会错配；
                            // 均分整格热区，彻底避免点偏或点到文字区无响应。
                            key(button.id) {
                                ToolButtonItem(
                                    button = button,
                                    state = state,
                                    colors = colors,
                                    backdrop = backdrop,
                                    glassEnabled = buttonGlassEnabled,
                                    labelColor = labelColor,
                                    onIntent = latestOnIntent,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (pageCount <= 1) {
            // 单页时不套 HorizontalPager，彻底避免手势轻抖被横向分页拦截导致按钮点击无响应
            renderPageButtons(toolButtons)
        } else {
            val pagerState = rememberPagerState(pageCount = { pageCount })
            LaunchedEffect(pageCount) {
                if (pagerState.currentPage > pageCount - 1) {
                    pagerState.scrollToPage(pageCount - 1)
                }
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                renderPageButtons(toolButtons.drop(page * pageSize).take(pageSize))
            }
        }
    }
}

@Composable
private fun ReaderDayNightQuickButton(
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    colors: ReadMenuColors,
    backdrop: Backdrop?,
    menuConfig: ReadMenuConfig,
    glassEnabled: Boolean,
) {
    ReadMenuGlassIconButton(
        onClick = onClick,
        icon = if (isDarkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
        colors = colors,
        backdrop = backdrop,
        menuConfig = menuConfig,
        glassEnabled = glassEnabled,
        iconStyle = if (isDarkTheme) menuConfig.readMenuIconStyle else 1,
        selected = isDarkTheme,
        menuBorderEnabled = LegadoTheme.isEInk && !isDarkTheme,
        contentDescription = stringResource(R.string.theme_mode),
    )
}

@Composable
private fun ReaderBrightnessExpandButton(
    expanded: Boolean,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    colors: ReadMenuColors,
    backdrop: Backdrop?,
    menuConfig: ReadMenuConfig,
    glassEnabled: Boolean,
) {
    ReadMenuGlassIconButton(
        onClick = onClick,
        icon = if (expanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
        colors = colors,
        backdrop = backdrop,
        menuConfig = menuConfig,
        glassEnabled = glassEnabled,
        iconStyle = if (expanded) menuConfig.readMenuIconStyle else 1,
        selected = expanded,
        menuBorderEnabled = LegadoTheme.isEInk && !isDarkTheme && !expanded,
        contentDescription = stringResource(if (expanded) R.string.collapse else R.string.expand),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BottomBarGlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    colors: ReadMenuColors,
    backdrop: Backdrop?,
    menuConfig: ReadMenuConfig,
    glassEnabled: Boolean,
    contentDescription: String? = null,
) {
    ReadMenuGlassIconButton(
        onClick = onClick,
        icon = icon,
        colors = colors,
        backdrop = backdrop,
        menuConfig = menuConfig,
        glassEnabled = glassEnabled,
        contentDescription = contentDescription,
    )
}

@Composable
internal fun BrightnessBar(
    brightness: Int,
    onBrightnessChange: (Int) -> Unit,
    brightnessAuto: Boolean,
    onToggleAuto: () -> Unit,
    onDisableAuto: () -> Unit = {},
    onTogglePosition: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleDayNight: (() -> Unit)? = null,
    isDarkTheme: Boolean = LegadoTheme.isDark,
    vertical: Boolean = false,
    colors: ReadMenuColors,
    menuConfig: ReadMenuConfig,
    backdrop: Backdrop? = null,
    buttonGlassEnabled: Boolean = false,
    glassThumbEnabled: Boolean = false,
    onBrightnessPreview: (Int) -> Unit,
) {
    var sliderValue by remember(vertical, buttonGlassEnabled) {
        mutableFloatStateOf(brightness.toFloat())
    }
    var sliderDragging by remember(vertical, buttonGlassEnabled) {
        mutableStateOf(false)
    }

    LaunchedEffect(brightness, brightnessAuto) {
        if (brightnessAuto) {
            sliderDragging = false
            sliderValue = brightness.toFloat()
        } else if (!sliderDragging) {
            sliderValue = brightness.toFloat()
        }
    }

    fun updateSliderValue(value: Float) {
        if (brightnessAuto) {
            onDisableAuto()
        }
        sliderDragging = true
        sliderValue = value.coerceIn(0f, 100f)
        val target = value.roundToInt().coerceIn(0, 100)

        //直接先改亮度，如果在这里onBrightnessChange，会ANR
        onBrightnessPreview(target)
    }

    fun commitSliderValue(value: Float) {
        val target = value.roundToInt().coerceIn(0, 100)
        sliderDragging = false
        sliderValue = target.toFloat()
        if (brightnessAuto) {
            onDisableAuto()
        }
        onBrightnessChange(target)
    }

    fun toggleAuto() {
        sliderDragging = false
        sliderValue = brightness.toFloat()
        onToggleAuto()
    }

    val brightnessValueDescription = stringResource(
        R.string.a11y_percent_value,
        sliderValue.roundToInt().coerceIn(0, 100),
    )

    if (vertical) {
        Column(
            modifier = modifier
                .width(if (buttonGlassEnabled) 64.dp else 56.dp)
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ReadMenuGlassIconButton(
                onClick = ::toggleAuto,
                icon = Icons.Filled.BrightnessAuto,
                colors = colors,
                backdrop = backdrop,
                menuConfig = menuConfig,
                glassEnabled = buttonGlassEnabled,
                selected = brightnessAuto,
                contentDescription = stringResource(R.string.brightness_follow_system),
            )
            AppVerticalSlider(
                value = sliderValue.coerceIn(0f, 100f),
                onValueChange = { value ->
                    updateSliderValue(value)
                },
                onValueChangeFinished = {
                    commitSliderValue(sliderValue)
                },
                valueRange = 0f..100f,
                enabled = true,
                height = 168.dp,
                accessibilityLabel = stringResource(R.string.brightness),
                accessibilityValue = brightnessValueDescription,
            )
            ReadMenuGlassIconButton(
                onClick = onTogglePosition,
                icon = Icons.Filled.SwapHoriz,
                colors = colors,
                backdrop = backdrop,
                menuConfig = menuConfig,
                glassEnabled = buttonGlassEnabled,
                contentDescription = stringResource(R.string.brightness_bar_position),
            )
        }
    } else {
        val buttonSize = if (buttonGlassEnabled) 48.dp else 40.dp
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ReadMenuGlassIconButton(
                onClick = ::toggleAuto,
                icon = Icons.Filled.BrightnessAuto,
                colors = colors,
                backdrop = backdrop,
                menuConfig = menuConfig,
                glassEnabled = buttonGlassEnabled,
                selected = brightnessAuto,
                contentDescription = stringResource(R.string.brightness_follow_system),
            )
            ReadMenuSlider(
                value = sliderValue.coerceIn(0f, 100f),
                onValueChange = { value ->
                    updateSliderValue(value)
                },
                onValueChangeFinished = {
                    commitSliderValue(sliderValue)
                },
                onValueCommit = ::commitSliderValue,
                valueRange = 0f..100f,
                enabled = true,
                backdrop = backdrop,
                glassThumbEnabled = glassThumbEnabled,
                accessibilityLabel = stringResource(R.string.brightness),
                accessibilityValue = brightnessValueDescription,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            if (onToggleDayNight != null) {
                ReaderDayNightQuickButton(
                    isDarkTheme = isDarkTheme,
                    onClick = onToggleDayNight,
                    colors = colors,
                    backdrop = backdrop,
                    menuConfig = menuConfig,
                    glassEnabled = buttonGlassEnabled,
                )
            } else {
                val readout = if (brightnessAuto) {
                    stringResource(R.string.manga_reader_auto_short)
                } else {
                    "${sliderValue.roundToInt().coerceIn(0, 100)}%"
                }
                Box(
                    modifier = Modifier.width(buttonSize),
                    contentAlignment = Alignment.Center,
                ) {
                    AppText(
                        text = readout,
                        style = LegadoTheme.typography.labelSmall,
                        color = if (LegadoTheme.isEInk) {
                            EinkDesign.ink(isDarkTheme)
                        } else {
                            LegadoTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
